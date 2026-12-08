package fr.lotaku.radiantisles.world;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;

/** Place the vanilla bonus loot on the designated starter island, below any upper islands. */
public final class StarterBonusChest {
    private static final java.util.List<BlockPos> OFFSETS = offsets();

    public static Optional<BlockPos> place(WorldGenLevel level, BlockPos spawn, long seed) {
        var island = IslandField.starter(seed);
        var result = placeOnIsland(level, spawn, seed, island, false);
        return result.isPresent() ? result : placeOnIsland(level, spawn, seed, island, true);
    }

    private static Optional<BlockPos> placeOnIsland(WorldGenLevel level, BlockPos spawn, long seed,
                                                      IslandGeometry.Island island, boolean allowPlants) {
        for (var offset : OFFSETS) {
            int x = spawn.getX() + offset.getX(), z = spawn.getZ() + offset.getZ();
            var column = island.columnAt(x, z);
            if (column == null || column.topY() != column.groundY()) continue;
            BlockPos floor = new BlockPos(x, column.groundY(), z);
            BlockPos chest = floor.above();
            var old = level.getBlockState(chest);
            if (!level.getBlockState(floor).isFaceSturdy(level, floor, Direction.UP)
                    || !level.getFluidState(chest).isEmpty()
                    || !level.getBlockState(chest.above()).getCollisionShape(level, chest.above()).isEmpty()
                    || !(old.isAir() || allowPlants && old.canBeReplaced()
                         && old.getCollisionShape(level, chest).isEmpty())) continue;
            if (!level.setBlock(chest, Blocks.CHEST.defaultBlockState(), Block.UPDATE_CLIENTS)) continue;
            RandomizableContainer.setBlockEntityLootTable(level, RandomSource.create(seed ^ 0x4F91073EE26595BDL),
                    chest, BuiltInLootTables.SPAWN_BONUS_CHEST);
            var torch = Blocks.TORCH.defaultBlockState();
            for (var direction : Direction.Plane.HORIZONTAL) {
                var pos = chest.relative(direction);
                if (!pos.equals(spawn) && level.getBlockState(pos).isAir() && torch.canSurvive(level, pos)) {
                    level.setBlock(pos, torch, Block.UPDATE_CLIENTS);
                }
            }
            return Optional.of(chest);
        }
        return Optional.empty();
    }

    private static java.util.List<BlockPos> offsets() {
        var values = new ArrayList<BlockPos>();
        for (int x = -14; x <= 14; x++) for (int z = -14; z <= 14; z++) {
            int r = x * x + z * z;
            if (r >= 9 && r <= 14 * 14) values.add(new BlockPos(x, 0, z));
        }
        values.sort(Comparator.comparingInt(pos -> Math.abs(pos.getX() * pos.getX() + pos.getZ() * pos.getZ() - 25)));
        return java.util.List.copyOf(values);
    }

    private StarterBonusChest() {}
}
