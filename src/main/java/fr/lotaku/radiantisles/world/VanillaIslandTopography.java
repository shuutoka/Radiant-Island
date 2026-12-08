package fr.lotaku.radiantisles.world;

import static fr.lotaku.radiantisles.world.IslandGeometry.*;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunction;
import net.minecraft.world.level.levelgen.densityfunction.DensitySampler;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;

/** Reuses the Overworld terrain density, before caves, in the experimental preset. */
final class VanillaIslandTopography {
    // Same spacing as the Overworld density grid in 26.3. We reconstruct the
    // height between the lattice points, not Minecraft's full 3D block field.
    private static final int GRID = 4;
    private static final int STEP_Y = 8;
    private static final int MAX_SAMPLE_Y = 256; // The supplied density's top slide is strictly negative here.
    private static final int MIN_SAMPLE_Y = -64;
    private static final long HEIGHT_LIMIT = 65_536;
    private static final long ANCHOR_LIMIT = 2_048;
    private final DensitySampler density;
    private final Cache<Long, Float> heights = CacheBuilder.newBuilder().maximumSize(HEIGHT_LIMIT).recordStats().build();
    private final Cache<Island, Float> anchors = CacheBuilder.newBuilder().maximumSize(ANCHOR_LIMIT).build();

    VanillaIslandTopography(RandomState state, DensityFunction terrainDensity) {
        this.density = state.getSampler(terrainDensity);
    }

    static boolean appliesTo(Island island) {
        return !island.starter() && island.size().ordinal() >= IslandSize.MEDIUM.ordinal()
                && switch (TerrainProfile.forBiome(island.biomeId())) {
                    case OCEAN, SWAMP, MANGROVE, LUSH_CAVES, DRIPSTONE_CAVES, DEEP_DARK -> false;
                    default -> true;
                };
    }

    List<IslandColumn> adaptColumns(int x, int z, List<IslandColumn> baseline) {
        return adaptColumns(x, z, baseline, null);
    }

    List<IslandColumn> adaptColumns(int x, int z, List<IslandColumn> baseline, ChunkSamples heightsInChunk) {
        List<IslandColumn> adjusted = null;
        for (int i = 0; i < baseline.size(); i++) {
            var old = baseline.get(i);
            if (!appliesTo(old.island())) continue;
            var replacement = adapt(x, z, old, baseline, heightsInChunk);
            if (replacement.equals(old)) continue;
            if (adjusted == null) adjusted = new ArrayList<>(baseline);
            adjusted.set(i, replacement);
        }
        return adjusted == null ? baseline : adjusted;
    }

    private IslandColumn adapt(int x, int z, IslandColumn old, List<IslandColumn> layers, ChunkSamples heightsInChunk) {
        Island island = old.island();
        double weight = lakeMargin(island, x, z);
        if (weight == 0) {
            // Inside a lake's protective margin the original lake (including its
            // floor and bank) takes precedence. Remove the legacy river if it was
            // in the outer part of that margin.
            if (!old.riverWater() && island.lakePlans().stream().anyMatch(lake -> lake.distance(x, z) < 1.65)) return old;
        }
        int maxY = MIN_Y + GEN_DEPTH - 1;
        for (var layer : layers) {
            if (layer.bottomY() > old.topY()) {
                maxY = Math.min(maxY, Math.max(old.topY(), layer.bottomY() - IslandField.STACK_CLEARANCE - 1));
            }
        }
        // The underside stays fixed in this prototype, so a change to the top
        // cannot encroach on the lower island or on its clearance.
        int minimumSoil = Math.min(3, old.groundY() - old.bottomY());
        int minY = old.bottomY() + minimumSoil;
        double ground;
        if (weight == 0) {
            ground = island.columnAt(x, z, false).groundY();
        } else {
            float source = heightsInChunk == null ? rawHeight(x, z) : rawHeight(x, z, heightsInChunk);
            ground = island.referenceY() + localRelief(island, source);
        }
        if (weight > 0 && weight < 1.0) {
            var dry = island.columnAt(x, z, false);
            ground = lerp(dry.groundY(), ground, weight);
        }
        int y = Math.clamp((int) Math.round(ground), minY, maxY);
        return new IslandColumn(y, y, old.bottomY(), island, false);
    }

    private static double lakeMargin(Island island, int x, int z) {
        double weight = 1.0;
        for (var lake : island.lakePlans()) {
            // Preserve a whole box around each water body, including a block
            // margin outside the distance function's explicit bounding box.
            int outsideX = Math.abs(x - lake.centerX()) - lake.extentX() - 2;
            int outsideZ = Math.abs(z - lake.centerZ()) - lake.extentZ() - 2;
            weight = Math.min(weight, smoothstep(clamp01(Math.max(outsideX, outsideZ) / 8.0)));
        }
        return weight;
    }

    private double localRelief(Island island, float source) {
        float anchor = IslandField.memo(anchors, island, () -> anchorHeight(island));
        double delta = (source - anchor) * 0.90;
        int limit = switch (island.size()) {
            case MEDIUM -> 32;
            case LARGE -> 54;
            case IMMENSE -> 75;
            case GIGANTIC -> 96;
            default -> throw new IllegalArgumentException("Only islands at least medium have a terrain sample");
        };
        // Soft compression rather than a hard ceiling that would form shelves.
        return delta / Math.sqrt(1 + delta * delta / (limit * limit));
    }

    private float anchorHeight(Island island) {
        var samples = new float[9];
        int i = 0;
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            samples[i++] = rawHeight(island.centerX() + dx * (island.radiusX() / 2),
                    island.centerZ() + dz * (island.radiusZ() / 2));
        }
        Arrays.sort(samples);
        return samples[4];
    }

    float rawHeight(int x, int z) {
        return rawHeight(x, z, null);
    }

    private float rawHeight(int x, int z, ChunkSamples chunk) {
        int gx = Math.floorDiv(x, GRID), gz = Math.floorDiv(z, GRID);
        int dx = Math.floorMod(x, GRID), dz = Math.floorMod(z, GRID);
        float a = gridSample(gx, gz, chunk);
        if (dx == 0 && dz == 0) return a;
        double low = dx == 0 ? a : lerp(a, gridSample(gx + 1, gz, chunk), dx / (double) GRID);
        if (dz == 0) return (float) low;
        float b = gridSample(gx, gz + 1, chunk);
        double high = dx == 0 ? b : lerp(b, gridSample(gx + 1, gz + 1, chunk), dx / (double) GRID);
        return (float) lerp(low, high, dz / (double) GRID);
    }

    private float gridSample(int gx, int gz, ChunkSamples chunk) {
        return chunk == null ? heightAtGrid(gx, gz) : chunk.sample(gx, gz);
    }

    ChunkSamples chunkSamples(int x, int z) {
        return new ChunkSamples(Math.floorDiv(x, GRID), Math.floorDiv(z, GRID));
    }

    /** A construction-local view of at most 5 × 5 entries in the shared grid. */
    final class ChunkSamples {
        private final int firstX, firstZ;
        private final float[] values = new float[25];
        private int initialized;

        private ChunkSamples(int firstX, int firstZ) {
            this.firstX = firstX;
            this.firstZ = firstZ;
        }

        private float sample(int gx, int gz) {
            int i = (gx - firstX) * 5 + gz - firstZ;
            int bit = 1 << i;
            if ((initialized & bit) == 0) {
                values[i] = heightAtGrid(gx, gz);
                initialized |= bit;
            }
            return values[i];
        }
    }

    private float heightAtGrid(int gridX, int gridZ) {
        long key = ((long) gridX << 32) | (gridZ & 0xFFFFFFFFL);
        return IslandField.memo(heights, key, () -> sampleSurface(gridX * GRID, gridZ * GRID));
    }

    private float sampleSurface(int x, int z) {
        // Each traversal owns its cache cells. The compiled vanilla sampler is
        // shared; no mutable block/biome context crosses between threads.
        var context = SamplerContext.builder().enableCaches().build();
        float upper = density.sampleValue(context, x, MAX_SAMPLE_Y, z);
        for (int y = MAX_SAMPLE_Y - STEP_Y; y >= MIN_SAMPLE_Y; y -= STEP_Y) {
            float lower = density.sampleValue(context, x, y, z);
            if (lower > 0) return y + STEP_Y * lower / (lower - Math.min(upper, 0));
            upper = lower;
        }
        return MIN_SAMPLE_Y;
    }

    String cacheSummary() {
        var stats = heights.stats();
        return "Vanilla relief: %,d/%,d grid heights, %,d/%,d anchors; %,d samples (%.2f ms)".formatted(
                heights.size(), HEIGHT_LIMIT, anchors.size(), ANCHOR_LIMIT,
                stats.loadCount(), stats.totalLoadTime() / (double) TimeUnit.MILLISECONDS.toNanos(1));
    }
}
