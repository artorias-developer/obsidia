package dev.artorias.obsidia.torture.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import dev.artorias.obsidia.torture.capture.Lock;
import dev.artorias.obsidia.torture.capture.Shackles;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Shackles. Bound to a key with an empty key ({@link KeyItem}), they are put on a weakened humanoid with a right
 * click and worn in the boots slot, which only a captor can fill; the rules live in {@link Shackles}, which the loader part calls before vanilla's entity interaction, so a
 * villager does not open its trades instead.
 */
public class ShacklesItem extends Item {
    private static final double NONE_LEFT = -1.0;

    /**
     * Creates the item.
     *
     * @param properties item properties
     */
    public ShacklesItem(Properties properties) {
        super(properties);
    }

    /**
     * Returns what the shackles do to an entity wearing them on the feet: it walks and runs slower by the current setting
     * and hits with no damage; vanilla skips attributes it does not have. The jump, the step and the reach have no
     * attributes in this version and are left to mixins. Asked by vanilla when they are put on or taken off, and when
     * their wearer is loaded; the client mixin of the item stack hides them in the tooltip.
     *
     * @param slot the slot the modifiers are asked for
     * @return the modifiers, all with the id {@link Shackles#MODIFIER_ID}
     */
    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        if (slot != EquipmentSlot.FEET)
            return super.getDefaultAttributeModifiers(slot);

        return ImmutableMultimap.of(Attributes.MOVEMENT_SPEED, createModifier(Shackles.getSlowdown()),
                Attributes.ATTACK_DAMAGE, createModifier(NONE_LEFT));
    }

    /**
     * Creates a modifier multiplying the total value of an attribute.
     *
     * @param amount share of the value added, -1 leaves nothing
     * @return the modifier
     */
    private static AttributeModifier createModifier(double amount) {
        return new AttributeModifier(Shackles.MODIFIER_ID, Shackles.MODIFIER_NAME, amount, AttributeModifier.Operation.MULTIPLY_TOTAL);
    }

    /**
     * Adds the name of the lock of bound shackles.
     *
     * @param stack   the shackles
     * @param level   level the tooltip is shown in, or null, unused
     * @param lines   tooltip lines to add to
     * @param flag    tooltip flags, unused
     */
    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        Lock.addTooltip(Lock.of(stack), lines);
    }
}
