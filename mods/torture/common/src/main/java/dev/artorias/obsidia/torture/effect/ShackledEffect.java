package dev.artorias.obsidia.torture.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/**
 * Shackled: only the icon of the ball and chain among the effects of the own player. It does nothing itself, the worn item
 * does ({@link dev.artorias.obsidia.torture.item.ShacklesItem}), and the server never gives it: the client of the wearer
 * shows it as long as the shackles are worn, so milk or a command cannot separate the two.
 */
public class ShackledEffect extends MobEffect {
    /**
     * Colour of the effect, the colour of the iron.
     */
    public static final int COLOR = 0x7F8A99;

    /**
     * Creates the harmful effect.
     */
    public ShackledEffect() {
        super(MobEffectCategory.HARMFUL, COLOR);
    }
}
