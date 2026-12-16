package dev.artorias.obsidia.torture.item;

import dev.artorias.obsidia.torture.ObsidiaTorture;
import dev.artorias.obsidia.torture.config.TortureConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Whip, a melee weapon that reaches farther than others. Its damage is the {@code whip.damage} setting. Blocks
 * it treats like a sword.
 */
public class WhipItem extends Item {
    /**
     * How much farther a player with the whip in the main hand hits, in blocks: as far as the tip of the drawn lash gets
     * at full stretch.
     */
    public static final double EXTRA_REACH = 3.0;
    /**
     * How much longer than vanilla's the swing of the whip is drawn, in ticks.
     */
    public static final int EXTRA_SWING_TICKS = 6;
    /**
     * Damage of a player's bare hand, which the modifier of the whip is added to.
     */
    private static final double HAND_DAMAGE = 1.0;
    /**
     * Damage of a hit when the setting is 0: vanilla drops a hit without damage, with its red flash, sound and knockback,
     * while this much is lost in the rounding of the health, so the hit takes none.
     */
    private static final double HARMLESS_DAMAGE = 1.0E-15;
    private static final ResourceLocation REACH_ID = ObsidiaTorture.REGISTRAR.id("whip_reach");

    /**
     * Creates the item. Its own attribute component stays empty, so the game asks
     * {@link #getDefaultAttributeModifiers()}, and hides the damage in the tooltip: a client knows only its own
     * settings, which may differ from those of the server. Its tool component is the one of vanilla's swords.
     *
     * @param properties item properties
     */
    public WhipItem(Properties properties) {
        super(properties.attributes(ItemAttributeModifiers.EMPTY.withTooltip(false))
                .component(DataComponents.TOOL, Items.WOODEN_SWORD.components().get(DataComponents.TOOL)));
    }

    /**
     * Keeps a creative player from breaking blocks with the whip, like with a sword. Asked on both sides.
     *
     * @param state  state of the block
     * @param level  level of the block
     * @param pos    position of the block
     * @param player player hitting the block
     * @return {@code false} in creative mode
     */
    @Override
    public boolean canAttackBlock(BlockState state, Level level, BlockPos pos, Player player) {
        return !player.isCreative();
    }

    /**
     * Builds the modifiers of the damage, from the current settings, and of the reach, which vanilla syncs to the
     * player. The game asks for them when the whip is taken in hand or put away and {@link WhipStrikes} for every
     * hit, so a changed setting applies to the next hit and costs nothing per tick; they are removed by their ids, so changing the setting while the whip is held
     * leaves nothing behind.
     *
     * @return the modifiers that make a player's hit deal {@code whip.damage} and reach {@link #EXTRA_REACH} farther
     */
    @Override
    @SuppressWarnings("deprecation")
    public ItemAttributeModifiers getDefaultAttributeModifiers() {
        return ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_ID,
                        Math.max(TortureConfig.get().whip.damage, HARMLESS_DAMAGE) - HAND_DAMAGE, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ENTITY_INTERACTION_RANGE, new AttributeModifier(REACH_ID, EXTRA_REACH,
                        AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .build();
    }
}
