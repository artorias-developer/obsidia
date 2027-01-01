package dev.artorias.obsidia.torture.item;

import dev.artorias.obsidia.core.api.PlayerReach;
import dev.artorias.obsidia.torture.mixin.LivingEntityAccessor;
import dev.artorias.obsidia.torture.registry.ModItems;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * Hits of players with the whip on their way: the click starts the windup, the damage is dealt when the lash cracks at
 * the target, in the middle of the swing. The hit is vanilla's attack with the cooldown the player had at the click, so
 * damage, critical hits, enchantments and protection of players work as usual. It misses if by then the target got out
 * of reach or either of them is gone, or the player no longer holds the whip.
 */
public final class WhipStrikes {
    /**
     * How far beyond the reach of the player the target may be when the lash cracks, in blocks; it makes up for the
     * delay of the connection.
     */
    public static final double REACH_TOLERANCE = 1.0;

    private static final int EARLY_TICKS = 2;
    private static final List<Strike> STRIKES = new ArrayList<>();
    private static boolean landing;

    /**
     * Prevents instantiation; the class only holds the rules and the hits on their way.
     */
    private WhipStrikes() {
    }

    /**
     * Returns the tick of a swing with the whip in which the lash cracks.
     *
     * @param swingDuration length of the whole swing, in ticks
     * @return ticks from the start of the swing
     */
    public static int getCrackTick(int swingDuration) {
        return swingDuration / 2;
    }

    /**
     * Tells whether a hit of a whip lands right now, during vanilla's attack. Server thread only.
     *
     * @return {@code true} inside that attack
     */
    public static boolean isLanding() {
        return landing;
    }

    /**
     * Takes over an attack of a player with the whip. The client only skips it, the server lets it land later. A click
     * while the last hit is on its way is ignored like the swing clients do not show, unless that hit is about to land:
     * packets may arrive a little closer together than they were sent, so it then lands at once.
     *
     * @param player the attacking player
     * @param target the attacked entity
     * @return {@code false} if vanilla should attack now: without a whip or when a hit lands
     */
    public static boolean delay(Player player, Entity target) {
        if (!player.getMainHandItem().is(ModItems.WHIP))
            return false;

        if (!(player instanceof ServerPlayer attacker))
            return player.level().isClientSide;

        if (landing)
            return false;

        int now = attacker.server.getTickCount();

        for (int index = 0; index < STRIKES.size(); index++) {
            Strike strike = STRIKES.get(index);

            if (strike.player() != attacker)
                continue;

            if (strike.landTick() - now > EARLY_TICKS)
                return true;

            STRIKES.remove(index);
            land(strike);
            break;
        }

        LivingEntityAccessor accessor = (LivingEntityAccessor) attacker;
        int duration = accessor.obsidia$getSwingDuration() + WhipItem.EXTRA_SWING_TICKS;

        STRIKES.add(new Strike(attacker, target, accessor.obsidia$getAttackStrengthTicker(), now + getCrackTick(duration)));
        attacker.resetAttackStrengthTicker();
        return true;
    }

    /**
     * Lands the hits whose time has come. Called by the loader part at the end of every server tick; without hits on
     * their way it costs one comparison.
     *
     * @param server the server
     */
    public static void tick(MinecraftServer server) {
        if (STRIKES.isEmpty())
            return;

        for (int index = STRIKES.size() - 1; index >= 0; index--) {
            Strike strike = STRIKES.get(index);

            if (strike.player().server == server && strike.landTick() > server.getTickCount())
                continue;

            STRIKES.remove(index);

            if (strike.player().server == server)
                land(strike);
        }
    }

    /**
     * Forgets the hits still on their way, which would keep the players and levels of a stopped server in memory. Called by
     * the loader part when the server has stopped.
     */
    public static void clear() {
        STRIKES.clear();
    }

    /**
     * Deals the damage of a hit if the target is still there (not killed or removed during the delay) and can still be
     * reached. The cooldown counts on from the click.
     *
     * @param strike the hit
     */
    private static void land(Strike strike) {
        ServerPlayer player = strike.player();
        Entity target = strike.target();

        if (player.isRemoved() || !player.isAlive() || player.isSpectator() || !player.getMainHandItem().is(ModItems.WHIP)
                || !target.isAlive() || player.level() != target.level() || !PlayerReach.canReachEntity(player, target, WhipItem.EXTRA_REACH + REACH_TOLERANCE))
            return;

        LivingEntityAccessor accessor = (LivingEntityAccessor) player;
        int sinceClick = accessor.obsidia$getAttackStrengthTicker();

        refreshDamage(player);
        accessor.obsidia$setAttackStrengthTicker(strike.cooldown());
        landing = true;

        try {
            player.attack(target);
        } finally {
            landing = false;
        }

        accessor.obsidia$setAttackStrengthTicker(sinceClick);
    }

    /**
     * Gives the player the damage the held whip has by the current settings: vanilla took it when the whip came into the
     * hand, and the setting may have changed since.
     *
     * @param player the player holding the whip
     */
    private static void refreshDamage(ServerPlayer player) {
        AttributeInstance damage = player.getAttribute(Attributes.ATTACK_DAMAGE);

        for (AttributeModifier modifier : player.getMainHandItem().getAttributeModifiers(EquipmentSlot.MAINHAND).get(Attributes.ATTACK_DAMAGE)) {
            damage.removeModifier(modifier.getId());
            damage.addTransientModifier(modifier);
        }
    }

    /**
     * One hit on its way.
     *
     * @param player   the attacking player
     * @param target   the attacked entity
     * @param cooldown ticks between the attack before and the click
     * @param landTick server tick in which the lash cracks
     */
    private record Strike(ServerPlayer player, Entity target, int cooldown, int landTick) {
    }
}
