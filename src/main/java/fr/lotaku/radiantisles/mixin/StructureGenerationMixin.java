package fr.lotaku.radiantisles.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import fr.lotaku.radiantisles.world.IslandChunkGenerator;
import fr.lotaku.radiantisles.world.WorldgenTrace;
import java.util.function.Predicate;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ChunkGenerator.class)
abstract class StructureGenerationMixin {
    @WrapOperation(method = "getStructureGeneratingAt", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/LevelReader;getChunk(IILnet/minecraft/world/level/chunk/status/ChunkStatus;)Lnet/minecraft/world/level/chunk/ChunkAccess;"))
    private static ChunkAccess radiant$measureSearchLoad(LevelReader level, int x, int z, ChunkStatus status,
                                                         Operation<ChunkAccess> original) {
        if (!WorldgenTrace.active()) return original.call(level, x, z, status);
        long start = System.nanoTime();
        try { return original.call(level, x, z, status); }
        finally { WorldgenTrace.sample(WorldgenTrace.Phase.CHUNK_LOAD, start); }
    }

    @WrapOperation(method = "tryGenerateStructure", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/levelgen/structure/Structure;generate(Lnet/minecraft/core/Holder;Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/core/RegistryAccess;Lnet/minecraft/world/level/chunk/ChunkGenerator;Lnet/minecraft/world/level/biome/BiomeSource;Lnet/minecraft/world/level/biome/Climate$Sampler;Lnet/minecraft/world/level/levelgen/RandomState;Lnet/minecraft/world/level/levelgen/structure/templatesystem/StructureTemplateManager;JLnet/minecraft/world/level/ChunkPos;ILnet/minecraft/world/level/LevelHeightAccessor;Ljava/util/function/Predicate;)Lnet/minecraft/world/level/levelgen/structure/StructureStart;"))
    private StructureStart radiant$validateBeforeCommit(Structure structure, Holder<Structure> holder, ResourceKey<Level> level,
            RegistryAccess registry, ChunkGenerator generator, BiomeSource biomes, Climate.Sampler sampler,
            RandomState random, StructureTemplateManager templates, long seed, ChunkPos pos, int references,
            LevelHeightAccessor height, Predicate<Holder<Biome>> valid, Operation<StructureStart> original,
            @Local(argsOnly = true) ChunkAccess chunk) {
        if (!(generator instanceof IslandChunkGenerator islands)) {
            return original.call(structure, holder, level, registry, generator, biomes, sampler, random,
                    templates, seed, pos, references, height, valid);
        }
        var type = holder.unwrapKey().map(key -> key.identifier().toString()).orElse("unregistered");
        if (!islands.couldHostStructure(pos)) {
            islands.recordVoidStructure(type);
            return StructureStart.INVALID_START;
        }
        if (!islands.couldHostVillageBiome(pos,structure)) {
            return islands.validateStructureStart(structure, registry, StructureStart.INVALID_START, chunk, true, type);
        }
        boolean[] tested = new boolean[2];
        Predicate<Holder<Biome>> observe = biome -> {
            boolean accepted = valid.test(biome);
            tested[0] = true;
            tested[1] |= accepted;
            return accepted;
        };
        var start = islands.projectStructure(structure,pos,()->original.call(structure, holder, level, registry, generator, biomes, sampler, random,
                templates, seed, pos, references, height, observe));
        return islands.validateStructureStart(structure, registry, start, chunk, tested[0] && !tested[1], type);
    }
}
