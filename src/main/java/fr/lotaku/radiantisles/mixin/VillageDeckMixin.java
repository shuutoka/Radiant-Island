package fr.lotaku.radiantisles.mixin;
import fr.lotaku.radiantisles.world.IslandChunkGenerator;
import fr.lotaku.radiantisles.world.VillageDeck;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.*;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(PoolElementStructurePiece.class)
abstract class VillageDeckMixin {
    @Inject(method="postProcess",at=@At("TAIL"))
    private void radiant$deck(WorldGenLevel world,StructureManager manager,ChunkGenerator gen,RandomSource random,BoundingBox clip,ChunkPos pos,BlockPos pivot,CallbackInfo ci){
        if(gen instanceof IslandChunkGenerator islands) VillageDeck.place(islands,(PoolElementStructurePiece)(Object)this,world,clip);
    }
}
