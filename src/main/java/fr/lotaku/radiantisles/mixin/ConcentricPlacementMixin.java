package fr.lotaku.radiantisles.mixin;

import fr.lotaku.radiantisles.world.RingSearch;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.placement.ConcentricRingsStructurePlacement;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ConcentricRingsStructurePlacement.class)
abstract class ConcentricPlacementMixin {
    @Inject(method = "isPlacementChunk", at = @At("HEAD"), cancellable = true)
    private void radiant$skipUnrelatedRings(ChunkGeneratorStructureState state, int x, int z,
                                            CallbackInfoReturnable<Boolean> callback) {
        var result = ((RingSearch) state).radiant$couldPlaceAt(
                (ConcentricRingsStructurePlacement) (Object) this, x, z);
        if (result != null) callback.setReturnValue(result);
    }
}
