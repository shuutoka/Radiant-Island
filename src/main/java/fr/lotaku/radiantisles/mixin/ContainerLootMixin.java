package fr.lotaku.radiantisles.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import fr.lotaku.radiantisles.world.IslandChunkGenerator;
import fr.lotaku.radiantisles.world.WorldgenTrace;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;

/** Observe deferred vanilla loot at its common entry point (including double chests). */
@Mixin(RandomizableContainer.class)
interface ContainerLootMixin {
    @WrapMethod(method = "unpackLootTable")
    default void radiant$traceLoot(Player player, Operation<Void> original) {
        var container = (RandomizableContainer) this;
        if (!(container.getLevel() instanceof ServerLevel level)
                || !(level.getChunkSource().getGenerator() instanceof IslandChunkGenerator)) {
            original.call(player);
            return;
        }
        var table = container.getLootTable();
        if (table == null) {
            if (player != null && WorldgenTrace.DEBUG) WorldgenTrace.LOGGER.info(
                    "Container {} has no pending loot table (already opened or no table assigned)",
                    container.getBlockPos().toShortString());
            original.call(player);
            return;
        }
        if (level.getServer().reloadableRegistries().lookup().lookup(Registries.LOOT_TABLE)
                .flatMap(registry -> registry.get(table)).isEmpty()) {
            if (WorldgenTrace.reportMissingLoot()) {
                WorldgenTrace.LOGGER.warn("Missing loot table {} at {}; keeping the table key and seed for a retry after reload",
                        table.identifier(), container.getBlockPos().toShortString());
            }
            // Vanilla would consume the deferred key even if the table resolved to EMPTY.
            return;
        }

        try (var trace = WorldgenTrace.begin("container loot",
                table.identifier() + " at " + container.getBlockPos().toShortString()
                        + ", via " + (player == null ? "automation" : "player"))) {
            try {
                original.call(player);
                trace.result(container.getLootTable() == null ? "loot resolved" : "loot still pending");
                if (WorldgenTrace.DEBUG && container.getLootTable() == null) {
                    int stacks = 0;
                    for (int i = 0; i < container.getContainerSize(); i++) if (!container.getItem(i).isEmpty()) stacks++;
                    trace.result(stacks + " non-empty slots, lootSeed=" + container.getLootTableSeed());
                }
            } catch (RuntimeException | Error error) {
                trace.result("failed: " + error.getClass().getSimpleName());
                WorldgenTrace.LOGGER.error("Deferred loot {} failed at {}", table.identifier(),
                        container.getBlockPos().toShortString(), error);
                throw error;
            }
        }
    }
}
