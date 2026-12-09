package fr.lotaku.radiantisles.world;

import net.minecraft.resources.Identifier;
import java.util.ArrayList;
import java.util.List;

/** Seed-derived island definitions, terrain columns and hydrology. */
final class IslandGeometry {
    static final int MIN_Y = -64;
    static final int GEN_DEPTH = 384;

    static final Identifier DESERT_ID = Identifier.withDefaultNamespace("desert");
    static final Identifier BADLANDS_ID = Identifier.withDefaultNamespace("badlands");
    static final Identifier FOREST_ID = Identifier.withDefaultNamespace("forest");
    static final Identifier BIRCH_FOREST_ID = Identifier.withDefaultNamespace("birch_forest");
    static final Identifier DAPPLED_FOREST_ID = Identifier.withDefaultNamespace("dappled_forest");
    static final Identifier DARK_FOREST_ID = Identifier.withDefaultNamespace("dark_forest");
    static final Identifier TAIGA_ID = Identifier.withDefaultNamespace("taiga");
    static final Identifier SNOWY_TAIGA_ID = Identifier.withDefaultNamespace("snowy_taiga");
    static final Identifier SNOWY_PLAINS_ID = Identifier.withDefaultNamespace("snowy_plains");
    static final Identifier MEADOW_ID = Identifier.withDefaultNamespace("meadow");
    static final Identifier CHERRY_GROVE_ID = Identifier.withDefaultNamespace("cherry_grove");
    static final Identifier GROVE_ID = Identifier.withDefaultNamespace("grove");
    static final Identifier SNOWY_SLOPES_ID = Identifier.withDefaultNamespace("snowy_slopes");
    static final Identifier JAGGED_PEAKS_ID = Identifier.withDefaultNamespace("jagged_peaks");
    static final Identifier FROZEN_PEAKS_ID = Identifier.withDefaultNamespace("frozen_peaks");
    static final Identifier STONY_PEAKS_ID = Identifier.withDefaultNamespace("stony_peaks");
    static final Identifier WINDSWEPT_HILLS_ID = Identifier.withDefaultNamespace("windswept_hills");
    static final Identifier WINDSWEPT_FOREST_ID = Identifier.withDefaultNamespace("windswept_forest");
    static final Identifier WINDSWEPT_GRAVELLY_HILLS_ID = Identifier.withDefaultNamespace("windswept_gravelly_hills");
    static final Identifier WINDSWEPT_SAVANNA_ID = Identifier.withDefaultNamespace("windswept_savanna");
    static final Identifier OCEAN_ID = Identifier.withDefaultNamespace("ocean");
    static final Identifier DEEP_OCEAN_ID = Identifier.withDefaultNamespace("deep_ocean");
    static final Identifier COLD_OCEAN_ID = Identifier.withDefaultNamespace("cold_ocean");
    static final Identifier DEEP_COLD_OCEAN_ID = Identifier.withDefaultNamespace("deep_cold_ocean");
    static final Identifier FROZEN_OCEAN_ID = Identifier.withDefaultNamespace("frozen_ocean");
    static final Identifier DEEP_FROZEN_OCEAN_ID = Identifier.withDefaultNamespace("deep_frozen_ocean");
    static final Identifier LUKEWARM_OCEAN_ID = Identifier.withDefaultNamespace("lukewarm_ocean");
    static final Identifier DEEP_LUKEWARM_OCEAN_ID = Identifier.withDefaultNamespace("deep_lukewarm_ocean");
    static final Identifier WARM_OCEAN_ID = Identifier.withDefaultNamespace("warm_ocean");
    static final Identifier SAVANNA_ID = Identifier.withDefaultNamespace("savanna");
    static final Identifier SPARSE_JUNGLE_ID = Identifier.withDefaultNamespace("sparse_jungle");
    static final Identifier JUNGLE_ID = Identifier.withDefaultNamespace("jungle");
    static final Identifier SWAMP_ID = Identifier.withDefaultNamespace("swamp");
    static final Identifier MANGROVE_SWAMP_ID = Identifier.withDefaultNamespace("mangrove_swamp");
    static final Identifier LUSH_CAVES_ID = Identifier.withDefaultNamespace("lush_caves");
    static final Identifier DRIPSTONE_CAVES_ID = Identifier.withDefaultNamespace("dripstone_caves");
    static final Identifier DEEP_DARK_ID = Identifier.withDefaultNamespace("deep_dark");
    static final List<Identifier> MICRO_BIOMES = biomeIds(
            "plains", "snowy_plains", "desert", "savanna"
    );
    static final List<Identifier> MINIATURE_BIOMES = biomeIds(
            "plains", "forest", "birch_forest", "taiga", "snowy_plains", "savanna", "desert", "meadow"
    );
    static final List<Identifier> SMALL_BIOMES = biomeIds(
            "plains", "forest", "birch_forest", "dark_forest", "dappled_forest", "taiga", "snowy_taiga",
            "snowy_plains", "meadow", "cherry_grove", "savanna", "desert", "sparse_jungle", "swamp"
    );
    static final List<Identifier> MEDIUM_BIOMES = biomeIds(
            "plains", "forest", "birch_forest", "dark_forest", "dappled_forest", "taiga", "snowy_taiga",
            "snowy_plains", "meadow", "cherry_grove", "savanna", "desert", "sparse_jungle",
            "swamp", "mangrove_swamp", "jungle"
    );
    static final List<Identifier> LARGE_BIOMES = biomeIds(
            "plains", "forest", "birch_forest", "dark_forest", "dappled_forest", "taiga", "snowy_taiga",
            "snowy_plains", "meadow", "cherry_grove", "savanna", "desert", "badlands",
            "grove", "snowy_slopes", "jagged_peaks", "frozen_peaks", "stony_peaks",
            "windswept_hills", "windswept_forest", "windswept_gravelly_hills", "windswept_savanna",
            "ocean", "deep_ocean", "cold_ocean", "deep_cold_ocean", "frozen_ocean",
            "deep_frozen_ocean", "lukewarm_ocean", "deep_lukewarm_ocean", "warm_ocean",
            "sparse_jungle", "swamp", "mangrove_swamp", "jungle"
    );
    static final List<Identifier> STARTER_BIOMES = biomeIds(
            "plains", "forest", "birch_forest", "taiga", "snowy_plains", "meadow",
            "savanna", "desert"
    );
    static final List<Identifier> UNDERGROUND_BIOMES = biomeIds(
            "lush_caves", "dripstone_caves"
    );

    static List<Identifier> biomeIds(String... paths) {
        List<Identifier> identifiers = new ArrayList<>(paths.length);
        for (String path : paths) {
            identifiers.add(Identifier.fromNamespaceAndPath("minecraft", path));
        }
        return List.copyOf(identifiers);
    }

    static int randomInRange(long hash, int minimum, int maximum) {
        return minimum + (int) Long.remainderUnsigned(hash, maximum - minimum + 1L);
    }

    static long coordinateHash(long seed, int x, int z) {
        long value = ((long) x << 32) ^ (z & 0xffffffffL) ^ seed;
        value = (value ^ (value >>> 30)) * 0xBF58476D1CE4E5B9L;
        value = (value ^ (value >>> 27)) * 0x94D049BB133111EBL;
        return value ^ (value >>> 31);
    }

    static double valueNoise(long seed, int x, int z, int scale) {
        int gridX = Math.floorDiv(x, scale);
        int gridZ = Math.floorDiv(z, scale);
        double blendX = smoothstep(Math.floorMod(x, scale) / (double) scale);
        double blendZ = smoothstep(Math.floorMod(z, scale) / (double) scale);

        double lower = lerp(
                noiseValue(seed, gridX, gridZ),
                noiseValue(seed, gridX + 1, gridZ),
                blendX
        );
        double upper = lerp(
                noiseValue(seed, gridX, gridZ + 1),
                noiseValue(seed, gridX + 1, gridZ + 1),
                blendX
        );
        return lerp(lower, upper, blendZ);
    }

    static double noiseValue(long seed, int x, int z) {
        long hash = coordinateHash(seed, x, z);
        return (hash >>> 11) * 0x1.0p-52 - 1.0;
    }

    static double smoothstep(double value) {
        return value * value * (3.0 - 2.0 * value);
    }

    static double clamp01(double value) {
        return Math.max(0.0, Math.min(1.0, value));
    }

    static double lerp(double from, double to, double delta) {
        return from + (to - from) * delta;
    }

    static double unitDouble(long bits) {
        return (bits >>> 11) * 0x1.0p-53;
    }

    enum IslandRole { MAIN, TWIN, ARCHIPELAGO_MEMBER, HIGH_SATELLITE, LOW_SATELLITE, STARTER }

    enum Shore { ELONGATED, BENT, LOBED, INDENTED }
    enum Landform { ROLLING, RIDGE, PLATEAU, VALLEY, PEAK }

    record LandformPlan(Landform style, double cos, double sin, double offset, long seed) {
        static LandformPlan from(long seed, IslandSize size, boolean starter, TerrainProfile profile) {
            long hash = coordinateHash(seed, 0x7AB, 0x81);
            int roll = randomInRange(hash, 0, 99);
            Landform form;
            if (starter || size.ordinal() < IslandSize.MEDIUM.ordinal() || profile.hasSurfaceWater()) {
                form = Landform.ROLLING;
            } else if (profile == TerrainProfile.PEAKS) {
                form = roll < 55 ? Landform.PEAK : roll < 83 ? Landform.RIDGE : Landform.VALLEY;
            } else if (profile == TerrainProfile.BADLANDS) {
                form = roll < 52 ? Landform.PLATEAU : roll < 84 ? Landform.VALLEY : Landform.RIDGE;
            } else if (profile == TerrainProfile.PLAINS || profile == TerrainProfile.DESERT) {
                form = roll < 68 ? Landform.ROLLING : roll < 85 ? Landform.PLATEAU : Landform.VALLEY;
            } else {
                form = roll < 29 ? Landform.ROLLING : roll < 50 ? Landform.RIDGE
                        : roll < 67 ? Landform.PLATEAU : roll < 86 ? Landform.VALLEY : Landform.PEAK;
            }
            double heading = unitDouble(coordinateHash(hash, 0x71, 0xF9)) * 2 * Math.PI;
            double offset = (unitDouble(coordinateHash(hash, 0x2B, 0xA7)) - 0.5) * 0.68;
            return new LandformPlan(form, Math.cos(heading), Math.sin(heading), offset, hash);
        }
    }

    record LakePlan(int centerX, int centerZ, int radiusX, int radiusZ, int depth, int waterLevel,
                    Shore shore, double cos, double sin, double shape, long seed, boolean ocean) {
        static LakePlan of(int x, int z, int rx, int rz, int depth, int level, long seed, boolean ocean) {
            Shore shore = Shore.values()[randomInRange(seed, 0, Shore.values().length - 1)];
            double angle = unitDouble(coordinateHash(seed, 0x185, 0x54)) * 2 * Math.PI;
            double shape = 0.17 + unitDouble(coordinateHash(seed, 0x1B, 0x92)) * 0.17;
            return new LakePlan(x, z, rx, rz, depth, level, shore, Math.cos(angle), Math.sin(angle), shape, seed, ocean);
        }

        int extentX() { return (int) Math.ceil(radiusX * 1.28); }
        int extentZ() { return (int) Math.ceil(radiusZ * 1.28); }

        LakePlan atLevel(int y) {
            return new LakePlan(centerX, centerZ, radiusX, radiusZ, depth, y, shore, cos, sin, shape, seed, ocean);
        }

        double distance(int x, int z) {
            double dx = (x - centerX) / (double) radiusX, dz = (z - centerZ) / (double) radiusZ;
            if (Math.abs(dx) > 1.28 || Math.abs(dz) > 1.28) return 4.0;
            double u = dx * cos + dz * sin;
            double v = dz * cos - dx * sin;
            double width = switch (shore) {
                case ELONGATED -> 0.59 + shape * 0.3;
                case BENT -> 0.64 + 0.11 * u;
                case LOBED -> 0.83 - 0.31 * Math.exp(-u * u * 13);
                case INDENTED -> 0.82 - 0.29 * Math.exp(-(u - 0.31) * (u - 0.31) * 19);
            };
            v -= switch (shore) {
                case ELONGATED -> shape * u * 0.25;
                case BENT -> shape * (1.7 * u * u - 0.20);
                case LOBED -> shape * (u * 0.49 - 0.11);
                case INDENTED -> shape * (0.25 - u * u);
            };
            double irregularity = 1 + 0.18 * valueNoise(seed, x, z, Math.max(4, Math.min(radiusX, radiusZ) / 3));
            return (u * u + v * v / (width * width)) / irregularity;
        }

        boolean contains(int x, int z) { return distance(x,z) < 1; }

        boolean adjacent(int x, int z) {
            return contains(x-1,z) || contains(x+1,z) || contains(x,z-1) || contains(x,z+1);
        }
    }
    record LakeSection(int groundY, int waterLevel, boolean filled) {}

    record Island(int centerX, int centerZ, int radiusX, int radiusZ,
                          int maximumDepth, int referenceY, int waterLevel, IslandSize size, long noiseSeed,
                          Identifier biomeId, boolean starter, IslandRole role, long parentSeed,
                          int coneDepthCap, LandformPlan landform, List<LakePlan> lakePlans) {
        Island {
            lakePlans = List.copyOf(lakePlans);
        }

        static Island generated(int centerX, int centerZ, long hash,
                                        IslandSize forcedSize, boolean starter) {
            return generated(centerX, centerZ, hash, forcedSize, starter,
                    starter ? IslandRole.STARTER : IslandRole.MAIN, 0L, null, 0);
        }

        static Island generated(int centerX, int centerZ, long hash, IslandSize forcedSize,
                                        boolean starter, IslandRole role, long parentSeed,
                                        Integer forcedReferenceY, int coneDepthCap) {
            return generated(centerX, centerZ, hash, forcedSize, starter, role, parentSeed,
                    forcedReferenceY, coneDepthCap, true);
        }

        static Island dimensions(long hash, IslandSize size, IslandRole role, long parentSeed,
                                 Integer referenceY, int coneDepthCap) {
            return generated(0, 0, hash, size, false, role, parentSeed, referenceY, coneDepthCap, false);
        }

        private static Island generated(int centerX, int centerZ, long hash, IslandSize forcedSize,
                                        boolean starter, IslandRole role, long parentSeed,
                                        Integer forcedReferenceY, int coneDepthCap, boolean planWater) {
            IslandSize size = forcedSize == null ? IslandSize.fromHash(hash) : forcedSize;
            int radiusX = randomInRange(
                    coordinateHash(hash, 1, 17), size.minimumRadius(), size.maximumRadius()
            );
            int radiusZ = randomInRange(
                    coordinateHash(hash, 2, 31), size.minimumRadius(), size.maximumRadius()
            );
            int depth = randomInRange(
                    coordinateHash(hash, 3, 47), size.minimumDepth(), size.maximumDepth()
            );
            int referenceY = forcedReferenceY == null
                    ? randomInRange(coordinateHash(hash, 5, 71), size.minimumSurfaceY(), size.maximumSurfaceY())
                    : forcedReferenceY;
            long biomeHash = coordinateHash(hash, 4, 59);
            Identifier biomeId = starter
                    ? STARTER_BIOMES.get((int) Long.remainderUnsigned(biomeHash, STARTER_BIOMES.size()))
                    : role == IslandRole.LOW_SATELLITE
                    ? size.undergroundBiomeFromHash(biomeHash, referenceY)
                    : size.biomeFromHash(biomeHash);
            TerrainProfile profile = TerrainProfile.forBiome(biomeId);
            int waterLevel = referenceY - profile.waterOffset();
            var landform = LandformPlan.from(hash, size, starter, profile);
            Island unplanned = new Island(centerX, centerZ, radiusX, radiusZ, depth, referenceY,
                    waterLevel, size, hash, biomeId, starter, role, parentSeed, coneDepthCap, landform, List.of());
            if (!planWater) return unplanned;
            return new Island(centerX, centerZ, radiusX, radiusZ, depth, referenceY, waterLevel, size,
                    hash, biomeId, starter, role, parentSeed, coneDepthCap, landform, unplanned.createLakePlans());
        }

        static Island starter(int centerX, int centerZ, long hash) {
            IslandSize size = Long.remainderUnsigned(coordinateHash(hash, 7, 11), 2) == 0
                    ? IslandSize.SMALL : IslandSize.MEDIUM;
            return generated(centerX, centerZ, hash, size, true);
        }

        int surfaceAmplitude() {
            double categoryFactor = switch (size) {
                case MICRO -> 0.55;
                case MINIATURE -> 0.72;
                case SMALL -> 0.92;
                case MEDIUM -> 1.18;
                case LARGE -> 1.48;
                case IMMENSE -> 1.82;
                case GIGANTIC -> 2.15;
            };
            return Math.max(2, (int) Math.round(TerrainProfile.forBiome(biomeId).amplitude() * categoryFactor));
        }

        int maximumSurfaceY() {
            return Math.min(MIN_Y + GEN_DEPTH - 1, referenceY + (int) Math.ceil(surfaceAmplitude() * 1.36) + 4);
        }

        int effectiveMaximumDepth() {
            return coneDepthCap > 0 ? Math.min(maximumDepth, coneDepthCap) : maximumDepth;
        }

        List<LakePlan> createLakePlans() {
            TerrainProfile profile = TerrainProfile.forBiome(biomeId);
            if (starter) return List.of();
            if (profile == TerrainProfile.OCEAN) {
                long hash = coordinateHash(noiseSeed, 0xA74, 0x3D);
                int ox = (int) Math.round(radiusX * (unitDouble(coordinateHash(hash, 0x18, 0x7A)) - 0.5) * 0.24);
                int oz = (int) Math.round(radiusZ * (unitDouble(coordinateHash(hash, 0x45, 0xB4)) - 0.5) * 0.24);
                int depth = randomInRange(hash >>> 16, 15, 28);
                return List.of(LakePlan.of(centerX + ox, centerZ + oz,
                        Math.max(4, (int) (radiusX * 0.77)), Math.max(4, (int) (radiusZ * 0.77)),
                        depth, waterLevel, hash, true));
            }
            if (profile.hasSurfaceWater()) return List.of();
            int lakeCount = switch (size) {
                case SMALL, MEDIUM -> 1;
                case LARGE -> 2;
                case IMMENSE -> 3;
                case GIGANTIC -> 4;
                default -> 0;
            };
            List<LakePlan> plans = new ArrayList<>(lakeCount);
            for (int lake = 0; lake < lakeCount; lake++) {
                long lakeHash = coordinateHash(noiseSeed ^ 0xA54FF53A5F1D36F1L, lake, 0x1A6E);
                if (Long.remainderUnsigned(lakeHash >>> 7, 100) < 24) continue;
                double centerXOffset = (unitDouble(coordinateHash(lakeHash, 0x13, 0xA7)) - 0.5) * 0.70;
                double centerZOffset = (unitDouble(coordinateHash(lakeHash, 0x29, 0xD3)) - 0.5) * 0.70;
                double radiusXFactor = 0.17 + unitDouble(coordinateHash(lakeHash, 0x41, 0x6B)) * 0.16;
                double radiusZFactor = 0.17 + unitDouble(coordinateHash(lakeHash, 0x5D, 0x97)) * 0.16;
                if (Math.hypot(centerXOffset, centerZOffset) + Math.max(radiusXFactor, radiusZFactor) * 1.3 > 0.70) {
                    continue;
                }

                int lakeX = centerX + (int) Math.round(centerXOffset * radiusX);
                int lakeZ = centerZ + (int) Math.round(centerZOffset * radiusZ);
                int lakeRadiusX = Math.max(3, (int) Math.round(radiusX * radiusXFactor));
                int lakeRadiusZ = Math.max(3, (int) Math.round(radiusZ * radiusZFactor));
                int lakeDepth = randomInRange(coordinateHash(lakeHash, 0xB4, 0x29), 9, 14);
                LakePlan shape = LakePlan.of(lakeX, lakeZ, lakeRadiusX, lakeRadiusZ, lakeDepth, 0, lakeHash, false);

                boolean overlaps = plans.stream().anyMatch(other -> {
                    double dx = (lakeX - other.centerX()) / (double) (shape.extentX() + other.extentX());
                    double dz = (lakeZ - other.centerZ()) / (double) (shape.extentZ() + other.extentZ());
                    return dx * dx + dz * dz < 2.0;
                });
                if (overlaps) continue;

                // Check the entire discrete shore. A sampled ring can skip an opening
                // between two angles and can miss channels carved by the river.
                int rim = Integer.MAX_VALUE;
                for (int x = lakeX - shape.extentX() - 1; x <= lakeX + shape.extentX() + 1; x++) {
                    for (int z = lakeZ - shape.extentZ() - 1; z <= lakeZ + shape.extentZ() + 1; z++) {
                        if (shape.contains(x, z) || !shape.adjacent(x, z)) continue;
                        if (surfaceRadialDistance(x, z) > 0.90) rim = MIN_Y;
                        else rim = Math.min(rim, naturalSurfaceY(x, z));
                    }
                }
                int centerGround = naturalSurfaceY(lakeX, lakeZ);
                int lakeLevel = Math.min(rim - 1, centerGround + lakeDepth / 4);
                if (lakeLevel <= MIN_Y + 2 || centerGround - lakeDepth >= lakeLevel) continue;
                plans.add(shape.atLevel(lakeLevel));
            }
            return List.copyOf(plans);
        }

        LakeSection lakeSection(int x, int z, int naturalGroundY, double radialDistance) {
            LakePlan selected = null;
            double selectedDistance = Double.POSITIVE_INFINITY;
            for (LakePlan lake : lakePlans) {
                double distance = lake.distance(x, z);
                if (lake.ocean()) {
                    // A dry coastal strip remains even when a bay reaches the mask limit.
                    distance = Math.max(distance, radialDistance * radialDistance / (0.82 * 0.82));
                }
                if (distance < 1.0 && distance < selectedDistance) {
                    selected = lake;
                    selectedDistance = distance;
                }
            }
            if (selected == null) return null;
            double shoreDistance = 1.0 - Math.sqrt(selectedDistance);
            if (selected.ocean()) {
                double bedNoise = valueNoise(selected.seed(), x, z, Math.max(10, Math.min(radiusX, radiusZ) / 6));
                double depth = selected.depth() * Math.pow(clamp01(shoreDistance), 0.74) * (0.78 + 0.44 * bedNoise);
                double carved = Math.min(naturalGroundY, selected.waterLevel() + 1 - depth);
                double blend = smoothstep(clamp01(shoreDistance / 0.15));
                int floor = Math.max(MIN_Y, (int) Math.round(lerp(naturalGroundY, carved, blend)));
                return new LakeSection(floor, selected.waterLevel(), floor < selected.waterLevel());
            }
            double basinFactor = smoothstep(clamp01(shoreDistance * 1.50));
            int carvedGroundY = Math.max(MIN_Y, Math.min(naturalGroundY,
                    (int) Math.round(lerp(naturalGroundY, selected.waterLevel() - selected.depth(), basinFactor))));
            return new LakeSection(carvedGroundY, selected.waterLevel(), carvedGroundY < selected.waterLevel());
        }

        int naturalSurfaceY(int x, int z) {
            double radialDistance = surfaceRadialDistance(x, z);
            if (radialDistance > 1.0) return MIN_Y;
            TerrainProfile profile = TerrainProfile.forBiome(biomeId);
            return Math.max(MIN_Y, referenceY + (int) Math.round(terrainRelief(x, z, radialDistance, profile)));
        }

        double surfaceRadialDistance(int x, int z) {
            double normalizedX = (x - centerX) / (double) radiusX;
            double normalizedZ = (z - centerZ) / (double) radiusZ;
            double angle = Math.atan2(normalizedZ, normalizedX);
            double radialDistance = Math.sqrt(normalizedX * normalizedX + normalizedZ * normalizedZ) / edgeScale(angle);
            return radialDistance + valueNoise(noiseSeed ^ 0xA24BAED4963EE407L, x, z,
                    Math.max(28, size.edgeNoiseScale() * 4)) * 0.022;
        }

        double terrainRelief(int x, int z, double radialDistance, TerrainProfile profile) {
            int broadScale = Math.max(48, (radiusX + radiusZ) / 2);
            double broad = valueNoise(noiseSeed ^ 0x9FB21C651E98DF25L, x, z, broadScale);
            double middle = valueNoise(noiseSeed ^ 0x3C6EF372FE94F82AL, x, z,
                    Math.max(28, broadScale / 2));
            double detail = valueNoise(noiseSeed ^ 0x510E527FADE682D1L, x, z,
                    Math.max(12, broadScale / 7));
            int amplitude = surfaceAmplitude();
            double waterBasinDepth = 0.0;
            if (profile.hasSurfaceWater() && profile != TerrainProfile.OCEAN) {
                double retainingMargin = Math.max(10.0, Math.min(radiusX, radiusZ) * 0.14);
                double basinEdge = 1.0 - retainingMargin / Math.min(radiusX, radiusZ);
                double inlandFactor = smoothstep(clamp01((basinEdge - radialDistance) / 0.16));
                double basinField = valueNoise(noiseSeed ^ 0x5BE0CD19137E2179L, x, z,
                        Math.max(20, broadScale / 2)) * 0.68
                        + valueNoise(noiseSeed ^ 0xCBBB9D5DC1059ED8L, x, z,
                        Math.max(10, broadScale / 5)) * 0.32;
                double basinFactor = smoothstep(clamp01((0.30 - basinField) / 0.90));
                waterBasinDepth = profile.basinDepth() * basinFactor * inlandFactor;
            }

            boolean regionalTerrain = size.ordinal() >= IslandSize.LARGE.ordinal();
            double regionScale = Math.max(112.0, (radiusX + radiusZ) * 0.92);
            double terrainRegion = regionalTerrain
                    ? valueNoise(noiseSeed ^ 0x243F6A8885A308D3L, x, z, (int) regionScale) : 0.0;
            double terrainSubregion = regionalTerrain
                    ? valueNoise(noiseSeed ^ 0x13198A2E03707344L, x, z,
                    Math.max(64, (int) (regionScale * 0.48))) : 0.0;
            double base = switch (profile.shape()) {
                case ROLLING -> broad * amplitude * 0.72 + middle * amplitude * 0.22
                        + detail * Math.max(1.0, amplitude * 0.06)
                        + terrainRegion * amplitude * 0.20 + terrainSubregion * amplitude * 0.14;
                case MOUNTAINS -> regionalTerrain
                        ? terrainRegion * amplitude * 0.52 + terrainSubregion * amplitude * 0.33
                        + broad * amplitude * 0.15 + middle * amplitude * 0.08
                        : broad * amplitude * 0.68 + middle * amplitude * 0.25
                        + detail * Math.max(1.0, amplitude * 0.07);
                case DUNES -> broad * amplitude * 0.62 + middle * amplitude * 0.31
                        + detail * Math.max(1.0, amplitude * 0.07) + terrainRegion * amplitude * 0.12;
                case PLATEAU -> {
                    double saturation = profile == TerrainProfile.BADLANDS
                            ? Math.tanh(broad * 2.6) * 0.82 : Math.tanh(broad * 1.4) * 0.58;
                    double broadPlateau = regionalTerrain
                            ? Math.tanh(terrainRegion * 2.0) * amplitude * 0.30 : 0.0;
                    yield saturation * amplitude + middle * amplitude * 0.20 + detail * 1.2
                            + broadPlateau + terrainSubregion * amplitude * 0.14;
                }
                case WETLAND -> 2.0 + broad * Math.min(1.8, amplitude * 0.16)
                        + middle * Math.min(0.8, amplitude * 0.07) + detail * 0.25 - waterBasinDepth;
                case OCEAN -> 1.0 + broad * 4.5 + middle * 2.8 + detail * 1.2;
            };
            if (landform.style() == Landform.ROLLING) return base;
            double dx = (x - centerX) / (double) radiusX, dz = (z - centerZ) / (double) radiusZ;
            double u = dx * landform.cos() + dz * landform.sin();
            double v = dz * landform.cos() - dx * landform.sin();
            double axis = v - landform.offset() + u * u * 0.23 + middle * 0.16;
            double crown = smoothstep(clamp01((1 - radialDistance) / 0.42));
            double rib = smoothstep(clamp01(1 - Math.abs(axis) / 0.61));
            double shape = switch (landform.style()) {
                case RIDGE -> (1.12 * rib - 0.28 + 0.36 * middle) * crown;
                case PLATEAU -> {
                    double shoulder = 0.35 + broad * 0.44 + u * 0.28 - Math.abs(axis) * 0.64;
                    double shelf = smoothstep(clamp01((shoulder - 0.10) / 0.32));
                    yield (0.96 * shelf - 0.20 + 0.19 * middle) * crown;
                }
                case VALLEY -> {
                    double stream = smoothstep(clamp01(1 - Math.abs(axis) / 0.41));
                    yield (0.41 - 1.08 * stream + 0.36 * broad) * crown;
                }
                case PEAK -> {
                    double first = clamp01(1 - Math.hypot(u + 0.28, axis + 0.11) / 0.68);
                    double second = clamp01(1 - Math.hypot(u - 0.35, axis - 0.21) / 0.54);
                    yield (1.55 * Math.max(first, second * 0.78) + 0.28 * rib - 0.18 + middle * 0.30) * crown;
                }
                default -> 0;
            };
            return Math.clamp(base * 0.47 + shape * amplitude
                    + detail * Math.min(3, amplitude * 0.10), -amplitude * 1.32, amplitude * 1.32);
        }

        double edgeRadius(double angle) {
            double x = Math.cos(angle) / radiusX;
            double z = Math.sin(angle) / radiusZ;
            return edgeScale(angle) / Math.sqrt(x * x + z * z);
        }

        double edgeScale(double angle) {
            double phase = unitDouble(coordinateHash(noiseSeed ^ 0xA24BAED4963EE407L, 0x31, 0x73)) * Math.PI * 2.0;
            int shape = (int) Long.remainderUnsigned(coordinateHash(noiseSeed, 0x8B, 0xE1), 5);
            double threeLobes = Math.sin(angle * 3.0 + phase) * 0.105;
            double fiveLobes = Math.sin(angle * 5.0 - phase * 0.73) * 0.045;
            double twoCaps = Math.sin(angle * 2.0 + phase * 1.27) * 0.065;
            if (!starter && size.ordinal() >= IslandSize.MEDIUM.ordinal()) {
                double first = Math.cos(angle - phase);
                double secondary = Math.cos(angle * 2.0 + phase * 0.73);
                return Math.clamp(switch (shape) {
                    case 0 -> 1.0 + 0.15 * secondary + threeLobes * 0.31;
                    case 1 -> 0.96 + threeLobes * 1.76 + fiveLobes * 1.35;
                    case 2 -> 0.94 + 0.21 * first + twoCaps * 1.05 + fiveLobes * 0.77;
                    case 3 -> 1.02 - 0.26 * Math.pow(Math.max(0, first), 4.0) + threeLobes * 0.55;
                    default -> 0.99 + twoCaps * 2.0 + threeLobes * 0.52 + fiveLobes;
                }, 0.68, 1.245);
            }
            return switch (shape) {
                case 0 -> 1.0 + Math.sin(angle * 2.0 + phase) * 0.035;
                case 1 -> 1.0 + threeLobes + fiveLobes;
                case 2 -> 0.91 + 0.10 * Math.sin(angle + phase) + twoCaps + fiveLobes;
                case 3 -> 1.0 - 0.13 * Math.max(0.0, Math.cos(angle - phase)) + threeLobes * 0.45;
                default -> 1.0 + twoCaps + threeLobes * 0.55 + fiveLobes;
            };
        }

        int minimumBottomY() {
            TerrainProfile profile = TerrainProfile.forBiome(biomeId);
            int carvingAllowance = profile.hasSurfaceWater() ? (int) profile.basinDepth()
                    : lakePlans.isEmpty() ? (size.ordinal() >= IslandSize.LARGE.ordinal() ? 4 : 0) : 18;
            return Math.max(MIN_Y, referenceY - Math.max(12, (int) Math.ceil(surfaceAmplitude() * 1.36))
                    - effectiveMaximumDepth() - carvingAllowance - 2);
        }

        boolean mightReach(int x, int z, int margin) {
            return Math.abs((long) centerX - x) <= radiusX * 1.28 + margin
                    && Math.abs((long) centerZ - z) <= radiusZ * 1.28 + margin;
        }

        boolean hasStructureRoom(int x, int z, int minimumSize, int requiredInset) {
            if (size.ordinal() < minimumSize) return false;
            double normalizedX = (x - centerX) / (double) radiusX;
            double normalizedZ = (z - centerZ) / (double) radiusZ;
            double radialDistance = Math.sqrt(normalizedX * normalizedX + normalizedZ * normalizedZ);
            double angle = Math.atan2(normalizedZ, normalizedX);
            radialDistance /= edgeScale(angle);
            int inset = Math.max(size.structureInset(), requiredInset);
            return (1.0 - radialDistance) * Math.min(radiusX, radiusZ) >= inset;
        }

        IslandColumn columnAt(int x, int z) {
            return columnAt(x, z, true);
        }

        IslandColumn columnAt(int x, int z, boolean includeLegacyRiver) {
            if (!mightReach(x, z, 0)) return null;
            double radialDistance = surfaceRadialDistance(x, z);
            if (radialDistance > 1.0) {
                return null;
            }

            TerrainProfile profile = TerrainProfile.forBiome(biomeId);
            boolean ocean = profile == TerrainProfile.OCEAN;
            int naturalGroundY = Math.clamp(referenceY + (int) Math.round(terrainRelief(x, z, radialDistance, profile)),
                    MIN_Y, MIN_Y + GEN_DEPTH - 1);
            if (ocean) naturalGroundY = Math.max(naturalGroundY, waterLevel + 1);
            LakeSection lake = lakeSection(x, z, naturalGroundY, radialDistance);
            int groundY = lake == null ? naturalGroundY : lake.groundY();
            int amplitude = surfaceAmplitude();
            RiverSection river = includeLegacyRiver ? riverAt(this, x, z, groundY, amplitude, profile, radialDistance) : null;
            if (river != null) groundY = Math.max(MIN_Y, groundY - river.carveDepth());

            double retainingMargin = Math.max(10.0, Math.min(radiusX, radiusZ) * 0.14);
            double basinEdge = 1.0 - retainingMargin / Math.min(radiusX, radiusZ);
            // The dry shoulder stays above the waterline even at a local terrain minimum.
            if (profile.hasSurfaceWater() && !ocean) {
                double bank = smoothstep(clamp01((radialDistance - (basinEdge - 0.15)) / 0.15));
                groundY = Math.max(groundY, (int) Math.round(lerp(waterLevel - profile.basinDepth(), waterLevel + 2, bank)));
            }
            boolean insideRetainedWater = !ocean && profile.hasSurfaceWater() && radialDistance < basinEdge;
            int waterTopY = groundY;
            if (insideRetainedWater && groundY < waterLevel) waterTopY = waterLevel;
            if (lake != null && lake.filled()) waterTopY = lake.waterLevel();
            if (river != null && river.insideChannel() && groundY < river.waterLevel()) {
                waterTopY = Math.max(waterTopY, river.waterLevel());
            }

            int coneLimit = effectiveMaximumDepth();
            int undersideStyle = (int) Long.remainderUnsigned(coordinateHash(noiseSeed, 0xC0AE, 0x5A17), 5);
            double inland = clamp01(1 - radialDistance);
            double field = valueNoise(noiseSeed ^ 0xC13FA9A902A6328FL, x, z,
                    Math.max(size.coneNoiseScale(), Math.min(radiusX, radiusZ) / 5));
            double thickness;
            if (starter || size.ordinal() < IslandSize.MEDIUM.ordinal()) {
                thickness = Math.pow(inland, 0.82) * 0.88;
            } else {
                double nx = (x - centerX) / (double) radiusX, nz = (z - centerZ) / (double) radiusZ;
                double lateral = nx * landform.cos() + nz * landform.sin();
                thickness = switch (undersideStyle) {
                    case 0 -> smoothstep(clamp01(inland * 2.8)) * (0.46 + 0.19 * field);
                    case 1 -> Math.pow(inland, 1.38) * (0.89 + 0.18 * lateral);
                    case 2 -> Math.sqrt(inland) * (0.42 + 0.26 * Math.abs(lateral) + 0.18 * field);
                    case 3 -> smoothstep(clamp01(inland * 2.0)) * (0.64 + 0.25 * lateral);
                    default -> Math.pow(inland, 0.82) * (0.88 + 0.24 * field);
                };
                thickness += smoothstep(clamp01(inland * 3)) * (groundY - referenceY) / coneLimit * 0.60;
            }
            int depth = (int) Math.round(2 + (coneLimit - 2.0) * thickness
                    + field * Math.min(4, coneLimit * 0.07));
            depth = Math.max(0, Math.min(Math.min(coneLimit, groundY - MIN_Y), depth));

            return new IslandColumn(waterTopY, groundY, groundY - depth, this,
                    river != null && river.insideChannel() && waterTopY > groundY);
        }
    }

    static RiverSection riverAt(Island island, int x, int z, int groundY, int amplitude,
                                        TerrainProfile profile, double radialDistance) {
        if (island.size().ordinal() < IslandSize.LARGE.ordinal() || profile.hasSurfaceWater()) return null;
        if (radialDistance >= 0.87) return null;
        for (var lake : island.lakePlans()) {
            if (lake.distance(x, z) < 1.65) return null;
        }
        int chance = switch (island.size()) {
            case LARGE -> 42;
            case IMMENSE -> 56;
            case GIGANTIC -> 66;
            default -> 0;
        };
        if (Long.remainderUnsigned(coordinateHash(island.noiseSeed() ^ 0x3F84D5B5B5470917L, 0xA9, 0x67), 100) >= chance) {
            return null;
        }

        double flowAngle = unitDouble(coordinateHash(island.noiseSeed(), 0xE5, 0xB3)) * Math.PI * 2.0;
        double localX = (x - island.centerX()) / (double) island.radiusX();
        double localZ = (z - island.centerZ()) / (double) island.radiusZ();
        double along = localX * Math.cos(flowAngle) + localZ * Math.sin(flowAngle);
        if (Math.abs(along) > 0.985) return null;
        double across = -localX * Math.sin(flowAngle) + localZ * Math.cos(flowAngle);
        double phase = unitDouble(coordinateHash(island.noiseSeed() ^ 0x5BE0CD19137E2179L, 0xD1, 0x42)) * Math.PI * 2.0;
        double centerline = Math.sin(along * 3.7 + phase) * 0.16
                + Math.sin(along * 7.1 - phase * 0.61) * 0.045;
        double distance = Math.abs(across - centerline) * Math.min(island.radiusX(), island.radiusZ());
        double channelWidth = Math.max(3.0, Math.min(11.0, Math.min(island.radiusX(), island.radiusZ()) * 0.036));
        double bankWidth = channelWidth * 2.7;
        double bank = smoothstep(clamp01((bankWidth - distance) / (bankWidth - channelWidth)))
                * smoothstep(clamp01((0.87 - radialDistance) / 0.10));
        if (bank <= 0.0) return null;

        int drop = Math.max(5, Math.min(16, (int) Math.round(amplitude * 0.55)));
        int flowSurface = island.referenceY() - (int) Math.round(along * drop * 0.5) - 1;
        int riverLevel = Math.min(flowSurface, groundY - 1);
        int bedY = riverLevel - 2;
        int carveDepth = (int) Math.round(Math.max(0, groundY - bedY) * bank);
        boolean insideChannel = distance <= channelWidth && radialDistance < 0.77;
        // Mark river outlets at the cliff edge so a later release can add cascades here.
        boolean reachesCliff = insideChannel && radialDistance >= 0.91;
        return new RiverSection(carveDepth, riverLevel, insideChannel, reachesCliff);
    }

    sealed interface IslandBiomeProfile permits SurfaceBiomeProfile, UndergroundBiomeProfile {
        TerrainProfile terrain();
    }

    record SurfaceBiomeProfile(TerrainProfile terrain) implements IslandBiomeProfile {}
    record UndergroundBiomeProfile(TerrainProfile terrain) implements IslandBiomeProfile {}

    static IslandBiomeProfile islandBiomeProfile(Identifier biome) {
        TerrainProfile terrain = TerrainProfile.forBiome(biome);
        if (biome.equals(LUSH_CAVES_ID) || biome.equals(DRIPSTONE_CAVES_ID) || biome.equals(DEEP_DARK_ID)) {
            return new UndergroundBiomeProfile(terrain);
        }
        return new SurfaceBiomeProfile(terrain);
    }

    enum TerrainShape { ROLLING, MOUNTAINS, DUNES, PLATEAU, WETLAND, OCEAN }

    enum TerrainProfile {
        PLAINS(8, TerrainShape.ROLLING, false),
        FOREST(12, TerrainShape.ROLLING, false),
        TAIGA(18, TerrainShape.MOUNTAINS, false),
        MEADOW(22, TerrainShape.MOUNTAINS, false),
        SAVANNA(14, TerrainShape.PLATEAU, false),
        DESERT(10, TerrainShape.DUNES, false),
        BADLANDS(22, TerrainShape.PLATEAU, false),
        JUNGLE(20, TerrainShape.MOUNTAINS, false),
        SWAMP(6, TerrainShape.WETLAND, true),
        MANGROVE(8, TerrainShape.WETLAND, true),
        SNOWY(15, TerrainShape.MOUNTAINS, false),
        PEAKS(42, TerrainShape.MOUNTAINS, false),
        OCEAN(7, TerrainShape.OCEAN, true),
        LUSH_CAVES(18, TerrainShape.ROLLING, false),
        DRIPSTONE_CAVES(15, TerrainShape.MOUNTAINS, false),
        DEEP_DARK(10, TerrainShape.PLATEAU, false);

        final int amplitude;
        final TerrainShape shape;
        final boolean surfaceWater;

        TerrainProfile(int amplitude, TerrainShape shape, boolean surfaceWater) {
            this.amplitude = amplitude;
            this.shape = shape;
            this.surfaceWater = surfaceWater;
        }

        int amplitude() { return amplitude; }
        TerrainShape shape() { return shape; }
        boolean hasSurfaceWater() { return surfaceWater; }
        double basinDepth() {
            return switch (this) {
                case SWAMP -> 8.0;
                case MANGROVE -> 10.0;
                case OCEAN -> 26.0;
                default -> 0.0;
            };
        }
        int waterOffset() {
            return switch (this) {
                case SWAMP -> 1;
                case MANGROVE -> 2;
                case OCEAN -> 4;
                default -> 0;
            };
        }

        static TerrainProfile forBiome(Identifier biome) {
            switch(biome.getPath()){
                case "flower_forest","old_growth_birch_forest","pale_garden":return FOREST;
                case "old_growth_pine_taiga","old_growth_spruce_taiga":return TAIGA;
                case "ice_spikes":return SNOWY; case "savanna_plateau":return SAVANNA;
                case "bamboo_jungle":return JUNGLE; case "wooded_badlands","eroded_badlands":return BADLANDS;
            }
            if (biome.equals(LUSH_CAVES_ID)) return LUSH_CAVES;
            if (biome.equals(DRIPSTONE_CAVES_ID)) return DRIPSTONE_CAVES;
            if (biome.equals(DEEP_DARK_ID)) return DEEP_DARK;
            if (biome.equals(DESERT_ID)) return DESERT;
            if (biome.equals(BADLANDS_ID)) return BADLANDS;
            if (biome.equals(SWAMP_ID)) return SWAMP;
            if (biome.equals(MANGROVE_SWAMP_ID)) return MANGROVE;
            if (biome.equals(TAIGA_ID) || biome.equals(SNOWY_TAIGA_ID)) return TAIGA;
            if (biome.equals(MEADOW_ID) || biome.equals(CHERRY_GROVE_ID)) return MEADOW;
            if (biome.equals(GROVE_ID)) return TAIGA;
            if (biome.equals(SNOWY_SLOPES_ID) || biome.equals(JAGGED_PEAKS_ID)
                    || biome.equals(FROZEN_PEAKS_ID) || biome.equals(STONY_PEAKS_ID)) return PEAKS;
            if (biome.equals(WINDSWEPT_HILLS_ID) || biome.equals(WINDSWEPT_FOREST_ID)
                    || biome.equals(WINDSWEPT_GRAVELLY_HILLS_ID) || biome.equals(WINDSWEPT_SAVANNA_ID)) return MEADOW;
            if (biome.equals(OCEAN_ID) || biome.equals(DEEP_OCEAN_ID) || biome.equals(COLD_OCEAN_ID)
                    || biome.equals(DEEP_COLD_OCEAN_ID) || biome.equals(FROZEN_OCEAN_ID)
                    || biome.equals(DEEP_FROZEN_OCEAN_ID) || biome.equals(LUKEWARM_OCEAN_ID)
                    || biome.equals(DEEP_LUKEWARM_OCEAN_ID) || biome.equals(WARM_OCEAN_ID)) return OCEAN;
            if (biome.equals(SAVANNA_ID)) return SAVANNA;
            if (biome.equals(JUNGLE_ID) || biome.equals(SPARSE_JUNGLE_ID)) return JUNGLE;
            if (biome.equals(SNOWY_PLAINS_ID)) return SNOWY;
            if (biome.equals(FOREST_ID) || biome.equals(BIRCH_FOREST_ID) || biome.equals(DARK_FOREST_ID) || biome.equals(DAPPLED_FOREST_ID)) return FOREST;
            return PLAINS;
        }
    }

    enum IslandSize {
        MICRO(600, 2, 4, 2, 5, 1, 0, 12, 7, 8, MICRO_BIOMES),
        MINIATURE(560, 6, 10, 8, 15, 2, 0, 12, 7, 8, MINIATURE_BIOMES),
        SMALL(300, 16, 28, 16, 28, 4, 0, 12, 7, 8, SMALL_BIOMES),
        MEDIUM(180, 29, 48, 28, 48, 8, 0, 12, 7, 8, MEDIUM_BIOMES),
        LARGE(80, 56, 72, 88, 104, 22, 40, 12, 7, 8, LARGE_BIOMES),
        IMMENSE(32, 80, 144, 108, 124, 36, 56, 12, 7, 8, LARGE_BIOMES),
        GIGANTIC(8, 160, 256, 124, 150, 56, 72, 40, 24, 24, LARGE_BIOMES);

        final int weight;
        final int minimumRadius;
        final int maximumRadius;
        final int minimumDepth;
        final int maximumDepth;
        final int minimumGap;
        final int structureInset;
        final int surfaceNoiseScale;
        final int edgeNoiseScale;
        final int coneNoiseScale;
        final List<Identifier> biomes;

        IslandSize(int weight, int minimumRadius, int maximumRadius, int minimumDepth, int maximumDepth,
                   int minimumGap, int structureInset, int surfaceNoiseScale, int edgeNoiseScale,
                   int coneNoiseScale, List<Identifier> biomes) {
            this.weight = weight;
            this.minimumRadius = minimumRadius;
            this.maximumRadius = maximumRadius;
            this.minimumDepth = minimumDepth;
            this.maximumDepth = maximumDepth;
            this.minimumGap = minimumGap;
            this.structureInset = structureInset;
            this.surfaceNoiseScale = surfaceNoiseScale;
            this.edgeNoiseScale = edgeNoiseScale;
            this.coneNoiseScale = coneNoiseScale;
            this.biomes = biomes;
        }

        int minimumRadius() {
            return minimumRadius;
        }

        int weight() {
            return weight;
        }

        int maximumRadius() {
            return maximumRadius;
        }

        int minimumDepth() {
            return minimumDepth;
        }

        int maximumDepth() {
            return maximumDepth;
        }

        int minimumGap() {
            return minimumGap;
        }

        int structureInset() {
            return structureInset;
        }

        int surfaceNoiseScale() {
            return surfaceNoiseScale;
        }

        int edgeNoiseScale() {
            return edgeNoiseScale;
        }

        int coneNoiseScale() {
            return coneNoiseScale;
        }

        int minimumSurfaceY() {
            return switch (this) {
                case MICRO -> 48;
                case MINIATURE -> 44;
                case SMALL -> 40;
                case MEDIUM -> 28;
                case LARGE -> 16;
                case IMMENSE -> 0;
                case GIGANTIC -> -12;
            };
        }

        int maximumSurfaceY() {
            return switch (this) {
                case MICRO -> 104;
                case MINIATURE -> 116;
                case SMALL -> 124;
                case MEDIUM -> 140;
                case LARGE -> 156;
                case IMMENSE -> 172;
                case GIGANTIC -> 188;
            };
        }

        static IslandSize clusterSize(long hash) {
            int roll = (int) Long.remainderUnsigned(hash, 100);
            if (roll < 45) return MICRO;
            if (roll < 90) return MINIATURE;
            return SMALL;
        }

        static IslandSize clusterAnchorSize(long hash) {
            return Long.remainderUnsigned(hash, 100) < 68 ? MEDIUM : LARGE;
        }

        static IslandSize backgroundSize(long hash) {
            int roll = (int) Long.remainderUnsigned(hash, 100);
            if (roll < 58) return MICRO;
            if (roll < 90) return MINIATURE;
            return SMALL;
        }

        Identifier biomeFromHash(long hash) {
            var base=biomes.get((int) Long.remainderUnsigned(hash, biomes.size()));
            if(ordinal()<SMALL.ordinal() || Long.remainderUnsigned(hash>>>13,9)!=0)return base;
            String alt=switch(base.getPath()){
                case "plains" -> "sunflower_plains"; case "forest" -> "flower_forest";
                case "birch_forest" -> "old_growth_birch_forest"; case "dark_forest" -> "pale_garden";
                case "taiga" -> (hash&256)==0?"old_growth_pine_taiga":"old_growth_spruce_taiga";
                case "jungle" -> "bamboo_jungle"; case "savanna" -> "savanna_plateau";
                case "snowy_plains" -> "ice_spikes"; case "badlands" -> (hash&256)==0?"wooded_badlands":"eroded_badlands";
                case "ocean" -> "mushroom_fields"; default -> null;
            };
            return alt==null?base:Identifier.withDefaultNamespace(alt);
        }

        Identifier undergroundBiomeFromHash(long hash, int referenceY) {
            if (ordinal() >= SMALL.ordinal() && referenceY <= -28
                    && Long.remainderUnsigned(hash >>> 17, 5) == 0) {
                return DEEP_DARK_ID;
            }
            return UNDERGROUND_BIOMES.get((int) Long.remainderUnsigned(hash >>> 5, UNDERGROUND_BIOMES.size()));
        }

        static IslandSize companionSize(long hash) {
            int roll = (int) Long.remainderUnsigned(hash, 100);
            if (roll < 40) return MICRO;
            if (roll < 75) return MINIATURE;
            if (roll < 95) return SMALL;
            return MEDIUM;
        }

        static IslandSize verticalSatelliteSize(long hash) {
            int roll = (int) Long.remainderUnsigned(hash >>> 9, 100);
            if (roll < 40) return MICRO;
            if (roll < 78) return MINIATURE;
            if (roll < 98) return SMALL;
            return MEDIUM;
        }

        static IslandSize fromHash(long hash) {
            int totalWeight = 0;
            for (IslandSize size : values()) totalWeight += size.weight;
            int roll = (int) Long.remainderUnsigned(hash, totalWeight);
            for (IslandSize size : values()) {
                if (roll < size.weight) return size;
                roll -= size.weight;
            }
            throw new IllegalStateException("Island size weights must have a positive total");
        }
    }

    record IslandColumn(int topY, int groundY, int bottomY, Island island, boolean riverWater,boolean beach) {
        IslandColumn(int top,int ground,int bottom,Island host,boolean river){this(top,ground,bottom,host,river,false);}
    }

    record RiverSection(int carveDepth, int waterLevel, boolean insideChannel, boolean reachesCliff) {
    }

}
