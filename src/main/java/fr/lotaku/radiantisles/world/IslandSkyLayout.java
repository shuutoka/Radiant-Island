package fr.lotaku.radiantisles.world;

import static fr.lotaku.radiantisles.world.IslandGeometry.*;

/** Large clearings vary with the seed. Their entire vertical column is kept open. */
final class IslandSkyLayout {
    static final int SKY_CELL = 1408;
    private static final int PADDING = 348;
    private static final int MAX_RADIUS = 254;

    record Clearing(int x, int z, int radius) {}

    static Clearing clearing(long seed, int gx, int gz) {
        long hash = coordinateHash(seed ^ 0xD4EA61B7B59271DL, gx, gz);
        return new Clearing(gx * SKY_CELL + randomInRange(hash, PADDING, SKY_CELL - PADDING),
                gz * SKY_CELL + randomInRange(hash >>> 25, PADDING, SKY_CELL - PADDING),
                randomInRange(hash >>> 43, 214, MAX_RADIUS));
    }

    static boolean intersects(long seed, int x, int z, int extentX, int extentZ) {
        for (int gx = Math.floorDiv(x - extentX, SKY_CELL); gx <= Math.floorDiv(x + extentX, SKY_CELL); gx++) {
            for (int gz = Math.floorDiv(z - extentZ, SKY_CELL); gz <= Math.floorDiv(z + extentZ, SKY_CELL); gz++) {
                var open = clearing(seed, gx, gz);
                double dx = (double) open.x() - x, dz = (double) open.z() - z;
                if (Math.abs(dx) >= open.radius() + extentX || Math.abs(dz) >= open.radius() + extentZ) continue;
                double centerDistance = Math.hypot(dx, dz);
                if (centerDistance < open.radius()) return true;
                // Project the enclosing ellipse on the line between centers. If there is a
                // gap on that line, the clearing cannot touch any column of the island.
                double islandProjection = Math.hypot(extentX * dx, extentZ * dz) / centerDistance;
                if (centerDistance - islandProjection < open.radius()) return true;
            }
        }
        return false;
    }

    private IslandSkyLayout() {}
}
