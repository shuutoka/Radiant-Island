package fr.lotaku.radiantisles.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import fr.lotaku.radiantisles.world.IslandChunkGenerator;
import fr.lotaku.radiantisles.world.RingSearch;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.Supplier;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.placement.ConcentricRingsStructurePlacement;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ChunkGeneratorStructureState.class)
abstract class StructureStateRingsMixin implements RingSearch {
    @Shadow @Final private BiomeSource biomeSource;
    @Shadow public abstract void ensureStructuresGenerated();
    @Unique private final Map<ConcentricRingsStructurePlacement, List<Probe>> radiant$probes = new IdentityHashMap<>();

    @WrapMethod(method = "ensureStructuresGenerated")
    private void radiant$publishRingTasks(Operation<Void> original) {
        if (!IslandChunkGenerator.usesIslandBiomes(biomeSource)) {
            original.call();
            return;
        }
        // This method only submits tasks and publishes maps. It never waits on the futures.
        synchronized (this) { original.call(); }
    }

    @WrapOperation(method = "generateRingPositions", at = @At(value = "INVOKE",
            target = "Ljava/util/concurrent/CompletableFuture;supplyAsync(Ljava/util/function/Supplier;Ljava/util/concurrent/Executor;)Ljava/util/concurrent/CompletableFuture;"))
    private CompletableFuture<ChunkPos> radiant$keepUnshiftedPosition(Supplier<ChunkPos> supplier,
            Executor executor, Operation<CompletableFuture<ChunkPos>> original,
            @Local(argsOnly = true) ConcentricRingsStructurePlacement placement,
            @Local(index = 17) int x, @Local(index = 18) int z) {
        var future = original.call(supplier, executor);
        if (IslandChunkGenerator.usesIslandBiomes(biomeSource)) {
            radiant$probes.computeIfAbsent(placement, ignored -> new ArrayList<>()).add(new Probe(x, z, future));
        }
        return future;
    }

    @Override
    public Boolean radiant$couldPlaceAt(ConcentricRingsStructurePlacement placement, int x, int z) {
        if (!IslandChunkGenerator.usesIslandBiomes(biomeSource)) return null;
        if (placement.count() == 0 || !RingSearch.couldBeInRing(placement.distance(), x, z)) return false;
        ensureStructuresGenerated();
        var probes = radiant$probes.get(placement);
        if (probes == null || probes.size() != placement.count()) return null;
        for (var probe : probes) {
            if (!probe.canReach(x, z)) continue;
            var actual = probe.result().join();
            if (actual.x() == x && actual.z() == z) return true;
        }
        return false;
    }
}
