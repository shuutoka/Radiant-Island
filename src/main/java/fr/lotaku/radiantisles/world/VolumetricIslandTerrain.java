package fr.lotaku.radiantisles.world;

import static fr.lotaku.radiantisles.world.IslandGeometry.*;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunction;
import net.minecraft.world.level.levelgen.densityfunction.DensitySampler;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;

/** Vanilla density intersected with a floating body. A column may contain several separate solid runs. */
final class VolumetricIslandTerrain {
    static final int GRID_XZ = 4;
    static final int GRID_Y = 8;
    static final int SOURCE_LOW = -64;
    static final int SOURCE_HIGH = 256;
    static final int SAMPLES = (SOURCE_HIGH - SOURCE_LOW) / GRID_Y + 1;
    private static final int PROFILE_LIMIT = 32_768;
    private static final int PLAN_LIMIT = 2_048;
    private static final Comparator<Island> PRIORITY = Comparator.comparingInt((Island i) -> i.size().ordinal()).reversed()
            .thenComparingLong(Island::noiseSeed).thenComparingInt(Island::centerX).thenComparingInt(Island::centerZ)
            .thenComparingInt(Island::referenceY);

    private final Cache<Island,WetAtlas> waterMaps=CacheBuilder.newBuilder().maximumWeight(16L<<20)
        .weigher((Island i,WetAtlas a)->a.depth.length).build();
    private final Cache<Island,RiverReach> rivers=CacheBuilder.newBuilder().maximumWeight(100_000)
        .weigher((Island i,RiverReach r)->Math.max(1,r.cells.size())).build();
    private final DensitySampler sampler;
    private final Cache<Long, float[]> profiles = CacheBuilder.newBuilder().maximumSize(PROFILE_LIMIT).recordStats().build();
    private final Cache<Island, Plan> plans = CacheBuilder.newBuilder().maximumSize(PLAN_LIMIT).build();

    VolumetricIslandTerrain(RandomState randomState, DensityFunction density) {
        sampler = randomState.getSampler(density);
    }

    static boolean appliesTo(Island island) {
        return !island.starter() && switch (TerrainProfile.forBiome(island.biomeId())) {
            case LUSH_CAVES, DRIPSTONE_CAVES, DEEP_DARK -> false;
            default -> true;
        };
    }

    Site newSite(List<Island> islands, int chunkStartX, int chunkStartZ) {
        return new Site(islands, new ChunkLattice(chunkStartX, chunkStartZ));
    }

    Site newPointSite(List<Island> islands) {
        return new Site(islands, null);
    }

    final class Site {
        private final List<Island> fixed;
        private final List<Island> experimental;
        private final ChunkLattice lattice;

        private Site(List<Island> islands, ChunkLattice lattice) {
            fixed = islands.stream().filter(i -> !appliesTo(i)).toList();
            experimental = islands.stream().filter(VolumetricIslandTerrain::appliesTo).sorted(PRIORITY).toList();
            this.lattice = lattice;
        }

        List<IslandColumn> columns(int x, int z) {
            var result = new ArrayList<IslandColumn>(2);
            for (var island : fixed) {
                var old = island.columnAt(x, z);
                if (old != null) result.add(old);
            }
            Profile field = null;
            for (var island : experimental) {
                if (!island.mightReach(x, z, 0)) continue;
                Plan plan = IslandField.memo(plans, island, () -> makePlan(island));
                var section = plan.envelope().at(x, z);
                if (section == null) continue;
                if (field == null) field = profile(x, z, lattice);
                // All earlier islands are already resolved. Own separated runs do
                // not fight with each other. Nothing depends on neighbor chunks.
                int blockers = result.size();
                addSolidRuns(plan.offsetX==0 && plan.offsetZ==0 ? field : profile(x+plan.offsetX,z+plan.offsetZ,null), plan, section, island, result, blockers);
                if (result.size() > blockers && plan.water != null) {
                    var c = result.getLast();
                    var wet = plan.water.kind==IslandWaters.Kind.RIVER ? river(island,plan).shape(x,z,c) : plan.water.kind!=IslandWaters.Kind.LAKE ?
                        IslandField.memo(waterMaps,island,()->new WetAtlas(island,plan.water,(a,b)->{
                            var sec=plan.envelope.at(a,b);
                            if(sec==null)return null;
                            var runs=new ArrayList<IslandColumn>(2);
                            addSolidRuns(profile(a,b,null),plan,sec,island,runs,0);
                            return runs.isEmpty()?null:runs.getLast();
                        })).shape(x,z,c) : plan.water.shape(x,z,c,section);
                    if (wet != c && !reserved(wet.topY(), result, blockers)
                            && !reserved(wet.groundY(), result, blockers)) result.set(result.size()-1,wet);
                }
            }
            return List.copyOf(result);
        }
    }

    java.util.function.BiFunction<Integer,Integer,List<Island>> neighbors=(x,z)->List.of();
    RiverReach river(Island i,Plan p){
        return IslandField.memo(rivers,i,()->RiverReach.plan(i,(x,z)->{
            var c=natural(i,p,x,z);
            if(c==null)return null;
            // Another island may truncate this rock run in the final column. Keep
            // both the shoreline and its supporting ring out of shared reservations.
            for(var other:neighbors.apply(x,z)){
                if(other.equals(i)||!other.mightReach(x,z,0))continue;
                if(other.minimumBottomY()-IslandField.STACK_CLEARANCE<=c.groundY()+4
                    && other.maximumSurfaceY()+IslandField.STACK_CLEARANCE>=c.groundY()-12)return null;
            }
            return c;
        },(x,z)->p.envelope.at(x,z)==null && neighbors.apply(x,z).stream()
                .noneMatch(other->!other.equals(i)&&other.mightReach(x,z,3))));
    }
    IslandColumn natural(Island i,Plan p,int x,int z){
        if(!i.mightReach(x,z,0))return null;
        var section=p.envelope.at(x,z);
        if(section==null)return null;
        var runs=new ArrayList<IslandColumn>(2);
        addSolidRuns(profile(x+p.offsetX,z+p.offsetZ,null),p,section,i,runs,0);
        return runs.isEmpty()?null:runs.getLast();
    }
    Plan islandPlan(Island i){return IslandField.memo(plans,i,()->makePlan(i));}

    private Plan makePlan(Island island) {
        int ox=0,oz=0;
        // For a mountain biome choose a flank from actual Overworld density, never a radial peak function.
        if (TerrainProfile.forBiome(island.biomeId()) == TerrainProfile.PEAKS) {
            double best=Double.NEGATIVE_INFINITY;
            for(int n=0;n<16;n++) {
                long h=coordinateHash(island.noiseSeed(),817,n);
                int dx=n==0 ? 0 : randomInRange(h,-768,768)*4;
                int dz=n==0 ? 0 : randomInRange(coordinateHash(h,73,91),-768,768)*4;
                int x=island.centerX()+dx,z=island.centerZ()+dz;
                int r=Math.max(8,Math.min(island.radiusX(),island.radiusZ())*2/3);
                double west=sourceSurface(x-r,z),east=sourceSurface(x+r,z);
                double north=sourceSurface(x,z-r),south=sourceSurface(x,z+r);
                double score=.40*Math.max(Math.max(west,east),Math.max(north,south))
                    +Math.hypot(west-east,north-south);
                if(score>best){best=score;ox=dx;oz=dz;}
            }
        }
        double[] samples = new double[9];
        int i = 0;
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            samples[i++] = profile(island.centerX() + ox + dx * (island.radiusX() / 2),
                    island.centerZ() + oz + dz * (island.radiusZ() / 2), null).highestSurface();
        }
        Arrays.sort(samples);
        double rise = switch (island.size()) {
            case MICRO -> 5; case MINIATURE -> 10; case SMALL -> 25; case MEDIUM -> 49;
            case LARGE -> 79;
            case IMMENSE -> 113;
            case GIGANTIC -> 148;
            default -> throw new IllegalStateException("Unexpected volumetric size " + island.size());
        };
        return new Plan(new IslandVolumeEnvelope(island), IslandWaters.plan(island), ox, oz, samples[4], island.referenceY(),
                Math.clamp(MIN_Y + GEN_DEPTH - 8 - island.referenceY(), 1, rise),
                Math.clamp(island.referenceY() - MIN_Y - 1, 1, rise));
    }

    record Plan(IslandVolumeEnvelope envelope, IslandWaters water, int offsetX, int offsetZ, double anchor, int datum, double rise, double fall) {
        double worldY(double sourceY) {
            double diff = sourceY - anchor;
            double range = diff >= 0 ? rise : fall;
            double distance = Math.abs(diff);
            if (water != null && water.kind == IslandWaters.Kind.SEA) distance = 6 * Math.tanh(distance / 32);
            if (water != null && water.kind == IslandWaters.Kind.MARSH) distance = 8 * Math.tanh(distance / 18);
            double bend = range * 0.65;
            if (distance > bend) {
                double room = range - bend;
                double excess = distance - bend;
                distance = bend + room * excess / (room + excess);
            }
            return datum + Math.copySign(distance, diff);
        }
    }

    private void addSolidRuns(Profile p, Plan plan, IslandVolumeEnvelope.Section section,
                              Island island, List<IslandColumn> out, int blockers) {
        float old = p.at(0);
        double start = old > 0 ? SOURCE_LOW : Double.NaN;
        for (int i = 1; i < SAMPLES; i++) {
            float value = p.at(i);
            if ((old > 0) != (value > 0)) {
                double crossing = SOURCE_LOW + GRID_Y * (i - 1 + old / (double) (old - value));
                if (value > 0) start = crossing;
                else {
                    appendBand(start, crossing, plan, section, island, out, blockers);
                    start = Double.NaN;
                }
            }
            old = value;
        }
        if (!Double.isNaN(start)) appendBand(start, SOURCE_HIGH, plan, section, island, out, blockers);
    }

    private static void appendBand(double lo, double hi, Plan plan, IslandVolumeEnvelope.Section section,
                                   Island island, List<IslandColumn> out, int blockers) {
        int bottom = lo == SOURCE_LOW ? section.floor() : Math.max(section.floor(), (int) Math.floor(plan.worldY(lo)) + 1);
        int top = Math.min(MIN_Y + GEN_DEPTH - 1, (int) Math.ceil(plan.worldY(hi)) - 1);
        int first = bottom;
        for (int y = bottom; y <= top; y++) {
            if (section.containsY(y) && !reserved(y, out, blockers)) continue;
            if (y > first) appendRun(first, y - 1, island, out, blockers);
            first = y + 1;
        }
        if (first <= top) appendRun(first, top, island, out, blockers);
    }

    private static void appendRun(int bottom, int top, Island island, List<IslandColumn> out, int blockers) {
        // A zero of the density at an exact node can separate two positive
        // intervals without leaving an empty block after translating Y.
        if (out.size() > blockers && out.getLast().topY() + 1 == bottom) {
            bottom = out.removeLast().bottomY();
        }
        out.add(new IslandColumn(top, top, bottom, island, false));
    }

    private static boolean reserved(int y, List<IslandColumn> columns, int count) {
        for (int i = 0; i < count; i++) {
            var c = columns.get(i);
            if (y >= c.bottomY() - IslandField.STACK_CLEARANCE && y <= c.topY() + IslandField.STACK_CLEARANCE) return true;
        }
        return false;
    }

    double sourceSurface(int x, int z) {
        return profile(x, z, null).highestSurface();
    }

    double localDatum(Island island) {
        return IslandField.memo(plans, island, () -> makePlan(island)).anchor();
    }

    long computedProfiles() {
        return profiles.stats().loadCount();
    }

    String cacheSummary() {
        return "volume profiles %,d/%,d; plans %,d/%,d; evaluated %,d lattice columns"
                .formatted(profiles.size(), PROFILE_LIMIT, plans.size(), PLAN_LIMIT, computedProfiles());
    }

    private Profile profile(int x, int z, ChunkLattice lattice) {
        int gx = Math.floorDiv(x, GRID_XZ), gz = Math.floorDiv(z, GRID_XZ);
        int dx = Math.floorMod(x, GRID_XZ), dz = Math.floorMod(z, GRID_XZ);
        float[] a = grid(gx, gz, lattice);
        float[] b = dx == 0 ? a : grid(gx+1, gz, lattice);
        float[] c = dz == 0 ? a : grid(gx, gz+1, lattice);
        float[] d = dx == 0 ? c : dz == 0 ? b : grid(gx+1, gz+1, lattice);
        return new Profile(a, b, c, d, dx / (float) GRID_XZ, dz / (float) GRID_XZ);
    }

    private float[] grid(int gx, int gz, ChunkLattice lattice) {
        return lattice == null ? grid(gx, gz) : lattice.get(gx, gz);
    }

    private float[] grid(int gx, int gz) {
        long key = ((long) gx << 32) | (gz & 0xFFFFFFFFL);
        return IslandField.memo(profiles, key, () -> {
            var samples = new float[SAMPLES];
            var context = SamplerContext.builder().enableCaches().build();
            for (int i = 0; i < samples.length; i++) {
                samples[i] = sampler.sampleValue(context, gx * GRID_XZ, SOURCE_LOW + i * GRID_Y, gz * GRID_XZ);
            }
            return samples;
        });
    }

    private record Profile(float[] a, float[] b, float[] c, float[] d, float dx, float dz) {
        float at(int i) {
            float north = a[i] + (b[i] - a[i]) * dx;
            float south = c[i] + (d[i] - c[i]) * dx;
            return north + (south - north) * dz;
        }

        double highestSurface() {
            float above = at(SAMPLES - 1);
            for (int i = SAMPLES - 2; i >= 0; i--) {
                float value = at(i);
                if (value > 0) return SOURCE_LOW + GRID_Y * (i + value / (double) (value - Math.min(above, 0)));
                above = value;
            }
            return SOURCE_LOW;
        }
    }

    private final class ChunkLattice {
        private final int gx, gz;
        private final float[][] data = new float[25][];

        ChunkLattice(int chunkStartX, int chunkStartZ) {
            gx = Math.floorDiv(chunkStartX, GRID_XZ);
            gz = Math.floorDiv(chunkStartZ, GRID_XZ);
        }

        float[] get(int x, int z) {
            int k = (x - gx) * 5 + z - gz;
            if (data[k] == null) data[k] = grid(x, z);
            return data[k];
        }
    }
}
