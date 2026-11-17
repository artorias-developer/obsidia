package dev.artorias.obsidia.siege.entity.siege;

import dev.artorias.obsidia.siege.config.BallistaConfig;
import dev.artorias.obsidia.siege.config.SiegeConfig;
import dev.artorias.obsidia.siege.entity.projectile.BallistaArrowEntity;
import dev.artorias.obsidia.siege.entity.projectile.BallistaBoltEntity;
import dev.artorias.obsidia.siege.registry.ModEntities;
import dev.artorias.obsidia.siege.registry.ModItems;
import dev.artorias.obsidia.siege.registry.ModTags;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Ballista: 60 health by default (three rows of hearts), loads anything in the {@code obsidia_siege:ballista_ammo} item tag
 * (all vanilla arrows and the ballista arrow), reloads for 3 seconds by default and fires a {@link BallistaBoltEntity}.
 * Health, break hardness, reload length, spread and damage come from {@link BallistaConfig}.
 */
public class BallistaEntity extends SiegeWeaponEntity {
    /**
     * Tuning of the ballista; its health, break hardness and reload length are the defaults of {@link BallistaConfig}.
     */
    public static final SiegeWeaponProperties PROPERTIES = SiegeWeaponProperties.builder("ballista")
            .reloadSeconds(3)
            .fireSeconds(0.05F)
            .launchSeconds(0.05F)
            .pitch(-30, 20)
            .seat(1.3, 0.4)
            .cameraFollowsPitch()
            .ammoSlotPixels(14.4, 8, 1.1)
            .maxHealth(60)
            .build();
    /**
     * Launch speed of the bolt, in blocks per tick.
     */
    public static final float BOLT_SPEED = 6.0F;
    /**
     * Farthest distance from the gunner's camera at which a shot lands on the crosshair point, in blocks, see
     * {@link #getAimDistance}.
     */
    public static final double AIM_DISTANCE = 64.0;

    /**
     * Creates a ballista with {@link #PROPERTIES}. The bolt leaves on the first tick of the fire animation, when the
     * string snaps forward; the fire animation itself is one tick long (0.0417 s).
     *
     * @param type  entity type of the ballista
     * @param level level the ballista exists in
     */
    public BallistaEntity(EntityType<? extends BallistaEntity> type, Level level) {
        super(type, level, PROPERTIES);
    }

    /**
     * Returns the item that places a ballista.
     *
     * @return the ballista item
     */
    @Override
    protected Item getItem() {
        return ModItems.BALLISTA;
    }

    /**
     * Accepts items from the {@code obsidia_siege:ballista_ammo} tag.
     *
     * @param stack stack to check
     * @return whether the stack is not empty and is in the tag
     */
    @Override
    public boolean isAmmo(ItemStack stack) {
        return !stack.isEmpty() && stack.is(ModTags.BALLISTA_AMMO);
    }

    /**
     * The ballista arrow becomes a {@link BallistaArrowEntity} with its own model; vanilla arrows become a
     * {@link BallistaBoltEntity} carrying the arrow item (tipped and spectral effects included).
     *
     * @param ammo ammo item the projectile is made from
     * @return a new, not yet positioned or spawned projectile
     */
    @Override
    public BallistaBoltEntity createProjectile(ItemStack ammo) {
        if (ammo.is(ModItems.BALLISTA_ARROW))
            return new BallistaArrowEntity(ModEntities.BALLISTA_ARROW, level(), ammo);

        return new BallistaBoltEntity(ModEntities.BALLISTA_BOLT, level(), ammo);
    }

    /**
     * The bolt leaves at {@link #BOLT_SPEED}.
     *
     * @return {@link #BOLT_SPEED}, in blocks per tick
     */
    @Override
    protected float getLaunchSpeed() {
        return BOLT_SPEED;
    }

    /**
     * Vanilla arrows and the ballista arrow both fall 4 times slower than an arrow.
     *
     * @return {@link BallistaBoltEntity#GRAVITY}
     */
    @Override
    protected double getProjectileGravity() {
        return BallistaBoltEntity.GRAVITY;
    }

    /**
     * The ballista lands its shots on the crosshair up to {@link #AIM_DISTANCE}.
     *
     * @return {@link #AIM_DISTANCE}, in blocks
     */
    @Override
    protected double getAimDistance() {
        return AIM_DISTANCE;
    }

    /**
     * Base damage for the launched projectile: {@link BallistaConfig#arrowDamage} for a vanilla arrow (18 by default),
     * {@link BallistaConfig#ballistaArrowDamage} for the ballista arrow (36 by default). Arrows multiply their base
     * damage by their speed, so it is divided by {@link #BOLT_SPEED} here.
     *
     * @param ammo   ammo item being launched
     * @param config ballista settings the projectile is launched with
     * @return base damage to set on the projectile
     */
    public static double baseDamageFor(ItemStack ammo, BallistaConfig config) {
        double damage = ammo.is(ModItems.BALLISTA_ARROW) ? config.ballistaArrowDamage : config.arrowDamage;

        return damage / BOLT_SPEED;
    }

    /**
     * Takes the maximum health from {@link BallistaConfig#maxHealth}.
     *
     * @return maximum health points from the settings
     */
    @Override
    protected float getConfiguredMaxHealth() {
        return SiegeConfig.get().ballista.maxHealth;
    }

    /**
     * Takes the break hardness from {@link BallistaConfig#breakHardness}.
     *
     * @return block-like hardness from the settings
     */
    @Override
    protected float getBreakHardness() {
        return SiegeConfig.get().ballista.breakHardness;
    }

    /**
     * Takes the reload length from {@link BallistaConfig#reloadSeconds}.
     *
     * @return reload length in ticks from the settings, at least 1
     */
    @Override
    protected int getConfiguredReloadTicks() {
        return Math.max(1, Math.round(SiegeConfig.get().ballista.reloadSeconds * 20.0F));
    }

    /**
     * Takes auto reload from {@link BallistaConfig#autoReload}.
     *
     * @return whether the ballista reloads by itself, from the settings
     */
    @Override
    protected boolean isAutoReloadEnabled() {
        return SiegeConfig.get().ballista.autoReload;
    }

    /**
     * Launches the bolt with its tail at the given launch position at {@link #BOLT_SPEED}, with the spread and damage from
     * {@link BallistaConfig}. The bolt can be picked up again as its ammo item, by anyone if fired by a survival player
     * and only by creative players otherwise.
     *
     * @param gunner    the player who fired, may be null if they left the world meanwhile
     * @param ammo      the loaded ammo item
     * @param tail      world position of the projectile's tail at launch
     * @param direction normalized aim direction
     */
    @Override
    protected void launch(@Nullable Player gunner, ItemStack ammo, Vec3 tail, Vec3 direction) {
        BallistaConfig config = SiegeConfig.get().ballista;
        BallistaBoltEntity bolt = createProjectile(ammo);
        Vec3 origin = tail.add(direction.scale(bolt.getTailOffset()));

        bolt.setPos(origin);
        bolt.setBaseDamage(baseDamageFor(ammo, config));
        bolt.setOwner(gunner);
        bolt.pickup = gunner == null || gunner.getAbilities().instabuild
                ? AbstractArrow.Pickup.CREATIVE_ONLY
                : AbstractArrow.Pickup.ALLOWED;
        bolt.shoot(direction.x, direction.y, direction.z, BOLT_SPEED, config.boltInaccuracy);
        level().addFreshEntity(bolt);
        level().playSound(null, origin.x, origin.y, origin.z, SoundEvents.CROSSBOW_SHOOT, SoundSource.PLAYERS, 1.5F, 0.6F);
    }
}
