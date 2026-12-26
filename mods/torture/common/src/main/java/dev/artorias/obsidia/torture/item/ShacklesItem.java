package dev.artorias.obsidia.torture.item;

import dev.artorias.obsidia.torture.capture.Lock;
import dev.artorias.obsidia.torture.capture.Shackles;
import dev.artorias.obsidia.torture.registry.ModDataComponents;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;

/**
 * Shackles. Bound to a key with an empty key ({@link KeyItem}), they are put on a weakened humanoid with a right
 * click and worn in the boots slot, which only a captor can fill; the rules live in {@link Shackles}, which the loader part calls before vanilla's entity interaction, so a
 * villager does not open its trades instead.
 */
public class ShacklesItem extends Item {
    private static final double NONE_LEFT = -1.0;
    private static final double STEP_UP = 0.5;

    /**
     * Creates the item. Its own attribute component stays empty, so the game asks {@link #getDefaultAttributeModifiers()},
     * and shows none of it in the tooltip.
     *
     * @param properties item properties
     */
    public ShacklesItem(Properties properties) {
        super(properties.attributes(ItemAttributeModifiers.EMPTY.withTooltip(false)));
    }

    /**
     * Returns what the shackles do to an entity wearing them on the feet: it walks and runs slower by the current setting,
     * cannot jump but steps up a whole block, reaches no entity and hits with no damage; vanilla skips attributes it does not have. Asked by vanilla when
     * they are put on or taken off, and when their wearer is loaded.
     *
     * @return the modifiers, all with the id {@link Shackles#MODIFIER_ID}
     */
    @Override
    @SuppressWarnings("deprecation")
    public ItemAttributeModifiers getDefaultAttributeModifiers() {
        return ItemAttributeModifiers.builder()
                .add(Attributes.MOVEMENT_SPEED, createModifier(Shackles.getSlowdown()), EquipmentSlotGroup.FEET)
                .add(Attributes.JUMP_STRENGTH, createModifier(NONE_LEFT), EquipmentSlotGroup.FEET)
                .add(Attributes.STEP_HEIGHT, new AttributeModifier(Shackles.MODIFIER_ID, STEP_UP, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.FEET)
                .add(Attributes.ENTITY_INTERACTION_RANGE, createModifier(NONE_LEFT), EquipmentSlotGroup.FEET)
                .add(Attributes.ATTACK_DAMAGE, createModifier(NONE_LEFT), EquipmentSlotGroup.FEET)
                .build();
    }

    /**
     * Creates a modifier multiplying the total value of an attribute.
     *
     * @param amount share of the value added, -1 leaves nothing
     * @return the modifier
     */
    private static AttributeModifier createModifier(double amount) {
        return new AttributeModifier(Shackles.MODIFIER_ID, amount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    /**
     * Adds the name of the lock of bound shackles.
     *
     * @param stack   the shackles
     * @param context tooltip context, unused
     * @param lines   tooltip lines to add to
     * @param flag    tooltip flags, unused
     */
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        Lock.addTooltip(stack.get(ModDataComponents.LOCK), lines);
    }
}
