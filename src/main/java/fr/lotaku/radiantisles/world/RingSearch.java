package fr.lotaku.radiantisles.world;

import java.util.concurrent.CompletableFuture;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.placement.ConcentricRingsStructurePlacement;

/** Reuses vanilla's own futures, so an unrelated chunk does not wait for a whole ring. */
public interface RingSearch {
    // Vanilla 26.3 looks 112 blocks (7 chunks) around the unshifted chunk midpoint.
    int MAX_SHIFT = 7;

    record Probe(int x, int z, CompletableFuture<ChunkPos> result) {
        public boolean canReach(int cx, int cz) {
            return Math.abs((long) cx - x) <= MAX_SHIFT && Math.abs((long) cz - z) <= MAX_SHIFT;
        }
    }

    /** Null leaves this placement to vanilla. */
    Boolean radiant$couldPlaceAt(ConcentricRingsStructurePlacement placement, int x, int z);

    static boolean couldBeInRing(int distance, int x, int z) {
        if (distance <= 0) return true;
        double radius = Math.hypot(x, z);
        double ring = Math.max(0, Math.rint((radius / distance - 4.0) / 6.0));
        // Vanilla distance jitter is ±1.25*distance; allow both axes to move 7
        // chunks, plus rounding of the first position.
        return Math.abs(radius - distance * (4 + 6 * ring)) <= distance * 1.25 + 12;
    }
}
