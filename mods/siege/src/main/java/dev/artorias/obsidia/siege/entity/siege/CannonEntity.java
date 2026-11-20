package dev.artorias.obsidia.siege.entity.siege;

import dev.artorias.obsidia.siege.config.CannonConfig;
import dev.artorias.obsidia.siege.config.SiegeConfig;
import dev.artorias.obsidia.siege.entity.projectile.CannonBallEntity;
import dev.artorias.obsidia.siege.entity.projectile.CannonGrapeshotEntity;
import dev.artorias.obsidia.siege.entity.projectile.CannonSmokeShellEntity;
import dev.artorias.obsidia.siege.entity.projectile.SiegeProjectileEntity;
import dev.artorias.obsidia.siege.registry.ModEntities;
import dev.artorias.obsidia.siege.registry.ModItems;
import dev.artorias.obsidia.siege.registry.ModTags;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animation.AnimatableManager;

/**
 * Cannon: 80 health by default, fires {@link #GRAPESHOT_PELLETS} {@link CannonGrapeshotEntity} pellets made from
 * grapeshot, a {@link CannonSmokeShellEntity} made from a smoke shell or a {@link CannonBallEntity} made from anything else in the {@code obsidia_siege:cannon_ammo} item tag. The gunner reloads it with the reload key for 5 seconds by default after every shot; when the reload ends
 * it takes one ammo item from the selected ammo bar cell and one {@link #PROPELLANT} from anywhere in the inventory,
 * which stay inside until the shot and drop when the cannon is destroyed. It has no animations, the reload shows only
 * on the gunner's crosshair, and the loaded ball is hidden in the barrel. The cannon turns and
 * tilts after the gunner's view at a limited speed, the gunner rolls it with the movement keys and every shot pushes
 * it back, half a block by default. Health, break
 * hardness, reload length, spread, damage and recoil come from {@link CannonConfig}.
 */
public class CannonEntity extends SiegeWeaponEntity {
    /**
     * Tuning of the cannon. Positions match {@code geo/entity/cannon.geo.json} in its rest pose: the {@code cannon}
     * bone turns around a pivot 3.275 pixels behind the origin, the {@code barrel} pivot lies 16.78 pixels high and
     * 2.2 pixels behind it after the tilt of the carriage, and {@code projectile_slot} is 22 pixels in front of it at
     * the muzzle. The {@code wheels} bone turns around the axle 8.48 pixels high, the rims are 8.5 pixels from it.
     * Its health, break hardness and reload length are the defaults of {@link CannonConfig}.
     */
    public static final SiegeWeaponProperties PROPERTIES = SiegeWeaponProperties.builder("cannon")
            .ammo(ModTags.CANNON_AMMO)
            .reloadSeconds(5)
            .fireSeconds(0.05F)
            .launchSeconds(0.05F)
            .pitch(-30, 10)
            .turnSpeed(90, 45)
            .rolling(1.5F, 8.5)
            .recoil(0.5, 0.25F)
            .seat(1.2, 0.5)
            .cameraOffset(0, 0.1, -0.2)
            .cameraFollowsPitch()
            .pivotOffsetPixels(3.275, 2.2)
            .ammoSlotPixels(16.78, 22, 0)
            .maxHealth(80)
            .breakHardness(5)
            .build();
    /**
     * Launch speed of the ball, in blocks per tick.
     */
    public static final float BALL_SPEED = 4.0F;
    /**
     * Farthest distance from the gunner's camera at which a shot lands on the crosshair point, in blocks, see
     * {@link #getAimDistance}.
     */
    public static final double AIM_DISTANCE = 64.0;
    /**
     * Number of pellets a grapeshot charge scatters into at the muzzle.
     */
    public static final int GRAPESHOT_PELLETS = 12;

    private static final float SHOT_SOUND_VOLUME = 2.0F;
    private static final float SHOT_SOUND_PITCH = 1.3F;
    private static final int SMOKE_PARTICLES = 10;
    private static final double SMOKE_SPREAD = 0.15;
    private static final double SMOKE_SPEED = 0.03;

    /**
     * Item spent on every shot besides the cannon ball.
     */
    public static final Item PROPELLANT = Items.GUNPOWDER;

    /**
     * Creates a cannon with {@link #PROPERTIES}.
     *
     * @param type  entity type of the cannon
     * @param level level the cannon exists in
     */
    public CannonEntity(EntityType<? extends CannonEntity> type, Level level) {
        super(type, level, PROPERTIES);
    }

    /**
     * Returns the cannon section of the settings.
     *
     * @return {@code SiegeConfig.get().cannon}
     */
    @Override
    protected CannonConfig getConfig() {
        return SiegeConfig.get().cannon;
    }

    /**
     * Returns the item that places a cannon.
     *
     * @return the cannon item
     */
    @Override
    protected Item getItem() {
        return ModItems.CANNON;
    }

    /**
     * Grapeshot becomes one {@link CannonGrapeshotEntity} pellet ({@link #launch} makes {@link #GRAPESHOT_PELLETS} of
     * them), a smoke shell a {@link CannonSmokeShellEntity}, every other ammo item a {@link CannonBallEntity}. All fall
     * as fast, so the shot is aimed the same way.
     *
     * @param ammo ammo item the projectile is made from
     * @return a new, not yet positioned or spawned pellet, cannon ball or smoke shell
     */
    @Override
    public SiegeProjectileEntity createProjectile(ItemStack ammo) {
        if (ammo.is(ModItems.CANNON_GRAPESHOT))
            return new CannonGrapeshotEntity(ModEntities.CANNON_GRAPESHOT, level(), ammo);

        if (ammo.is(ModItems.CANNON_SMOKE_SHELL))
            return new CannonSmokeShellEntity(ModEntities.CANNON_SMOKE_SHELL, level(), ammo);

        return new CannonBallEntity(ModEntities.CANNON_BALL, level(), ammo);
    }

    /**
     * The ball leaves at {@link #BALL_SPEED}.
     *
     * @return {@link #BALL_SPEED}, in blocks per tick
     */
    @Override
    protected float getLaunchSpeed() {
        return BALL_SPEED;
    }

    /**
     * The ball, the smoke shell and the grapeshot pellets fall half as fast as an arrow.
     *
     * @return {@link CannonBallEntity#GRAVITY}
     */
    @Override
    protected double getProjectileGravity() {
        return CannonBallEntity.GRAVITY;
    }

    /**
     * The cannon lands its shots on the crosshair up to {@link #AIM_DISTANCE}.
     *
     * @return {@link #AIM_DISTANCE}, in blocks
     */
    @Override
    protected double getAimDistance() {
        return AIM_DISTANCE;
    }

    /**
     * The loaded ball lies inside the barrel, so it is not drawn.
     *
     * @return always {@code false}
     */
    @Override
    public boolean showsLoadedAmmo() {
        return false;
    }

    /**
     * The cannon has no string to draw, so it makes no drawing sounds.
     *
     * @return always {@code false}
     */
    @Override
    protected boolean playsDrawSounds() {
        return false;
    }

    /**
     * The cannon has no animations, so its shots send no animation packet.
     *
     * @return always {@code false}
     */
    @Override
    protected boolean playsFireAnimation() {
        return false;
    }

    /**
     * Every shot spends gunpowder.
     *
     * @return {@link #PROPELLANT}
     */
    @Override
    public Item getPropellant() {
        return PROPELLANT;
    }

    /**
     * Fires only with both a ball and powder inside. Whatever is missing is first taken as in {@link #loadMissing}: a
     * ball from the selected ammo bar cell, powder from the inventory (creative players need them there too but do not
     * spend them). If either is still missing the shot does not happen, the cannon stays loaded with what it holds and
     * the gunner sees what is missing above the hotbar ({@link #reportMissing}): no balls at all, a selected cell
     * without a ball, no gunpowder, or a ball problem together with no gunpowder.
     *
     * @param gunner player who pressed the fire key, riding this cannon
     * @return whether both are inside and the shot goes ahead
     */
    @Override
    protected boolean prepareShot(Player gunner) {
        loadMissing(gunner);

        boolean missingBall = getLoadedAmmo().isEmpty();
        boolean missingPowder = !isPropellantLoaded();

        if (missingBall || missingPowder) {
            reportMissing(gunner, missingBall, missingPowder);
            return false;
        }

        return true;
    }

    /**
     * Base damage for the launched projectile, so that a direct hit deals {@link CannonConfig#ballDamage}, or for a
     * smoke shell {@link CannonConfig#smokeShellDamage}, or for a grapeshot pellet {@link CannonConfig#grapeshotDamage}.
     * Arrows, and so these projectiles, multiply their base damage by their speed, so it is divided by
     * {@link #BALL_SPEED} here.
     *
     * @param config     cannon settings the projectile is launched with
     * @param projectile the launched ball, smoke shell or pellet
     * @return base damage to set on the projectile
     */
    public static double baseDamageFor(CannonConfig config, SiegeProjectileEntity projectile) {
        float damage = projectile instanceof CannonGrapeshotEntity ? config.grapeshotDamage
                : projectile instanceof CannonSmokeShellEntity ? config.smokeShellDamage : config.ballDamage;

        return damage / BALL_SPEED;
    }

    /**
     * Takes the recoil distance from {@link CannonConfig#recoilDistance}.
     *
     * @return distance every shot pushes the cannon back, in blocks, from the settings
     */
    @Override
    protected double getConfiguredRecoilDistance() {
        return getConfig().recoilDistance;
    }

    /**
     * Launches the ball or the smoke shell from the muzzle at {@link #BALL_SPEED}, with the spread and the damage of
     * the projectile from {@link CannonConfig}, with the boom and
     * a puff of smoke at the muzzle, sent once by the server. Grapeshot launches {@link #GRAPESHOT_PELLETS} pellets
     * the same way, each with {@link CannonConfig#grapeshotInaccuracy} instead of the ball spread. The ball explodes,
     * the shell bursts and a pellet vanishes on its first hit, so none is ever picked up.
     *
     * @param gunner    the player who fired, may be null if they left the world meanwhile
     * @param ammo      the ammo item taken for the shot
     * @param tail      world position of the projectile's back at launch
     * @param direction normalized aim direction
     */
    @Override
    protected void launch(@Nullable Player gunner, ItemStack ammo, Vec3 tail, Vec3 direction) {
        CannonConfig config = getConfig();
        boolean grapeshot = ammo.is(ModItems.CANNON_GRAPESHOT);
        int count = grapeshot ? GRAPESHOT_PELLETS : 1;
        float inaccuracy = grapeshot ? config.grapeshotInaccuracy : config.ballInaccuracy;

        for (int i = 0; i < count; i++) {
            SiegeProjectileEntity projectile = createProjectile(ammo);
            Vec3 origin = tail.add(direction.scale(projectile.getTailOffset()));

            projectile.setBaseDamage(baseDamageFor(config, projectile));
            shootProjectile(projectile, origin, gunner, direction, BALL_SPEED, inaccuracy);
        }

        level().playSound(null, tail.x, tail.y, tail.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, SHOT_SOUND_VOLUME,
                SHOT_SOUND_PITCH);

        if (level() instanceof ServerLevel serverLevel)
            serverLevel.sendParticles(ParticleTypes.LARGE_SMOKE, tail.x, tail.y, tail.z, SMOKE_PARTICLES, SMOKE_SPREAD, SMOKE_SPREAD,
                    SMOKE_SPREAD, SMOKE_SPEED);
    }

    /**
     * The cannon has no animations.
     *
     * @param controllers registrar of animation controllers, left empty
     */
    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
    }
}
