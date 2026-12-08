package fr.lotaku.radiantisles.mixin;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.GeodeFeature;
import net.minecraft.util.RandomSource;
import fr.lotaku.radiantisles.world.IslandChunkGenerator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(GeodeFeature.class)
abstract class BuriedGeodeMixin {
 @Inject(method="place",at=@At("HEAD"),cancellable=true)
 private void radiant$requireRock(WorldGenLevel level,ChunkGenerator generator,RandomSource random,BlockPos pos,CallbackInfoReturnable<Boolean> result){
    if(generator instanceof IslandChunkGenerator islands){
        var geode=(GeodeFeature)(Object)this;
        if(!islands.geodeFits(pos,geode.minGenOffset(),geode.maxGenOffset()))result.setReturnValue(false);
    }
 }
}
