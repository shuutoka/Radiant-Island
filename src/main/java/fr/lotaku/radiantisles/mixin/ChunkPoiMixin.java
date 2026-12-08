package fr.lotaku.radiantisles.mixin;

import fr.lotaku.radiantisles.world.IslandChunkGenerator;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.GenerationChunkHolder;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ImposterProtoChunk;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatusTasks;
import net.minecraft.world.level.chunk.status.WorldGenContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChunkStatusTasks.class)
abstract class ChunkPoiMixin {
    @Inject(method = "lambda$full$0", at = @At("RETURN"))
    private static void radiantIsles$indexNewPointsOfInterest(
            ChunkAccess input, WorldGenContext context, GenerationChunkHolder holder,
            CallbackInfoReturnable<ChunkAccess> callback) {
        if (input instanceof ImposterProtoChunk || !(context.generator() instanceof IslandChunkGenerator)) return;
        // Worldgen writes directly to proto chunks. Reconcile them on the same thread
        // that publishes the full chunk, using the vanilla scanner and POI storage.
        LevelChunk chunk = (LevelChunk) callback.getReturnValue();
        var sections = chunk.getSections();
        var manager = context.level().getPoiManager();
        for (int i = 0; i < sections.length; i++) {
            var section = sections[i];
            if (!section.hasOnlyAir() && section.maybeHas(state -> PoiTypes.forState(state).isPresent())) {
                manager.checkConsistencyWithBlocks(SectionPos.of(chunk.getPos(), chunk.getMinSectionY() + i), section);
            }
        }
    }
}
