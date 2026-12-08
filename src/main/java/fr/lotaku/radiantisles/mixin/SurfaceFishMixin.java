package fr.lotaku.radiantisles.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import fr.lotaku.radiantisles.world.IslandChunkGenerator;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.animal.fish.WaterAnimal;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(WaterAnimal.class)
abstract class SurfaceFishMixin {
    @WrapOperation(method="checkSurfaceWaterAnimalSpawnRules",at=@At(value="INVOKE",
        target="Lnet/minecraft/world/level/LevelAccessor;getSeaLevel()I"))
    private static int radiant$waterDatum(LevelAccessor level,Operation<Integer> vanilla,
                                          @Local(argsOnly=true) BlockPos pos) {
        int fallback=vanilla.call(level);
        if(level instanceof ServerLevelAccessor access && access.getLevel().getChunkSource().getGenerator()
                instanceof IslandChunkGenerator islands) return islands.waterDatum(pos,fallback);
        return fallback;
    }
}
