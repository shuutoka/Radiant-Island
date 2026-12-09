package fr.lotaku.radiantisles.mixin;
import java.util.function.Consumer;
import fr.lotaku.radiantisles.world.IslandChunkGenerator;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.placement.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlacementFilter.class)
interface LowerWaterFilterMixin {
    @Inject(method="modify",at=@At("HEAD"),cancellable=true)
    private void radiant$dryUnderWater(PlacementContext ctx,RandomSource rng,BlockPos origin,Consumer<BlockPos> next,CallbackInfo ci){
        if(!((Object)this instanceof SurfaceWaterDepthFilter filter) || !(ctx.generator() instanceof IslandChunkGenerator gen))return;
        if(filter.shouldPlace(ctx,rng,origin))return;
        var feature=ctx.topFeature().orElse(null);
        if(feature==null)return;
        var mods=feature.placement();int i=mods.indexOf(filter);
        if(i<0||i+1>=mods.size()||!(mods.get(i+1) instanceof HeightmapPlacement))return;
        // The global water-depth test failed. Only a dry LOCAL vegetation surface may continue.
        gen.decorateLowerSurface(ctx,origin,feature,at->gen.withLowerWaterProjection(at,()->next.accept(origin)));
        ci.cancel();
    }
}
