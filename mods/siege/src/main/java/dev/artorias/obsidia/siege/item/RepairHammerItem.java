package dev.artorias.obsidia.siege.item;

import dev.artorias.obsidia.siege.config.SiegeConfig;
import dev.artorias.obsidia.siege.entity.siege.SiegeWeaponEntity;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Hammer that repairs any siege weapon: a right click on a damaged weapon gives back up to
 * {@link dev.artorias.obsidia.siege.config.RepairHammerConfig#healthPerUse} health points, each use costing one point
 * of the hammer's durability. Called from {@link SiegeWeaponEntity#interact}. The durability, the number of uses, is
 * {@link dev.artorias.obsidia.siege.config.RepairHammerConfig#uses}: the item is registered with
 * {@link #DEFAULT_USES} and the server writes the configured value into each hammer it ticks or uses
 * ({@link #applyConfiguredDurability}); clients see it through the synced stack.
 */
public class RepairHammerItem extends Item {
    /**
     * Default durability of the hammer, the number of uses; the registered item has it, the settings may change it.
     */
    public static final int DEFAULT_USES = 25;
    /**
     * Ticks after a use before the hammer can repair again.
     */
    public static final int COOLDOWN_TICKS = 10;

    /**
     * Creates the hammer item.
     *
     * @param properties item properties; the durability is set to {@link #DEFAULT_USES}
     */
    public RepairHammerItem(Properties properties) {
        super(properties.durability(DEFAULT_USES));
    }

    /**
     * Gives a hammer in an inventory the configured durability on the server.
     *
     * @param stack    the hammer stack
     * @param level    level of the holder
     * @param entity   entity whose inventory holds the hammer
     * @param slot     inventory slot, unused
     * @param selected whether the hammer is in the selected hotbar slot, unused
     */
    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (!level.isClientSide)
            applyConfiguredDurability(stack);
    }

    /**
     * Sets the hammer's maximum durability to {@link dev.artorias.obsidia.siege.config.RepairHammerConfig#uses} when
     * it differs. The spent uses are kept, but never reach the new maximum, so a lowered value does not break the hammer. A value equal to the
     * registered default leaves no component on the stack, so such hammers stack and compare like new ones. Called on
     * the server only; does nothing when the value already matches, so ticking costs one comparison.
     *
     * @param stack the hammer stack
     */
    public static void applyConfiguredDurability(ItemStack stack) {
        int maxDamage = Math.round(SiegeConfig.get().repairHammer.uses);

        if (stack.getMaxDamage() == maxDamage)
            return;

        int damage = Math.min(stack.getDamageValue(), maxDamage - 1);

        stack.set(DataComponents.MAX_DAMAGE, maxDamage);
        stack.setDamageValue(damage);
    }

    /**
     * Checks whether the player can repair the weapon with the hammer right now. Uses only state synced to clients
     * (weapon health, dying, the player's vehicle and item cooldowns), so a client answers the same as the server.
     *
     * @param weapon weapon the player clicked
     * @param player player holding the hammer
     * @return whether the weapon is damaged and not dying and the player neither rides it nor waits for the cooldown
     */
    public boolean canRepair(SiegeWeaponEntity weapon, Player player) {
        return !weapon.isDying() && weapon.getHealth() < weapon.getMaxHealth() && player.getVehicle() != weapon
                && !player.getCooldowns().isOnCooldown(this);
    }

    /**
     * Repairs the weapon with the hammer in the player's hand. A weapon at full health, a dying one, and a weapon the
     * player rides are left alone, so the click mounts as usual. On the server the weapon gets back
     * {@link dev.artorias.obsidia.siege.config.RepairHammerConfig#healthPerUse} health points at most, never more than
     * it lacks; the hammer takes the configured number of uses, loses one durability (breaking after its last use;
     * creative players spend none), starts its cooldown and the weapon plays its repair effects for everyone
     * ({@link SiegeWeaponEntity#playRepairEffects}).
     *
     * @param weapon weapon the player clicked
     * @param player player who clicked it
     * @param hand   hand holding the hammer
     * @return {@code PASS} when the weapon needs no repair or the player rides it, {@code CONSUME} while the hammer
     * cools down and after a repair on the server, {@code SUCCESS} for a repair on the client
     */
    public InteractionResult repair(SiegeWeaponEntity weapon, Player player, InteractionHand hand) {
        if (weapon.isDying() || weapon.getHealth() >= weapon.getMaxHealth() || player.getVehicle() == weapon)
            return InteractionResult.PASS;

        if (!canRepair(weapon, player))
            return InteractionResult.CONSUME;

        if (weapon.level().isClientSide)
            return InteractionResult.SUCCESS;

        ItemStack stack = player.getItemInHand(hand);

        applyConfiguredDurability(stack);

        weapon.setHealth(weapon.getHealth() + SiegeConfig.get().repairHammer.healthPerUse);
        stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
        player.getCooldowns().addCooldown(this, COOLDOWN_TICKS);
        weapon.playRepairEffects(player);

        return InteractionResult.CONSUME;
    }
}
