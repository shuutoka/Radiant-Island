package fr.lotaku.radiantisles.mixin;

import java.util.Optional;
import net.minecraft.world.level.levelgen.structure.placement.AbstractSpreadingStructurePlacement;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(AbstractSpreadingStructurePlacement.class)
public interface SpreadingPlacementAccess {
    @Invoker("salt") int radiant$islesSalt();
    @Invoker("frequency") float radiant$islesFrequency();
    @Invoker("frequencyReductionMethod") AbstractSpreadingStructurePlacement.FrequencyReductionMethod radiant$islesFrequencyMethod();
    @Invoker("exclusionZone") Optional<AbstractSpreadingStructurePlacement.ExclusionZone> radiant$islesExclusion();
}
