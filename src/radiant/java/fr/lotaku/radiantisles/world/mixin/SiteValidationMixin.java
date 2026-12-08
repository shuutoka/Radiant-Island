package fr.lotaku.radiantisles.world.mixin;
import fr.lotaku.radiantisles.world.*;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.structures.JigsawStructure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(IslandChunkGenerator.class)
abstract class SiteValidationMixin {
    @Inject(method="structureRejection",at=@At("HEAD"),cancellable=true)
    private void radiant$validatedSite(Structure s,RegistryAccess regs,StructureStart start,CallbackInfoReturnable<String> ci){
        // Only our single-piece sites have already checked every column, including the rock shell.
        if(start.isValid() && s instanceof JigsawStructure j && SitePlanner.owns(j.getStartPool()))ci.setReturnValue(null);
    }
}
