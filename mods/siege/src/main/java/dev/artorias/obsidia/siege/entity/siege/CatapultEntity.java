package dev.artorias.obsidia.siege.entity.siege;

import dev.artorias.obsidia.siege.config.CatapultConfig;
import dev.artorias.obsidia.siege.config.SiegeConfig;
import dev.artorias.obsidia.siege.entity.projectile.CatapultBoulderEntity;
import dev.artorias.obsidia.siege.entity.projectile.ThrownPassengerEntity;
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
 * Catapult: 100 health by default, throws a {@link CatapultBoulderEntity} made from anything in the
 * {@code obsidia_siege:catapult_ammo} item tag. The gunner winds the arm down with the reload key for 5 seconds by
 * default; when the reload ends one ammo item from the selected ammo bar cell lies in the cup, and the fire key
 * releases the arm. The boulder always leaves at 45 degrees above the horizon towards the point under the crosshair
 * ({@link SiegeWeaponEntity#getThrowTarget}) and is thrown as hard as needed to land there, within the speeds of the
 * settings ({@link #throwSpeedFor}). The whole catapult turns
 * after the gunner's view at a limited speed and the gunner rolls it with the movement keys; it has no recoil.
 * A second player can sit in the cup in place of the boulder ({@link #SEAT_AMMO}), moves with the arm and is thrown
 * by the next shot exactly like a boulder, riding a {@link ThrownPassengerEntity} ({@link #launchPassenger}). Health,
 * break hardness, reload length, boulder speeds, spread, damage, crater size and the seat in the cup come from
 * {@link CatapultConfig}.
 */
public class CatapultEntity extends SiegeWeaponEntity {
    /**
     * Share of its velocity a flying boulder keeps every tick in air, as every arrow does.
     */
    public static final double AIR_DRAG = 0.99;
    /**
     * Most ticks of flight followed when choosing the speed of a throw.
     */
    public static final int MAX_FLIGHT_TICKS = 1200;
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
     * Height of {@code projectile_slot} above the pivot of the {@code arm} bone with the arm up, in blocks (59.78 px).
     */
    public static final double ARM_SLOT_UP = 59.77968 / 16.0;
    /**
     * Distance of {@code projectile_slot} behind the pivot of the {@code arm} bone with the arm up, in blocks
     * (8.83 px).
     */
    public static final double ARM_SLOT_BACK = 8.83457 / 16.0;
    /**
     * Tuning of the catapult. Positions match {@code geo/entity/catapult.geo.json} in its rest pose, with the arm up as
     * it is when the boulder leaves: the {@code catapult} bone turns around a pivot 4.52 pixels in front of the origin
     * and {@code projectile_slot}, the bottom of the cup, lies 65.89 pixels high and 2.28 pixels behind that pivot. The
     * wheel bones turn around the axles 6.1 pixels high, the rims are 6 pixels from them. The gunner stands behind the
     * frame on the left, clear of the cup when the arm is wound down; the first-person camera stays 0.1 blocks behind the gunner's eyes, so the view looks past the arm. Its health, break hardness and reload length are the defaults
     * of {@link CatapultConfig}. A second player can sit in the cup in place of the boulder.
     */
    public static final SiegeWeaponProperties PROPERTIES = SiegeWeaponProperties.builder("catapult")
            .reloadSeconds(5)
            .fireSeconds(0.05F)
            .launchSeconds(0.05F)
            .pitch(-30, 15)
            .turnSpeed(30, 0)
            .lob(45)
            .rolling(1.0F, 6.0)
            .seat(3.3, 0.5, -1.8)
            .cameraOffset(0, 0, -0.1)
            .pivotOffsetPixels(-4.52, 2.28)
            .ammoSlotPixels(65.89, 0, 0)
            .maxHealth(100)
            .ammoSeat()
            .breakHardness(4)
            .build();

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
     * Returns the item that places a catapult.
     *
     * @return the catapult item
     */
    @Override
    protected Item getItem() {
        return ModItems.CATAPULT;
    }

    /**
     * Accepts items from the {@code obsidia_siege:catapult_ammo} tag.
     *
     * @param stack stack to check
     * @return whether the stack is not empty and is in the tag
     */
    @Override
    public boolean isAmmo(ItemStack stack) {
        return !stack.isEmpty() && stack.is(ModTags.CATAPULT_AMMO);
    }

    /**
     * Every ammo item becomes a {@link CatapultBoulderEntity}.
     *
     * @param ammo ammo item the projectile is made from
     * @return a new, not yet positioned or spawned boulder
     */
    @Override
    public CatapultBoulderEntity createProjectile(ItemStack ammo) {
        return new CatapultBoulderEntity(ModEntities.CATAPULT_BOULDER, level(), ammo);
    }

    /**
     * Chooses the launch speed that makes the boulder land on the target: the boulder flies like an arrow (each tick it
     * moves by its velocity, which then keeps {@link #AIR_DRAG} of itself and falls by
     * {@link CatapultBoulderEntity#GRAVITY}), so its height where it passes over the target grows with the speed, and
     * the speed is found by halving the range between {@link CatapultConfig#minBoulderSpeed} and
     * {@link CatapultConfig#maxBoulderSpeed}. A target out of reach gets the strongest throw, one closer than the
     * weakest throw lands the weakest.
     *
     * @param config    catapult settings the boulder is thrown with
     * @param origin    world position of the boulder's centre at launch
     * @param direction normalized launch direction, pointing at the target horizontally
     * @param target    world point the boulder should land on
     * @return launch speed in blocks per tick
     */
    public static float throwSpeedFor(CatapultConfig config, Vec3 origin, Vec3 direction, Vec3 target) {
        double distance = target.subtract(origin).horizontalDistance();
        double height = target.y - origin.y;
        double horizontal = direction.horizontalDistance();
        float low = config.minBoulderSpeed;
        float high = config.maxBoulderSpeed;

        if (heightOver(high, horizontal, direction.y, distance) < height)
            return high;

        if (heightOver(low, horizontal, direction.y, distance) >= height)
            return low;

        for (int step = 0; step < SPEED_SEARCH_STEPS; step++) {
            float middle = (low + high) / 2.0F;

            if (heightOver(middle, horizontal, direction.y, distance) < height)
                low = middle;
            else
                high = middle;
        }

        return high;
    }

    /**
     * Follows a thrown boulder tick by tick, as it flies, and returns its height where it passes the given horizontal
     * distance, between two ticks on the straight line the boulder moves along.
     *
     * @param speed      launch speed in blocks per tick
     * @param horizontal horizontal part of the normalized launch direction
     * @param vertical   vertical part of the normalized launch direction
     * @param distance   horizontal distance from the launch point, in blocks
     * @return height above the launch point there, or negative infinity when the boulder falls without reaching it
     */
    private static double heightOver(float speed, double horizontal, double vertical, double distance) {
        double x = 0.0;
        double y = 0.0;
        double velocityX = speed * horizontal;
        double velocityY = speed * vertical;

        for (int tick = 0; tick < MAX_FLIGHT_TICKS; tick++) {
            double nextX = x + velocityX;
            double nextY = y + velocityY;

            if (nextX >= distance)
                return y + (nextY - y) * (distance - x) / (nextX - x);

            x = nextX;
            y = nextY;
            velocityX *= AIR_DRAG;
            velocityY = velocityY * AIR_DRAG - CatapultBoulderEntity.GRAVITY;
        }

        return Double.NEGATIVE_INFINITY;
    }

    /**
     * Follows a thrown boulder tick by tick, as in {@link #heightOver}, and returns how far it flies horizontally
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
     * Base damage for the thrown boulder, so that a direct hit deals {@link CatapultConfig#boulderDamage}. Arrows, and
     * so the boulder, multiply their base damage by their speed, so it is divided by the speed of the throw here.
     *
     * @param config catapult settings the boulder is thrown with
     * @param speed  launch speed of the throw, in blocks per tick
     * @return base damage to set on the boulder
     */
    public static double baseDamageFor(CatapultConfig config, float speed) {
        return config.boulderDamage / speed;
    }

    /**
     * Takes the maximum health from {@link CatapultConfig#maxHealth}.
     *
     * @return maximum health points from the settings
     */
    @Override
    protected float getConfiguredMaxHealth() {
        return SiegeConfig.get().catapult.maxHealth;
    }

    /**
     * Takes the break hardness from {@link CatapultConfig#breakHardness}.
     *
     * @return block-like hardness from the settings
     */
    @Override
    protected float getBreakHardness() {
        return SiegeConfig.get().catapult.breakHardness;
    }

    /**
     * Takes the reload length from {@link CatapultConfig#reloadSeconds}.
     *
     * @return reload length in ticks from the settings, at least 1
     */
    @Override
    protected int getConfiguredReloadTicks() {
        return Math.max(1, Math.round(SiegeConfig.get().catapult.reloadSeconds * 20.0F));
    }

    /**
     * Takes auto reload from {@link CatapultConfig#autoReload}.
     *
     * @return whether the catapult reloads by itself, from the settings
     */
    @Override
    protected boolean isAutoReloadEnabled() {
        return SiegeConfig.get().catapult.autoReload;
    }

    /**
     * Takes the seat in the cup from {@link CatapultConfig#cupSeat}.
     *
     * @return whether a second player can sit in the cup, from the settings
     */
    @Override
    protected boolean isAmmoSeatConfigured() {
        return this.properties.ammoSeat() && SiegeConfig.get().catapult.cupSeat;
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
        CatapultConfig config = SiegeConfig.get().catapult;
        ThrownPassengerEntity carrier = new ThrownPassengerEntity(ModEntities.THROWN_PASSENGER, level());
        Throw aimed = aimThrow(config, gunner, slot, direction);
        Vec3 throwDirection = aimed.direction();

        carrier.setPos(slot);
        carrier.setOwner(gunner);
        carrier.shoot(throwDirection.x, throwDirection.y, throwDirection.z, aimed.speed(), config.boulderInaccuracy);
        level().addFreshEntity(carrier);
        passenger.startRiding(carrier, true);
        level().playSound(null, slot.x, slot.y, slot.z, SoundEvents.CROSSBOW_SHOOT, SoundSource.PLAYERS, 2.0F, 0.5F);
    }

    /**
     * Turns a throw from {@code start} towards the point under the crosshair ({@link #getThrowTarget}) and picks the
     * speed that lands there ({@link #throwSpeedFor}). When the point is out of reach of the speeds of the settings
     * (or less than {@link #MIN_CONVERGENCE_AHEAD} in front of the start), it is thrown at the weakest or the strongest
     * speed towards the point on the line of view it does reach ({@link #rangeAt}, {@link #pointAtDistance}), so it
     * still lands under the crosshair line instead of to the side. Without a gunner it leaves along the catapult's
     * yaw at the strongest speed.
     *
     * @param config    catapult settings of the throw
     * @param gunner    the player who fired, may be null
     * @param start     world position of the thrown body at launch
     * @param direction normalized launch direction along the catapult's yaw
     * @return the direction and speed of the throw
     */
    private Throw aimThrow(CatapultConfig config, @Nullable Player gunner, Vec3 start, Vec3 direction) {
        Vec3 target = getThrowTarget(gunner);

        if (target == null)
            return new Throw(direction, config.maxBoulderSpeed);

        Vec3 forward = new Vec3(direction.x, 0.0, direction.z).normalize();
        Vec3 toTarget = new Vec3(target.x - start.x, 0.0, target.z - start.z);
        Vec3 landing = target;
        Vec3 throwDirection = direction;
        float speed = toTarget.dot(forward) < MIN_CONVERGENCE_AHEAD
                ? config.minBoulderSpeed
                : throwSpeedFor(config, start, direction, target);

        if (speed <= config.minBoulderSpeed || speed >= config.maxBoulderSpeed) {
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
     * Throws the boulder from the cup at the fixed launch angle, aimed by {@link #aimThrow}: towards the point under the
     * crosshair at the speed that lands it there, with the spread and damage from {@link CatapultConfig}, with the
     * thump of the arm, sent once by the server. The boulder explodes on its first hit, so it is never picked up.
     *
     * @param gunner    the player who fired, may be null if they left the world meanwhile
     * @param ammo      the ammo item taken for the shot
     * @param tail      world position of the boulder's back at launch
     * @param direction normalized launch direction
     */
    @Override
    protected void launch(@Nullable Player gunner, ItemStack ammo, Vec3 tail, Vec3 direction) {
        CatapultConfig config = SiegeConfig.get().catapult;
        CatapultBoulderEntity boulder = createProjectile(ammo);
        Throw aimed = aimThrow(config, gunner, tail.add(direction.scale(boulder.getTailOffset())), direction);
        Vec3 throwDirection = aimed.direction();
        float speed = aimed.speed();
        Vec3 origin = tail.add(throwDirection.scale(boulder.getTailOffset()));

        boulder.setPos(origin);
        boulder.setBaseDamage(baseDamageFor(config, speed));
        boulder.setOwner(gunner);
        boulder.shoot(throwDirection.x, throwDirection.y, throwDirection.z, speed, config.boulderInaccuracy);
        level().addFreshEntity(boulder);
        level().playSound(null, origin.x, origin.y, origin.z, SoundEvents.CROSSBOW_SHOOT, SoundSource.PLAYERS, 2.0F, 0.5F);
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
