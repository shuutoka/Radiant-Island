package fr.lotaku.radiantisles.world.mixin;
import java.util.Optional;
import fr.lotaku.radiantisles.world.SitePlanner;
import net.minecraft.core.Holder;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.heightproviders.HeightProvider;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.structures.JigsawStructure;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(JigsawStructure.class)
abstract class SiteJigsawMixin {
    @Shadow @Final private Holder<StructureTemplatePool> startPool;
    @Shadow @Final private HeightProvider startHeight;
    @Shadow @Final private Optional<Heightmap.Types> projectStartToHeightmap;
    @Inject(method="findGenerationPoint",at=@At("HEAD"),cancellable=true)
    private void radiant$site(Structure.GenerationContext ctx,CallbackInfoReturnable<Optional<Structure.GenerationStub>> ci){
        if(SitePlanner.owns(startPool))ci.setReturnValue(SitePlanner.plan(ctx,startPool,startHeight,
            projectStartToHeightmap.orElse(null)==Heightmap.Types.OCEAN_FLOOR_WG));
    }
}
