package dev.artorias.obsidia.torture.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import dev.artorias.obsidia.core.api.PlayerReach;
import dev.artorias.obsidia.torture.config.TortureConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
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
    private static final float COBWEB_SPEED = 15.0F;
    private static final float PLANT_SPEED = 1.5F;

    /**
     * Creates the item.
     *
     * @param properties item properties
     */
    public WhipItem(Properties properties) {
        super(properties);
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
     * Returns how fast the whip breaks a block: as fast as vanilla's swords, which this version keeps in the sword's class.
     *
     * @param stack the whip
     * @param state state of the block
     * @return the speed
     */
    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        if (state.is(Blocks.COBWEB))
            return COBWEB_SPEED;

        return state.is(BlockTags.SWORD_EFFICIENT) ? PLANT_SPEED : 1.0F;
    }

    /**
     * Lets cobwebs broken with the whip drop, like with a sword.
     *
     * @param state state of the block
     * @return {@code true} for a cobweb
     */
    @Override
    public boolean isCorrectToolForDrops(BlockState state) {
        return state.is(Blocks.COBWEB);
    }

    /**
     * Returns how far a player with the whip in the main hand reaches entities. This version has no reach attribute, so
     * the client looks for a target this far itself and the server accepts clicks and lands hits by it.
     *
     * @param player the player
     * @return the reach in blocks
     */
    public static double getReach(Player player) {
        return (player.getAbilities().instabuild ? PlayerReach.CREATIVE : PlayerReach.ENTITY) + EXTRA_REACH;
    }

    /**
     * Builds the modifier of the damage from the current settings. The game asks for it when the whip is taken in hand or
     * put away and {@link WhipStrikes} for every hit, so a changed setting applies to the next hit and costs nothing per
     * tick; it is removed by its id, so changing the setting while the whip is held leaves nothing behind. The client
     * hides it in the tooltip: it knows only its own settings, which may differ from those of the server.
     *
     * @param slot the equipment slot
     * @return for the main hand the modifier that makes a player's hit deal {@code whip.damage}, otherwise vanilla's
     */
    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        if (slot != EquipmentSlot.MAINHAND)
            return super.getDefaultAttributeModifiers(slot);

        return ImmutableMultimap.of(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Weapon modifier",
                Math.max(TortureConfig.get().whip.damage, HARMLESS_DAMAGE) - HAND_DAMAGE, AttributeModifier.Operation.ADDITION));
    }
}
