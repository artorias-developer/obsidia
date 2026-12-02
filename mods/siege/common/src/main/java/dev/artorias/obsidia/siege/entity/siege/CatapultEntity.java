package dev.artorias.obsidia.siege.entity.siege;

import dev.artorias.obsidia.core.api.ModelUnits;
import dev.artorias.obsidia.siege.config.CatapultConfig;
import dev.artorias.obsidia.siege.config.SiegeConfig;
import dev.artorias.obsidia.siege.entity.projectile.CatapultBeehiveEntity;
import dev.artorias.obsidia.siege.entity.projectile.CatapultBoulderEntity;
import dev.artorias.obsidia.siege.entity.projectile.CatapultFirePotEntity;
import dev.artorias.obsidia.siege.entity.projectile.base.SiegeProjectileEntity;
import dev.artorias.obsidia.siege.entity.projectile.CatapultStoneBundleEntity;
import dev.artorias.obsidia.siege.entity.projectile.ThrownPassengerEntity;
import dev.artorias.obsidia.siege.entity.siege.base.SiegeWeaponEntity;
import dev.artorias.obsidia.siege.entity.siege.base.SiegeWeaponProperties;
import dev.artorias.obsidia.siege.registry.ModEntities;
import dev.artorias.obsidia.siege.registry.ModItems;
import dev.artorias.obsidia.siege.registry.ModTags;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Catapult: 240 health by default, throws a {@link CatapultBoulderEntity}, or a {@link CatapultStoneBundleEntity} for a stone
 * bundle, made from anything in the {@code obsidia_siege:catapult_ammo} item tag. The gunner winds the arm down with the reload key for 5 seconds by
 * default; when the reload ends one ammo item from the selected ammo bar cell lies in the cup, and the fire key
 * releases the arm. The boulder always leaves at 45 degrees above the horizon towards the point under the crosshair
 * ({@link SiegeWeaponEntity#getThrowTarget}) and is thrown as hard as needed to land there, between {@link #MIN_THROW_SPEED}
 * and {@link #MAX_THROW_SPEED} ({@link #throwSpeedFor}). The whole catapult turns
 * after the gunner's view at a limited speed and the gunner rolls it with the movement keys; it has no recoil.
 * A second player can sit in the cup in place of the boulder ({@link #SEAT_AMMO}), moves with the arm and is thrown
 * by the next shot exactly like a boulder, riding a {@link ThrownPassengerEntity} ({@link #launchPassenger}). Health,
 * break hardness, reload length, spread, boulder and fragment damage, crater size and the seat in the cup come from
 * {@link CatapultConfig}.
 */
public class CatapultEntity extends SiegeWeaponEntity {
    /**
     * Number of times the speed range is halved when choosing the speed of a throw.
     */
    public static final int SPEED_SEARCH_STEPS = 24;
    /**
     * Angle the arm turns back by while it is wound down, in degrees, as in the {@code reload} animation, which turns
     * it at an even speed.
     */
    public static final float ARM_SWING_DEGREES = 70.0F;
    /**
     * Height of {@code projectile_slot} above the pivot of the {@code arm} bone with the arm up, in blocks (53.85 px).
     */
    public static final double ARM_SLOT_UP = 53.85354 / ModelUnits.PIXELS_PER_BLOCK;
    /**
     * Distance of {@code projectile_slot} behind the pivot of the {@code arm} bone with the arm up, in blocks
     * (7.90 px).
     */
    public static final double ARM_SLOT_BACK = 7.89596 / ModelUnits.PIXELS_PER_BLOCK;
    /**
     * Tuning of the catapult. Positions match {@code geo/entity/catapult.geo.json} in its rest pose, with the arm up as
     * it is when the boulder leaves: the {@code catapult} bone turns around a pivot 4.52 pixels in front of the origin
     * and {@code projectile_slot}, the bottom of the cup, lies 59.97 pixels high and 1.34 pixels behind that pivot. The
     * wheel bones turn around the axles 6.1 pixels high, the rims are 6 pixels from them. The gunner stands behind the
     * frame on the left, clear of the cup when the arm is wound down; the first-person camera stays 0.4 blocks behind the gunner's eyes, so the view looks past the arm. Its health, break hardness and reload length are the defaults
     * of {@link CatapultConfig}. A second player can sit in the cup in place of the boulder.
     */
    public static final SiegeWeaponProperties PROPERTIES = SiegeWeaponProperties.builder("catapult")
            .aimBones("catapult", null)
            .ammo(ModTags.CATAPULT_AMMO)
            .reloadSeconds(5)
            .fireSeconds(0.55F)
            .launchSeconds(0.05F)
            .pitch(-30, 15)
            .turnSpeed(30, 0)
            .lob(45)
            .rolling(1.0F, 6.0)
            .seat(3.0, 0.5, -1.8)
            .cameraOffset(0, 0, -0.4)
            .pivotOffsetPixels(-4.52, 1.34)
            .ammoSlotPixels(59.97, 0, 0)
            .maxHealth(240)
            .ammoSeat()
            .breakHardness(4)
            .build();
    /**
     * Launch speed of the boulder in the weakest throw, in blocks per tick; a target closer than this throw reaches is
     * overshot.
     */
    public static final float MIN_THROW_SPEED = 0.85F;
    /**
     * Launch speed of the boulder in the strongest throw, in blocks per tick; a target farther than this throw reaches
     * is not reached.
     */
    public static final float MAX_THROW_SPEED = 3.72F;
    /**
     * Farthest distance from the gunner's camera at which the catapult finds the point under the crosshair it throws
     * at, in blocks, see {@link #getAimDistance}.
     */
    public static final double AIM_DISTANCE = 192.0;

    private static final float THROW_SOUND_VOLUME = 2.0F;
    private static final float THROW_SOUND_PITCH = 0.5F;

    /**
     * Creates a catapult with {@link #PROPERTIES}. The boulder leaves on the first tick of the fire animation, when the
     * arm swings up; the fire animation itself is one tick long (0.0417 s).
     *
     * @param type  entity type of the catapult
     * @param level level the catapult exists in
     */
    public CatapultEntity(EntityType<? extends CatapultEntity> type, Level level) {
        super(type, level, PROPERTIES);
    }

    /**
     * Returns the catapult section of the settings.
     *
     * @return {@code SiegeConfig.get().catapult}
     */
    @Override
    protected CatapultConfig getConfig() {
        return SiegeConfig.get().catapult;
    }

    /**
     * Returns the item that places a catapult.
     *
     * @return the catapult item
     */
    @Override
    protected Item getItem() {
        return ModItems.CATAPULT;
    }

    /**
     * A stone bundle becomes a {@link CatapultStoneBundleEntity}, a fire pot a {@link CatapultFirePotEntity}, a beehive a
     * {@link CatapultBeehiveEntity}, every other ammo item a {@link CatapultBoulderEntity}. All of them fall as fast as an
     * arrow, so the throw is aimed the same way.
     *
     * @param ammo ammo item the projectile is made from
     * @return a new, not yet positioned or spawned boulder, stone bundle, fire pot or beehive
     */
    @Override
    public SiegeProjectileEntity createProjectile(ItemStack ammo) {
        if (ammo.is(ModItems.CATAPULT_STONE_BUNDLE))
            return new CatapultStoneBundleEntity(ModEntities.CATAPULT_STONE_BUNDLE, level(), ammo);

        if (ammo.is(ModItems.CATAPULT_FIRE_POT))
            return new CatapultFirePotEntity(ModEntities.CATAPULT_FIRE_POT, level(), ammo);

        if (ammo.is(ModItems.CATAPULT_BEEHIVE))
            return new CatapultBeehiveEntity(ModEntities.CATAPULT_BEEHIVE, level(), ammo);

        return new CatapultBoulderEntity(ModEntities.CATAPULT_BOULDER, level(), ammo);
    }

    /**
     * The catapult throws at the point under the crosshair up to {@link #AIM_DISTANCE}.
     *
     * @return {@link #AIM_DISTANCE}, in blocks
     */
    @Override
    protected double getAimDistance() {
        return AIM_DISTANCE;
    }

    /**
     * Chooses the launch speed that makes the boulder land on the target: the boulder flies like an arrow (each tick it
     * moves by its velocity, which then keeps {@link #AIR_DRAG} of itself and falls by
     * {@link CatapultBoulderEntity#GRAVITY}), so its height where it passes over the target grows with the speed, and
     * the speed is found by halving the range between {@link #MIN_THROW_SPEED} and
     * {@link #MAX_THROW_SPEED}. A target out of reach gets the strongest throw, one closer than the
     * weakest throw lands the weakest.
     *
     * @param origin    world position of the boulder's centre at launch
     * @param direction normalized launch direction, pointing at the target horizontally
     * @param target    world point the boulder should land on
     * @return launch speed in blocks per tick
     */
    public static float throwSpeedFor(Vec3 origin, Vec3 direction, Vec3 target) {
        double distance = target.subtract(origin).horizontalDistance();
        double height = target.y - origin.y;
        double horizontal = direction.horizontalDistance();
        float low = MIN_THROW_SPEED;
        float high = MAX_THROW_SPEED;

        if (heightOver(high, horizontal, direction.y, distance, CatapultBoulderEntity.GRAVITY) < height)
            return high;

        if (heightOver(low, horizontal, direction.y, distance, CatapultBoulderEntity.GRAVITY) >= height)
            return low;

        for (int step = 0; step < SPEED_SEARCH_STEPS; step++) {
            float middle = (low + high) / 2.0F;

            if (heightOver(middle, horizontal, direction.y, distance, CatapultBoulderEntity.GRAVITY) < height)
                low = middle;
            else
                high = middle;
        }

        return high;
    }

    /**
     * Follows a thrown boulder tick by tick, as {@link #heightOver} does, and returns how far it flies horizontally
     * before it comes down to the given height.
     *
     * @param speed      launch speed in blocks per tick
     * @param horizontal horizontal part of the normalized launch direction
     * @param vertical   vertical part of the normalized launch direction
     * @param height     height relative to the launch point it comes down to, in blocks
     * @return horizontal distance from the launch point, in blocks; where it is highest when it never rises to the
     *         height
     */
    private static double rangeAt(float speed, double horizontal, double vertical, double height) {
        double x = 0.0;
        double y = 0.0;
        double velocityX = speed * horizontal;
        double velocityY = speed * vertical;

        for (int tick = 0; tick < MAX_FLIGHT_TICKS; tick++) {
            double nextX = x + velocityX;
            double nextY = y + velocityY;

            if (velocityY <= 0.0) {
                if (y < height)
                    return x;

                if (nextY < height)
                    return x + (nextX - x) * (y - height) / (y - nextY);
            }

            x = nextX;
            y = nextY;
            velocityX *= AIR_DRAG;
            velocityY = velocityY * AIR_DRAG - CatapultBoulderEntity.GRAVITY;
        }

        return x;
    }

    /**
     * Finds the point on the horizontal line of view, the line through the crosshair point along the catapult's yaw,
     * that lies the given horizontal distance from the launch point, ahead of the crosshair point when the distance
     * is longer and before it when shorter. When the whole line lies farther away (the gunner stands to the side of
     * the cup), the point of the line nearest to the launch point is taken.
     *
     * @param start    launch point
     * @param target   crosshair point
     * @param forward  normalized horizontal direction of the catapult's yaw
     * @param distance horizontal distance from the launch point, in blocks
     * @return the point on the line, at the height of the crosshair point
     */
    private static Vec3 pointAtDistance(Vec3 start, Vec3 target, Vec3 forward, double distance) {
        Vec3 offset = new Vec3(target.x - start.x, 0.0, target.z - start.z);
        double along = offset.dot(forward);
        double discriminant = along * along - offset.lengthSqr() + distance * distance;
        double shift = -along + Math.sqrt(Math.max(0.0, discriminant));

        return target.add(forward.scale(shift));
    }

    /**
     * Base damage for the thrown projectile, which its direct hit deals exactly (see
     * {@link SiegeProjectileEntity#isModAmmo()}): {@link CatapultConfig#boulderDamage}, or for a stone bundle, whose
     * fragments keep it, {@link CatapultConfig#fragmentDamage} per fragment, or for a fire pot
     * {@link CatapultConfig#firePotDamage}, or for a beehive {@link CatapultConfig#beehiveDamage}.
     *
     * @param config     catapult settings the projectile is thrown with
     * @param projectile the thrown projectile
     * @return base damage to set on the projectile
     */
    public static double baseDamageFor(CatapultConfig config, SiegeProjectileEntity projectile) {
        if (projectile instanceof CatapultStoneBundleEntity)
            return config.fragmentDamage;

        if (projectile instanceof CatapultFirePotEntity)
            return config.firePotDamage;

        if (projectile instanceof CatapultBeehiveEntity)
            return config.beehiveDamage;

        return config.boulderDamage;
    }

    /**
     * Takes the seat in the cup from {@link CatapultConfig#cupSeat}.
     *
     * @return whether a second player can sit in the cup, from the settings
     */
    @Override
    protected boolean isAmmoSeatConfigured() {
        return this.properties.ammoSeat() && getConfig().cupSeat;
    }

    /**
     * Puts the passenger of the cup on {@code projectile_slot} as the arm is wound: the arm turns back around the
     * pivot of the {@code arm} bone by {@link #ARM_SWING_DEGREES} times how far the catapult is drawn, at an even
     * speed like the {@code reload} animation, and swings up when it fires. The server and every client derive it
     * from the synced state ({@link #getDrawProgress()}), so the passenger moves with the arm without packets.
     *
     * @return offset of the cup from the catapult's position
     */
    @Override
    protected Vec3 getAmmoSeatOffset() {
        Vec3 back = Vec3.directionFromRotation(0.0F, getYRot() + getTurretYaw()).scale(-1.0);
        double angle = getDrawProgress() * ARM_SWING_DEGREES * Mth.DEG_TO_RAD;
        double armBack = ARM_SLOT_BACK * Math.cos(angle) + ARM_SLOT_UP * Math.sin(angle);
        double armUp = ARM_SLOT_UP * Math.cos(angle) - ARM_SLOT_BACK * Math.sin(angle);
        Vec3 pivot = getAmmoSlotPosition().subtract(position()).subtract(back.scale(ARM_SLOT_BACK)).subtract(0.0, ARM_SLOT_UP, 0.0);

        return pivot.add(back.scale(armBack)).add(0.0, armUp, 0.0);
    }

    /**
     * Throws the passenger of the cup exactly like a boulder: a {@link ThrownPassengerEntity}, which flies like the
     * boulder, leaves the cup aimed by {@link #aimThrow} with the spread of the settings and the passenger rides it,
     * lying, until it lands. Plays the thump of the arm, sent once by the server.
     *
     * @param gunner    the player who fired, may be null if they left the world meanwhile
     * @param passenger the passenger of the cup
     * @param slot      world position of the cup at launch
     * @param direction normalized launch direction
     */
    @Override
    protected void launchPassenger(@Nullable Player gunner, Entity passenger, Vec3 slot, Vec3 direction) {
        CatapultConfig config = getConfig();
        ThrownPassengerEntity carrier = new ThrownPassengerEntity(ModEntities.THROWN_PASSENGER, level());
        Throw aimed = aimThrow(gunner, slot, direction);
        Vec3 throwDirection = aimed.direction();

        shootProjectile(carrier, slot, gunner, throwDirection, aimed.speed(), config.boulderInaccuracy);
        passenger.startRiding(carrier, true);
        level().playSound(null, slot.x, slot.y, slot.z, SoundEvents.CROSSBOW_SHOOT, SoundSource.PLAYERS, THROW_SOUND_VOLUME,
                THROW_SOUND_PITCH);
    }

    /**
     * The dry shot of the catapult sounds like a throw, so nothing plays when the gunner fires; the thump of the arm
     * plays when it swings, see {@link #launchEmpty()}.
     */
    @Override
    protected void playDryShotSound() {
    }

    /**
     * Plays the thump of the arm at the cup when the arm of a dry shot swings, as loud and as deep as a throw with ammo,
     * sent once by the server.
     */
    @Override
    protected void launchEmpty() {
        Vec3 slot = getAmmoSlotPosition();

        level().playSound(null, slot.x, slot.y, slot.z, SoundEvents.CROSSBOW_SHOOT, SoundSource.PLAYERS, THROW_SOUND_VOLUME,
                THROW_SOUND_PITCH);
    }

    /**
     * Turns a throw from {@code start} towards the point under the crosshair ({@link #getThrowTarget}) and picks the
     * speed that lands there ({@link #throwSpeedFor}). When the point is out of reach of the throw speeds
     * (or less than {@link #MIN_CONVERGENCE_AHEAD} in front of the start), it is thrown at the weakest or the strongest
     * speed towards the point on the line of view it does reach ({@link #rangeAt}, {@link #pointAtDistance}), so it
     * still lands under the crosshair line instead of to the side. Without a gunner it leaves along the catapult's
     * yaw at the strongest speed.
     *
     * @param gunner    the player who fired, may be null
     * @param start     world position of the thrown body at launch
     * @param direction normalized launch direction along the catapult's yaw
     * @return the direction and speed of the throw
     */
    private Throw aimThrow(@Nullable Player gunner, Vec3 start, Vec3 direction) {
        Vec3 target = getThrowTarget(gunner);

        if (target == null)
            return new Throw(direction, MAX_THROW_SPEED);

        Vec3 forward = new Vec3(direction.x, 0.0, direction.z).normalize();
        Vec3 toTarget = new Vec3(target.x - start.x, 0.0, target.z - start.z);
        Vec3 landing = target;
        Vec3 throwDirection = direction;
        float speed = toTarget.dot(forward) < MIN_CONVERGENCE_AHEAD
                ? MIN_THROW_SPEED
                : throwSpeedFor(start, direction, target);

        if (speed <= MIN_THROW_SPEED || speed >= MAX_THROW_SPEED) {
            double range = rangeAt(speed, direction.horizontalDistance(), direction.y, target.y - start.y);

            landing = pointAtDistance(start, target, forward, range);
        }

        Vec3 toLanding = new Vec3(landing.x - start.x, 0.0, landing.z - start.z);

        if (toLanding.dot(forward) >= MIN_CONVERGENCE_AHEAD) {
            Vec3 sideways = toLanding.normalize().scale(direction.horizontalDistance());

            throwDirection = new Vec3(sideways.x, direction.y, sideways.z);
        }

        return new Throw(throwDirection, speed);
    }

    /**
     * Throws the boulder, stone bundle, fire pot or beehive from the cup at the fixed launch angle, aimed by
     * {@link #aimThrow}: towards the point under the crosshair at the speed that lands it there, with the spread and
     * damage from {@link CatapultConfig}, with the thump of the arm, sent once by the server. The boulder explodes, the
     * fire pot shatters and the beehive breaks on its first hit, the bundle breaks apart in flight, so none of them is
     * ever picked up.
     *
     * @param gunner    the player who fired, may be null if they left the world meanwhile
     * @param ammo      the ammo item taken for the shot
     * @param tail      world position of the projectile's back at launch
     * @param direction normalized launch direction
     */
    @Override
    protected void launch(@Nullable Player gunner, ItemStack ammo, Vec3 tail, Vec3 direction) {
        CatapultConfig config = getConfig();
        SiegeProjectileEntity projectile = createProjectile(ammo);
        Throw aimed = aimThrow(gunner, tail.add(direction.scale(projectile.getTailOffset())), direction);
        Vec3 throwDirection = aimed.direction();
        float speed = aimed.speed();
        Vec3 origin = tail.add(throwDirection.scale(projectile.getTailOffset()));

        projectile.setBaseDamage(baseDamageFor(config, projectile));
        shootProjectile(projectile, origin, gunner, throwDirection, speed, config.boulderInaccuracy);
        level().playSound(null, origin.x, origin.y, origin.z, SoundEvents.CROSSBOW_SHOOT, SoundSource.PLAYERS, THROW_SOUND_VOLUME,
                THROW_SOUND_PITCH);
    }

    /**
     * Direction and speed of a throw, see {@link #aimThrow}.
     *
     * @param direction normalized launch direction
     * @param speed     launch speed in blocks per tick
     */
    private record Throw(Vec3 direction, float speed) {
    }
}
