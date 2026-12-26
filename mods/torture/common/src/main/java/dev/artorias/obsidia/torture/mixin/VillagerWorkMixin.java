package dev.artorias.obsidia.torture.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.artorias.obsidia.torture.capture.Prisons;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.behavior.GiveGiftToHero;
import net.minecraft.world.entity.ai.behavior.HarvestFarmland;
import net.minecraft.world.entity.ai.behavior.TradeWithVillager;
import net.minecraft.world.entity.ai.behavior.UseBonemeal;
import net.minecraft.world.entity.ai.behavior.WorkAtPoi;
import net.minecraft.world.entity.npc.Villager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Keeps a villager held by a prison block that binds the hands ({@link Prisons#isHeld}) from everything it does with
 * them: sharing food, throwing gifts, farming and working at its job block.
 */
@Mixin({TradeWithVillager.class, GiveGiftToHero.class, HarvestFarmland.class, UseBonemeal.class, WorkAtPoi.class})
public abstract class VillagerWorkMixin {
    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private VillagerWorkMixin() {
    }

    /**
     * Refuses to start the behaviour. Only one vanilla would start costs the check.
     *
     * @param canStart vanilla's answer
     * @param level    level of the villager, unused
     * @param villager the villager
     * @return {@code false} for a held villager, otherwise vanilla's answer
     */
    @ModifyReturnValue(method = "checkExtraStartConditions(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/npc/Villager;)Z", at = @At("RETURN"))
    private boolean obsidia$bindHands(boolean canStart, ServerLevel level, Villager villager) {
        return canStart && !Prisons.isHeld(villager);
    }
}
