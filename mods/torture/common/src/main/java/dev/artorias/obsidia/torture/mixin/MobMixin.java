package dev.artorias.obsidia.torture.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.artorias.obsidia.torture.capture.Cages;
import dev.artorias.obsidia.torture.capture.Prisons;
import dev.artorias.obsidia.torture.capture.Sacks;
import dev.artorias.obsidia.torture.capture.Shackles;
import dev.artorias.obsidia.torture.registry.ModItems;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.jetbrains.annotations.Nullable;

/**
 * Keeps a shackled mob without a target also when vanilla sets one directly, past the attack check (a called
 * reinforcement, an angered neutral mob), so its ranged and melee goals have nobody to attack. Also keeps daylight from
 * burning a mob in a cage, and a mob from putting on a sack it finds or swapping the sack or the shackles it wears for a
 * found helmet or boots, and one whose hands are bound from picking anything up.
 */
@Mixin(Mob.class)
public abstract class MobMixin {
    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private MobMixin() {
    }

    /**
     * Replaces a new target of a shackled mob with none. Only setting a target costs the check.
     *
     * @param target the new target
     * @return {@code null} for a shackled mob, otherwise the target
     */
    @ModifyVariable(method = "setTarget", at = @At("HEAD"), argsOnly = true)
    private @Nullable LivingEntity obsidia$keepShackledUnarmed(@Nullable LivingEntity target) {
        return target != null && Shackles.isDisarmed((Mob) (Object) this) ? null : target;
    }

    /**
     * Daylight does not set a mob in a cage on fire. The cage is looked for only in the rare ticks vanilla would light
     * the mob, so other mobs cost nothing.
     *
     * @param burns whether vanilla lights the mob in this tick
     * @return {@code false} for a mob in a cage, otherwise vanilla's answer
     */
    @ModifyReturnValue(method = "isSunBurnTick", at = @At("RETURN"))
    private boolean obsidia$keepCagedFromBurning(boolean burns) {
        return burns && !Cages.isInCage((Mob) (Object) this);
    }

    /**
     * Lets a mob held by a prison block that binds the hands ({@link Prisons#isHeld}) pick up nothing, which also saves
     * vanilla's search for items around it. The setting of the mob itself is not touched. Only a mob that picks items up
     * costs the check.
     *
     * @param picksUp whether the mob picks items up
     * @return {@code false} for a held mob, otherwise vanilla's answer
     */
    @ModifyExpressionValue(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Mob;canPickUpLoot()Z"))
    private boolean obsidia$bindHands(boolean picksUp) {
        return picksUp && !Prisons.isHeld((Mob) (Object) this);
    }

    /**
     * Leaves a found item for the head lying if the mob wears a sack or the item is one, and boots if it wears shackles.
     * Only picking an item up costs the check.
     *
     * @param stack    the found item
     * @param original vanilla's method
     * @return what the mob put on or took, empty if nothing
     */
    @WrapMethod(method = "equipItemIfPossible")
    private ItemStack obsidia$keepWorn(ItemStack stack, Operation<ItemStack> original) {
        Mob mob = (Mob) (Object) this;

        EquipmentSlot slot = mob.getEquipmentSlotForItem(stack);

        if (slot == EquipmentSlot.HEAD && (stack.is(ModItems.SACK) || Sacks.isSacked(mob)) || slot == EquipmentSlot.FEET && Shackles.isShackled(mob))
            return ItemStack.EMPTY;

        return original.call(stack);
    }
}
