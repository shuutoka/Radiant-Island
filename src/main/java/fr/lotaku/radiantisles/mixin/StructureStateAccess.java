package fr.lotaku.radiantisles.mixin;

import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(ChunkGeneratorStructureState.class)
public interface StructureStateAccess {
    @Invoker("<init>")
    static ChunkGeneratorStructureState radiant$create(RandomState random, BiomeSource biomes, long seed,
            ChunkPos origin, long ringsSeed, List<Holder<StructureSet>> sets) {
        throw new AssertionError("Mixin invoker not applied");
    }
}
