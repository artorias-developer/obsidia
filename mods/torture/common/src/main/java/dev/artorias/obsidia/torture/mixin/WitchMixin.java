package dev.artorias.obsidia.torture.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.artorias.obsidia.torture.capture.Prisons;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Slice;

/**
 * Keeps a witch whose hands are tied by a prison block or who hangs on a gallows ({@link Prisons#cannotSwallow}) from drinking potions, which would
 * heal it or protect it from the fire of a burning stake.
 */
@Mixin(Witch.class)
public abstract class WitchMixin {
    /**
     * Shadow of the slowdown while drinking.
     */
    @Shadow
    @Final
    private static AttributeModifier SPEED_MODIFIER_DRINKING;

    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private WitchMixin() {
    }

    /**
     * Never lets such a witch choose a potion: vanilla asks chance before each of them.
     *
     * @param chance the random number, below the chance of a potion for one it drinks
     * @return 1 for such a witch, otherwise vanilla's number
     */
    @ModifyExpressionValue(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/RandomSource;nextFloat()F"),
            slice = @Slice(to = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/alchemy/PotionUtils;setPotion(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/alchemy/Potion;)Lnet/minecraft/world/item/ItemStack;")))
    private float obsidia$keepThirsty(float chance) {
        return Prisons.cannotSwallow((Witch) (Object) this) ? 1.0F : chance;
    }

    /**
     * Takes the potion away from a witch tied or hanged while it drinks, without its effect. Only a drinking
     * witch costs the check.
     *
     * @param drinking whether the witch drinks
     * @return {@code false} for such a witch, otherwise vanilla's answer
     */
    @ModifyExpressionValue(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/monster/Witch;isDrinkingPotion()Z"))
    private boolean obsidia$stopDrinking(boolean drinking) {
        Witch witch = (Witch) (Object) this;

        if (!drinking || !Prisons.cannotSwallow(witch))
            return drinking;

        AttributeInstance speed = witch.getAttribute(Attributes.MOVEMENT_SPEED);

        witch.setUsingItem(false);
        witch.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);

        if (speed != null)
            speed.removeModifier(SPEED_MODIFIER_DRINKING);

        return false;
    }
}
