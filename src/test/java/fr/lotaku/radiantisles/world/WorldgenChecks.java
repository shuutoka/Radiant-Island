package fr.lotaku.radiantisles.world;

import static fr.lotaku.radiantisles.world.IslandField.*;
import static fr.lotaku.radiantisles.world.IslandGeometry.*;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;

/** Exercise the production index without a Minecraft renderer or saved chunks. */
public final class WorldgenChecks {
    public static void main(String[] args) {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        int regions = 0, accepted = 0, lakes = 0, oceans = 0, satellites = 0;
        var sizes = new EnumMap<IslandSize, Integer>(IslandSize.class);
        var forms = new EnumMap<Landform, Integer>(Landform.class);
        var shoreTypes = new java.util.HashSet<Shore>();
        long totalCold = 0, totalWarm = 0;
        for (long seed : new long[]{0, 1, -583, 123456789, Long.MIN_VALUE}) {
            var index = new Index(seed);
            var results = new ArrayList<RegionStats>();
            long now = System.nanoTime();
            for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) results.add(index.region(x, z));
            long cold = System.nanoTime() - now;
            now = System.nanoTime();
            for (int i = 0; i < 9; i++) require(index.region(i / 3 - 1, i % 3 - 1).islands().equals(results.get(i).islands()), "warm index differs");
            long warm = System.nanoTime() - now;
            totalCold += cold;
            totalWarm += warm;
            var reversed = new Index(seed);
            var future = new ArrayList<CompletableFuture<RegionStats>>();
            for (int i = 8; i >= 0; i--) {
                int x = i / 3 - 1, z = i % 3 - 1;
                future.add(CompletableFuture.supplyAsync(() -> reversed.region(x, z)));
            }
            for (int i = 0; i < 9; i++) require(future.get(8-i).join().islands().equals(results.get(i).islands()), "parallel/reverse order differs");
            var ids = new HashSet<Long>();
            var all = results.stream().flatMap(r -> r.islands().stream()).toList();
            int regionOrdinary = results.get(4).accepted() - results.get(4).starter();
            require(regionOrdinary >= 8 && results.get(4).starter() == 1, "empty start region");
            for (var r : results) {
                regions++;
                accepted += r.accepted();
                require(r.generated() == r.accepted() + r.collisions() + r.spacing() + r.invalidY()
                        + r.duplicates() + r.parentRule() + r.other(), "diagnostics do not add up");
                require(r.duplicates() == 0, "duplicate proposals");
            }
            var spawn = IslandChunkGenerator.starterSpawnPosition(seed);
            require(index.columns(spawn.getX(), spawn.getZ()).stream().anyMatch(c -> c.island().starter()
                    && c.groundY() == spawn.getY() - 1 && c.topY() == c.groundY()), "no dry floor at spawn");
            for (Island a : all) {
                require(ids.add(a.noiseSeed()), "duplicate accepted ID");
                sizes.merge(a.size(), 1, Integer::sum);
                if (a.size().ordinal() >= IslandSize.MEDIUM.ordinal()) forms.merge(a.landform().style(), 1, Integer::sum);
                if (!a.starter()) require(!IslandSkyLayout.intersects(seed, a.centerX(), a.centerZ(),
                        (int) Math.ceil(a.radiusX()*1.28), (int) Math.ceil(a.radiusZ()*1.28)), "island occupies clear sky");
                require(index.columns(a.centerX(), a.centerZ()).stream().anyMatch(c -> c.island().equals(a)), "missing island at its center");
                int qx = Math.floorDiv(a.centerX(), 4), qz = Math.floorDiv(a.centerZ(), 4);
                var geometry = index.chunk(Math.floorDiv(qx, 4), Math.floorDiv(qz, 4));
                var center = a.columnAt(a.centerX(), a.centerZ());
                require(center.bottomY() <= center.groundY() && center.groundY() <= center.topY(), "inverted column");
                int qy = Math.floorDiv(center.topY()+2,4);
                var palette = IslandChunkGenerator.findIslandForBiomeCell(qy, geometry.quart(qx, qz));
                require(a.equals(palette), "biome above center is not assigned to its island");
                require(a.equals(IslandChunkGenerator.findIslandForBiomeCell(qy, reversed.previewQuart(qx, qz))),
                        "preview biome differs from chunk palette");
                if (a.parentSeed() != 0) {
                    satellites++;
                    var parent = all.stream().filter(p -> p.noiseSeed() == a.parentSeed()).findFirst();
                    if (parent.isPresent()) require(parent.get().centerX() != a.centerX() || parent.get().centerZ() != a.centerZ(), "vertical satellite");
                }
                for (int d = -Math.min(a.radiusX(), a.radiusZ()) / 2; d <= Math.min(a.radiusX(), a.radiusZ()) / 2; d++) {
                    var eastWest = a.columnAt(a.centerX() + d, a.centerZ());
                    var northSouth = a.columnAt(a.centerX(), a.centerZ() + d);
                    require(eastWest != null && northSouth != null, "hole on a central axis");
                    require(eastWest.bottomY() <= eastWest.groundY() && northSouth.bottomY() <= northSouth.groundY(),
                            "invalid ground interval");
                }
                for (var lake : a.lakePlans()) {
                    shoreTypes.add(lake.shore());
                    require(a.columnAt(lake.centerX(), lake.centerZ()).topY() == lake.waterLevel(), "water surface wrong");
                    for (int x = lake.centerX() - lake.extentX() - 1; x <= lake.centerX() + lake.extentX() + 1; x++) {
                        for (int z = lake.centerZ() - lake.extentZ() - 1; z <= lake.centerZ() + lake.extentZ() + 1; z++) {
                            var col = a.columnAt(x, z);
                            if (lake.ocean()) {
                                if (col == null || col.topY() == col.groundY()) continue;
                                require(col.topY() == lake.waterLevel(), "ocean not level");
                                for (var dir : net.minecraft.core.Direction.Plane.HORIZONTAL) {
                                    var neighbor = a.columnAt(x + dir.getStepX(), z + dir.getStepZ());
                                    require(neighbor != null && neighbor.topY() >= lake.waterLevel(), "ocean spills into void");
                                }
                            } else if (lake.contains(x,z)) require(col != null && col.bottomY() <= col.groundY()
                                    && (col.topY() == col.groundY() || col.topY() == lake.waterLevel()), "lake water without floor/level");
                            else if (lake.adjacent(x,z)) require(col != null && col.groundY() > lake.waterLevel(), "leak at lake rim");
                        }
                    }
                    if (lake.ocean()) oceans++; else lakes++;
                }
            }
            for (int cx = -8; cx <= 8; cx++) for (int cz = -8; cz <= 8; cz++) {
                require(reversed.mayHaveTerrain(cx, cz) == index.chunk(cx, cz).hasGround(),
                        "geometry shortcut disagrees with terrain at " + cx + "," + cz);
            }
            var clear = IslandSkyLayout.clearing(seed, -1, 0);
            for (int dx = -96; dx <= 96; dx += 16) for (int dz = -96; dz <= 96; dz += 16) {
                require(!index.mayHaveTerrain((clear.x() + dx) >> 4, (clear.z() + dz) >> 4), "occupied sky clearing");
            }
            for (int i = 0; i < all.size(); i++) for (int j = i + 1; j < all.size(); j++) {
                require(islandPairRejection(all.get(i), all.get(j)) != RejectionReason.COLLISION, "intersecting accepted volumes");
            }
            System.out.printf("Seed %d: %d ordinary near start, %d accepted in 9 regions; %.1f ms cold / %.1f ms warm%n",
                    seed, regionOrdinary, all.size(), cold / 1e6, warm / 1e6);
        }
        var a = Island.generated(-16, -16, 11, IslandSize.SMALL, false, IslandRole.MAIN, 0, 80, 0);
        var b = Island.generated(-16, -16, 12, IslandSize.SMALL, false, IslandRole.MAIN, 0, 180, 0);
        var c = Island.generated(-16, -16, 13, IslandSize.SMALL, false, IslandRole.MAIN, 0, 80, 0);
        require(islandPairRejection(a,b) == RejectionReason.NONE, "safe vertical overlap refused");
        require(islandPairRejection(a,c) == RejectionReason.COLLISION, "physical overlap accepted");
        require(sizes.size() == IslandSize.values().length && satellites > 0 && lakes > 0, "geography missing categories, lakes or satellites");
        require(forms.size() == Landform.values().length && shoreTypes.size() == Shore.values().length && oceans > 0,
                "missing landform or shore variety");
        System.out.printf("Total: %d regions, %d islands, %d satellites, %d lakes, %d ocean basins; %s; forms=%s; %.1f ms cold / %.1f ms warm%n",
                regions, accepted, satellites, lakes, oceans, sizes, forms, totalCold/1e6, totalWarm/1e6);
    }
    private static void require(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }
}
