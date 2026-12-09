package fr.lotaku.radiantisles.world;

import net.minecraft.world.level.ChunkPos;

import static fr.lotaku.radiantisles.world.IslandGeometry.*;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import java.util.concurrent.ExecutionException;
import java.util.function.Supplier;
import java.util.function.Predicate;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

/** Candidate placement and spatial queries. One cache per generator/seed. */
final class IslandField {
    static final boolean DEBUG = Boolean.getBoolean("radiant_isles.debug");
    static final int GRID_SIZE = 44; // blocks per placement cell, distinct from chunks (16)
    static final int REGION_CELLS = 7;
    static final int CELL_JITTER = GRID_SIZE / 2;
    static final int STACK_CLEARANCE = 12;
    // Max horizontal distance from an origin to any occupied column: two relation
    // hops around an archipelago member, or a single hop around a gigantic island.
    static final int ORIGIN_REACH = 540;
    static final int MAX_GAP = 56;
    static final long ISLAND_GRID_SALT = 0xD1B54A32D192ED03L;
    static final long DENSITY_SALT = 0xA24BAED4963EE407L;
    static final long CLUSTER_SALT = 0x9FB21C651E98DF25L;

    static final class WorldSeedState {
        private volatile Index index = new Index(0);

        synchronized void set(long seed, VanillaIslandTopography topography, VolumetricIslandTerrain volume) {
            if (index.seed != seed || index.topography != topography || index.volume != volume) {
                index = new Index(seed, topography, volume);
            }
        }

        Index index() { return index; }
    }

    /** All entries are pure; eviction or parallel requests cannot alter the result. */
    static final class Index {
        IslandBiomeCatalog catalog=IslandBiomeCatalog.EMPTY;
        net.minecraft.resources.Identifier biome(Island i){return catalog.select(i,i.biomeId(),false,0);}
        final long seed;
        final int offsetX, offsetZ;
        final VanillaIslandTopography topography;
        final VolumetricIslandTerrain volume;
        private final Cache<Long, CellData> origins = cache(8_192);
        private final Cache<Long, Map<Long, List<Candidate>>> originRegions = cache(192);
        private final Cache<Long, List<Candidate>> footprints = cache(2_048);
        private final Cache<Candidate, RejectionReason> firstPrimaryPass = cache(12_000);
        private final Cache<Candidate, RejectionReason> primaryRecoveryEligibility = cache(12_000);
        private final Cache<PairKey, RejectionReason> pairResults = cache(32_768);
        private final Cache<Candidate, RejectionReason> decisions = cache(18_000);
        private final Cache<Long, List<Island>> acceptedTiles = cache(2_048);
        private final Cache<Long, java.util.Set<net.minecraft.resources.Identifier>> nearbyVillageBiomes=cache(4096);
        private final Cache<Long, Boolean> groundChunks = cache(8_192);
        private final Cache<Long, List<BiomeFootprint>> mapQuarts = cache(32_768);
        private final Cache<Long, ChunkGeometry> chunks = cache(768);

        Index(long seed) {
            this(seed, null);
        }

        Index(long seed, VanillaIslandTopography topography) {
            this(seed, topography, null);
        }

        Index(long seed, VanillaIslandTopography topography, VolumetricIslandTerrain volume) {
            this.seed = seed;
            this.topography = topography;
            this.volume = volume;
            if(volume!=null)volume.neighbors=(x,z)->acceptedTile(cellX(x),cellZ(z));
            offsetX = latticeOffsetX(seed);
            offsetZ = latticeOffsetZ(seed);
        }

        int cellX(int x) { return Math.floorDiv(x - offsetX, GRID_SIZE); }
        int cellZ(int z) { return Math.floorDiv(z - offsetZ, GRID_SIZE); }

        CellData origin(int gx, int gz) {
            return memo(origins, key(gx, gz), () -> generateIslandCell(gx, gz, seed));
        }

        private List<Candidate> footprint(int gx, int gz) {
            return memo(footprints, key(gx, gz), () -> {
                var result = new ArrayList<Candidate>();
                int x = gx * GRID_SIZE, z = gz * GRID_SIZE;
                int minX = Math.floorDiv(x - ORIGIN_REACH, GRID_SIZE);
                int maxX = Math.floorDiv(x + GRID_SIZE - 1 + ORIGIN_REACH, GRID_SIZE);
                int minZ = Math.floorDiv(z - ORIGIN_REACH, GRID_SIZE);
                int maxZ = Math.floorDiv(z + GRID_SIZE - 1 + ORIGIN_REACH, GRID_SIZE);
                for (int i = Math.floorDiv(minX, REGION_CELLS); i <= Math.floorDiv(maxX, REGION_CELLS); i++)
                    for (int j = Math.floorDiv(minZ, REGION_CELLS); j <= Math.floorDiv(maxZ, REGION_CELLS); j++) {
                    var entries = originRegion(i, j).get(key(gx, gz));
                    if (entries == null) continue;
                    for (var candidate : entries) {
                        int ox = (int) (candidate.origin() >> 32), oz = (int) candidate.origin();
                        if (ox >= minX && ox <= maxX && oz >= minZ && oz <= maxZ) result.add(candidate);
                    }
                }
                return List.copyOf(result);
            });
        }

        // A region indexes only its own proposals. No query can observe a partially filled bin.
        private Map<Long, List<Candidate>> originRegion(int regionX, int regionZ) {
            return memo(originRegions, key(regionX, regionZ), () -> {
                var bins = new java.util.HashMap<Long, List<Candidate>>();
                for (int dx = 0; dx < REGION_CELLS; dx++) for (int dz = 0; dz < REGION_CELLS; dz++) {
                    int gx = regionX * REGION_CELLS + dx, gz = regionZ * REGION_CELLS + dz;
                    for (var candidate : origin(gx, gz).candidates()) {
                        var island = candidate.island();
                        int cx = island.centerX(), cz = island.centerZ();
                        int rx = reach(island.radiusX()), rz = reach(island.radiusZ());
                        for (int x = cellX(cx - rx); x <= cellX(cx + rx); x++)
                            for (int z = cellZ(cz - rz); z <= cellZ(cz + rz); z++)
                                bins.computeIfAbsent(key(x, z), ignored -> new ArrayList<>()).add(candidate);
                    }
                }
                return bins; // exclusive writer, published only once complete
            });
        }

        RejectionReason decision(Candidate candidate) {
            return memo(decisions, candidate, () -> validate(candidate));
        }

        private boolean primary(Candidate candidate) {
            return candidate.island().parentSeed() == 0;
        }

        private RejectionReason firstPrimary(Candidate candidate) {
            return memo(firstPrimaryPass, candidate, () -> candidate.island().starter()
                    ? RejectionReason.NONE
                    : conflict(candidate, other -> primary(other) && higherPriority(other.island(), candidate.island()), other -> true));
        }

        private RejectionReason recoveryEligibility(Candidate candidate) {
            return memo(primaryRecoveryEligibility, candidate, () -> conflict(candidate, this::primary,
                    other -> firstPrimary(other) == RejectionReason.NONE));
        }

        private RejectionReason validate(Candidate candidate) {
            Island island = candidate.island();
            if (!validY(island)) return RejectionReason.INVALID_Y;
            if (island.starter()) return RejectionReason.NONE;
            if (primary(candidate)) {
                if (firstPrimary(candidate) == RejectionReason.NONE) return RejectionReason.NONE;
                var blocked = recoveryEligibility(candidate);
                if (blocked != RejectionReason.NONE) return blocked;
                // A fixed second pass fills holes left by rejected first-pass proposals.
                // Dependencies only point across stages; no traversal-order recursion.
                return conflict(candidate, other -> primary(other) && higherPriority(other.island(), island),
                        other -> recoveryEligibility(other) == RejectionReason.NONE);
            }
            if (candidate.parent() == null || decision(candidate.parent()) != RejectionReason.NONE) {
                return RejectionReason.PARENT_SATELLITE_RULE;
            }
            return conflict(candidate, other -> primary(other) || higherPriority(other.island(), island),
                    other -> primary(other) ? decision(other) == RejectionReason.NONE
                            : other.parent() != null && (!primary(other.parent())
                            || decision(other.parent()) == RejectionReason.NONE));
        }

        private RejectionReason conflict(Candidate candidate, Predicate<Candidate> filter, Predicate<Candidate> blocks) {
            Island island = candidate.island();
            int rx = reach(island.radiusX()) + MAX_GAP;
            int rz = reach(island.radiusZ()) + MAX_GAP;
            var seen = new HashSet<Candidate>();
            for (int gx = cellX(island.centerX() - rx); gx <= cellX(island.centerX() + rx); gx++) {
                for (int gz = cellZ(island.centerZ() - rz); gz <= cellZ(island.centerZ() + rz); gz++) {
                    for (Candidate other : footprint(gx, gz)) {
                        if (other.equals(candidate) || !filter.test(other) || !seen.add(other)
                                || !nearEnough(island, other.island())) continue;
                        var rejection = memo(pairResults, PairKey.of(candidate, other),
                                () -> islandPairRejection(island, other.island()));
                        if (rejection != RejectionReason.NONE && blocks.test(other)) return rejection;
                    }
                }
            }
            return RejectionReason.NONE;
        }

        private List<Island> acceptedTile(int gx, int gz) {
            return memo(acceptedTiles, key(gx, gz), () -> {
                var out = new ArrayList<Island>();
                for (var candidate : footprint(gx, gz)) {
                    if (decision(candidate) == RejectionReason.NONE) out.add(candidate.island());
                }
                return List.copyOf(out);
            });
        }

        ChunkGeometry chunk(int chunkX, int chunkZ) {
            return memo(chunks, key(chunkX, chunkZ), () -> {
                int x = chunkX * 16;
                int z = chunkZ * 16;
                var list = new java.util.LinkedHashSet<Island>();
                for (int gx = cellX(x); gx <= cellX(x + 15); gx++) {
                    for (int gz = cellZ(z); gz <= cellZ(z + 15); gz++) {
                        for (Island island : acceptedTile(gx, gz)) {
                            if (intersects(island, x, z, x + 15, z + 15)) list.add(island);
                        }
                    }
                }
                return new ChunkGeometry(x, z, List.copyOf(list), topography, volume);
            });
        }

        List<Island> islandsWithCenters(int x0, int z0, int x1, int z1, IslandSize minimum,
                                       java.util.Set<net.minecraft.resources.Identifier> allowedBiomes) {
            var result = new ArrayList<Island>();
            for (int gx = cellX(x0); gx <= cellX(x1); gx++) for (int gz = cellZ(z0); gz <= cellZ(z1); gz++) {
                for (var candidate : footprint(gx, gz)) {
                    var i = candidate.island();
                    if (i.size().ordinal() >= minimum.ordinal() && i.centerX() >= x0 && i.centerX() <= x1
                            && i.centerZ() >= z0 && i.centerZ() <= z1 && cellX(i.centerX()) == gx && cellZ(i.centerZ()) == gz
                            && allowedBiomes.contains(biome(i))
                            && decision(candidate) == RejectionReason.NONE) result.add(i);
                }
            }
            return result;
        }

        IslandColumn columnOn(Island island, int x, int z) {
            if (volume != null && VolumetricIslandTerrain.appliesTo(island)) {
                IslandColumn highest = null;
                for (var column : columns(x, z)) {
                    if (column.island().equals(island) && (highest == null || column.topY() > highest.topY())) {
                        highest = column;
                    }
                }
                return highest;
            }
            if (topography == null || !VanillaIslandTopography.appliesTo(island)) return island.columnAt(x, z);
            for (var column : columns(x, z)) {
                if (column.island().equals(island)) return column;
            }
            return null;
        }

        // A cheap negative answer; actual placement still checks the highest accepted column.
        boolean couldHaveBiome(int x, int z, java.util.Set<net.minecraft.resources.Identifier> allowedBiomes) {
            for (var candidate : footprint(cellX(x), cellZ(z))) {
                var island = candidate.island();
                if (allowedBiomes.contains(biome(island)) && island.mightReach(x, z, 0)) return true;
            }
            return false;
        }

        boolean mightHaveVillageBiome(ChunkPos pos, java.util.Set<net.minecraft.resources.Identifier> allowed) {
            // Reserve room for a displaced Jigsaw anchor and biome quart sampling.
            // Raw candidates intentionally include rejected islands: only a certain negative is useful.
            var possible=memo(nearbyVillageBiomes,key(pos.x(),pos.z()),()->{
                var result=new java.util.HashSet<net.minecraft.resources.Identifier>();
                int x0=pos.getMinBlockX()-32,z0=pos.getMinBlockZ()-32;
                int x1=pos.getMaxBlockX()+32,z1=pos.getMaxBlockZ()+32;
                for(int gx=cellX(x0);gx<=cellX(x1);gx++)for(int gz=cellZ(z0);gz<=cellZ(z1);gz++){
                    for(var candidate:footprint(gx,gz)){
                        var i=candidate.island();
                        if(intersects(i,x0,z0,x1,z1))result.add(biome(i));
                    }
                }
                return java.util.Set.copyOf(result);
            });
            return !java.util.Collections.disjoint(possible,allowed);
        }

        IslandColumn hostSurface(int x,int z,java.util.function.Predicate<IslandColumn> allow){
            var cols=columns(x,z);
            IslandColumn best=null;double score=Double.NEGATIVE_INFINITY;
            for(var c:cols){
                if(!allow.test(c))continue;
                boolean clear=true;
                for(var up:cols)if(up.topY()>c.topY() && (up.island().equals(c.island()) || up.bottomY()-c.topY()<18)){clear=false;break;}
                if(!clear)continue;
                var i=c.island();double inset=(1-i.surfaceRadialDistance(x,z))*Math.min(i.radiusX(),i.radiusZ());
                if(inset>score || inset==score && best!=null && c.topY()>best.topY()){best=c;score=inset;}
            }
            return best;
        }

        boolean mayHaveTerrain(int chunkX, int chunkZ) {
            var cached = chunks.getIfPresent(key(chunkX, chunkZ));
            if (cached != null) return cached.hasGround();
            return memo(groundChunks, key(chunkX, chunkZ), () -> {
                int x = chunkX * 16, z = chunkZ * 16;
                for (int gx = cellX(x); gx <= cellX(x + 15); gx++) {
                    for (int gz = cellZ(z); gz <= cellZ(z + 15); gz++) {
                        int left = Math.max(x, gx * GRID_SIZE + offsetX);
                        int north = Math.max(z, gz * GRID_SIZE + offsetZ);
                        int right = Math.min(x + 15, gx * GRID_SIZE + offsetX + GRID_SIZE - 1);
                        int south = Math.min(z + 15, gz * GRID_SIZE + offsetZ + GRID_SIZE - 1);
                        for (var island : acceptedTile(gx, gz)) {
                            if (!intersects(island, left, north, right, south)) continue;
                            // Conservative for the volume: its coast can extend
                            // beyond the old surface while still in the reservation.
                            if (volume != null && VolumetricIslandTerrain.appliesTo(island)) return true;
                            int midX = (left + right) >> 1, midZ = (north + south) >> 1;
                            if (containsGround(island, midX, midZ)) return true;
                            for (int bx = left; bx <= right; bx++) for (int bz = north; bz <= south; bz++) {
                                if (containsGround(island, bx, bz)) return true;
                            }
                        }
                    }
                }
                return false;
            });
        }

        private static boolean containsGround(Island island, int x, int z) {
            return island.mightReach(x, z, 0) && island.surfaceRadialDistance(x, z) <= 1;
        }

        List<BiomeFootprint> previewQuart(int qx, int qz) {
            var chunk = chunks.getIfPresent(key(Math.floorDiv(qx,4), Math.floorDiv(qz,4)));
            if (chunk != null) return chunk.quart(qx, qz);
            return memo(mapQuarts, key(qx, qz), () -> {
                var samples = new java.util.LinkedHashMap<Island, List<IslandColumn>>();
                int x = qx * 4, z = qz * 4;
                for (int dx = 0; dx < 4; dx++) for (int dz = 0; dz < 4; dz++) {
                    for (var column : columns(x + dx, z + dz)) {
                        samples.computeIfAbsent(column.island(), k -> new ArrayList<>()).add(column);
                    }
                }
                return samples.entrySet().stream().map(e -> new BiomeFootprint(e.getKey(), List.copyOf(e.getValue()))).toList();
            });
        }

        List<IslandColumn> columns(int x, int z) {
            var geometry = chunks.getIfPresent(key(Math.floorDiv(x, 16), Math.floorDiv(z, 16)));
            if (geometry != null) return geometry.columns(x, z);
            var candidates = acceptedTile(cellX(x), cellZ(z));
            if (volume != null && candidates.stream().anyMatch(VolumetricIslandTerrain::appliesTo)) {
                return volume.newPointSite(candidates).columns(x, z);
            }
            var result = new ArrayList<IslandColumn>(2);
            for (var island : candidates) {
                var column = island.columnAt(x, z);
                if (column != null) result.add(column);
            }
            return topography == null ? result : topography.adaptColumns(x, z, result);
        }

        String originDetails(Island island) {
            for (var candidate : footprint(cellX(island.centerX()), cellZ(island.centerZ()))) {
                if (!candidate.island().equals(island)) continue;
                int x = (int) (candidate.origin() >> 32);
                int z = (int) candidate.origin();
                return "source " + x + "," + z + "; archipelago "
                        + (candidate.archipelago() != null ? Long.toUnsignedString(candidate.archipelago(), 16) : "none");
            }
            return "source unavailable";
        }

        RegionStats region(int regionX, int regionZ) {
            int generated = 0, accepted = 0, starter = 0, invalidY = 0, duplicates = 0;
            long generation = 0, satellites = 0, validation = 0;
            int[] rejected = new int[RejectionReason.values().length];
            var islands = new ArrayList<Island>();
            for (int i = 0; i < REGION_CELLS; i++) {
                for (int j = 0; j < REGION_CELLS; j++) {
                    var cell = origin(regionX * REGION_CELLS + i, regionZ * REGION_CELLS + j);
                    generation += cell.candidateGenerationNanos();
                    satellites += cell.satelliteGenerationNanos();
                    invalidY += cell.invalidY();
                    duplicates += cell.duplicates();
                    generated += cell.candidates().size() + cell.invalidY() + cell.duplicates() + cell.clearing();
                    rejected[RejectionReason.OTHER.ordinal()] += cell.clearing();
                    long start = System.nanoTime();
                    for (var candidate : cell.candidates()) {
                        var decision = decision(candidate);
                        if (decision == RejectionReason.NONE) {
                            accepted++;
                            if (candidate.island().starter()) starter++;
                            islands.add(candidate.island());
                        } else rejected[decision.ordinal()]++;
                    }
                    validation += System.nanoTime() - start;
                }
            }
            return new RegionStats(generated, accepted, starter, rejected[RejectionReason.COLLISION.ordinal()],
                    rejected[RejectionReason.SPACING.ordinal()], invalidY + rejected[RejectionReason.INVALID_Y.ordinal()],
                    duplicates, rejected[RejectionReason.PARENT_SATELLITE_RULE.ordinal()],
                    rejected[RejectionReason.OTHER.ordinal()], generation, satellites, validation, List.copyOf(islands));
        }
    }

    record RegionStats(int generated, int accepted, int starter, int collisions, int spacing, int invalidY,
                       int duplicates, int parentRule, int other, long generationNanos, long satelliteNanos,
                       long validationNanos, List<Island> islands) {
        String summary() {
            return "generated=%d accepted=%d (starter=%d) collision=%d spacing=%d invalidY=%d duplicate=%d parent=%d other=%d; candidate=%.2f ms satellite=%.2f ms validation=%.2f ms"
                    .formatted(generated, accepted, starter, collisions, spacing, invalidY, duplicates, parentRule, other,
                            generationNanos / 1e6, satelliteNanos / 1e6, validationNanos / 1e6);
        }
    }

    private static <K,V> Cache<K,V> cache(long size) {
        return CacheBuilder.newBuilder().maximumSize(size).build();
    }

    static <K,V> V memo(Cache<K,V> cache, K key, Supplier<V> build) {
        try {
            return cache.get(key, build::get);
        } catch (ExecutionException ex) {
            throw new IllegalStateException("Cannot compute Radiant Isles geography", ex.getCause());
        }
    }

    private static long key(int x, int z) { return (long) x << 32 | (z & 0xffffffffL); }
    private static int reach(int radius) { return (int) Math.ceil(radius * 1.28); }

    private static boolean intersects(Island island, int x0, int z0, int x1, int z1) {
        int rx = reach(island.radiusX()), rz = reach(island.radiusZ());
        return island.centerX() + rx >= x0 && island.centerX() - rx <= x1
                && island.centerZ() + rz >= z0 && island.centerZ() - rz <= z1;
    }

    static boolean validY(Island island) {
        return island.referenceY() >= MIN_Y && island.referenceY() < MIN_Y + GEN_DEPTH;
    }

    static Island starter(long seed) {
        return Island.starter(latticeOffsetX(seed), latticeOffsetZ(seed), mainId(seed, 0, 0));
    }

    private static long mainId(long seed, int x, int z) {
        return coordinateHash(seed ^ 0x9E3779B97F4A7C15L, x, z);
    }

    static final class ChunkGeometry {
        private final List<IslandColumn>[] columns;
        private final List<BiomeFootprint>[] quarts;

        @SuppressWarnings("unchecked")
        ChunkGeometry(int x, int z, List<Island> islands, VanillaIslandTopography topography, VolumetricIslandTerrain volume) {
            columns = (List<IslandColumn>[]) new List<?>[256];
            quarts = (List<BiomeFootprint>[]) new List<?>[16];
            var heights = topography != null && islands.stream().anyMatch(VanillaIslandTopography::appliesTo)
                    ? topography.chunkSamples(x, z) : null;
            var rock = volume != null && islands.stream().anyMatch(VolumetricIslandTerrain::appliesTo)
                    ? volume.newSite(islands, x, z) : null;
            for (int dx = 0; dx < 16; dx++) for (int dz = 0; dz < 16; dz++) {
                if (rock != null) {
                    columns[(dx << 4) | dz] = rock.columns(x + dx, z + dz);
                    continue;
                }
                List<IslandColumn> entries = null;
                for (Island island : islands) {
                    if (!island.mightReach(x + dx, z + dz, 0)) continue;
                    IslandColumn column = island.columnAt(x + dx, z + dz);
                    if (column != null) {
                        if (entries == null) entries = new ArrayList<>(2);
                        entries.add(column);
                    }
                }
                columns[(dx << 4) | dz] = entries == null ? List.of() : List.copyOf(
                        heights == null ? entries : topography.adaptColumns(x + dx, z + dz, entries, heights));
            }
            for (int qx = 0; qx < 4; qx++) for (int qz = 0; qz < 4; qz++) {
                var samples = new java.util.LinkedHashMap<Island, List<IslandColumn>>();
                for (int i = 0; i < 4; i++) for (int j = 0; j < 4; j++) {
                    for (var column : columns[(qx * 4 + i) * 16 + qz * 4 + j]) {
                        samples.computeIfAbsent(column.island(), k -> new ArrayList<>()).add(column);
                    }
                }
                quarts[(qx << 2) | qz] = samples.entrySet().stream()
                        .map(e -> new BiomeFootprint(e.getKey(), List.copyOf(e.getValue()))).toList();
            }
        }

        boolean hasGround() {
            for (var column : columns) if (!column.isEmpty()) return true;
            return false;
        }

        List<IslandColumn> columns(int x, int z) { return columns[((x & 15) << 4) | (z & 15)]; }
        List<BiomeFootprint> quart(int x, int z) { return quarts[((x & 3) << 2) | (z & 3)]; }
    }

    record BiomeFootprint(Island island, List<IslandColumn> columns) {}

    static CellData generateIslandCell(int gridX, int gridZ, long seed) {
        long generationStart = System.nanoTime();
        long satelliteGenerationNanos = 0L;
        long cellHash = coordinateHash(seed ^ ISLAND_GRID_SALT, gridX, gridZ);
        long zoneHash = coordinateHash(seed ^ DENSITY_SALT,
                Math.floorDiv(gridX, REGION_CELLS), Math.floorDiv(gridZ, REGION_CELLS));
        int zone = (int) Long.remainderUnsigned(zoneHash, 100);
        int localX = Math.floorMod(gridX, REGION_CELLS);
        int localZ = Math.floorMod(gridZ, REGION_CELLS);
        int anchorX = 1 + (int) Long.remainderUnsigned(zoneHash >>> 9, REGION_CELLS - 2);
        int anchorZ = 1 + (int) Long.remainderUnsigned(zoneHash >>> 17, REGION_CELLS - 2);
        boolean clusterZone = zone >= 48;
        boolean clusterAnchor = clusterZone && localX == anchorX && localZ == anchorZ;
        boolean starterCell = gridX == 0 && gridZ == 0;

        long islandHash = mainId(seed, gridX, gridZ);
        int centerX = gridX * GRID_SIZE + latticeOffsetX(seed)
                + (int) Long.remainderUnsigned(cellHash >>> 8, GRID_SIZE + 1L) - CELL_JITTER;
        int centerZ = gridZ * GRID_SIZE + latticeOffsetZ(seed)
                + (int) Long.remainderUnsigned(cellHash >>> 16, GRID_SIZE + 1L) - CELL_JITTER;
        if (starterCell) {
            centerX = latticeOffsetX(seed);
            centerZ = latticeOffsetZ(seed);
        }

        boolean createMain = starterCell || clusterAnchor;
        if (!createMain) {
            int presenceRoll = (int) Long.remainderUnsigned(cellHash, 100);
            int chance = zone < 15 ? 93 : zone < 70 ? 100 : 65;
            createMain = presenceRoll < chance;
        }

        List<Island> islands = new ArrayList<>(clusterAnchor ? 192 : 8);
        int invalidY = 0;
        if (createMain) {
            if (starterCell) {
                islands.add(Island.starter(centerX, centerZ, islandHash));
            } else {
                IslandSize mainSize = clusterAnchor
                        ? IslandSize.clusterAnchorSize(zoneHash)
                        : null;
                islands.add(Island.generated(centerX, centerZ, islandHash, mainSize, false));
                long satelliteStart = System.nanoTime();
                invalidY += addLocalRelations(islands, islands.getFirst(), coordinateHash(islandHash, 0x71, 0x19), clusterAnchor);
                satelliteGenerationNanos += System.nanoTime() - satelliteStart;
            }
        }

        // Recover the budget spent on empty sky in the inhabited cells.
        int smallCandidateRoll = (int) Long.remainderUnsigned(coordinateHash(cellHash, 0x51A1, 0x7EED), 100);
        int smallCandidateCount = smallCandidateRoll < 15 ? 0 : smallCandidateRoll < 84 ? 1 : 2;
        for (int index = 0; index < smallCandidateCount; index++) {
            long smallHash = coordinateHash(cellHash ^ 0xD6E8FEB86659FD93L, index, 0xC011);
            int smallX = gridX * GRID_SIZE + latticeOffsetX(seed)
                    + randomInRange(coordinateHash(smallHash, 0x14, 0x2D), -CELL_JITTER, CELL_JITTER);
            int smallZ = gridZ * GRID_SIZE + latticeOffsetZ(seed)
                    + randomInRange(coordinateHash(smallHash, 0x39, 0x87), -CELL_JITTER, CELL_JITTER);
            IslandSize smallSize = IslandSize.backgroundSize(smallHash >>> 12);
            islands.add(Island.generated(smallX, smallZ, smallHash, smallSize, false,
                    IslandRole.MAIN, 0L,
                    randomInRange(coordinateHash(smallHash, 0x4F, 0xA9), 28, 180), 0));
        }

        long clusterSatelliteStart = System.nanoTime();
        if (clusterAnchor) {
            Island anchor = islands.isEmpty()
                    ? Island.generated(centerX, centerZ, islandHash, null, false)
                    : islands.getFirst();
            if (islands.isEmpty()) islands.add(anchor);
            int density = (int) Long.remainderUnsigned(zoneHash >>> 21, 100);
            int minSatellites = density < 22 ? 18 : density < 55 ? 40 : density < 91 ? 72 : 112;
            int satelliteCount = minSatellites + 8 + (int) Long.remainderUnsigned(zoneHash >>> 25, 27);
            double clusterSpread = switch (anchor.size()) {
                case MEDIUM -> 78.0;
                case LARGE -> 126.0;
                default -> 96.0;
            };
            double baseAngle = unitDouble(coordinateHash(anchor.noiseSeed() ^ CLUSTER_SALT,
                    0xA61, 0x93D)) * Math.PI * 2.0;
            for (int satellite = 0; satellite < satelliteCount; satellite++) {
                long satelliteHash = coordinateHash(anchor.noiseSeed() ^ CLUSTER_SALT, satellite, 0x51A7);
                IslandSize forcedSize = IslandSize.clusterSize(satelliteHash >>> 21);
                Island satelliteIsland = Island.dimensions(satelliteHash, forcedSize,
                        IslandRole.ARCHIPELAGO_MEMBER, anchor.noiseSeed(), null, 0);
                double jitter = (unitDouble(coordinateHash(satelliteHash, 0xA11, 0x6E5)) - 0.5) * 0.44;
                double angle = baseAngle + satellite * 2.399963229728653 + jitter;
                double directionX = Math.cos(angle);
                double directionZ = Math.sin(angle);
                int gap = randomInRange(coordinateHash(satelliteHash, 0x6A9, 0xB57), 12, 28);
                double distance = radiusToward(anchor, directionX, directionZ)
                        + radiusToward(satelliteIsland, directionX, directionZ) + gap
                        + unitDouble(coordinateHash(satelliteHash, 0xF13, 0x1B7)) * clusterSpread;
                int satelliteX = anchor.centerX() + (int) Math.round(directionX * distance);
                int satelliteZ = anchor.centerZ() + (int) Math.round(directionZ * distance);
                Island member = Island.generated(satelliteX, satelliteZ, satelliteHash, forcedSize, false,
                        IslandRole.ARCHIPELAGO_MEMBER, anchor.noiseSeed(), null, 0);
                islands.add(member);
                if (satellite % 6 == 0) {
                    invalidY += addLocalRelations(islands, member, coordinateHash(satelliteHash, 0x33, 0x91), false);
                }
            }

            int verticalCount = 18 + (int) Long.remainderUnsigned(zoneHash >>> 47, 15);
            for (int i = 0; i < verticalCount; i++) {
                long relationHash = coordinateHash(anchor.noiseSeed() ^ 0xC6BC279692B5CC83L, i, 0xD31);
                IslandRole role = (i & 1) == 0 ? IslandRole.HIGH_SATELLITE : IslandRole.LOW_SATELLITE;
                Island vertical = createVerticalSatellite(anchor, relationHash, role, i / 2);
                if (vertical != null) islands.add(vertical); else invalidY++;
            }
        }
        satelliteGenerationNanos += System.nanoTime() - clusterSatelliteStart;

        int duplicates = 0, clearing = 0;
        var byId = new java.util.LinkedHashMap<Long, Candidate>();
        for (Island island : islands) {
            if (!validY(island)) { invalidY++; continue; }
            if (!island.starter() && IslandSkyLayout.intersects(seed, island.centerX(), island.centerZ(),
                    reach(island.radiusX()), reach(island.radiusZ()))) {
                clearing++;
                continue;
            }
            var parent = island.parentSeed() == 0 ? null : byId.get(island.parentSeed());
            Long archipelago = parent != null ? parent.archipelago() : null;
            if (clusterAnchor && island.noiseSeed() == islandHash) archipelago = islandHash;
            if (byId.putIfAbsent(island.noiseSeed(), new Candidate(island, parent, key(gridX, gridZ), archipelago)) != null) duplicates++;
        }
        long totalGenerationNanos = System.nanoTime() - generationStart;
        return new CellData(List.copyOf(byId.values()), invalidY, duplicates, clearing,
                Math.max(0L, totalGenerationNanos - satelliteGenerationNanos), satelliteGenerationNanos);
    }

    static double radiusToward(Island island, double directionX, double directionZ) {
        return island.edgeRadius(Math.atan2(directionZ, directionX));
    }

    static int addLocalRelations(List<Island> islands, Island parent, long hash, boolean archipelago) {
        int invalidY = 0;
        int twinChance = archipelago ? 44 : 26;
        if (Long.remainderUnsigned(hash, 100) < twinChance) {
            long twinHash = coordinateHash(hash, 0x7A1, 0x2F3);
            IslandSize twinSize = IslandSize.companionSize(twinHash);
            Island provisional = Island.dimensions(twinHash, twinSize,
                    IslandRole.TWIN, parent.noiseSeed(), null, 0);
            double angle = unitDouble(twinHash >>> 1) * Math.PI * 2.0;
            double directionX = Math.cos(angle);
            double directionZ = Math.sin(angle);
            double edgeGap = randomInRange(twinHash >>> 13, 24, archipelago ? 48 : 64);
            double distance = radiusToward(parent, directionX, directionZ)
                    + radiusToward(provisional, directionX, directionZ) + edgeGap;
            int twinX = parent.centerX() + (int) Math.round(directionX * distance);
            int twinZ = parent.centerZ() + (int) Math.round(directionZ * distance);
            int altitudeDelta = randomInRange(twinHash >>> 29, -48, 48);
            if (Math.abs(altitudeDelta) < 18) altitudeDelta = altitudeDelta < 0 ? -18 : 18;
            int referenceY = Math.max(24, Math.min(250, parent.referenceY() + altitudeDelta));
            islands.add(Island.generated(twinX, twinZ, twinHash, twinSize, false,
                    IslandRole.TWIN, parent.noiseSeed(), referenceY, 0));
        }

        int highChance = archipelago ? 62 : 32;
        int lowChance = archipelago ? 54 : 28;
        int satelliteLimit = parent.size().ordinal() >= IslandSize.GIGANTIC.ordinal() ? 24
                : parent.size().ordinal() >= IslandSize.IMMENSE.ordinal() ? 18
                : parent.size().ordinal() >= IslandSize.LARGE.ordinal() ? 12
                : parent.size().ordinal() >= IslandSize.MEDIUM.ordinal() ? 7
                : parent.size().ordinal() >= IslandSize.SMALL.ordinal() ? 4 : 2;
        int highCount = Long.remainderUnsigned(coordinateHash(hash, 0x48, 0x19), 100) < highChance
                ? 1 + (int) Long.remainderUnsigned(hash >>> 21, satelliteLimit) : 0;
        int lowCount = Long.remainderUnsigned(coordinateHash(hash, 0x94, 0x62), 100) < lowChance
                ? 1 + (int) Long.remainderUnsigned(hash >>> 37, satelliteLimit) : 0;
        for (int index = 0; index < highCount; index++) {
            long satelliteHash = coordinateHash(hash ^ 0xAB, index, 0x21);
            Island high = createVerticalSatellite(parent, satelliteHash, IslandRole.HIGH_SATELLITE,
                    index + (int) Long.remainderUnsigned(hash >>> 11, 100_000));
            if (high != null) islands.add(high); else invalidY++;
        }
        for (int index = 0; index < lowCount; index++) {
            long satelliteHash = coordinateHash(hash ^ 0xCD, index, 0x37);
            Island low = createVerticalSatellite(parent, satelliteHash, IslandRole.LOW_SATELLITE,
                    index + (int) Long.remainderUnsigned(hash >>> 27, 100_000));
            if (low != null) islands.add(low); else invalidY++;
        }

        int sideCount = sideSatelliteCount(parent, hash, archipelago);
        for (int index = 0; index < sideCount; index++) {
            long satelliteHash = coordinateHash(parent.noiseSeed() ^ hash ^ 0x3C6EF372FE94F82AL,
                    index, 0x51DE);
            Island satellite = createSideSatellite(parent, satelliteHash, index);
            if (satellite != null) islands.add(satellite);
        }
        return invalidY;
    }

    static int sideSatelliteCount(Island parent, long hash, boolean archipelago) {
        int maximum = switch (parent.size()) {
            case MICRO, MINIATURE -> 2;
            case SMALL -> 4;
            case MEDIUM -> 7;
            case LARGE -> 12;
            case IMMENSE -> 18;
            case GIGANTIC -> 24;
        };
        int minimum = switch (parent.size()) {
            case MICRO, MINIATURE, SMALL -> 0;
            case MEDIUM -> 1;
            case LARGE -> 2;
            case IMMENSE -> 3;
            case GIGANTIC -> 5;
        };
        if (parent.role() == IslandRole.ARCHIPELAGO_MEMBER) maximum = Math.min(maximum, 2);
        if (!archipelago && parent.role() != IslandRole.MAIN && parent.role() != IslandRole.TWIN) {
            maximum = Math.min(maximum, 2);
        }
        minimum = Math.min(minimum, maximum);
        long countHash = coordinateHash(hash ^ 0x1F83D9ABFB41BD6BL, parent.size().ordinal(), 0xC017);
        return minimum + (int) Long.remainderUnsigned(countHash, maximum - minimum + 1L);
    }

    static Island createSideSatellite(Island parent, long hash, int satelliteIndex) {
        IslandSize largest = switch (parent.size()) {
            case MICRO -> IslandSize.MICRO;
            case MINIATURE -> IslandSize.MINIATURE;
            case SMALL -> IslandSize.SMALL;
            case MEDIUM, LARGE -> IslandSize.SMALL;
            case IMMENSE, GIGANTIC -> IslandSize.MEDIUM;
        };
        int sizeCount = largest.ordinal() + 1;
        IslandSize size = IslandSize.values()[(int) Long.remainderUnsigned(
                coordinateHash(hash, 0x2D3, 0x8F1), sizeCount)];
        Island provisional = Island.dimensions(hash, size,
                IslandRole.ARCHIPELAGO_MEMBER, parent.noiseSeed(), parent.referenceY(), 0);

        double angleHash = unitDouble(coordinateHash(parent.noiseSeed() ^ 0x243F6A8885A308D3L,
                satelliteIndex, 0xA91));
        double angleJitter = (unitDouble(coordinateHash(hash, 0xD35, 0x7C1)) - 0.5) * 0.52;
        double angle = angleHash * Math.PI * 2.0 + angleJitter;
        double directionX = Math.cos(angle);
        double directionZ = Math.sin(angle);
        int gap = randomInRange(coordinateHash(hash, 0x51E, 0xD157), 20, 58);
        double distance = radiusToward(parent, directionX, directionZ)
                + radiusToward(provisional, -directionX, -directionZ) + gap;
        int centerX = parent.centerX() + (int) Math.round(directionX * distance);
        int centerZ = parent.centerZ() + (int) Math.round(directionZ * distance);

        int altitudeRoll = (int) Long.remainderUnsigned(coordinateHash(hash, 0xA17, 0x31B), 100);
        int altitude = altitudeRoll < 30 ? -randomInRange(hash >>> 9, 20, 58)
                : altitudeRoll > 70 ? randomInRange(hash >>> 19, 18, 64)
                : randomInRange(hash >>> 29, -18, 18);
        int referenceY = Math.max(20, Math.min(250, parent.referenceY() + altitude));
        return Island.generated(centerX, centerZ, hash, size, false,
                IslandRole.ARCHIPELAGO_MEMBER, parent.noiseSeed(), referenceY, 0);
    }

    static Island createVerticalSatellite(Island parent, long hash, IslandRole role, int satelliteIndex) {
        IslandSize size = IslandSize.verticalSatelliteSize(hash);
        int coneCap = role == IslandRole.HIGH_SATELLITE ? 8 + (int) Long.remainderUnsigned(hash >>> 8, 7) : 0;
        long roleSalt = role == IslandRole.HIGH_SATELLITE ? 0x6A09E667F3BCC909L : 0xBB67AE8584CAA73BL;
        long placementHash = coordinateHash(parent.noiseSeed() ^ roleSalt, satelliteIndex, 0x51A7);
        double angle = unitDouble(coordinateHash(placementHash, 0xA93, 0x3C6)) * Math.PI * 2.0;
        long distanceHash = coordinateHash(placementHash, 0xD15, 0xA7E);
        Island provisional = Island.dimensions(hash, size,
                role, parent.noiseSeed(), parent.referenceY(), coneCap);
        double parentRadius = radiusToward(parent, Math.cos(angle), Math.sin(angle));
        double satelliteRadius = radiusToward(provisional, -Math.cos(angle), -Math.sin(angle));
        int maximumOverlap = (int) Math.round(Math.min(parentRadius, satelliteRadius) * 0.38);
        int gap = randomInRange(distanceHash, -maximumOverlap, 56);
        double distance = parentRadius + satelliteRadius + gap;
        int centerX = parent.centerX() + (int) Math.round(Math.cos(angle) * distance);
        int centerZ = parent.centerZ() + (int) Math.round(Math.sin(angle) * distance);

        int referenceY;
        if (role == IslandRole.HIGH_SATELLITE) {
            referenceY = parent.maximumSurfaceY() + STACK_CLEARANCE
                    + provisional.surfaceAmplitude() + provisional.effectiveMaximumDepth() + 3;
            if (referenceY > 278) return null;
        } else {
            IslandColumn parentColumn = parent.columnAt(centerX, centerZ);
            if (parentColumn == null) parentColumn = parent.columnAt(parent.centerX(), parent.centerZ());
            if (parentColumn == null) return null;
            referenceY = parentColumn.bottomY() - STACK_CLEARANCE - 8
                    - provisional.surfaceAmplitude() - 3;
            if (referenceY < MIN_Y + provisional.surfaceAmplitude() + provisional.effectiveMaximumDepth() + 6) {
                return null;
            }
        }
        return Island.generated(centerX, centerZ, hash, size, false,
                role, parent.noiseSeed(), referenceY, coneCap);
    }

    private static boolean nearEnough(Island first, Island second) {
        int gap = Math.max(first.size().minimumGap(), second.size().minimumGap());
        return Math.abs(first.centerX() - second.centerX()) <= reach(first.radiusX()) + reach(second.radiusX()) + gap
                && Math.abs(first.centerZ() - second.centerZ()) <= reach(first.radiusZ()) + reach(second.radiusZ()) + gap
                && first.minimumBottomY() <= second.maximumSurfaceY() + STACK_CLEARANCE
                && second.minimumBottomY() <= first.maximumSurfaceY() + STACK_CLEARANCE;
    }

    static RejectionReason islandPairRejection(Island first, Island second) {
        if (!nearEnough(first, second)) return RejectionReason.NONE;
        int gap = Math.max(first.size().minimumGap(), second.size().minimumGap());
        int dx = Math.abs(first.centerX() - second.centerX()), dz = Math.abs(first.centerZ() - second.centerZ());
        int rx = reach(first.radiusX()) + reach(second.radiusX());
        int rz = reach(first.radiusZ()) + reach(second.radiusZ());
        if (dx <= rx && dz <= rz) {
            int minX = Math.max(first.centerX() - reach(first.radiusX()), second.centerX() - reach(second.radiusX()));
            int maxX = Math.min(first.centerX() + reach(first.radiusX()), second.centerX() + reach(second.radiusX()));
            int minZ = Math.max(first.centerZ() - reach(first.radiusZ()), second.centerZ() - reach(second.radiusZ()));
            int maxZ = Math.min(first.centerZ() + reach(first.radiusZ()), second.centerZ() + reach(second.radiusZ()));
            int mx = (minX + maxX) >> 1, mz = (minZ + maxZ) >> 1;
            var middleA = first.columnAt(mx, mz);
            var middleB = second.columnAt(mx, mz);
            if (middleA != null && middleB != null && middleA.bottomY() <= middleB.topY() && middleB.bottomY() <= middleA.topY()) {
                return RejectionReason.COLLISION;
            }
            boolean shared = false;
            for (int x = minX; x <= maxX; x++) for (int z = minZ; z <= maxZ; z++) {
                IslandColumn a = first.columnAt(x, z);
                if (a == null) continue;
                IslandColumn b = second.columnAt(x, z);
                if (b == null) continue;
                shared = true;
                if (a.bottomY() <= b.topY() && b.bottomY() <= a.topY()) return RejectionReason.COLLISION;
                if (a.bottomY() <= b.topY() + STACK_CLEARANCE && b.bottomY() <= a.topY() + STACK_CLEARANCE) {
                    return RejectionReason.SPACING;
                }
            }
            if (shared) return RejectionReason.NONE;
        }
        // Compose distances in blocks; starter exclusion is only its physical volume.
        if (first.starter() || second.starter()) return RejectionReason.NONE;
        double nx = dx / (double) (first.radiusX() + second.radiusX() + gap);
        double nz = dz / (double) (first.radiusZ() + second.radiusZ() + gap);
        return nx * nx + nz * nz < 1 ? RejectionReason.SPACING : RejectionReason.NONE;
    }

    private static boolean higherPriority(Island first, Island second) {
        if (first.starter() != second.starter()) return first.starter();
        // Keep standalone islands ahead of satellites; satellite proposals must not
        // erase the archipelago's anchor or the surrounding primary geography.
        int firstTier = first.parentSeed() == 0 ? 0 : first.role() == IslandRole.ARCHIPELAGO_MEMBER ? 1 : 2;
        int secondTier = second.parentSeed() == 0 ? 0 : second.role() == IslandRole.ARCHIPELAGO_MEMBER ? 1 : 2;
        if (firstTier != secondTier) return firstTier < secondTier;
        int categoryOrder = Integer.compare(first.size().ordinal(), second.size().ordinal());
        if (categoryOrder != 0) return categoryOrder > 0;
        int seedOrder = Long.compareUnsigned(first.noiseSeed(), second.noiseSeed());
        if (seedOrder != 0) return seedOrder > 0;
        if (first.centerX() != second.centerX()) return first.centerX() > second.centerX();
        return first.centerZ() > second.centerZ();
    }

    static int latticeOffsetX(long seed) {
        return randomInRange(coordinateHash(seed ^ DENSITY_SALT, 0x51, 0xA1), -CELL_JITTER, CELL_JITTER);
    }

    static int latticeOffsetZ(long seed) {
        return randomInRange(coordinateHash(seed ^ DENSITY_SALT, 0xB2, 0x17), -CELL_JITTER, CELL_JITTER);
    }

    record CellData(List<Candidate> candidates, int invalidY, int duplicates, int clearing,
                    long candidateGenerationNanos, long satelliteGenerationNanos) {}
    record Candidate(Island island, Candidate parent, long origin, Long archipelago) {}
    record PairKey(Candidate a, Candidate b) {
        static PairKey of(Candidate a, Candidate b) {
            return Long.compareUnsigned(a.island().noiseSeed(), b.island().noiseSeed()) <= 0
                    ? new PairKey(a, b) : new PairKey(b, a);
        }
    }
    enum RejectionReason { NONE, COLLISION, SPACING, INVALID_Y, PARENT_SATELLITE_RULE, OTHER }
}
