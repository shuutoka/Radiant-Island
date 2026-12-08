package fr.lotaku.radiantisles.world;

import static fr.lotaku.radiantisles.world.IslandField.*;
import static fr.lotaku.radiantisles.world.IslandGeometry.*;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import fr.lotaku.radiantisles.RadiantIslesMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.BiomeResolver;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunction;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
import net.minecraft.world.attribute.EnvironmentAttributes;
import java.util.Set;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.server.level.WorldGenRegion;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;
import java.util.concurrent.atomic.AtomicBoolean;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Generates a seed-dependent archipelago with one vanilla biome per island,
 * layered terrain, and deterministic spacing independent of chunk load order.
 */
public final class IslandChunkGenerator extends ChunkGenerator {
    public static final MapCodec<IslandChunkGenerator> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            BiomeSource.CODEC.fieldOf("biome_source").forGetter(generator -> generator.serializedBiomeSource),
            BiomeSource.CODEC.fieldOf("void_biome_source").forGetter(generator -> generator.serializedVoidBiomeSource),
            DensityFunction.REFERENCE_CODEC.optionalFieldOf("terrain_density").forGetter(generator -> generator.terrainDensity)
    ).apply(instance, IslandChunkGenerator::new));
    public static final MapCodec<IslandChunkGenerator> VOLUME_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            BiomeSource.CODEC.fieldOf("biome_source").forGetter(generator -> generator.serializedBiomeSource),
            BiomeSource.CODEC.fieldOf("void_biome_source").forGetter(generator -> generator.serializedVoidBiomeSource),
            DensityFunction.REFERENCE_CODEC.fieldOf("terrain_density").forGetter(generator -> generator.terrainDensity.orElseThrow()),
            DensityFunction.REFERENCE_CODEC.optionalFieldOf("noodle_density").forGetter(generator -> generator.noodleDensity)
    ).apply(instance, IslandChunkGenerator::volume));

    private static final Logger LOGGER = LoggerFactory.getLogger("radiant_isles/worldgen");

    private static final int SEA_LEVEL = 63;
    private static final int BIOME_AIR_MARGIN = 48;
    private static final int BIOME_LOWER_MARGIN = 8;
    /** Resolved lazily because dynamic biome registries are not bound while the CODEC constructs us. */
    private volatile long worldSeed;
    private volatile BlockPos cachedStarterSpawnPosition;
    private final StructureMetrics structureMetrics = new StructureMetrics();
    private final java.util.concurrent.atomic.LongAdder structureTiming = new java.util.concurrent.atomic.LongAdder();
    private final java.util.concurrent.atomic.LongAdder biomeTiming = new java.util.concurrent.atomic.LongAdder();
    private final AtomicBoolean spawnDiagnosticLogged = new AtomicBoolean();
    private final BiomeSource serializedBiomeSource;
    private final BiomeSource serializedVoidBiomeSource;
    private final Optional<Holder<DensityFunction>> terrainDensity;
    private final Optional<Holder<DensityFunction>> noodleDensity;
    private final boolean volumetric;
    private final WorldSeedState layoutSeed;

    private IslandChunkGenerator(BiomeSource biomeSource, BiomeSource voidBiomeSource,
                                 Optional<Holder<DensityFunction>> terrainDensity) {
        this(biomeSource, voidBiomeSource, terrainDensity, false, new WorldSeedState(),Optional.empty());
    }

    private static IslandChunkGenerator volume(BiomeSource biomes, BiomeSource voidBiome, Holder<DensityFunction> density,Optional<Holder<DensityFunction>> noodle) {
        return new IslandChunkGenerator(biomes, voidBiome, Optional.of(density), true, new WorldSeedState(),noodle);
    }

    private IslandChunkGenerator(BiomeSource biomeSource, BiomeSource voidBiomeSource,
                                 Optional<Holder<DensityFunction>> terrainDensity, boolean volumetric, WorldSeedState layoutSeed,Optional<Holder<DensityFunction>> noodle) {
        super(new IslandBiomeSource(biomeSource, voidBiomeSource, layoutSeed), IslandChunkGenerator::generationSettings);
        this.serializedBiomeSource = biomeSource;
        this.serializedVoidBiomeSource = voidBiomeSource;
        this.terrainDensity = terrainDensity;
        this.noodleDensity=noodle;
        this.volumetric = volumetric;
        this.layoutSeed = layoutSeed;
    }

    private static net.minecraft.world.level.biome.BiomeGenerationSettings generationSettings(Holder<Biome> biome) {
        if (biome.unwrapKey().map(key -> key.identifier().getPath().equals("the_void")).orElse(false)) {
            return net.minecraft.world.level.biome.BiomeGenerationSettings.EMPTY;
        }
        return biome.value().getGenerationSettings();
    }

    public static boolean usesIslandBiomes(BiomeSource source) {
        return source instanceof IslandBiomeSource;
    }

    IslandField.Index terrainIndex() {
        return layoutSeed.index();
    }

    /** Seed-derived safe block position on the guaranteed starter island. */
    public static BlockPos starterSpawnPosition(long seed) {
        Island starter = IslandField.starter(seed);
        if (starter == null || !starter.starter()) {
            throw new IllegalStateException("Radiant Isles starter island was not created");
        }

        BlockPos best = new BlockPos(starter.centerX(), starter.referenceY() + 1, starter.centerZ());
        double bestScore = Double.POSITIVE_INFINITY;
        // Prefer a dry, central patch with low local height variation.
        for (int offsetX = -9; offsetX <= 9; offsetX++) {
            for (int offsetZ = -9; offsetZ <= 9; offsetZ++) {
                IslandColumn column = starter.columnAt(starter.centerX() + offsetX, starter.centerZ() + offsetZ);
                if (column == null || column.topY() > column.groundY()) continue;
                double normalizedX = offsetX / (double) starter.radiusX();
                double normalizedZ = offsetZ / (double) starter.radiusZ();
                double edge = normalizedX * normalizedX + normalizedZ * normalizedZ;
                if (edge > 0.24) continue;

                int x = starter.centerX() + offsetX;
                int z = starter.centerZ() + offsetZ;
                int minHeight = column.groundY();
                int maxHeight = column.groundY();
                for (int dx = -2; dx <= 2; dx++) {
                    for (int dz = -2; dz <= 2; dz++) {
                        IslandColumn around = starter.columnAt(x + dx, z + dz);
                        if (around == null || around.topY() > around.groundY()) {
                            minHeight = Integer.MIN_VALUE;
                            break;
                        }
                        minHeight = Math.min(minHeight, around.groundY());
                        maxHeight = Math.max(maxHeight, around.groundY());
                    }
                    if (minHeight == Integer.MIN_VALUE) break;
                }
                if (minHeight == Integer.MIN_VALUE) continue;

                double score = (maxHeight - minHeight) * 8.0 + edge * 20.0
                        + Math.abs(offsetX) * 0.04 + Math.abs(offsetZ) * 0.04;
                if (score < bestScore) {
                    bestScore = score;
                    best = new BlockPos(x, column.groundY() + 1, z);
                }
            }
        }
        return best;
    }

    @Override
    protected MapCodec<? extends ChunkGenerator> codec() {
        return volumetric ? VOLUME_CODEC : CODEC;
    }

    private volatile IslandUnderground underground;

    IslandUnderground newCaveEngine(RandomState state){
        return new IslandUnderground(state,noodleDensity.map(h->state.getSampler(h.value())).orElse(null));
    }
    String engineId() {
        if (volumetric) return "volume-r053";
        return terrainDensity.isPresent() ? "height-r044" : "classic-r043";
    }

    @Override
    public ChunkGeneratorStructureState createState(
            HolderLookup<StructureSet> structureSets,
            RandomState randomState,
            long seed
    ) {
        this.worldSeed = seed;
        // Dynamic density functions must be bound before they can be compiled.
        // createState is called before terrain/biome work is queued for the world.
        if (volumetric) {
            underground = newCaveEngine(randomState);
            this.layoutSeed.set(seed, null, new VolumetricIslandTerrain(randomState, terrainDensity.orElseThrow().value()));
        } else {
            this.layoutSeed.set(seed, terrainDensity.map(holder ->
                    new VanillaIslandTopography(randomState, holder.value())).orElse(null), null);
        }
        LOGGER.info("Radiant Isles worldgen: mod={} engine={} generator={} density={}",
                RadiantIslesMod.VERSION, engineId(),
                volumetric ? "radiant_isles:volume_islands" : "radiant_isles:floating_islands",
                terrainDensity.map(holder -> holder.unwrapKey().map(key -> key.identifier().toString()).orElse("<inline>"))
                        .orElse("none"));
        this.cachedStarterSpawnPosition = null;
        var placements = IslandStructurePlacement.configure(structureSets.listElements().toList(), layoutSeed.index());
        // Keep the normal state's ring seed equal to the world seed (the flat factory uses zero).
        return fr.lotaku.radiantisles.mixin.StructureStateAccess.radiant$create(randomState, biomeSource,
                seed, getOrigin(randomState), seed, placements.stream()
                        .filter(set -> set.value().structures().stream().anyMatch(entry ->
                                entry.structure().value().biomes().stream().anyMatch(biomeSource.possibleBiomes()::contains)))
                        .toList());
    }

    @Override
    public CompletableFuture<ChunkAccess> buildTerrain(
            ChunkAccess chunk, Blender blender, RandomState randomState,
            StructureManager structureManager, BiomeManager biomeManager,
            WorldGenRegion region, Set<Holder<Biome>> biomes
    ) {
        ChunkPos chunkPos = chunk.getPos();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        var geometry = layoutSeed.index().chunk(chunkPos.x(), chunkPos.z());

        for (int localX = 0; localX < 16; localX++) {
            int worldX = chunkPos.getMinBlockX() + localX;
            for (int localZ = 0; localZ < 16; localZ++) {
                int worldZ = chunkPos.getMinBlockZ() + localZ;
                for (IslandColumn column : geometry.columns(worldX, worldZ)) {
                    var caves=caveSlice(column,worldX,worldZ);
                    for (int y = column.topY(); y >= column.bottomY(); y--) {
                        BlockPos blockPos = pos.set(worldX, y, worldZ);
                        BlockState state = material(worldX,y,worldZ,column,caves);
                        chunk.setBlockState(blockPos, state, 0);
                        if (column.riverWater() && y == column.topY() && !state.getFluidState().isEmpty()) {
                            chunk.markPosForPostProcessing(blockPos);
                            if (volumetric && VolumetricIslandTerrain.appliesTo(column.island()))
                                chunk.getFluidTicks().schedule(new net.minecraft.world.ticks.ScheduledTick<>(state.getFluidState().getType(), blockPos.immutable(), 0, 0));
                        }
                    }
                }
            }
        }

        return CompletableFuture.completedFuture(chunk);
    }

    @Override
    public CompletableFuture<ChunkAccess> createBiomes(RandomState randomState, Blender blender,
                                                       StructureManager structures, ChunkAccess chunk) {
        if (!DEBUG) return super.createBiomes(randomState, blender, structures, chunk);
        long start = System.nanoTime();
        return super.createBiomes(randomState, blender, structures, chunk).thenApply(result -> {
            biomeTiming.add(System.nanoTime() - start);
            return result;
        });
    }

    public String diagnostics(String category, BlockPos pos) {
        var index = layoutSeed.index();
        int gx = Math.floorDiv(index.cellX(pos.getX()), REGION_CELLS);
        int gz = Math.floorDiv(index.cellZ(pos.getZ()), REGION_CELLS);
        return switch (category) {
            case "region" -> "Region " + gx + "," + gz + ": " + index.region(gx, gz).summary();
            case "performance" -> "Cumulative: biome %.2f ms; structures %.2f ms".formatted(biomeTiming.sum()/1e6, structureTiming.sum()/1e6)
                    + (index.topography == null ? "" : "; " + index.topography.cacheSummary())
                    + (index.volume == null ? "" : "; " + index.volume.cacheSummary());
            case "structures" -> structureMetrics.summary();
            case "structure_types" -> structureMetrics.byType();
            default -> {
                var island = findIslandForBiome(pos.getX(), pos.getY(), pos.getZ(), layoutSeed);
                yield island == null ? "No island at this altitude" : "Island %s %s [%d,%d,%d] %dx%d, %s, biome %s, parent %s, %s"
                        .formatted(Long.toUnsignedString(island.noiseSeed(), 16), island.size(), island.centerX(),
                                island.referenceY(), island.centerZ(), island.radiusX()*2, island.radiusZ()*2,
                                island.role(), island.biomeId(), Long.toUnsignedString(island.parentSeed(), 16),
                                index.originDetails(island));
            }
        };
    }

    @Override
    public void applyBiomeDecoration(WorldGenLevel level, ChunkAccess chunk,
                                     StructureManager structureManager) {
        // Minecraft's implementation runs biome GenerationSettings through the vanilla
        // placed-feature sorter (trees, plants, ores, water plants, and other features).
        super.applyBiomeDecoration(level, chunk, structureManager);
        if(!volumetric)return;
        var pos=chunk.getPos();var geometry=layoutSeed.index().chunk(pos.x(),pos.z());
        for(int x=pos.getMinBlockX();x<=pos.getMaxBlockX();x++)for(int z=pos.getMinBlockZ();z<=pos.getMaxBlockZ();z++){
            var runs=geometry.columns(x,z);
            for(var c:runs){
                // Only exterior terraces: do not dust caves, lake beds or enclosed rooms.
                if(c.groundY()!=c.topY())continue;
                boolean exterior=true;
                for(var above:runs)if(above.topY()>c.topY() && (above.island().equals(c.island())||above.bottomY()-c.topY()<12)){exterior=false;break;}
                if(!exterior)continue;
                var air=new BlockPos(x,c.topY()+1,z);
                if(!level.isInsideBuildHeight(air)||!level.isEmptyBlock(air))continue;
                var biome=level.getBiome(air).value();
                if(!biome.shouldSnow(level,air))continue;
                boolean clear=true;
                for(int h=1;h<=6;h++)if(level.getBlockState(air.above(h)).isSolidRender()){clear=false;break;}
                if(!clear)continue;
                var support=air.below();var state=level.getBlockState(support);
                level.setBlock(air,Blocks.SNOW.defaultBlockState(),2);
                var snowy=net.minecraft.world.level.block.SnowyBlock.SNOWY;
                if(state.hasProperty(snowy))level.setBlock(support,state.setValue(snowy,true),2);
            }
        }
    }

    @Override
    public void createStructures(RegistryAccess registryAccess,
                                 ChunkGeneratorStructureState structureState,
                                 StructureManager structureManager, ChunkAccess chunk,
                                 StructureTemplateManager templateManager,
                                 ResourceKey<Level> level) {
        long start = System.nanoTime();
        try {
            if (couldHostStructure(chunk.getPos())) {
                super.createStructures(registryAccess, structureState, structureManager, chunk, templateManager, level);
            } else {
                structureMetrics.recordEmptyChunk();
            }
        } finally {
            long elapsed = System.nanoTime() - start;
            if (DEBUG) structureTiming.add(elapsed);
            StructureMetrics.slow("structure starts", chunk.getPos().toString(), elapsed);
        }
    }

    /** Cheap precheck: no voxel/biome palette production before vanilla has a candidate. */
    public boolean couldHostStructure(ChunkPos pos) {
        return layoutSeed.index().mayHaveTerrain(pos.x(), pos.z());
    }

    /** Only substitute the altitude reference inside a generated body of water. */
    public int waterDatum(BlockPos pos,int fallback) {
        if(volumetric) for(var c:layoutSeed.index().columns(pos.getX(),pos.getZ())) {
            if(pos.getY()>c.groundY() && pos.getY()<=c.topY()) return c.topY();
        }
        return fallback;
    }

    /** Full vanilla write box plus two blocks of host rock; caves inside the
     * envelope remain valid discoveries. No reads from not-yet-built chunks. */
    public boolean geodeFits(BlockPos p,int min,int max){
        if(!volumetric)return true;
        if(min>max||min< -32||max>32)return false;
        int lo=p.getY()+min-2,hi=p.getY()+max+2;
        var index=layoutSeed.index();
        for(var c:index.columns(p.getX(),p.getZ())){
            if(c.bottomY()>lo||c.groundY()<hi)continue;
            boolean ok=true;
            outer:for(int dx=min-2;dx<=max+2;dx++)for(int dz=min-2;dz<=max+2;dz++){
                boolean inside=false;
                for(var n:index.columns(p.getX()+dx,p.getZ()+dz))
                    if(n.island().equals(c.island())&&n.bottomY()<=lo&&n.groundY()>=hi){inside=true;break;}
                if(!inside){ok=false;break outer;}
            }
            if(ok)return true;
        }
        return false;
    }

    public BlockPos strongholdProbe(ChunkPos pos) {
        return layoutSeed.index().columns(pos.getMiddleBlockX(),pos.getMiddleBlockZ()).stream()
            .filter(c -> c.island().size().ordinal()>=IslandSize.IMMENSE.ordinal())
            .max(java.util.Comparator.comparingInt(c->c.island().radiusX()*c.island().radiusZ()))
            .map(c->new BlockPos(pos.getMiddleBlockX(),c.groundY()-3,pos.getMiddleBlockZ())).orElse(null);
    }
    public int villageHomes(net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder pieces,
                               net.minecraft.world.level.levelgen.structure.Structure structure,ChunkPos pos){
        var start=new StructureStart(structure,pos,0,pieces.build());
        if(!start.isValid() || IslandStructureSupport.rejection(start,"minecraft:village_layout",layoutSeed.index())!=null)return -1;
        return IslandStructureSupport.homes(start);
    }

    public int villageRadius(ChunkPos pos) {
        int x = pos.getMiddleBlockX(), z = pos.getMiddleBlockZ();
        return layoutSeed.index().columns(x, z).stream()
                .max(java.util.Comparator.comparingInt(IslandColumn::topY))
                .map(column -> {
                    var island = column.island();
                    double inset = (1 - island.surfaceRadialDistance(x, z)) * Math.min(island.radiusX(), island.radiusZ());
                    return Math.clamp((int) Math.floor(inset - 3), 28, 108);
                }).orElse(23);
    }

    private String structureRejection(net.minecraft.world.level.levelgen.structure.Structure structure,
                                      RegistryAccess registries, StructureStart start) {
        if (!start.isValid()) return "vanilla";
        var id = registries.lookupOrThrow(net.minecraft.core.registries.Registries.STRUCTURE).getKey(structure);
        return IslandStructureSupport.rejection(start, id == null ? "" : id.toString(), layoutSeed.index());
    }

    public boolean isSupportedStart(net.minecraft.world.level.levelgen.structure.Structure structure,
                                    RegistryAccess registries, StructureStart start) {
        return structureRejection(structure, registries, start) == null;
    }

    public StructureStart validateStructureStart(net.minecraft.world.level.levelgen.structure.Structure structure,
                                                  RegistryAccess registries, StructureStart start, ChunkAccess chunk,
                                                  boolean biomeRejected, String type) {
        var reason = !start.isValid() && biomeRejected ? "biome" : structureRejection(structure, registries, start);
        if (reason == null && IslandStructureSupport.overlaps(start, chunk.getAllStarts().values())) {
            reason = "overlap";
        }
        structureMetrics.record(type, reason);
        return reason == null ? start : StructureStart.INVALID_START;
    }

    public void recordVoidStructure(String type) { structureMetrics.record(type, "void"); }

    @Override
    public com.mojang.datafixers.util.Pair<BlockPos, Holder<net.minecraft.world.level.levelgen.structure.Structure>>
    findNearestMapStructure(net.minecraft.server.level.ServerLevel level,
                            net.minecraft.core.HolderSet<net.minecraft.world.level.levelgen.structure.Structure> targets,
                            BlockPos pos, int radius, boolean skipKnown) {
        var target = targets.unwrapKey().map(k -> "#" + k.location()).orElseGet(() ->
                targets.stream().limit(4).map(h -> h.unwrapKey().map(k -> k.identifier().toString()).orElse("?"))
                        .collect(java.util.stream.Collectors.joining(",")));
        try (var trace = WorldgenTrace.begin("structure search", target + " at " + pos.toShortString()
                + ", radius=" + radius + ", skipKnown=" + skipKnown)) {
            var result = super.findNearestMapStructure(level, targets, pos, radius, skipKnown);
            trace.result(result == null ? "no match" : "found " + result.getFirst().toShortString());
            return result;
        }
    }

    public BiomeManager mapBiomeManager(net.minecraft.server.level.ServerLevel level) {
        var index = layoutSeed.index();
        var biomeLookup = (IslandBiomeSource) biomeSource;
        var fallback = biomeLookup.biomeHolders().get(Identifier.withDefaultNamespace("the_void"));
        // Preserve Minecraft's biome interpolation and the saved palettes of loaded chunks.
        return level.getBiomeManager().withDifferentSource((qx, qy, qz) -> {
            var chunk = level.getChunkSource().getChunkNow(Math.floorDiv(qx, 4), Math.floorDiv(qz, 4));
            if (chunk != null) return chunk.getNoiseBiome(qx, qy, qz);
            var key = habitat(qx,qy,qz, index.previewQuart(qx,qz), index.volume != null);
            return key == null ? fallback : biomeLookup.biomeHolders().getOrDefault(key, fallback);
        });
    }

    @Override
    public void spawnOriginalMobs(WorldGenRegion region) {
        ChunkPos center = region.getCenter();
        int centerX = center.getMinBlockX() + 8;
        int centerZ = center.getMinBlockZ() + 8;
        var geometry = layoutSeed.index().chunk(center.x(), center.z());
        IslandColumn spawnColumn = findIslandForSurface(geometry.columns(centerX, centerZ));
        int spawnX = centerX;
        int spawnZ = centerZ;

        // Vanilla's chunk-generation spawner needs the biome at a real surface position.
        // Prefer a dry land column in deterministic local-coordinate order.
        if (spawnColumn == null || spawnColumn.topY() > spawnColumn.groundY()) {
            IslandColumn dryColumn = null;
            int dryX = centerX;
            int dryZ = centerZ;
            for (int offsetX = 0; offsetX < 16 && dryColumn == null; offsetX++) {
                for (int offsetZ = 0; offsetZ < 16; offsetZ++) {
                    int x = center.getMinBlockX() + offsetX;
                    int z = center.getMinBlockZ() + offsetZ;
                    IslandColumn candidate = findIslandForSurface(geometry.columns(x, z));
                    if (candidate != null && candidate.topY() == candidate.groundY()) {
                        dryColumn = candidate;
                        dryX = x;
                        dryZ = z;
                        break;
                    }
                }
            }
            if (dryColumn != null) {
                spawnColumn = dryColumn;
                spawnX = dryX;
                spawnZ = dryZ;
            }
        }

        if (spawnColumn == null) return;

        BlockPos biomePosition = new BlockPos(spawnX, spawnColumn.groundY(), spawnZ);
        Holder<Biome> spawnBiome = region.getBiome(biomePosition);
        long spawnSeed = coordinateHash(worldSeed ^ 0x8CB92BA72F3D8DD7L, center.x(), center.z());
        NaturalSpawner.spawnMobsForChunkGeneration(
                region, biomePosition.above(), center, RandomSource.create(spawnSeed)
        );

        if (DEBUG && spawnDiagnosticLogged.compareAndSet(false, true)) {
            BlockState surface = terrainBlockAt(spawnX, spawnColumn.groundY(), spawnZ, spawnColumn);
            BlockState above = region.getBlockState(new BlockPos(spawnX, spawnColumn.groundY() + 1, spawnZ));
            boolean validSpawnBlock = spawnColumn.topY() == spawnColumn.groundY()
                    && surface.isSolid() && above.isAir();
            String actualBiome = spawnBiome.unwrapKey()
                    .map(key -> key.identifier().toString()).orElse("unkeyed");
            var settings = region.environmentAttributes().getValue(EnvironmentAttributes.NATURAL_MOB_SPAWNS, biomePosition.above());
            int creatures = settings.getMobsToSpawn(MobCategory.CREATURE).unwrap().size();
            int monsters = settings.getMobsToSpawn(MobCategory.MONSTER).unwrap().size();
            LOGGER.info("Actual biome: {}; creature spawn entries: {}; monster spawn entries: {}; "
                            + "surface Y: {}; valid spawn block: {}",
                    actualBiome, creatures, monsters, spawnColumn.groundY(), validSpawnBlock ? "yes" : "no");
        }
    }

    @Override
    public int getBaseHeight(int x, int z, Heightmap.Types heightmap,
                             LevelHeightAccessor level, RandomState randomState) {
        int height = level.getMinY();
        var counts = heightmap.isOpaque();
        for (var column : layoutSeed.index().columns(x, z)) {
            int surface = column.topY();
            if(underground!=null && IslandUnderground.surfaceFault(column,x,z)){
                var cut=caveSlice(column,x,z);
                while(surface>=column.bottomY() && !counts.test(material(x,surface,z,column,cut))) surface--;
                if(surface>=column.bottomY())height=Math.max(height,surface+1);
                continue;
            }
            if (!counts.test(terrainBlockAt(x, surface, z, column))) surface = column.groundY();
            if (surface >= level.getMinY() && surface < level.getMinY() + level.getHeight()) {
                height = Math.max(height, surface + 1);
            }
        }
        return height;
    }

    @Override
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level,
                                     RandomState randomState) {
        int minY = level.getMinY();
        BlockState[] states = new BlockState[level.getHeight()];
        for (int index = 0; index < states.length; index++) {
            states[index] = Blocks.AIR.defaultBlockState();
        }

        for (IslandColumn column : layoutSeed.index().columns(x, z)) {
            var caves=caveSlice(column,x,z);
            for (int y = Math.min(column.topY(), minY + states.length - 1); y >= Math.max(minY, column.bottomY()); y--) {
                states[y - minY] = material(x,y,z,column,caves);
            }
        }

        return new NoiseColumn(minY, states);
    }

    @Override
    public int getGenDepth() {
        return GEN_DEPTH;
    }

    @Override
    public int getMinY() {
        return MIN_Y;
    }

    @Override
    public int getSeaLevel() {
        return SEA_LEVEL;
    }

    @Override
    public void addDebugScreenInfo(List<String> info, RandomState randomState, BlockPos pos, SamplerContext context) {
        info.add("Radiant Isles v" + RadiantIslesMod.VERSION + " — " + engineId());
        Island island = findIslandForBiome(pos.getX(), pos.getY(), pos.getZ(), layoutSeed);
        info.add(island == null ? "Au-dessus du vide" : "Île " + island.size() + " / " + island.biomeId() + " / Y=" + island.referenceY());
        if (DEBUG && island != null) info.add("id=" + Long.toUnsignedString(island.noiseSeed(), 16)
                + " " + island.role() + " " + island.radiusX()*2 + "x" + island.radiusZ()*2
                + " parent=" + Long.toUnsignedString(island.parentSeed(), 16));
    }

    private static List<IslandColumn> islandColumnsAt(int x, int z, WorldSeedState layoutSeed) {
        return layoutSeed.index().columns(x, z);
    }

    private static IslandColumn findIslandForSurface(int x, int z, WorldSeedState layoutSeed) {
        return findIslandForSurface(islandColumnsAt(x, z, layoutSeed));
    }

    private static IslandColumn findIslandForSurface(List<IslandColumn> columns) {
        IslandColumn highest = null;
        for (IslandColumn column : columns) {
            if (highest == null || column.topY() > highest.topY()
                    || column.topY() == highest.topY()
                    && Long.compareUnsigned(column.island().noiseSeed(), highest.island().noiseSeed()) < 0) {
                highest = column;
            }
        }
        return highest;
    }

    private static final class IslandBiomeSource extends BiomeSource {
        private static final MapCodec<IslandBiomeSource> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                BiomeSource.CODEC.fieldOf("delegate").forGetter(source -> source.delegate),
                BiomeSource.CODEC.fieldOf("void_biome_source").forGetter(source -> source.voidBiomeSource)
        ).apply(instance, (delegate, voidSource) ->
                new IslandBiomeSource(delegate, voidSource, new WorldSeedState())));

        private final BiomeSource delegate;
        private final BiomeSource voidBiomeSource;
        private final WorldSeedState layoutSeed;
        private volatile Map<Identifier, Holder<Biome>> resolvedHolders;

        private IslandBiomeSource(BiomeSource delegate, BiomeSource voidBiomeSource, WorldSeedState layoutSeed) {
            this.delegate = delegate;
            this.voidBiomeSource = voidBiomeSource;
            this.layoutSeed = layoutSeed;
        }

        @Override
        protected MapCodec<? extends BiomeSource> codec() {
            return CODEC;
        }

        @Override
        protected Stream<Holder<Biome>> collectPossibleBiomes() {
            return Stream.concat(delegate.possibleBiomes().stream(), voidBiomeSource.possibleBiomes().stream());
        }

        private Map<Identifier, Holder<Biome>> biomeHolders() {
            Map<Identifier, Holder<Biome>> result = resolvedHolders;
            if (result != null) return result;
            synchronized (this) {
                result = resolvedHolders;
                if (result == null) {
                    Map<Identifier, Holder<Biome>> holders = new HashMap<>();
                    for (Holder<Biome> holder : possibleBiomes()) {
                        holder.unwrapKey().ifPresent(key -> holders.put(key.identifier(), holder));
                    }
                    result = Map.copyOf(holders);
                    resolvedHolders = result;
                }
            }
            return result;
        }

        @Override
        public BiomeResolver createResolver(Climate.Sampler sampler) {
            var empty = voidBiomeSource.createResolver(sampler);
            return (x, y, z) -> resolve(x, y, z, empty);
        }

        @Override
        public BiomeResolver createResolverForChunk(Climate.Sampler sampler, int minX, int minY, int minZ,
                                                      int sizeX, int sizeY, int sizeZ) {
            // Prime the chunk geometry once, then let vanilla retain its resolver/caching contract.
            if (sizeX == 4 && sizeZ == 4 && (minX & 3) == 0 && (minZ & 3) == 0) {
                layoutSeed.index().chunk(Math.floorDiv(minX, 4), Math.floorDiv(minZ, 4));
            }
            return super.createResolverForChunk(sampler, minX, minY, minZ, sizeX, sizeY, sizeZ);
        }

        private Holder<Biome> resolve(int quartX, int quartY, int quartZ, BiomeResolver empty) {
            var index = layoutSeed.index();
            Identifier key = habitat(quartX,quartY,quartZ,index.previewQuart(quartX,quartZ),index.volume != null);
            if (key == null) return empty.getNoiseBiome(quartX, quartY, quartZ);
            Holder<Biome> selected = biomeHolders().get(key);
            if (selected == null) {
                throw new IllegalStateException("Island biome " + key
                        + " is missing from the configured Overworld biome source");
            }
            return selected;
        }
    }

    private static Island findIslandForBiome(int x, int y, int z, WorldSeedState layoutSeed) {
        Island best = null;
        int bestDistance = Integer.MAX_VALUE;
        for (IslandColumn column : islandColumnsAt(x, z, layoutSeed)) {
            if (!insideBiomeEnvelope(column, y)) continue;
            int distance = Math.abs(y - column.groundY());
            if (distance < bestDistance || distance == bestDistance && best != null
                    && Long.compareUnsigned(column.island().noiseSeed(), best.noiseSeed()) < 0) {
                best = column.island();
                bestDistance = distance;
            }
        }
        return best;
    }

    private static final Identifier FRESH_RIVER = Identifier.withDefaultNamespace("river");
    private static Identifier habitat(int qx,int qy,int qz,List<BiomeFootprint> footprints,boolean volume) {
        Island island=findIslandForBiomeCell(qy,footprints);
        if (island==null) return null;
        if (volume && !TerrainProfile.forBiome(island.biomeId()).hasSurfaceWater()) {
            int y=qy*4+2, wet=0, river=0;
            for(var foot:footprints) if (foot.island().equals(island)) for(var c:foot.columns()) {
                if(c.topY()>c.groundY() && y>=c.groundY()-2 && y<=c.topY()+3) {
                    wet++; if(c.riverWater()) river++;
                }
            }
            if(wet>=8) return river==0 && (island.noiseSeed()&3)==0 ? SWAMP_ID : FRESH_RIVER;
        }
        if(volume){
            int y=qy*4+2, depth=Integer.MAX_VALUE, covered=0;
            for(var foot:footprints)if(foot.island().equals(island))for(var c:foot.columns())
                if(y>=c.bottomY()+2 && y<=c.groundY()){depth=Math.min(depth,c.groundY()-y);covered++;}
            if(covered>=8){
                var biome=CaveRegions.biome(island,qx*4+2,y,qz*4+2,depth);
                if(biome!=null)return biome;
            }
        }
        return island.biomeId();
    }

    static Island findIslandForBiomeCell(int quartY, List<BiomeFootprint> footprints) {
        int y = quartY * 4 + 2;
        Island best = null;
        int bestCoverage = 0, bestDistance = Integer.MAX_VALUE;
        boolean bestSolid = false;
        for (var footprint : footprints) {
            int coverage = 0, distance = Integer.MAX_VALUE;
            boolean solid = false;
            for (var column : footprint.columns()) {
                if (!insideBiomeEnvelope(column, y)) continue;
                coverage++;
                distance = Math.min(distance, Math.abs(y - column.groundY()));
                solid |= y >= column.bottomY() && y <= column.topY() + 3;
            }
            if (coverage == 0) continue;
            if (best == null || solid && !bestSolid || solid == bestSolid && (distance < bestDistance
                    || distance == bestDistance && (coverage > bestCoverage
                    || coverage == bestCoverage && Long.compareUnsigned(footprint.island().noiseSeed(), best.noiseSeed()) < 0))) {
                best = footprint.island();
                bestCoverage = coverage;
                bestDistance = distance;
                bestSolid = solid;
            }
        }
        return best;
    }

    private static boolean insideBiomeEnvelope(IslandColumn column, int y) {
        return y >= column.bottomY() - BIOME_LOWER_MARGIN
                && y <= column.topY() + BIOME_AIR_MARGIN;
    }

    private byte[] caveSlice(IslandColumn c,int x,int z){
        var engine=underground;
        return engine==null?null:engine.slice(layoutSeed.index(),c,x,z);
    }
    private BlockState material(int x,int y,int z,IslandColumn c,byte[] slice){
        if(slice!=null && y<=c.groundY())switch(slice[y-c.bottomY()]){
            case IslandUnderground.AIR: return Blocks.AIR.defaultBlockState();
            case IslandUnderground.WATER: return Blocks.WATER.defaultBlockState();
            case IslandUnderground.LAVA: return Blocks.LAVA.defaultBlockState();
        }
        return terrainBlockAt(x,y,z,c);
    }

    private BlockState terrainBlockAt(int x, int y, int z, IslandColumn column) {
        Identifier biome = column.island().biomeId();
        int depthBelowSurface = column.groundY() - y;
        if (y > column.groundY()) {
            if (y == column.topY() && isFrozenOcean(biome)) return Blocks.ICE.defaultBlockState();
            return Blocks.WATER.defaultBlockState();
        }

        if (depthBelowSurface == 0 && column.island().starter()) {
            BlockPos spawn = cachedStarterSpawnPosition();
            if (x == spawn.getX() && z == spawn.getZ()) return Blocks.GRAVEL.defaultBlockState();
        }

        TerrainProfile profile = islandBiomeProfile(biome).terrain();
        if (volumetric && depthBelowSurface == 0 && profile == TerrainProfile.OCEAN
                && column.topY()==column.groundY())
            return column.beach()?Blocks.SAND.defaultBlockState():Blocks.STONE.defaultBlockState();
        if (volumetric && depthBelowSurface == 0 && column.topY()>column.groundY() && !profile.hasSurfaceWater())
            return Blocks.GRAVEL.defaultBlockState();
        if (depthBelowSurface == 0) return surfaceBlock(column.island(), x, z, profile);

        if (profile == TerrainProfile.LUSH_CAVES && depthBelowSurface <= 4) {
            return depthBelowSurface <= 2 ? Blocks.MOSS_BLOCK.defaultBlockState() : Blocks.ROOTED_DIRT.defaultBlockState();
        } else if (profile == TerrainProfile.DRIPSTONE_CAVES && depthBelowSurface <= 4) {
            return depthBelowSurface <= 2 ? Blocks.DRIPSTONE_BLOCK.defaultBlockState() : Blocks.STONE.defaultBlockState();
        } else if (profile == TerrainProfile.DEEP_DARK && depthBelowSurface <= 3) {
            return Blocks.DEEPSLATE.defaultBlockState();
        } else if (profile == TerrainProfile.DESERT) {
            if (depthBelowSurface <= 4) return Blocks.SAND.defaultBlockState();
            if (depthBelowSurface <= 9) return Blocks.SANDSTONE.defaultBlockState();
        } else if (profile == TerrainProfile.BADLANDS) {
            if (depthBelowSurface <= 22) return badlandsStrata(column.island(), x, y, z);
        } else if (profile == TerrainProfile.SWAMP || profile == TerrainProfile.MANGROVE) {
            if (depthBelowSurface <= 2) return Blocks.MUD.defaultBlockState();
            if (depthBelowSurface <= 4 && ((x + z) & 3) == 0) return Blocks.CLAY.defaultBlockState();
        } else if (profile == TerrainProfile.OCEAN && volumetric && depthBelowSurface <= 5) {
            if(depthBelowSurface<=1 && (column.beach() || column.topY()>column.groundY()) && column.groundY()-column.bottomY()>=6)
                return isWarmOcean(biome)?Blocks.SAND.defaultBlockState():Blocks.GRAVEL.defaultBlockState();
            return isWarmOcean(biome)?Blocks.SANDSTONE.defaultBlockState():Blocks.STONE.defaultBlockState();
        } else if (profile == TerrainProfile.OCEAN && depthBelowSurface <= 5) {
            return isWarmOcean(biome) ? Blocks.SAND.defaultBlockState() : Blocks.GRAVEL.defaultBlockState();
        } else if (depthBelowSurface <= 3) {
            if (profile == TerrainProfile.FOREST && profileNoise(column.island(), x, z) > 0.45) {
                return Blocks.PODZOL.defaultBlockState();
            }
            if (profile == TerrainProfile.TAIGA && profileNoise(column.island(), x, z) > 0.55) {
                return Blocks.COARSE_DIRT.defaultBlockState();
            }
            return Blocks.DIRT.defaultBlockState();
        }

        if (y <= 0) return Blocks.DEEPSLATE.defaultBlockState();
        if (y <= 8) {
            long transitionHash = coordinateHash(worldSeed ^ 0xC13FA9A902A6328FL, x, z ^ (y * 0x9E37));
            int deepslateChance = 8 - y;
            if (Long.remainderUnsigned(transitionHash, 8) < deepslateChance) {
                return Blocks.DEEPSLATE.defaultBlockState();
            }
        }
        return Blocks.STONE.defaultBlockState();
    }

    private static BlockState surfaceBlock(Island island, int x, int z, TerrainProfile profile) {
        if (profile == TerrainProfile.LUSH_CAVES) return Blocks.MOSS_BLOCK.defaultBlockState();
        if (profile == TerrainProfile.DRIPSTONE_CAVES) return Blocks.DRIPSTONE_BLOCK.defaultBlockState();
        if (profile == TerrainProfile.DEEP_DARK) return Blocks.SCULK.defaultBlockState();
        if (profile == TerrainProfile.DESERT) return Blocks.SAND.defaultBlockState();
        if (profile == TerrainProfile.BADLANDS) {
            return Long.remainderUnsigned(coordinateHash(island.noiseSeed(), x, z), 5) == 0
                    ? Blocks.TERRACOTTA.defaultBlockState() : Blocks.RED_SAND.defaultBlockState();
        }
        if (profile == TerrainProfile.SWAMP || profile == TerrainProfile.MANGROVE) {
            return Blocks.MUD.defaultBlockState();
        }
        if (profile == TerrainProfile.PEAKS) {
            if (island.biomeId().equals(STONY_PEAKS_ID)) return Blocks.STONE.defaultBlockState();
            if (island.biomeId().equals(FROZEN_PEAKS_ID) || island.biomeId().equals(JAGGED_PEAKS_ID)
                    || island.biomeId().equals(SNOWY_SLOPES_ID)) return Blocks.SNOW_BLOCK.defaultBlockState();
            return Blocks.GRASS_BLOCK.defaultBlockState();
        }
        if (profile == TerrainProfile.OCEAN) {
            return isWarmOcean(island.biomeId()) ? Blocks.SAND.defaultBlockState() : Blocks.GRAVEL.defaultBlockState();
        }
        // Keep the biome's grass substrate available; vanilla snowy placed features
        // add their own surface snow where appropriate.
        if (profile == TerrainProfile.SNOWY) return Blocks.GRASS_BLOCK.defaultBlockState();
        if (profile == TerrainProfile.SAVANNA && profileNoise(island, x, z) < -0.48) {
            return Blocks.COARSE_DIRT.defaultBlockState();
        }
        if (profile == TerrainProfile.FOREST && profileNoise(island, x, z) > 0.62) {
            return Blocks.PODZOL.defaultBlockState();
        }
        return Blocks.GRASS_BLOCK.defaultBlockState();
    }

    private static boolean isFrozenOcean(Identifier biome) {
        return biome.equals(FROZEN_OCEAN_ID) || biome.equals(DEEP_FROZEN_OCEAN_ID);
    }

    private static boolean isWarmOcean(Identifier biome) {
        return biome.equals(WARM_OCEAN_ID) || biome.equals(LUKEWARM_OCEAN_ID)
                || biome.equals(DEEP_LUKEWARM_OCEAN_ID);
    }

    private BlockPos cachedStarterSpawnPosition() {
        BlockPos position = cachedStarterSpawnPosition;
        if (position == null) {
            synchronized (this) {
                position = cachedStarterSpawnPosition;
                if (position == null) {
                    position = starterSpawnPosition(worldSeed);
                    cachedStarterSpawnPosition = position;
                }
            }
        }
        return position;
    }

    private static BlockState badlandsStrata(Island island, int x, int y, int z) {
        int wobble = (int) Math.round(valueNoise(island.noiseSeed() ^ 0x6A09E667F3BCC909L, x, z, 26) * 4.0);
        int band = Math.floorMod(y + wobble, 24);
        if (band < 5) return Blocks.DYED_TERRACOTTA.pick(DyeColor.ORANGE).defaultBlockState();
        if (band < 8) return Blocks.DYED_TERRACOTTA.pick(DyeColor.YELLOW).defaultBlockState();
        if (band < 11) return Blocks.DYED_TERRACOTTA.pick(DyeColor.BROWN).defaultBlockState();
        if (band < 15) return Blocks.DYED_TERRACOTTA.pick(DyeColor.RED).defaultBlockState();
        if (band < 18) return Blocks.DYED_TERRACOTTA.pick(DyeColor.WHITE).defaultBlockState();
        if (band < 20) return Blocks.DYED_TERRACOTTA.pick(DyeColor.LIGHT_GRAY).defaultBlockState();
        return Blocks.TERRACOTTA.defaultBlockState();
    }

    private static double profileNoise(Island island, int x, int z) {
        return valueNoise(island.noiseSeed() ^ 0xBB67AE8584CAA73BL, x, z, 13);
    }

}
