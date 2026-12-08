package fr.lotaku.radiantisles.mixin;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.SpringFeature;
import net.minecraft.util.RandomSource;
import fr.lotaku.radiantisles.world.IslandChunkGenerator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(SpringFeature.class)
abstract class SpringTraceMixin {
 @Unique private static final boolean radiant$trace=Boolean.getBoolean("radiant_isles.traceLava");
 @Unique private static final AtomicInteger radiant$count=new AtomicInteger();
 @Inject(method="place",at=@At("RETURN"))
 private void radiant$record(WorldGenLevel level,ChunkGenerator generator,RandomSource random,BlockPos pos,CallbackInfoReturnable<Boolean> result){
    if(radiant$trace && generator instanceof IslandChunkGenerator && result.getReturnValueZ()
      && ((SpringFeature)(Object)this).state().is(FluidTags.LAVA) && radiant$count.getAndIncrement()<32)
        org.slf4j.LoggerFactory.getLogger("radiant_isles/lava").info("Vanilla lava spring placed at {}",pos);
 }
}
