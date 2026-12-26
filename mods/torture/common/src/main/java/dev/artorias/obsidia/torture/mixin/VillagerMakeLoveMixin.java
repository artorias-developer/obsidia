package dev.artorias.obsidia.torture.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.artorias.obsidia.torture.entity.PrisonSeatEntity;
import net.minecraft.world.entity.ai.behavior.VillagerMakeLove;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.Villager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Keeps villagers from breeding while either of the two sits in a prison block, the cage included.
 */
@Mixin(VillagerMakeLove.class)
public abstract class VillagerMakeLoveMixin {
    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private VillagerMakeLoveMixin() {
    }

    /**
     * Refuses to start and to go on. Only a pair vanilla would let breed costs the check.
     *
     * @param possible vanilla's answer
     * @param villager the villager
     * @return {@code false} if it or its partner is in a prison block, otherwise vanilla's answer
     */
    @ModifyReturnValue(method = "isBreedingPossible", at = @At("RETURN"))
    private boolean obsidia$keepPrisonersApart(boolean possible, Villager villager) {
        return possible && !(villager.getVehicle() instanceof PrisonSeatEntity)
                && villager.getBrain().getMemory(MemoryModuleType.BREED_TARGET).filter(partner -> partner.getVehicle() instanceof PrisonSeatEntity).isEmpty();
    }
}
