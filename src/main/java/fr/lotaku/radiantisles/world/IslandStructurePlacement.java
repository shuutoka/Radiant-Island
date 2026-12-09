package fr.lotaku.radiantisles.world;

import static fr.lotaku.radiantisles.world.IslandGeometry.coordinateHash;
import static fr.lotaku.radiantisles.world.IslandGeometry.IslandSize;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import fr.lotaku.radiantisles.mixin.SpreadingPlacementAccess;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;

/** Runtime placement policy. Only the Radiant Isles structure state owns these replacements. */
final class IslandStructurePlacement extends RandomSpreadStructurePlacement {
    private static final Map<String, Policy> POLICIES = Map.ofEntries(
            Map.entry("ocean_ruins",new Policy(16,12,8,2,1)),
            Map.entry("shipwrecks",new Policy(18,12,10,2,1)),
            Map.entry("ocean_monuments",new Policy(32,8,34,10,1)),
            Map.entry("strongholds", new Policy(48, 2, 60, 0, 1)),
            Map.entry("villages",          new Policy(Math.clamp(Integer.getInteger("radiant_isles.villageSpacing",14),4,64), 20, 14,  0, 1)),
            Map.entry("ruined_portals",    new Policy(23,  5,  7,  0, 1)),
            Map.entry("desert_pyramids",   new Policy(16,  8, 16, 13, 1)),
            Map.entry("jungle_temples",    new Policy(16, 18, 13,  8, 1)),
            Map.entry("igloos",            new Policy(18, 14, 10,  6, 1)),
            Map.entry("swamp_huts",        new Policy(17,  8,  9,  8, 1)),
            Map.entry("pillager_outposts", new Policy(18,  6, 19,  9, 1)),
            Map.entry("woodland_mansions", new Policy(65,  8, 55, 24, 1)),
            Map.entry("mineshafts",        new Policy( 1,  1,  0,  0, 3)),
            Map.entry("trial_chambers",    new Policy(18, 10,  0,  0, 1)),
            Map.entry("trail_ruins",       new Policy(17, 24, 15,  8, 1))
    );
    private record Policy(int spacing, int probes, int inset, int setback, int frequencyMultiplier) {}
    private record Choice(ChunkPos pos, boolean suitable) {}

    private final Cache<Long, Choice> choices = CacheBuilder.newBuilder().maximumSize(4096).build();
    private final IslandField.Index index;
    private final Policy policy;
    private final Set<Identifier> biomes;
    private final String setName;

    private IslandStructurePlacement(RandomSpreadStructurePlacement original, Policy policy, String name,
                                     Set<Identifier> biomes, IslandField.Index index,
                                     Optional<ExclusionZone> exclusion) {
        super(original.locateOffset(), access(original).radiant$islesFrequencyMethod(),
                Math.min(1, access(original).radiant$islesFrequency() * policy.frequencyMultiplier()),
                access(original).radiant$islesSalt(), exclusion,
                Math.min(original.spacing(), policy.spacing()), separation(original, policy), original.spreadType());
        this.policy = policy;
        this.setName = name;
        this.biomes = biomes;
        this.index = index;
    }

    private static SpreadingPlacementAccess access(RandomSpreadStructurePlacement placement) {
        return (SpreadingPlacementAccess) placement;
    }

    private static int separation(RandomSpreadStructurePlacement original, Policy policy) {
        int spacing = Math.min(original.spacing(), policy.spacing());
        return Math.min(spacing - 1, Math.round(original.separation() * spacing / (float) original.spacing()));
    }

    static List<Holder<StructureSet>> configure(List<Holder.Reference<StructureSet>> sets, IslandField.Index index) {
        var replacements = new java.util.HashMap<Identifier, Holder<StructureSet>>();
        // Outpost exclusions refer to the local Village policy, not the global vanilla grid.
        var byKey = sets.stream().collect(Collectors.toMap(h -> h.key().identifier(), Function.identity()));
        for (String id : List.of("ocean_ruins","shipwrecks","ocean_monuments","strongholds", "villages", "ruined_portals", "desert_pyramids", "jungle_temples", "igloos",
                "swamp_huts", "woodland_mansions", "mineshafts", "trial_chambers", "trail_ruins", "pillager_outposts")) {
            var key = Identifier.withDefaultNamespace(id);
            var holder = byKey.get(key);
            if(holder==null) continue;
            RandomSpreadStructurePlacement original;
            if(holder.value().placement() instanceof RandomSpreadStructurePlacement spread) original=spread;
            else if(id.equals("strongholds")) original=new RandomSpreadStructurePlacement(48,12,
                    net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType.LINEAR,0x535452);
            else continue;
            var exclusion = access(original).radiant$islesExclusion().map(zone -> {
                var replacement = zone.otherSet().unwrapKey().map(k -> replacements.get(k.identifier())).orElse(null);
                return replacement == null ? zone : new ExclusionZone(replacement, zone.chunkCount());
            });
            var entries = holder.value().structures();
            var allowedBiomes = entries.stream().flatMap(e -> e.structure().value().biomes().stream())
                    .flatMap(b -> b.unwrapKey().stream()).map(k -> k.identifier()).collect(Collectors.toUnmodifiableSet());
            replacements.put(key, Holder.direct(new StructureSet(entries, new IslandStructurePlacement(
                    original, POLICIES.get(id), id, allowedBiomes, index, exclusion))));
        }
        // A datapack can register a new set or reference a vanilla structure from another namespace.
        for(var h:sets){
            if(replacements.containsKey(h.key().identifier()) || !(h.value().placement() instanceof RandomSpreadStructurePlacement spread)
                    || access(spread).radiant$islesExclusion().isPresent())continue;
            var entries=h.value().structures();
            if(entries.isEmpty())continue;
            boolean village=entries.stream().allMatch(e->isVillage(e.structure()));
            boolean temple=entries.stream().allMatch(e->e.structure().value() instanceof net.minecraft.world.level.levelgen.structure.structures.DesertPyramidStructure
                    || e.structure().value() instanceof net.minecraft.world.level.levelgen.structure.structures.JungleTempleStructure);
            if(!village&&!temple)continue;
            var allowed=entries.stream().flatMap(e->e.structure().value().biomes().stream()).flatMap(b->b.unwrapKey().stream())
                    .map(k->k.identifier()).collect(Collectors.toUnmodifiableSet());
            var policy=village?new Policy(Math.clamp(Integer.getInteger("radiant_isles.villageSpacing",14),4,64),20,14,0,1):POLICIES.get("desert_pyramids");
            replacements.put(h.key().identifier(),Holder.direct(new StructureSet(entries,new IslandStructurePlacement(spread,policy,village?"villages":"temples",allowed,index,Optional.empty()))));
        }
        // Optional editions may mark their own template pools as island sites.
        // Leave the datapack's spacing, frequency and salt untouched.
        for(var h:sets){
            if(!(h.value().placement() instanceof RandomSpreadStructurePlacement spread))continue;
            var entries=h.value().structures();
            if(entries.isEmpty()||!entries.stream().allMatch(e->isSite(e.structure().value())))continue;
            var allowed=entries.stream().flatMap(e->e.structure().value().biomes().stream())
                .flatMap(b->b.unwrapKey().stream()).map(k->k.identifier()).collect(Collectors.toUnmodifiableSet());
            replacements.put(h.key().identifier(),Holder.direct(new StructureSet(entries,new IslandStructurePlacement(
                spread,new Policy(spread.spacing(),12,6,3,1),"island_site",allowed,index,access(spread).radiant$islesExclusion()))));
        }
        return sets.stream().map(h -> replacements.getOrDefault(h.key().identifier(), h)).toList();
    }

    @Override
    public ChunkPos getPotentialStructureChunk(long seed, int x, int z) {
        if (policy.probes() == 1 || seed != index.seed) return super.getPotentialStructureChunk(seed, x, z);
        return choice(x, z).pos();
    }

    @Override
    protected boolean isPlacementChunk(ChunkGeneratorStructureState state, int x, int z) {
        if (policy.probes() == 1) return super.isPlacementChunk(state, x, z);
        Choice c = choice(x, z);
        return c.suitable() && c.pos().x() == x && c.pos().z() == z;
    }

    @Override
    public boolean applyAdditionalChunkRestrictions(int x, int z, long seed) {
        if (policy.probes() > 1 && seed == index.seed) {
            Choice c = choice(x, z);
            if (!c.suitable() || c.pos().x() != x || c.pos().z() != z) return false;
        }
        return super.applyAdditionalChunkRestrictions(x, z, seed);
    }

    private Choice choice(int x, int z) {
        int gx = Math.floorDiv(x, spacing()), gz = Math.floorDiv(z, spacing());
        long key = ((long) gx << 32) | (gz & 0xffffffffL);
        var cached = choices.getIfPresent(key);
        if (cached != null) return cached;
        var vanilla = super.getPotentialStructureChunk(index.seed, x, z);
        int startX = gx * spacing(), startZ = gz * spacing();
        // Keep a gap on each side so large buildings from adjacent cells have room.
        int padding = Math.min(spacing() / 4, Math.max(0, policy.setback() / 8));
        int span = spacing() - 2 * padding;
        Choice result = new Choice(vanilla, false);
        long regionSeed = coordinateHash(index.seed ^ salt(), gx, gz);
        if(setName.equals("strongholds")){
            var hosts=index.islandsWithCenters(startX*16,startZ*16,(startX+spacing())*16-1,(startZ+spacing())*16-1,IslandSize.IMMENSE,biomes);
            hosts.sort(java.util.Comparator.comparingInt((IslandGeometry.Island a)-> Math.min(a.radiusX(),a.radiusZ())).reversed().thenComparingLong(a->a.noiseSeed()));
            for(var host:hosts){var pos=new ChunkPos(host.centerX()>>4,host.centerZ()>>4);
                if(index.columnOn(host,pos.getMiddleBlockX(),pos.getMiddleBlockZ())!=null){result=new Choice(pos,true);break;}}
            choices.put(key,result);return result;
        }
        if (setName.equals("villages")) {
            result = villageChoice(vanilla, startX + padding, startZ + padding, span, regionSeed);
            choices.put(key, result);
            return result;
        }
        for (int i = 0; i < policy.probes(); i++) {
            long hash = coordinateHash(regionSeed, i, 0x531FA);
            ChunkPos pos = i == 0 ? vanilla : new ChunkPos(
                    startX + padding + (int) Long.remainderUnsigned(hash, span),
                    startZ + padding + (int) Long.remainderUnsigned(hash >>> 32, span));
            if (pos.x() < startX + padding || pos.x() >= startX + spacing() - padding
                    || pos.z() < startZ + padding || pos.z() >= startZ + spacing() - padding) continue;
            if (hasSite(pos)) {
                result = new Choice(pos, true);
                break;
            }
        }
        if (!result.suitable() && !setName.equals("ruined_portals")) {
            int x0 = (startX + padding) * 16, z0 = (startZ + padding) * 16;
            int x1 = x0 + span * 16 - 1, z1 = z0 + span * 16 - 1;
            var islands = index.islandsWithCenters(x0, z0, x1, z1, setName.equals("woodland_mansions") ? IslandSize.IMMENSE : IslandSize.MEDIUM, biomes);
            islands.sort(java.util.Comparator.comparingInt((IslandGeometry.Island a) -> a.radiusX() * a.radiusZ()).reversed()
                    .thenComparingLong(a -> a.noiseSeed() ^ regionSeed));
            for (var island : islands) {
                if (!biomes.contains(index.biome(island))) continue;
                var center = new ChunkPos(island.centerX() >> 4, island.centerZ() >> 4);
                for(int[] d:new int[][]{{0,0},{1,0},{-1,0},{0,1},{0,-1},{2,1},{-2,-1},{1,-2},{-1,2},{2,-2},{-2,2},{3,0},{0,3},{-3,0},{0,-3}}) {
                    var q=new ChunkPos(center.x()+d[0],center.z()+d[1]);
                    if(q.x()<startX+padding || q.z()<startZ+padding || q.x()>=startX+padding+span || q.z()>=startZ+padding+span)continue;
                    if(hasSite(q)){result=new Choice(q,true);break;}
                }
                if(result.suitable())break;
            }
        }
        choices.put(key, result);
        return result;
    }

    private Choice villageChoice(ChunkPos vanilla, int x0, int z0, int span, long regionSeed) {
        // villageScore accepts only an island whose center falls in this placement cell.
        // Resolve that necessary condition once: no reason to sample heightmaps in an empty cell.
        var hosts = index.islandsWithCenters(x0 * 16, z0 * 16,
                (x0 + span) * 16 - 1, (z0 + span) * 16 - 1, IslandSize.SMALL, biomes);
        hosts.removeIf(i -> i.starter());
        if (hosts.isEmpty()) return new Choice(vanilla, false);
        var probes = new java.util.LinkedHashSet<ChunkPos>();
        probes.add(vanilla);
        for (int i = 1; i < policy.probes(); i++) {
            long hash = coordinateHash(regionSeed, i, 0x531FA);
            probes.add(new ChunkPos(x0 + (int) Long.remainderUnsigned(hash, span),
                    z0 + (int) Long.remainderUnsigned(hash >>> 32, span)));
        }
        for (var island : hosts) {
            if (island.starter() || !biomes.contains(index.biome(island))) continue;
            int cx = island.centerX() >> 4, cz = island.centerZ() >> 4;
            int reach=Math.clamp(Math.min(island.radiusX(),island.radiusZ())/32,1,4);
            for (int dx = -reach; dx <= reach; dx++) for (int dz = -reach; dz <= reach; dz++) {
                probes.add(new ChunkPos(cx + dx, cz + dz));
            }
        }
        ChunkPos best = vanilla;
        double bestScore = Double.NEGATIVE_INFINITY;
        for (var pos : probes) {
            if (pos.x() < x0 || pos.x() >= x0 + span || pos.z() < z0 || pos.z() >= z0 + span) continue;
            if (hosts.stream().noneMatch(host -> host.mightReach(pos.getMiddleBlockX(), pos.getMiddleBlockZ(), 0))) continue;
            double score = villageScore(pos, regionSeed);
            if (score > bestScore) { best = pos; bestScore = score; }
        }
        return new Choice(best, Double.isFinite(bestScore));
    }

    private double villageScore(ChunkPos pos, long regionSeed) {
        int x = pos.getMiddleBlockX(), z = pos.getMiddleBlockZ();
        if (!index.couldHaveBiome(x, z, biomes)) return Double.NEGATIVE_INFINITY;
        var surface = index.hostSurface(x,z,c->biomes.contains(index.biome(c.island())) && c.topY()==c.groundY());
        if (surface == null || surface.topY() > surface.groundY()) return Double.NEGATIVE_INFINITY;
        var island = surface.island();
        double inset = (1 - island.surfaceRadialDistance(x, z)) * Math.min(island.radiusX(), island.radiusZ());
        if (Math.floorDiv(island.centerX() >> 4, spacing()) != Math.floorDiv(pos.x(),spacing())
                || Math.floorDiv(island.centerZ() >> 4, spacing()) != Math.floorDiv(pos.z(),spacing())) return Double.NEGATIVE_INFINITY;
        if (island.starter() || island.size().ordinal() < IslandSize.SMALL.ordinal()
                || !biomes.contains(index.biome(island)) || inset < policy.inset()) return Double.NEGATIVE_INFINITY;
        int low = surface.groundY(), high = low;
        for (int dx = -11; dx <= 11; dx += 11) for (int dz = -11; dz <= 11; dz += 11) {
            var column = index.columnOn(island, x + dx, z + dz);
            if (column == null || column.topY() > column.groundY()) return Double.NEGATIVE_INFINITY;
            low = Math.min(low, column.groundY());
            high = Math.max(high, column.groundY());
        }
        if (high - low > 12) return Double.NEGATIVE_INFINITY;
        return Math.min(inset, 68) - (high - low) * 3.2
                + ((coordinateHash(regionSeed, pos.x(), pos.z()) >>> 60) * 0.045);
    }

    static boolean isVillage(Holder<net.minecraft.world.level.levelgen.structure.Structure> holder){
        return holder.is(net.minecraft.tags.StructureTags.VILLAGE)
            || holder.value() instanceof net.minecraft.world.level.levelgen.structure.structures.JigsawStructure j &&
                j.getStartPool().unwrapKey().map(k->k.identifier().getPath().contains("village/")).orElse(false);
    }
    static boolean isSite(net.minecraft.world.level.levelgen.structure.Structure s){
        return s instanceof net.minecraft.world.level.levelgen.structure.structures.JigsawStructure j &&
            j.getStartPool().unwrapKey().map(k->k.identifier().getNamespace().equals("radiant_isles") &&
                k.identifier().getPath().startsWith("sites/")).orElse(false);
    }
    private boolean hasSite(ChunkPos pos) {
        int x = pos.getMiddleBlockX(), z = pos.getMiddleBlockZ();
        if (!index.couldHaveBiome(x, z, biomes)) return false;
        var columns = index.columns(x, z);
        if (columns.isEmpty()) return false;
        var surface = index.hostSurface(x,z,c->biomes.contains(index.biome(c.island())));
        if(surface==null)return false;
        var island = surface.island();
        if (!biomes.contains(index.biome(island))) return false;
        // The vanilla mansion rejects its rotated ground samples below Y=60.
        if (setName.equals("woodland_mansions") && (island.size().ordinal()<IslandSize.IMMENSE.ordinal()
                || surface.groundY()<59)) return false;
        double radius = island.surfaceRadialDistance(pos.getMiddleBlockX(), pos.getMiddleBlockZ());
        if ((1 - radius) * Math.min(island.radiusX(), island.radiusZ()) < policy.inset()) return false;
        if(setName.startsWith("ocean_") || setName.equals("shipwrecks")){
            int depth=surface.topY()-surface.groundY();
            return depth>=(setName.equals("ocean_monuments")?12:setName.equals("shipwrecks")?4:2);
        }
        if(setName.equals("trial_chambers")) {
            for(var c:columns) if(c.groundY()-c.bottomY()>58) return true;
            return false;
        }
        boolean wetSite = setName.equals("swamp_huts");
        return wetSite || surface.topY() <= surface.groundY() + 1;
    }
}
