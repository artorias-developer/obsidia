package dev.artorias.obsidia.siege.effect;

import dev.artorias.obsidia.siege.ObsidiaSiege;
import dev.artorias.obsidia.siege.config.SiegeConfig;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

/**
 * Entangled: the legs are bound by the ropes of a ballista bola
 * ({@link dev.artorias.obsidia.siege.entity.projectile.BallistaBolaEntity}). Unlike vanilla slowness it changes only
 * {@link Attributes#MOVEMENT_SPEED}, by {@link dev.artorias.obsidia.siege.config.BallistaConfig#entangleSlowdown}
 * percent, through one attribute modifier that vanilla adds when the effect starts and removes when it ends; the flying
 * speed and everything else stay untouched, so mods computing speed their own way are not affected. The amplifier is
 * ignored.
 */
public class EntangledEffect extends MobEffect {
    /**
     * Name of the movement speed modifier of the effect.
     */
    public static final String MODIFIER_NAME = ObsidiaSiege.REGISTRAR.id("entangled").toString();
    /**
     * Id of the movement speed modifier of the effect, derived from its name so it stays the same in every game.
     */
    public static final UUID MODIFIER_ID = UUID.nameUUIDFromBytes(MODIFIER_NAME.getBytes(StandardCharsets.UTF_8));
    /**
     * Colour of the effect, the colour of the rope.
     */
    public static final int COLOR = 0xA88A5E;

    private static final double PERCENT = 100.0;

    /**
     * Creates the harmful effect.
     */
    public EntangledEffect() {
        super(MobEffectCategory.HARMFUL, COLOR);
    }

    /**
     * Adds the movement speed modifier with the slowdown from the settings at the moment the effect starts. The modifier
     * is permanent, so it is saved with the entity's attributes and stays the same after a reload, like those of vanilla
     * effects. Vanilla calls this only on the server.
     *
     * @param entity     entity the effect starts on, unused
     * @param attributes attributes of the entity the effect starts on
     * @param amplifier  amplifier of the effect, unused
     */
    @Override
    public void addAttributeModifiers(LivingEntity entity, AttributeMap attributes, int amplifier) {
        AttributeInstance speed = attributes.getInstance(Attributes.MOVEMENT_SPEED);

        if (speed == null)
            return;

        speed.removeModifier(MODIFIER_ID);
        speed.addPermanentModifier(new AttributeModifier(MODIFIER_ID, MODIFIER_NAME,
                -SiegeConfig.get().ballista.entangleSlowdown / PERCENT, AttributeModifier.Operation.MULTIPLY_TOTAL));
    }

    /**
     * Removes the movement speed modifier when the effect ends or is cleared.
     *
     * @param entity     entity the effect ends on, unused
     * @param attributes attributes of the entity the effect ends on
     * @param amplifier  amplifier of the effect, unused
     */
    @Override
    public void removeAttributeModifiers(LivingEntity entity, AttributeMap attributes, int amplifier) {
        AttributeInstance speed = attributes.getInstance(Attributes.MOVEMENT_SPEED);

        if (speed != null)
            speed.removeModifier(MODIFIER_ID);
    }
}
