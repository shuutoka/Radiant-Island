package fr.lotaku.radiantisles.mixin;

import com.mojang.serialization.MapCodec;
import fr.lotaku.radiantisles.world.IslandChunkGenerator;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGenerators;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Registers the generator while vanilla is bootstrapping the mutable registry. */
@Mixin(ChunkGenerators.class)
public abstract class ChunkGeneratorsMixin {
    @Inject(method = "bootstrap", at = @At("HEAD"))
    private static void radiantIsles$registerChunkGenerator(
            Registry<MapCodec<? extends ChunkGenerator>> registry,
            CallbackInfoReturnable<MapCodec<? extends ChunkGenerator>> cir
    ) {
        Registry.register(
                registry,
                Identifier.fromNamespaceAndPath("radiant_isles", "floating_islands"),
                IslandChunkGenerator.CODEC
        );
        Registry.register(registry, Identifier.fromNamespaceAndPath("radiant_isles", "volume_islands"),
                IslandChunkGenerator.VOLUME_CODEC);
    }
}
