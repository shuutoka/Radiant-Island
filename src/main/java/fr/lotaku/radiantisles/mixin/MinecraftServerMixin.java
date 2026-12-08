package fr.lotaku.radiantisles.mixin;

import fr.lotaku.radiantisles.world.IslandChunkGenerator;
import fr.lotaku.radiantisles.world.StarterBonusChest;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.progress.LevelLoadListener;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.level.storage.ServerLevelData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Places a new Radiant Isles world's initial spawn on its seed-generated starter island. */
@Mixin(MinecraftServer.class)
public abstract class MinecraftServerMixin {
    @Inject(method = "setInitialSpawn", at = @At("HEAD"), cancellable = true)
    private static void radiantIsles$setStarterIslandSpawn(
            ServerLevel level,
            ServerLevelData levelData,
            boolean bonusChest,
            boolean debugWorld,
            LevelLoadListener levelLoadListener,
            CallbackInfo ci
    ) {
        if (!Level.OVERWORLD.equals(level.dimension())) return;
        ChunkGenerator generator = level.getChunkSource().getGenerator();
        if (!(generator instanceof IslandChunkGenerator)) return;

        var starter = IslandChunkGenerator.starterSpawnPosition(level.getSeed());
        levelData.setSpawn(LevelData.RespawnData.of(level.dimension(), starter, 0.0F, 0.0F));
        if (bonusChest && StarterBonusChest.place(level, starter, level.getSeed()).isEmpty()) {
            org.slf4j.LoggerFactory.getLogger("radiant_isles/spawn")
                    .warn("No dry spot for bonus chest near Radiant Isles spawn {}", starter.toShortString());
        }
        ci.cancel();
    }
}
