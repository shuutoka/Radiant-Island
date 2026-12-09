package fr.lotaku.radiantisles.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.Optional;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import fr.lotaku.radiantisles.world.IslandChunkGenerator;
import fr.lotaku.radiantisles.world.WorldgenTrace;
import it.unimi.dsi.fastutil.longs.Long2BooleanFunction;
import it.unimi.dsi.fastutil.longs.Long2BooleanMap;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureCheck;
import net.minecraft.world.level.levelgen.structure.StructureCheckResult;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(StructureCheck.class)
abstract class StructureCheckMixin {
    @Shadow @Final private ChunkGenerator chunkGenerator;

    @WrapMethod(method = "tryLoadFromStorage")
    private StructureCheckResult radiant$measureSavedScan(ChunkPos pos, Structure structure, boolean skipKnown,
                                                            Operation<StructureCheckResult> original) {
        if (!WorldgenTrace.active()) return original.call(pos, structure, skipKnown);
        long start = System.nanoTime();
        try { return original.call(pos, structure, skipKnown); }
        finally { WorldgenTrace.sample(WorldgenTrace.Phase.SAVED_START, start); }
    }

    @WrapMethod(method = "canCreateStructure")
    private boolean radiant$measurePrediction(ChunkPos pos, Structure structure, Operation<Boolean> original) {
        java.util.function.Supplier<Boolean> query=()->original.call(pos,structure);
        java.util.function.Supplier<Boolean> scoped=chunkGenerator instanceof IslandChunkGenerator islands
                ? ()->islands.projectStructure(structure,pos,query):query;
        if (!WorldgenTrace.active()) return scoped.get();
        long start = System.nanoTime();
        try { return scoped.get(); }
        finally { WorldgenTrace.sample(WorldgenTrace.Phase.PREDICTION, start); }
    }

    // Vanilla examines already loaded/saved starts before entering this method.
    @Inject(method = "canCreateStructure", at = @At("HEAD"), cancellable = true)
    private void radiant$skipVoid(ChunkPos pos, Structure structure, CallbackInfoReturnable<Boolean> callback) {
        if (chunkGenerator instanceof IslandChunkGenerator islands && (!islands.couldHostVillageBiome(pos,structure) || !islands.couldHostStructure(pos))) {
            callback.setReturnValue(false);
        }
    }

    @WrapOperation(method = "checkStart", at = @At(value = "INVOKE",
            target = "Lit/unimi/dsi/fastutil/longs/Long2BooleanMap;computeIfAbsent(JLit/unimi/dsi/fastutil/longs/Long2BooleanFunction;)Z"))
    private boolean radiant$boundPredictions(Long2BooleanMap cache, long key, Long2BooleanFunction build,
                                             Operation<Boolean> original) {
        // Only speculative canCreateStructure results; loaded/saved starts and reference counts are separate.
        if (chunkGenerator instanceof IslandChunkGenerator && cache.size() >= 16_384 && !cache.containsKey(key)) {
            cache.clear();
        }
        return original.call(cache, key, build);
    }

    @WrapOperation(method = "canCreateStructure", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/levelgen/structure/Structure;findValidGenerationPoint(Lnet/minecraft/world/level/levelgen/structure/Structure$GenerationContext;)Ljava/util/Optional;"))
    private Optional<Structure.GenerationStub> radiant$checkFootprintWithoutLoading(Structure structure,
            Structure.GenerationContext context, Operation<Optional<Structure.GenerationStub>> original) {
        var stub = original.call(structure, context);
        // Same piece builder and geometric check as actual generation, before asking
        // the server to synchronously load a new chunk. Saved starts use vanilla.
        if (stub.isPresent() && chunkGenerator instanceof IslandChunkGenerator islands) {
            var start = new StructureStart(structure, context.chunkPos(), 0, stub.get().getPiecesBuilder().build());
            if (!islands.isSupportedStart(structure, context.registryAccess(), start)) return Optional.empty();
        }
        return stub;
    }
}
