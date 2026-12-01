package dev.artorias.obsidia.siege.item;

import dev.artorias.obsidia.siege.config.RepairHammerConfig;
import dev.artorias.obsidia.siege.config.SiegeConfig;
import dev.artorias.obsidia.siege.entity.siege.base.SiegeWeaponEntity;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Hammer that repairs any siege weapon: a right click on a damaged weapon gives back up to
 * {@link RepairHammerConfig#healthPerUse} health points, each use costing one point
 * of the hammer's durability. Called from {@link SiegeWeaponEntity#interact}. The durability is fixed at {@link #USES},
 * like that of vanilla tools, so no hammer stack ever needs to be updated.
 */
public class RepairHammerItem extends Item {
    /**
     * Durability of the hammer, the number of uses.
     */
    public static final int USES = 25;

    /**
     * Creates the hammer item.
     *
     * @param properties item properties; the durability is set to {@link #USES}
     */
    public RepairHammerItem(Properties properties) {
        super(properties.durability(USES));
    }

    /**
     * Checks whether the weapon is one the player can repair: damaged, not dying and not ridden by the player. Uses
     * only state synced to clients, so a client answers the same as the server.
     *
     * @param weapon weapon the player clicked
     * @param player player holding the hammer
     * @return whether the weapon is damaged and not dying and the player does not ride it
     */
    private static boolean needsRepair(SiegeWeaponEntity weapon, Player player) {
        return !weapon.isDying() && weapon.getHealth() < weapon.getMaxHealth() && player.getVehicle() != weapon;
    }

    /**
     * Repairs the weapon with the hammer in the player's hand. A weapon at full health, a dying one, and a weapon the
     * player rides are left alone, so the click mounts as usual. On the server the weapon gets back
     * {@link RepairHammerConfig#healthPerUse} health points at most, never more than
     * it lacks; the hammer loses one durability (breaking after its last use;
     * creative players spend none), starts its cooldown of
     * {@link RepairHammerConfig#cooldownSeconds} (sent to the player's client by vanilla, which shows it on the item
     * and refuses clicks until it ends) and the weapon plays its repair effects for everyone
     * ({@link SiegeWeaponEntity#playRepairEffects}).
     *
     * @param weapon weapon the player clicked
     * @param player player who clicked it
     * @param hand   hand holding the hammer
     * @return {@code PASS} when the weapon needs no repair or the player rides it, {@code CONSUME} while the hammer
     * cools down and after a repair on the server, {@code SUCCESS} for a repair on the client
     */
    public InteractionResult repair(SiegeWeaponEntity weapon, Player player, InteractionHand hand) {
        if (!needsRepair(weapon, player))
            return InteractionResult.PASS;

        if (player.getCooldowns().isOnCooldown(this))
            return InteractionResult.CONSUME;

        if (weapon.level().isClientSide)
            return InteractionResult.SUCCESS;

        ItemStack stack = player.getItemInHand(hand);

        RepairHammerConfig config = SiegeConfig.get().repairHammer;

        weapon.setHealth(weapon.getHealth() + config.healthPerUse);
        stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
        player.getCooldowns().addCooldown(this, config.getCooldownTicks());
        weapon.playRepairEffects(player);

        return InteractionResult.CONSUME;
    }
}
