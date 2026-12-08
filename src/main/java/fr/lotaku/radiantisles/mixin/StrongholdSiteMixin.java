package fr.lotaku.radiantisles.mixin;
import java.util.Optional;
import fr.lotaku.radiantisles.world.IslandChunkGenerator;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.structures.StrongholdStructure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(StrongholdStructure.class)
abstract class StrongholdSiteMixin {
    @Inject(method="findGenerationPoint",at=@At("RETURN"),cancellable=true)
    private void radiant$hostBiome(Structure.GenerationContext ctx,CallbackInfoReturnable<Optional<Structure.GenerationStub>> cir){
        if(ctx.chunkGenerator() instanceof IslandChunkGenerator islands){
            var probe=islands.strongholdProbe(ctx.chunkPos());
            cir.setReturnValue(probe==null?Optional.empty():cir.getReturnValue().map(s->new Structure.GenerationStub(probe,s.generator())));
        }
    }
}
