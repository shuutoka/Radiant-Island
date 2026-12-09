package fr.lotaku.radiantisles.mixin;

import java.util.function.Consumer;
import fr.lotaku.radiantisles.world.IslandChunkGenerator;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.placement.HeightmapPlacement;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HeightmapPlacement.class)
abstract class LowerVegetationMixin {
    @Inject(method="modify",at=@At("HEAD"),cancellable=true)
    private void radiant$projectDryUnderWater(PlacementContext ctx,RandomSource random,BlockPos origin,
            Consumer<BlockPos> next,CallbackInfo callback){
        if(ctx.generator() instanceof IslandChunkGenerator gen){
            var surface=gen.takeLowerWaterProjection(origin);
            if(surface!=null){next.accept(surface);callback.cancel();}
        }
    }

    @Inject(method="modify",at=@At("TAIL"))
    private void radiant$lowerSurface(PlacementContext ctx, RandomSource random, BlockPos origin,
            Consumer<BlockPos> next, CallbackInfo callback) {
        if(!(ctx.generator() instanceof IslandChunkGenerator islands))return;
        var map=((HeightmapPlacement)(Object)this).heightmap();
        if(map!=Heightmap.Types.MOTION_BLOCKING && map!=Heightmap.Types.MOTION_BLOCKING_NO_LEAVES
                && map!=Heightmap.Types.WORLD_SURFACE && map!=Heightmap.Types.OCEAN_FLOOR)return;
        var feature=ctx.topFeature().orElse(null);
        if(feature==null)return;
        islands.decorateLowerSurface(ctx,origin,feature,next);
    }
}
