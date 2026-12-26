package dev.artorias.obsidia.core.client.mixin;

import net.minecraft.client.model.AgeableListModel;
import org.spongepowered.asm.mixin.Mixin;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * Client accessor of the body parts of a vanilla model with a baby form and of how it scales and moves them for a
 * baby, so a mod can find parts of the body and draw something on a baby's body or head the same way.
 */
@Mixin(AgeableListModel.class)
public interface AgeableListModelAccessor {
    /**
     * Returns how many times smaller the body parts of a baby are drawn.
     *
     * @return the divisor of the body scale of a baby
     */
    @Accessor("babyBodyScale")
    float obsidia$getBabyBodyScale();

    /**
     * Returns how far down the body parts of a baby are moved after scaling, in model pixels.
     *
     * @return the body offset of a baby
     */
    @Accessor("bodyYOffset")
    float obsidia$getBodyYOffset();

    /**
     * Tells whether the head of a baby is scaled.
     *
     * @return {@code true} if it is drawn 1.5 / {@link #obsidia$getBabyHeadScale} times as large
     */
    @Accessor("scaleHead")
    boolean obsidia$isHeadScaled();

    /**
     * Returns the divisor of the scale of a baby's head.
     *
     * @return the divisor, used only if the head is scaled
     */
    @Accessor("babyHeadScale")
    float obsidia$getBabyHeadScale();

    /**
     * Returns how far down the head of a baby is moved after scaling, in model pixels.
     *
     * @return the head offset of a baby
     */
    @Accessor("babyYHeadOffset")
    float obsidia$getBabyYHeadOffset();

    /**
     * Returns how far back the head of a baby is moved after scaling, in model pixels.
     *
     * @return the head offset of a baby
     */
    @Accessor("babyZHeadOffset")
    float obsidia$getBabyZHeadOffset();

    /**
     * Returns the body parts of the model (everything but the head).
     *
     * @return the body parts
     */
    @Invoker("bodyParts")
    Iterable<ModelPart> obsidia$bodyParts();
}
