package fr.lotaku.radiantisles.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import fr.lotaku.radiantisles.world.IslandChunkGenerator;
import fr.lotaku.radiantisles.world.MapPreviewContext;
import fr.lotaku.radiantisles.world.WorldgenTrace;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.storage.loot.functions.ExplorationMapFunction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ExplorationMapFunction.class)
abstract class ExplorationMapMixin {
    @WrapOperation(method = "run", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/MapItem;renderBiomePreviewMap(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/item/ItemStack;)V"))
    private void radiant$previewWithoutChunkLoads(ServerLevel level, ItemStack stack, Operation<Void> original) {
        if (!(level.getChunkSource().getGenerator() instanceof IslandChunkGenerator islands)) {
            original.call(level, stack);
            return;
        }
        try (var trace = WorldgenTrace.begin("exploration map preview", level.dimension().identifier().toString())) {
            ScopedValue.where(MapPreviewContext.BIOMES, islands.mapBiomeManager(level)).run(() -> original.call(level, stack));
            trace.result("preview rendered");
        }
    }
}
