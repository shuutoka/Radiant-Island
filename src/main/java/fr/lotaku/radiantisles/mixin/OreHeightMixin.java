package fr.lotaku.radiantisles.mixin;
import fr.lotaku.radiantisles.world.IslandChunkGenerator;
import net.minecraft.world.level.levelgen.WorldGenerationContext;
import net.minecraft.world.level.levelgen.placement.*;
import net.minecraft.world.level.levelgen.feature.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(HeightRangePlacement.class)
abstract class OreHeightMixin {
    @ModifyArg(method="modify",at=@At(value="INVOKE",target="Lnet/minecraft/world/level/levelgen/heightproviders/HeightProvider;sample(Lnet/minecraft/util/RandomSource;Lnet/minecraft/world/level/levelgen/WorldGenerationContext;)I"),index=1)
    private WorldGenerationContext radiant$keepGeologicalBand(WorldGenerationContext original){
        if(original instanceof PlacementContext ctx && ctx.generator() instanceof IslandChunkGenerator islands
                && original.getMinGenY() < -64 && ctx.topFeature().isPresent()){
            var feature=ctx.topFeature().get().feature().value();
            if(feature instanceof OreFeature || feature instanceof ScatteredOreFeature)return islands.oreHeightContext();
        }
        return original;
    }
}
