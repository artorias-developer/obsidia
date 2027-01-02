package dev.artorias.obsidia.siege.entity.siege.base;

import dev.artorias.obsidia.core.api.BoundHands;
import dev.artorias.obsidia.core.api.EasedSeat;
import dev.artorias.obsidia.core.api.LockedPassengers;
import dev.artorias.obsidia.core.api.PassengerSeatVehicle;
import dev.artorias.obsidia.core.api.PlayerReach;
import dev.artorias.obsidia.core.config.ConfigFile;
import dev.artorias.obsidia.core.mixin.ServerEntityAccessor;
import dev.artorias.obsidia.core.model.ModelAnimation;
import dev.artorias.obsidia.core.model.ModelPose;
import dev.artorias.obsidia.core.model.ModelShape;
import dev.artorias.obsidia.core.model.ModelSkeleton;
import dev.artorias.obsidia.core.model.ShapedEntities;
import dev.artorias.obsidia.core.model.ShapedEntity;
import dev.artorias.obsidia.core.platform.ObsidiaPlatform;
import dev.artorias.obsidia.siege.ObsidiaSiege;
import dev.artorias.obsidia.siege.config.base.ArmedWeaponConfig;
import dev.artorias.obsidia.siege.config.base.RollingConfig;
import dev.artorias.obsidia.siege.config.SiegeConfig;
import dev.artorias.obsidia.siege.config.base.SiegeWeaponConfig;
import dev.artorias.obsidia.siege.entity.projectile.base.SiegeProjectileEntity;
import dev.artorias.obsidia.siege.item.RepairHammerItem;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkSource;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Base class for mountable, aimable weapons placed in the world (ballista, catapult, cannon...).
 * <p>
 * It handles mounting, aiming (the yaw bone follows the gunner's yaw, the pitch bone the pitch, instantly or at the
 * limited speed of {@link SiegeWeaponProperties#yawSpeed()} and {@link SiegeWeaponProperties#pitchSpeed()}),
 * health, manual loading from the gunner's inventory, the reload/fire state machine with its animations,
 * breaking by hand, dismounting behind the weapon and saving. Subclasses provide the item, the accepted ammo and
 * the projectile, and may change how ammo is taken (see {@link #loadsAmmoWhenDrawn()}, {@link #prepareShot}); a
 * weapon without ammo strikes instead of shooting, see {@link #strike}.
 * Weapons with a {@link SiegeWeaponProperties#rollSpeed()} are rolled by the gunner's movement keys. Weapons with
 * {@link SiegeWeaponProperties#ammoSeat()} take a second player on the ammo slot in place of the ammo, see
 * {@link #SEAT_AMMO}.
 * <p>
 * The weapon is a {@link ShapedEntity}: projectiles, the aim and moving entities meet the hitboxes of its model, posed
 * from the synced aim and drawing on the server and on every client alike (see {@link #poseModel}).
 */
public abstract class SiegeWeaponEntity extends ShapedEntity implements PassengerSeatVehicle, EasedSeat {
    /**
     * How far a player's feet lie below the point the player rides at, in blocks: the value of later versions, which
     * the seat heights are tuned to; see {@link #vehicleAttachmentY}.
     */
    public static final double PLAYER_VEHICLE_ATTACHMENT = 0.6;
    /**
     * State: not drawn; the gunner can start reloading.
     */
    public static final byte STATE_UNLOADED = 0;
    /**
     * State: being drawn, lasts {@link #getReloadTicks()} ticks with a gunner on it or a player drawing it from
     * outside ({@link #startOutsideReload}); drawing pauses while there is neither, see {@link #isDrawingPaused()}.
     */
    public static final byte STATE_RELOADING = 1;
    /**
     * State: drawn; ammo is put on it and it can fire.
     */
    public static final byte STATE_LOADED = 2;
    /**
     * State: playing the fire animation; the projectile leaves at {@link SiegeWeaponProperties#launchTicks()}.
     */
    public static final byte STATE_FIRING = 3;

    /**
     * Seat of the gunner, who aims, reloads and fires the weapon; a player mounting the weapon takes it when it is
     * free.
     */
    public static final int SEAT_GUNNER = 0;
    /**
     * Seat on the ammo slot of a weapon with {@link SiegeWeaponProperties#ammoSeat()}: the player sitting there takes
     * the place of the ammo and is launched by the next shot.
     */
    public static final int SEAT_AMMO = 1;
    /**
     * Largest turn of the head of the passenger in the ammo seat away from its body, in degrees, the same as
     * vanilla's in a boat.
     */
    public static final float MAX_HEAD_TURN = 105.0F;
    /**
     * Seat index of an entity that is not in any seat of the weapon.
     */
    public static final int NO_SEAT = -1;
    /**
     * Number of cells in the gunner's ammo bar.
     */
    public static final int AMMO_BAR_SIZE = 4;
    /**
     * How often a drawn weapon without ammo retries taking ammo from the selected cell, in ticks.
     */
    public static final int AMMO_REFILL_INTERVAL = 5;
    /**
     * Minimum interval between two ammo placing sounds, in ticks.
     */
    public static final int SWAP_SOUND_COOLDOWN = 4;
    /**
     * Least distance in front of the ammo slot, along the aim, a convergence point must lie at; a closer point (an
     * obstacle between the camera and the slot) leaves the shot along the aim.
     */
    public static final double MIN_CONVERGENCE_AHEAD = 1.0;
    /**
     * Length of the pieces a crosshair line is searched for entities in, nearest first, in blocks, see
     * {@link #clipEntities}.
     */
    public static final double ENTITY_SEARCH_SEGMENT = 16.0;
    /**
     * Share of its velocity a flying projectile keeps every tick in air, as every arrow does.
     */
    public static final double AIR_DRAG = 0.99;
    /**
     * Most ticks of flight followed when working out where a projectile flies.
     */
    public static final int MAX_FLIGHT_TICKS = 1200;
    /**
     * How far before the first chunk that is not loaded a crosshair trace ends, in blocks, so that the trace never
     * reads a block of that chunk, see {@link #clipToLoadedChunks}.
     */
    public static final double LOADED_EDGE_MARGIN = 0.01;
    /**
     * How often the drawing sound repeats while the weapon is being drawn, in ticks.
     */
    public static final int DRAW_SOUND_INTERVAL = 15;
    /**
     * How many ticks before drawing ends the closing ratchet sound plays.
     */
    public static final int DRAW_END_SOUND_TICKS = 10;
    /**
     * Number of crack stages drawn while the weapon is broken by hand, as for blocks.
     */
    public static final int BREAK_STAGES = 10;
    /**
     * How long the weapon flashes red after taking damage, in ticks, as long as mobs do.
     */
    public static final int HURT_FLASH_TICKS = 10;
    /**
     * How often a resting weapon checks whether it should start falling, in ticks; a weapon in motion moves every
     * tick.
     */
    public static final int REST_PHYSICS_INTERVAL = 4;
    /**
     * How often a moving weapon refreshes the fluids it touches, in ticks.
     */
    public static final int MOVING_FLUID_INTERVAL = 10;
    /**
     * How often a resting weapon runs the full movement, in ticks, a multiple of {@link #REST_PHYSICS_INTERVAL}: in
     * between only a thin layer under it is checked for support, and the effects of the blocks it stands in (fire,
     * berry bushes) are applied and the fluids it touches are refreshed only on these ticks.
     */
    public static final int REST_FULL_PHYSICS_INTERVAL = 20;
    /**
     * How long the weapon stays red after being destroyed by damage before it vanishes in smoke, in ticks,
     * as long as the death of mobs.
     */
    public static final int DEATH_TICKS = 20;
    /**
     * Minimum interval between two "something is missing" messages and sounds, in ticks.
     */
    public static final int MISSING_FEEDBACK_COOLDOWN = 4;
    /**
     * Highest step a rolling weapon climbs, in blocks: a full block.
     */
    public static final float ROLL_STEP_HEIGHT = 1.0F;
    /**
     * Downward acceleration of a falling weapon, in blocks per tick squared.
     */
    public static final double GRAVITY = 0.04;
    /**
     * Share of the horizontal motion a moving weapon keeps after each tick.
     */
    public static final double HORIZONTAL_DRAG = 0.5;
    /**
     * Share of the vertical motion a falling weapon keeps after each tick, as for most entities.
     */
    public static final double VERTICAL_DRAG = 0.98;
    /**
     * Share of a push from outside (explosion, fishing rod) the heavy weapon takes, see
     * {@link #weakenPush()}.
     */
    public static final double PUSH_SHARE = 0.1;
    /**
     * How often the hit sound and wood particles play while players break the weapon by hand, in ticks.
     */
    public static final int BREAK_EFFECT_INTERVAL = 4;
    /**
     * Number of wood particles each client plays every {@link #BREAK_EFFECT_INTERVAL} while the weapon is broken by hand.
     */
    public static final int BREAK_PARTICLES = 4;
    /**
     * Divisor of the breaking speed with the correct tool, as for vanilla blocks.
     */
    public static final float CORRECT_TOOL_BREAK_DIVISOR = 30.0F;
    /**
     * Divisor of the breaking speed without the correct tool, as for vanilla blocks.
     */
    public static final float WRONG_TOOL_BREAK_DIVISOR = 100.0F;
    /**
     * Number of smoke particles the weapon vanishes in after its death, as for mobs.
     */
    public static final int POOF_PARTICLES = 20;
    /**
     * Number of particles a repair with the hammer spawns over the weapon.
     */
    public static final int REPAIR_PARTICLES = 8;

    /**
     * How long other clients wait at most for the view of a player who has just become the gunner to arrive turned to
     * the aim, in ticks: the two ticks between two rotation packets of a player, the three its turn is spread over and
     * one to see that it has stopped, see {@link #tickClientAim()}.
     */
    public static final int GUNNER_VIEW_SETTLE_TICKS = 6;
    /**
     * Largest difference between the view of a new gunner and the aim at which other clients take the view as arrived,
     * in degrees, above the 1.4 degrees a rotation packet is rounded to.
     */
    public static final float GUNNER_VIEW_TOLERANCE = 2.0F;
    /**
     * Time in which clients bring the aim they followed to the published one once the gunner has left, in ticks, see
     * {@link #tickAimRest()}.
     */
    public static final int AIM_REST_TICKS = 20;

    private static final byte HURT_EVENT = 2;
    private static final byte POOF_EVENT = 60;
    private static final byte REPAIR_EVENT = 61;
    private static final byte FIRE_EVENT = 62;
    private static final int POSE_KEY_SIZE = 3;
    private static final float FULL_TURN = 360.0F;
    private static final float RIGHT_ANGLE = 90.0F;
    private static final Map<String, WeaponShape> SHAPES = new HashMap<>();
    private static final float DRAW_SOUND_VOLUME = 1.0F;
    private static final float WHEEL_SOUND_VOLUME = 0.2F;
    private static final float WHEEL_SOUND_PITCH = 0.5F;
    private static final int WHEEL_SOUND_INTERVAL = 12;
    private static final float BREAK_SOUND_VOLUME = 0.5F;
    private static final float BREAK_SOUND_PITCH = 0.6F;
    private static final double BREAK_PARTICLE_SPREAD = 0.25;
    private static final double BREAK_REACH_MARGIN = 1.0;
    private static final double OPERATE_REACH_MARGIN = 1.0;
    private static final int PERMISSION_TICKS = 20;
    private static final float AMMO_PLACE_SOUND_VOLUME = 1.0F;
    private static final float AMMO_PLACE_SOUND_PITCH = 0.8F;
    private static final float SEAT_SOUND_VOLUME = 1.0F;
    private static final float MOUNT_SOUND_PITCH = 0.9F;
    private static final float DISMOUNT_SOUND_PITCH = 1.1F;
    private static final float DRY_FIRE_SOUND_VOLUME = 0.8F;
    private static final float DRY_FIRE_SOUND_PITCH = 1.2F;
    private static final float FAILURE_SOUND_VOLUME = 1.0F;
    private static final float FAILURE_SOUND_PITCH = 1.2F;
    private static final float HURT_SOUND_VOLUME = 1.0F;
    private static final float HURT_SOUND_PITCH = 1.0F;
    private static final float DESTROY_SOUND_VOLUME = 1.0F;
    private static final float DESTROY_SOUND_PITCH = 1.0F;
    private static final float REPAIR_SOUND_VOLUME = 1.0F;
    private static final float REPAIR_SOUND_PITCH = 1.0F;
    private static final double POOF_PARTICLE_SPEED = 0.02;
    private static final float ROLL_INPUT_DEADZONE = 0.01F;
    private static final double ENTITY_SEARCH_MARGIN = 1.0;
    private static final double CHUNK_BOX_HEIGHT_MARGIN = 1.0;

    private static final EntityDataAccessor<Byte> DATA_STATE =
            SynchedEntityData.defineId(SiegeWeaponEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Float> DATA_TURRET_YAW =
            SynchedEntityData.defineId(SiegeWeaponEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_BODY_PITCH =
            SynchedEntityData.defineId(SiegeWeaponEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_HEALTH =
            SynchedEntityData.defineId(SiegeWeaponEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_MAX_HEALTH =
            SynchedEntityData.defineId(SiegeWeaponEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_RELOAD_TICKS =
            SynchedEntityData.defineId(SiegeWeaponEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_DRAW_TICKS =
            SynchedEntityData.defineId(SiegeWeaponEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_DYING =
            SynchedEntityData.defineId(SiegeWeaponEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<ItemStack> DATA_AMMO =
            SynchedEntityData.defineId(SiegeWeaponEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<Byte> DATA_BREAK_STAGE =
            SynchedEntityData.defineId(SiegeWeaponEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Integer> DATA_GUNNER =
            SynchedEntityData.defineId(SiegeWeaponEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_AMMO_SEAT_PASSENGER =
            SynchedEntityData.defineId(SiegeWeaponEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_AMMO_SEAT =
            SynchedEntityData.defineId(SiegeWeaponEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> DATA_WHEEL_ANGLE =
            SynchedEntityData.defineId(SiegeWeaponEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Byte> DATA_AUTOPILOT =
            SynchedEntityData.defineId(SiegeWeaponEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> DATA_OUTSIDE_RELOAD =
            SynchedEntityData.defineId(SiegeWeaponEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Byte> DATA_PROPELLANT =
            SynchedEntityData.defineId(SiegeWeaponEntity.class, EntityDataSerializers.BYTE);
    /**
     * Autopilot mode: off, the weapon waits for a gunner, see {@link #setAutopilot}.
     */
    public static final byte AUTOPILOT_OFF = 0;
    /**
     * Autopilot mode: the weapon fires dry shots by itself, see {@link #setAutopilot}.
     */
    public static final byte AUTOPILOT_DRY = 1;
    /**
     * Autopilot mode: the weapon fires real ammo by itself, see {@link #setAutopilot}.
     */
    public static final byte AUTOPILOT_LIVE = 2;
    private static final int AUTOPILOT_AIM_PERIOD = 200;
    private static final float AUTOPILOT_YAW_SWING = 60.0F;
    private static final int AUTOPILOT_HOLD_TICKS = SharedConstants.TICKS_PER_SECOND;
    private static final int AUTOPILOT_PHASE_STEP = 37;
    private static final String HEALTH_TAG = "Health";
    private static final String DRAWN_TAG = "Drawn";
    private static final String DRAW_TICKS_TAG = "DrawTicks";
    private static final String AMMO_TAG = "Ammo";
    private static final String PROPELLANT_TAG = "Propellant";
    private static final String PROPELLANT_COUNT_TAG = "PropellantCount";
    private static final String TURRET_YAW_TAG = "TurretYaw";
    private static final String BODY_PITCH_TAG = "BodyPitch";
    private static final String WHEEL_ANGLE_TAG = "WheelAngle";
    private static final String DEATH_TICKS_TAG = "DeathTicks";
    private static final String AUTOPILOT_TAG = "Autopilot";

    /**
     * Tuning of this weapon.
     */
    protected final SiegeWeaponProperties properties;
    private final WeaponShape weaponShape;

    private int stateTicks;
    private boolean launchPending;
    private boolean launchingPassenger;
    private int selectedCell = -1;
    private boolean ammoSwapPending;
    private int lastSwapSoundTick = -SWAP_SOUND_COOLDOWN;
    private float turretYaw;
    private float bodyPitch;
    @Nullable
    private Player firingGunner;
    @Nullable
    private Player queuedReloader;
    @Nullable
    private Player outsideReloader;
    private int permissionPlayer = NO_SEAT;
    private int permissionTick;
    private boolean permitted;
    private int lastFireAttemptTick = -1;
    private final List<Breaker> breakers = new ArrayList<>(1);
    private int lastHurtTick = -HURT_FLASH_TICKS;
    private int lastHurtEffectTick = -HURT_FLASH_TICKS;
    private int deathTicks;
    @Nullable
    private Vec3 ownMotion;
    private int recoilTicksLeft;
    private Vec3 recoilDirection = Vec3.ZERO;
    private int lastMissingFeedbackTick = -MISSING_FEEDBACK_COOLDOWN;
    private int lastSeatSwitchTick = -1;
    private float wheelAngle;
    private float wheelAngleO;
    private boolean clientWheelsStarted;
    private int wheelSoundTicks = WHEEL_SOUND_INTERVAL;
    private int lerpSteps;
    @Nullable
    private AABB fluidCheckedBox;
    private double lerpX;
    private double lerpY;
    private double lerpZ;
    private double lerpYRot;
    private double lerpXRot;
    private byte lastClientState = STATE_UNLOADED;
    private int clientReloadTicks;
    private int clientShots;
    private boolean clientShowsFire;
    private boolean clientAimFollowing;
    private int clientAimHeldTicks = -1;
    private int clientAimRestTicks;
    private float clientViewYaw;
    private float clientViewPitch;
    private float clientYawOffset;
    private float clientPitchOffset;
    private float clientTurretYaw;
    private float clientTurretYawO;
    private float clientBodyPitch;
    private float clientBodyPitchO;
    private boolean autoReload;
    private boolean breakable;
    private float breakHardness;
    private float occupiedBreakHardness;
    private float rollSpeed;
    private int settingsVersion;
    @Nullable
    private BlockParticleOption breakParticle;
    @Nullable
    private Entity seatedGunner;
    @Nullable
    private Entity seatedAmmoPassenger;
    @Nullable
    private Player seatingPlayer;

    /**
     * Creates the weapon at full health (from {@link #getConfiguredMaxHealth()}) with the reload length of
     * {@link #getConfiguredReloadTicks()}, remembering the settings version they come from, see
     * {@link #applyChangedSettings()}; subclasses may base both only on the properties and static data because they
     * are called from this constructor. The settings are read on the server only: a client keeps the defaults of the
     * synced data and receives every value of the server that differs from them.
     *
     * @param type       entity type of the weapon
     * @param level      level the weapon exists in
     * @param properties tuning of the weapon
     */
    protected SiegeWeaponEntity(EntityType<? extends SiegeWeaponEntity> type, Level level, SiegeWeaponProperties properties) {
        super(type, level);
        this.properties = properties;
        this.weaponShape = shapeOf(properties);
        this.blocksBuilding = true;

        if (level.isClientSide)
            return;

        this.entityData.set(DATA_MAX_HEALTH, getConfiguredMaxHealth());
        this.entityData.set(DATA_HEALTH, getMaxHealth());
        this.entityData.set(DATA_RELOAD_TICKS, getConfiguredReloadTicks());
        this.entityData.set(DATA_AMMO_SEAT, isAmmoSeatConfigured());
        this.autoReload = getConfiguredAutoReload();
        this.breakable = getConfig().breakable;
        this.breakHardness = getConfig().breakHardness;
        this.occupiedBreakHardness = getConfig().occupiedBreakHardness;
        this.rollSpeed = getConfiguredRollSpeed();
        this.settingsVersion = SiegeConfig.FILE.getVersion();
    }

    /**
     * Returns the item of this weapon.
     *
     * @return the item that places this weapon; dropped when broken and given by middle click
     */
    protected abstract Item getItem();

    /**
     * Returns the settings section of this weapon. Called on the server from the constructor, when the settings change
     * and on shots, so it must be cheap and must not read subclass fields. An armed weapon returns an
     * {@link ArmedWeaponConfig}, a weapon on wheels a {@link RollingConfig}.
     *
     * @return the weapon's section of the current {@link SiegeConfig}
     */
    protected abstract SiegeWeaponConfig getConfig();

    /**
     * Checks whether a stack is accepted ammo: an item in {@link SiegeWeaponProperties#ammoTag()}.
     *
     * @param stack stack to check
     * @return whether the stack can be loaded into this weapon; always {@code false} for a weapon without ammo
     */
    public boolean isAmmo(ItemStack stack) {
        TagKey<Item> ammoTag = this.properties.ammoTag();

        return ammoTag != null && stack.is(ammoTag);
    }

    /**
     * Creates the projectile for one item of ammo without positioning or spawning it.
     * Also used on the client to render the ammo lying on the weapon, so it must not have side effects.
     *
     * @param ammo ammo item the projectile is made from
     * @return a new, not yet positioned or spawned projectile
     */
    public abstract SiegeProjectileEntity createProjectile(ItemStack ammo);

    /**
     * Positions, aims and spawns the projectile. Called on the server when the fire animation ends.
     *
     * @param gunner    the player who fired, may be null if they left the world meanwhile
     * @param ammo      the loaded ammo item
     * @param tail      world position of the projectile's tail at launch: the ammo slot, see
     *                  {@link #getAmmoSlotPosition()}
     * @param direction normalized aim direction
     */
    protected abstract void launch(@Nullable Player gunner, ItemStack ammo, Vec3 tail, Vec3 direction);

    /**
     * Shoots a projectile created for a launch: puts it at its origin, makes the gunner its owner, shoots it along the
     * direction with the speed and spread and adds it to the level. Called from {@link #launch} and
     * {@link #launchPassenger} on the server.
     *
     * @param projectile projectile to shoot, not yet spawned
     * @param origin     world position of the projectile's origin
     * @param gunner     the player who fired, may be null
     * @param direction  normalized launch direction
     * @param speed      launch speed in blocks per tick
     * @param inaccuracy random spread of the direction, as for bows
     */
    protected void shootProjectile(Projectile projectile, Vec3 origin, @Nullable Player gunner, Vec3 direction, float speed,
                                   float inaccuracy) {
        projectile.setPos(origin);
        projectile.setOwner(gunner);
        projectile.shoot(direction.x, direction.y, direction.z, speed, inaccuracy);
        level().addFreshEntity(projectile);
    }

    /**
     * Returns the farthest distance from the gunner's camera at which a shot aims at the point under the crosshair, see
     * {@link #getLaunchDirection} and {@link #getThrowTarget}. Beyond it, or when nothing is hit, the shot aims at the
     * point this far along the line, so a straight shot's arc changes smoothly with the view and a farther target is
     * hit below the crosshair.
     *
     * @return distance in blocks, from the weapon's settings
     */
    protected abstract double getAimDistance();

    /**
     * Returns the tuning of this weapon.
     *
     * @return the properties the weapon was created with
     */
    public SiegeWeaponProperties getProperties() {
        return this.properties;
    }

    /**
     * Tells whether ammo is put on the weapon when drawing ends, taken again while it is drawn but empty and swapped
     * when the gunner selects another cell (the ballista). Weapons that take their ammo only at the moment of the shot
     * return {@code false} and take it in {@link #prepareShot}.
     *
     * @return {@code true} unless a subclass takes its ammo at the shot
     */
    protected boolean loadsAmmoWhenDrawn() {
        return true;
    }

    /**
     * Tells whether the ammo lying on the weapon is drawn on its {@code projectile_slot} bone.
     *
     * @return {@code true} unless a subclass keeps its ammo out of sight, e.g. inside a barrel
     */
    public boolean showsLoadedAmmo() {
        return true;
    }

    /**
     * Returns the sounds clients play while the weapon reloads, see {@link #tickClientState()}.
     *
     * @return {@link ReloadSounds#STRING} unless a subclass is drawn differently, or null for no reload sounds
     */
    @Nullable
    protected ReloadSounds getReloadSounds() {
        return ReloadSounds.STRING;
    }

    /**
     * Tells whether the weapon has the fire animation, which the server starts on every client with an entity event
     * on every shot, see {@link #tryFire}.
     *
     * @return {@code true} unless a subclass has no animations, so no event is sent for its shots
     */
    protected boolean playsFireAnimation() {
        return true;
    }

    /**
     * Returns the item spent besides the ammo on every shot; the HUD shows how much of it the gunner carries.
     *
     * @return the propellant item, or null when the weapon needs none
     */
    @Nullable
    public Item getPropellant() {
        return null;
    }

    /**
     * Defines synced data: loading state, the resting aim (turret yaw in world space and body pitch, degrees),
     * health, maximum health and reload length (the server's settings may differ from the client's), the ticks already
     * drawn (see {@link #syncDrawTicks()}), whether the weapon is dying, the ammo currently lying on the weapon, the
     * breaking stage, the entity ids of the passengers in the gunner seat and in the ammo seat ({@link #NO_SEAT} when
     * empty), whether the ammo seat is enabled, the wheel angle (see {@link #syncWheelAngle()}), whether a player draws
     * the weapon from outside ({@link #startOutsideReload}) and how much propellant lies in it. All of it changes
     * rarely, so with vanilla's change-only syncing these cost almost no bandwidth.
     */
    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_STATE, STATE_UNLOADED);
        this.entityData.define(DATA_TURRET_YAW, 0.0F);
        this.entityData.define(DATA_BODY_PITCH, 0.0F);
        this.entityData.define(DATA_HEALTH, 1.0F);
        this.entityData.define(DATA_MAX_HEALTH, 1.0F);
        this.entityData.define(DATA_RELOAD_TICKS, 1);
        this.entityData.define(DATA_DRAW_TICKS, 0);
        this.entityData.define(DATA_DYING, false);
        this.entityData.define(DATA_AMMO, ItemStack.EMPTY);
        this.entityData.define(DATA_BREAK_STAGE, (byte) -1);
        this.entityData.define(DATA_GUNNER, NO_SEAT);
        this.entityData.define(DATA_AMMO_SEAT_PASSENGER, NO_SEAT);
        this.entityData.define(DATA_AMMO_SEAT, false);
        this.entityData.define(DATA_WHEEL_ANGLE, 0.0F);
        this.entityData.define(DATA_AUTOPILOT, AUTOPILOT_OFF);
        this.entityData.define(DATA_OUTSIDE_RELOAD, false);
        this.entityData.define(DATA_PROPELLANT, (byte) 0);
    }

    /**
     * Tells whether the weapon operates itself for load tests (see {@link #setAutopilot}). Synced, but only sent for
     * weapons that have it, since it is off by default.
     *
     * @return whether the autopilot is on, in either mode
     */
    public boolean isAutopilot() {
        return this.entityData.get(DATA_AUTOPILOT) != AUTOPILOT_OFF;
    }

    /**
     * Sets the autopilot of a load test; only the development test command turns it on. Without a gunner the weapon
     * then sweeps its aim back and forth, draws, holds the drawn pose for a second and fires, over and over, through
     * the same state machine, synced state and animations as with a gunner. {@link #AUTOPILOT_DRY} fires dry shots
     * (no ammo, the ram strikes nothing); {@link #AUTOPILOT_LIVE} puts a random item of the weapon's ammo tag on it
     * when drawing ends, with its propellant, and fires it for real (the ram strikes for real). The aim is synced every
     * tick, which a real gunner does not need (clients follow the gunner's rotation).
     *
     * @param mode {@link #AUTOPILOT_OFF}, {@link #AUTOPILOT_DRY} or {@link #AUTOPILOT_LIVE}
     */
    public void setAutopilot(byte mode) {
        this.entityData.set(DATA_AUTOPILOT, mode);
    }

    /**
     * Tells whether the weapon is on the autopilot that fires real projectiles, see {@link #setAutopilot}. A weapon
     * striking without ammo uses it to strike for real without a gunner.
     *
     * @return whether the autopilot is in {@link #AUTOPILOT_LIVE} mode
     */
    protected boolean isLiveAutopilot() {
        return this.entityData.get(DATA_AUTOPILOT) == AUTOPILOT_LIVE;
    }

    /**
     * Returns the passenger in the gunner seat, who aims, reloads and fires the weapon. Taken from the synced seats on
     * both sides, so clients follow the same gunner as the server. The passenger is looked up only when the seats or
     * the passengers change ({@link #refreshSeatPassengers()}); every call only checks that it still rides the weapon,
     * so a removed entity is never returned.
     *
     * @return the gunner, or null when the gunner seat is empty
     */
    @Nullable
    public Entity getGunner() {
        return ridingOrNull(this.seatedGunner);
    }

    /**
     * Returns the passenger sitting on the ammo slot in place of the ammo, see {@link #SEAT_AMMO}. Cached like
     * {@link #getGunner()}.
     *
     * @return the passenger in the ammo seat, or null when it is empty
     */
    @Nullable
    public Entity getAmmoSeatPassenger() {
        return ridingOrNull(this.seatedAmmoPassenger);
    }

    /**
     * Returns a cached seat passenger if it still rides the weapon and is not removed.
     *
     * @param passenger cached passenger of a seat, may be null
     * @return the passenger, or null when it no longer rides the weapon
     */
    @Nullable
    private Entity ridingOrNull(@Nullable Entity passenger) {
        return passenger != null && !passenger.isRemoved() && passenger.getVehicle() == this ? passenger : null;
    }

    /**
     * Looks up the passengers of both seats again from the synced seat ids. Called on both sides whenever a seat id
     * changes ({@link #onSyncedDataUpdated}) or a passenger gets on or off, so the getters never search the passenger
     * list themselves.
     */
    private void refreshSeatPassengers() {
        this.seatedGunner = findPassenger(this.entityData.get(DATA_GUNNER));
        this.seatedAmmoPassenger = findPassenger(this.entityData.get(DATA_AMMO_SEAT_PASSENGER));
    }

    /**
     * Refreshes the cached seat passengers when a synced seat id changes, on the server when it is set and on clients
     * when it arrives.
     *
     * @param key synced data entry that changed
     */
    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);

        if (DATA_GUNNER.equals(key) || DATA_AMMO_SEAT_PASSENGER.equals(key))
            refreshSeatPassengers();
    }

    /**
     * Finds a passenger by entity id. Only current passengers are returned, so a synced id that arrives on a client
     * before the passenger list (or the other way round) never names an entity that does not ride the weapon.
     *
     * @param id entity id of the passenger, or {@link #NO_SEAT}
     * @return the passenger with that id, or null
     */
    @Nullable
    private Entity findPassenger(int id) {
        if (id == NO_SEAT)
            return null;

        List<Entity> passengers = getPassengers();

        for (int i = 0; i < passengers.size(); i++) {
            if (passengers.get(i).getId() == id)
                return passengers.get(i);
        }

        return null;
    }

    /**
     * Returns the seat a passenger sits in.
     *
     * @param passenger entity to look up
     * @return {@link #SEAT_GUNNER}, {@link #SEAT_AMMO} or {@link #NO_SEAT} when the entity is in neither seat
     */
    public int getSeat(Entity passenger) {
        if (!hasPassenger(passenger))
            return NO_SEAT;

        if (this.entityData.get(DATA_GUNNER) == passenger.getId())
            return SEAT_GUNNER;

        return this.entityData.get(DATA_AMMO_SEAT_PASSENGER) == passenger.getId() ? SEAT_AMMO : NO_SEAT;
    }

    /**
     * Checks whether the weapon has the ammo seat now: the properties give it one and the settings of the server
     * enable it ({@link #isAmmoSeatConfigured()}). Synced, so clients show the seats only when it is on.
     *
     * @return whether a second player can sit on the ammo slot
     */
    public boolean isAmmoSeatEnabled() {
        return this.entityData.get(DATA_AMMO_SEAT);
    }

    /**
     * Checks whether the settings enable the ammo seat of a weapon whose properties have one. Called on the server
     * from the constructor and when the settings change ({@link #applyChangedSettings()}), so it must not read
     * subclass fields.
     *
     * @return {@link SiegeWeaponProperties#ammoSeat()} unless a subclass also reads it from its config
     */
    protected boolean isAmmoSeatConfigured() {
        return this.properties.ammoSeat();
    }

    /**
     * Returns how many seats the weapon has now.
     *
     * @return 2 with the ammo seat enabled, otherwise 1
     */
    public int getSeatCount() {
        return isAmmoSeatEnabled() ? 2 : 1;
    }

    /**
     * Checks whether a player can take a seat now. The gunner seat is free when nobody is in it. The ammo seat must be
     * enabled and empty and the weapon drawn, so nobody sits down in it while it reloads or between the shot and the
     * launch.
     *
     * @param seat seat index; anything else than {@link #SEAT_GUNNER} and {@link #SEAT_AMMO} is never free
     * @return whether the seat can be taken
     */
    public boolean isSeatFree(int seat) {
        return switch (seat) {
            case SEAT_GUNNER -> getGunner() == null;
            case SEAT_AMMO -> isAmmoSeatEnabled() && getAmmoSeatPassenger() == null && isLoaded();
            default -> false;
        };
    }

    /**
     * Moves a passenger to another seat, when the player presses a seat key. Ignored unless the player rides the
     * weapon, is not locked on it ({@link LockedPassengers}), the seat is free ({@link #isSeatFree}) and no other switch happened this tick, so spammed packets
     * switch at most once per tick. Taking the ammo seat sends the ammo lying there back, see {@link #takeAmmoSeat};
     * asking for the empty ammo seat of an undrawn weapon is reported, see {@link #reportAmmoSeatNotReady}. A switch
     * plays the sound of ammo put on the weapon, heard by everyone nearby; it happens at most once per tick, so it
     * cannot be spammed. Called on the server.
     *
     * @param player passenger who wants to switch
     * @param seat   seat to move to, validated here
     */
    public void switchSeat(Player player, int seat) {
        if (level().isClientSide || isDying() || this.lastSeatSwitchTick == this.tickCount || getSeat(player) == NO_SEAT
                || getSeat(player) == seat || LockedPassengers.isLocked(player))
            return;

        if (!isSeatFree(seat)) {
            if (seat == SEAT_AMMO)
                reportAmmoSeatNotReady(player);

            return;
        }

        this.lastSeatSwitchTick = this.tickCount;

        if (seat == SEAT_GUNNER) {
            this.entityData.set(DATA_AMMO_SEAT_PASSENGER, NO_SEAT);
            setGunner(player);
            sendView(player);
        } else {
            takeAmmoSeat(player, player);
        }

        level().playSound(null, getX(), getY(), getZ(), SoundEvents.CHISELED_BOOKSHELF_INSERT, SoundSource.PLAYERS, AMMO_PLACE_SOUND_VOLUME,
                AMMO_PLACE_SOUND_PITCH);
    }

    /**
     * Puts a passenger into the gunner seat, or empties it. The ammo bar selection is forgotten (see
     * {@link #selectAmmoCell}). A new gunner is turned to the aim ({@link #alignView}). When the seat becomes empty, the
     * final aim is published, since clients stop following the gunner's rotation now, and so are the ticks drawn, where
     * drawing pauses.
     *
     * @param gunner the new gunner, or null to empty the seat
     */
    private void setGunner(@Nullable Entity gunner) {
        this.entityData.set(DATA_GUNNER, gunner != null ? gunner.getId() : NO_SEAT);
        this.selectedCell = -1;
        this.ammoSwapPending = false;

        if (gunner != null) {
            alignView(gunner);
            return;
        }

        syncAim();

        if (getState() == STATE_RELOADING)
            syncDrawTicks();
    }

    /**
     * Turns a new gunner to where the weapon is aimed, so the weapon does not move until the gunner turns the view. A
     * mounting player gets the rotation with the position vanilla sends when it starts riding, and the server ignores
     * the rotations of its client until the client has taken it, so an old view still on its way never turns the
     * weapon. The view of the gunner of an unarmed weapon keeps its pitch, which moves nothing there.
     *
     * @param gunner the new gunner
     */
    private void alignView(Entity gunner) {
        gunner.setYRot(Mth.wrapDegrees(getYRot() + this.turretYaw));
        gunner.setYHeadRot(gunner.getYRot());

        if (this.properties.armed())
            gunner.setXRot(this.bodyPitch);
    }

    /**
     * Sends a player who already rides the weapon its position and rotation, as vanilla does when a player starts
     * riding, see {@link #alignView}.
     *
     * @param player player who moved to the gunner seat
     */
    private void sendView(Player player) {
        if (!(player instanceof ServerPlayer serverPlayer))
            return;

        sendSeat(serverPlayer);
        positionRider(serverPlayer);
        serverPlayer.connection.teleport(serverPlayer.getX(), serverPlayer.getY(), serverPlayer.getZ(), serverPlayer.getYRot(),
                serverPlayer.getXRot());
    }

    /**
     * Puts a passenger into the ammo seat, leaving the gunner seat if they were in it. The ammo lying on the slot goes
     * back to the gunner who loaded it, or to the given player when there is no other gunner; nothing more is loaded while
     * someone sits there.
     *
     * @param passenger entity taking the ammo seat
     * @param player    the passenger, or the player who puts it there
     */
    private void takeAmmoSeat(Entity passenger, Player player) {
        Entity gunner = getGunner();

        if (gunner == passenger)
            setGunner(null);

        returnLoadedAmmo(gunner instanceof Player gunnerPlayer ? gunnerPlayer : player);
        this.entityData.set(DATA_AMMO_SEAT_PASSENGER, passenger.getId());
    }

    /**
     * Returns the loading state, synced to clients.
     *
     * @return one of {@link #STATE_UNLOADED}, {@link #STATE_RELOADING}, {@link #STATE_LOADED}, {@link #STATE_FIRING}
     */
    public byte getState() {
        return this.entityData.get(DATA_STATE);
    }

    /**
     * Checks whether drawing is paused because the gunner left the gunner seat in the middle of it, or the player
     * drawing the weapon from outside stopped. Derived from the synced state, seats and outside drawing, so clients
     * freeze the animation and the drawing sounds without extra packets.
     *
     * @return whether the weapon is being drawn, nobody is in the gunner seat and nobody draws it from outside
     */
    public boolean isDrawingPaused() {
        return getState() == STATE_RELOADING && getGunner() == null && !this.entityData.get(DATA_OUTSIDE_RELOAD) && !isAutopilot();
    }

    /**
     * Switches the state and restarts the tick counter of the new state, together with its synced copy (see
     * {@link #syncDrawTicks()}), so a client that sees drawing start counts it from zero. Entering
     * {@link #STATE_FIRING} allows exactly one launch, so a weapon with charges left after it (see
     * {@link #getChargeCapacity()}) still fires one shot per press.
     *
     * @param state new state, one of the {@code STATE_*} constants
     */
    protected void setState(byte state) {
        this.entityData.set(DATA_STATE, state);
        this.stateTicks = 0;
        this.launchPending = state == STATE_FIRING;
        syncDrawTicks();
    }

    /**
     * Publishes how many ticks the weapon has been in its current state. Clients count the drawing themselves from the
     * synced state (see {@link #tickClientState()}) and read this value only on the tick they first see the weapon
     * drawing and while drawing is paused, so it is sent when the state changes (zero), when drawing pauses and refreshed for a player who starts tracking the weapon
     * in the middle of drawing or firing ({@link #getAddEntityPacket}); the reload ring, the drawing sounds, the reload
     * animation and anything a subclass shows while firing (see {@link #getSyncedStateTicks()}) of that player then
     * match everyone else's.
     */
    private void syncDrawTicks() {
        this.entityData.set(DATA_DRAW_TICKS, this.stateTicks);
    }

    /**
     * Checks whether the weapon is drawn.
     *
     * @return whether the weapon is drawn; it can fire once ammo is on it
     */
    public boolean isLoaded() {
        return getState() == STATE_LOADED;
    }

    /**
     * Returns the ammo lying on the weapon, synced to clients.
     *
     * @return the ammo lying on the weapon from the end of drawing until it is launched, or an empty stack
     */
    public ItemStack getLoadedAmmo() {
        return this.entityData.get(DATA_AMMO);
    }

    /**
     * Sets the ammo lying on the weapon.
     *
     * @param ammo ammo to put on the weapon, or an empty stack to clear it
     */
    protected void setLoadedAmmo(ItemStack ammo) {
        this.entityData.set(DATA_AMMO, ammo);
    }

    /**
     * Tells whether the weapon holds the propellant for its next shot.
     *
     * @return {@code true} for a weapon without a {@link #getPropellant() propellant}, otherwise whether one was loaded
     * and not yet fired
     */
    protected boolean isPropellantLoaded() {
        return getPropellant() == null || getLoadedPropellantCount() > 0;
    }

    /**
     * Sets how many propellant items lie in the weapon.
     *
     * @param count number of propellant items, 0 to {@link #getChargeCapacity()}
     */
    protected void setLoadedPropellant(int count) {
        this.entityData.set(DATA_PROPELLANT, (byte) count);
    }

    /**
     * Returns how many propellant items the weapon holds, synced to clients; dropped when it is destroyed.
     *
     * @return number of propellant items in the weapon, 0 to {@link #getChargeCapacity()}
     */
    public int getLoadedPropellantCount() {
        return this.entityData.get(DATA_PROPELLANT);
    }

    /**
     * Returns how many ticks the weapon has been in its current state, as the server counts them.
     *
     * @return ticks since the last state change
     */
    protected int getStateTicks() {
        return this.stateTicks;
    }

    /**
     * Returns the ticks in the current state the server last published (see {@link #syncDrawTicks()}): zero when the
     * state changed, the server's count for a client that starts tracking the weapon while it draws or fires.
     *
     * @return synced ticks in the current state
     */
    protected int getSyncedStateTicks() {
        return this.entityData.get(DATA_DRAW_TICKS);
    }

    /**
     * Returns the health, synced to clients.
     *
     * @return current health points
     */
    public float getHealth() {
        return this.entityData.get(DATA_HEALTH);
    }

    /**
     * Sets health, clamped between 0 and the maximum.
     *
     * @param health new health points
     */
    public void setHealth(float health) {
        this.entityData.set(DATA_HEALTH, Mth.clamp(health, 0.0F, getMaxHealth()));
    }

    /**
     * Returns the maximum health, synced to clients so that the HUD shows the server's value.
     *
     * @return maximum health points
     */
    public float getMaxHealth() {
        return this.entityData.get(DATA_MAX_HEALTH);
    }

    /**
     * Returns the maximum health the weapon should have according to the settings. Called on the server from the
     * constructor and when the settings change, see {@link #applyChangedSettings()}.
     *
     * @return maximum health points, {@link SiegeWeaponConfig#maxHealth}
     */
    private float getConfiguredMaxHealth() {
        return getConfig().maxHealth;
    }

    /**
     * Applies the settings again once they changed, that is when {@link ConfigFile#getVersion()} differs from the version
     * last applied: the maximum health, the reload length, the ammo seat, and auto reload, whether it can be broken, the break hardnesses and the
     * rolling speed, which are cached on the weapon. Called on the server every tick; while the settings stay the same it only compares the
     * version, so no weapon reads the settings every tick.
     */
    private void applyChangedSettings() {
        int version = SiegeConfig.FILE.getVersion();

        if (version == this.settingsVersion)
            return;

        this.settingsVersion = version;
        this.autoReload = getConfiguredAutoReload();
        this.breakable = getConfig().breakable;
        this.breakHardness = getConfig().breakHardness;
        this.occupiedBreakHardness = getConfig().occupiedBreakHardness;
        this.rollSpeed = getConfiguredRollSpeed();
        updateMaxHealth();
        updateReloadTicks();
        updateAmmoSeat();
    }

    /**
     * Returns the speed the gunner rolls the weapon at according to the settings. Called on the server from the
     * constructor and when the settings change, see {@link #applyChangedSettings()}; the value is cached for
     * {@link #getRollMotion}.
     *
     * @return {@link RollingConfig#getRollSpeedPerTick()} for a weapon on wheels, otherwise
     *         {@link SiegeWeaponProperties#rollSpeed()}, in blocks per tick
     */
    private float getConfiguredRollSpeed() {
        return getConfig() instanceof RollingConfig rolling ? rolling.getRollSpeedPerTick() : this.properties.rollSpeed();
    }

    /**
     * Returns whether the weapon reloads by itself according to the settings. Called on the server from the
     * constructor and when the settings change, see {@link #applyChangedSettings()}; the value is cached.
     *
     * @return {@link ArmedWeaponConfig#autoReload} for an armed weapon, {@code false} for an unarmed one, which never
     *         reloads
     */
    private boolean getConfiguredAutoReload() {
        return getConfig() instanceof ArmedWeaponConfig armed && armed.autoReload;
    }

    /**
     * Applies a changed maximum health from the settings, lowering the current health if it is above the new maximum.
     */
    private void updateMaxHealth() {
        float maxHealth = getConfiguredMaxHealth();

        if (maxHealth == getMaxHealth())
            return;

        this.entityData.set(DATA_MAX_HEALTH, maxHealth);

        if (getHealth() > maxHealth)
            setHealth(maxHealth);
    }

    /**
     * Returns the length of the reload, synced to clients so that the reload ring, the drawing sounds and the reload
     * animation follow the server's settings.
     *
     * @return ticks of drawing from {@link #STATE_RELOADING} to {@link #STATE_LOADED}, at least 1
     */
    public int getReloadTicks() {
        return Math.max(1, this.entityData.get(DATA_RELOAD_TICKS));
    }

    /**
     * Returns the length of the reload according to the settings. Called on the server from the constructor and when
     * the settings change, see {@link #applyChangedSettings()}.
     *
     * @return reload length in ticks, {@link ArmedWeaponConfig#getReloadTicks()} for an armed weapon; an unarmed one
     *         never reloads and keeps {@link SiegeWeaponProperties#reloadTicks()}
     */
    private int getConfiguredReloadTicks() {
        return getConfig() instanceof ArmedWeaponConfig armed ? armed.getReloadTicks() : this.properties.reloadTicks();
    }

    /**
     * Returns how far every shot pushes the weapon back according to the settings, see {@link #startRecoil}. Called on
     * the server once per shot.
     *
     * @return distance in blocks; {@link SiegeWeaponProperties#recoilDistance()} unless a subclass reads it from its
     *         config
     */
    protected double getConfiguredRecoilDistance() {
        return this.properties.recoilDistance();
    }

    /**
     * Applies a changed reload length from the settings; synced data sends it only if it really changed.
     */
    private void updateReloadTicks() {
        this.entityData.set(DATA_RELOAD_TICKS, getConfiguredReloadTicks());
    }

    /**
     * Applies a changed ammo seat setting; a passenger sitting in the ammo seat when it is turned off gets off.
     */
    private void updateAmmoSeat() {
        this.entityData.set(DATA_AMMO_SEAT, isAmmoSeatConfigured());

        if (isAmmoSeatEnabled())
            return;

        Entity passenger = getAmmoSeatPassenger();

        if (passenger != null)
            passenger.stopRiding();
    }

    /**
     * Turret yaw relative to the base, in degrees. The server tracks the live aim every tick; clients only receive it
     * when the gunner leaves (while someone is mounted, clients derive the aim from the gunner's own rotation,
     * which they already get, see {@link #tickClientAim()}), so aiming does not cost a packet per tick.
     * <p>
     * The synced value is the turret's world yaw, not the relative one: clients receive the base yaw rounded to
     * 1/256 of a turn, so a relative yaw computed against the server's exact base yaw would turn the turret by up to
     * 1.4 degrees once the gunner leaves.
     *
     * @return turret yaw relative to the base, in degrees
     */
    public float getTurretYaw() {
        if (!level().isClientSide)
            return this.turretYaw;

        return this.clientAimFollowing ? this.clientTurretYaw : Mth.wrapDegrees(this.entityData.get(DATA_TURRET_YAW) - getYRot());
    }

    /**
     * Body pitch in degrees, negative is up. Synced like {@link #getTurretYaw()}.
     *
     * @return body pitch in degrees
     */
    public float getBodyPitch() {
        if (!level().isClientSide)
            return this.bodyPitch;

        return this.clientAimFollowing ? this.clientBodyPitch : this.entityData.get(DATA_BODY_PITCH);
    }

    /**
     * Turret yaw relative to the base for rendering, interpolated between the last two ticks while a gunner turns
     * the weapon.
     *
     * @param partialTick fraction of the current tick
     * @return turret yaw relative to the base, in degrees
     */
    public float getTurretYaw(float partialTick) {
        return this.clientAimFollowing ? Mth.rotLerp(partialTick, this.clientTurretYawO, this.clientTurretYaw) : getTurretYaw();
    }

    /**
     * Body pitch for rendering, interpolated between the last two ticks while a gunner tilts the weapon.
     *
     * @param partialTick fraction of the current tick
     * @return body pitch in degrees, negative is up
     */
    public float getBodyPitch(float partialTick) {
        return this.clientAimFollowing ? Mth.lerp(partialTick, this.clientBodyPitchO, this.clientBodyPitch) : getBodyPitch();
    }

    /**
     * Moves a turret yaw towards the gunner's view by at most {@link SiegeWeaponProperties#yawSpeed()}.
     *
     * @param current turret yaw relative to the base, in degrees
     * @param gunner  gunner whose view yaw is followed
     * @param ticks   ticks of turning made at once
     * @return the new turret yaw relative to the base, in degrees
     */
    private float followYaw(float current, Entity gunner, int ticks) {
        float target = Mth.wrapDegrees(gunner.getYRot() + this.clientYawOffset - getYRot());
        float speed = this.properties.yawSpeed();

        return speed > 0.0F ? Mth.wrapDegrees(Mth.approachDegrees(current, target, speed * ticks)) : target;
    }

    /**
     * Moves a body pitch towards the gunner's view, clamped to the limits, by at most
     * {@link SiegeWeaponProperties#pitchSpeed()}.
     *
     * @param current body pitch in degrees
     * @param gunner  gunner whose view pitch is followed
     * @param ticks   ticks of tilting made at once
     * @return the new body pitch in degrees
     */
    private float followPitch(float current, Entity gunner, int ticks) {
        float target = clampPitch(gunner.getXRot() + this.clientPitchOffset);
        float speed = this.properties.pitchSpeed();

        return speed > 0.0F ? Mth.approach(current, target, speed * ticks) : target;
    }

    /**
     * Client side aim while a gunner rides the weapon: the same steps the server takes ({@link #followYaw},
     * {@link #followPitch}) from the gunner's rotation, which every client already has, starting from the synced
     * resting aim when the gunner mounts. A weapon that turns at a limited speed is drawn from these values, so its
     * delayed turning costs no packets; once the gunner stops, both sides end on the same aim.
     * <p>
     * The server turns a new gunner to the aim ({@link #alignView}), but other clients still see the old view for a
     * few ticks. A client that sees another player take the seat holds the aim until that view has settled
     * ({@link #isViewSettled}), at most {@link #GUNNER_VIEW_SETTLE_TICKS}, and then makes up for the ticks it
     * waited. A weapon that has just come into view starts at once from the aim it was sent with. Without a gunner
     * the aim comes to rest, see {@link #tickAimRest()}.
     */
    private void tickClientAim() {
        Entity gunner = getGunner();

        if (gunner == null) {
            tickAimRest();
            return;
        }

        if (!this.clientAimFollowing || this.clientAimRestTicks > 0)
            startClientAim(gunner);

        this.clientTurretYawO = this.clientTurretYaw;
        this.clientBodyPitchO = this.clientBodyPitch;

        if (this.clientAimHeldTicks >= 0 && this.clientAimHeldTicks < GUNNER_VIEW_SETTLE_TICKS && !isViewSettled(gunner)) {
            this.clientAimHeldTicks++;
            return;
        }

        int ticks = Math.max(this.clientAimHeldTicks, 0) + 1;

        this.clientAimHeldTicks = -1;
        this.clientTurretYaw = followYaw(this.clientTurretYaw, gunner, ticks);
        this.clientBodyPitch = followPitch(this.clientBodyPitch, gunner, ticks);
    }

    /**
     * Starts following a new gunner from the aim the weapon is drawn with now, see {@link #tickClientAim()}.
     *
     * @param gunner the new gunner
     */
    private void startClientAim(Entity gunner) {
        this.clientTurretYaw = getTurretYaw();
        this.clientBodyPitch = getBodyPitch();
        this.clientAimFollowing = true;
        this.clientAimRestTicks = 0;
        this.clientAimHeldTicks = this.tickCount > 1 && !(gunner instanceof Player player && player.isLocalPlayer()) ? 0 : -1;
        this.clientViewYaw = Float.NaN;
        this.clientViewPitch = Float.NaN;
    }

    /**
     * Brings the aim a client followed to the one the server published when the gunner left. The two differ a little,
     * because clients get the view of other players rounded to 1.4 degrees, so the weapon is moved over
     * {@value #AIM_REST_TICKS} ticks instead of jumping.
     */
    private void tickAimRest() {
        this.clientAimHeldTicks = -1;
        this.clientYawOffset = 0.0F;
        this.clientPitchOffset = 0.0F;

        if (!this.clientAimFollowing)
            return;

        if (this.clientAimRestTicks == 0) {
            this.clientAimRestTicks = AIM_REST_TICKS;
        } else if (--this.clientAimRestTicks == 0) {
            this.clientAimFollowing = false;
            return;
        }

        float yawLeft = Mth.wrapDegrees(this.entityData.get(DATA_TURRET_YAW) - getYRot() - this.clientTurretYaw);
        float pitchLeft = this.entityData.get(DATA_BODY_PITCH) - this.clientBodyPitch;

        this.clientTurretYawO = this.clientTurretYaw;
        this.clientBodyPitchO = this.clientBodyPitch;
        this.clientTurretYaw = Mth.wrapDegrees(this.clientTurretYaw + yawLeft / this.clientAimRestTicks);
        this.clientBodyPitch += pitchLeft / this.clientAimRestTicks;
    }

    /**
     * Checks on a client whether the view of a new gunner has arrived turned to the aim and stopped. While it is near
     * the aim, what the rounding of the rotation packets leaves between the two is kept as an offset of the view
     * ({@link #getYawOffset()}, {@link #getPitchOffset()}), so the weapon does not move when it starts following.
     *
     * @param gunner the gunner
     * @return whether the view is at the aim and the same as a tick ago
     */
    private boolean isViewSettled(Entity gunner) {
        boolean still = gunner.getYRot() == this.clientViewYaw && gunner.getXRot() == this.clientViewPitch;

        this.clientViewYaw = gunner.getYRot();
        this.clientViewPitch = gunner.getXRot();

        if (!isViewAligned(gunner))
            return false;

        this.clientYawOffset = Mth.wrapDegrees(this.clientTurretYaw + getYRot() - gunner.getYRot());
        this.clientPitchOffset = this.properties.armed() ? this.clientBodyPitch - clampPitch(gunner.getXRot()) : 0.0F;

        return still;
    }

    /**
     * Returns what a client adds to the yaw of a gunner's view to get the aim, see {@link #isViewSettled}.
     *
     * @return the offset in degrees, 0 on the server and for the local player
     */
    public float getYawOffset() {
        return this.clientYawOffset;
    }

    /**
     * Returns what a client adds to the pitch of a gunner's view to get the aim, see {@link #isViewSettled}.
     *
     * @return the offset in degrees, 0 on the server and for the local player
     */
    public float getPitchOffset() {
        return this.clientPitchOffset;
    }

    /**
     * Checks on a client whether the view of a new gunner has arrived turned to the aim, see {@link #tickClientAim()}.
     *
     * @param gunner the gunner
     * @return whether the view is within {@link #GUNNER_VIEW_TOLERANCE} of the aim; the pitch counts only for an armed
     *         weapon
     */
    private boolean isViewAligned(Entity gunner) {
        return Mth.degreesDifferenceAbs(gunner.getYRot() - getYRot(), this.clientTurretYaw) <= GUNNER_VIEW_TOLERANCE
                && (!this.properties.armed() || Math.abs(clampPitch(gunner.getXRot()) - this.clientBodyPitch) <= GUNNER_VIEW_TOLERANCE);
    }

    /**
     * Tells whether a weapon that follows the view at once may be drawn straight from the gunner's view. Not while this
     * client still holds the aim for a new gunner, see {@link #tickClientAim()}. Only meaningful on clients.
     *
     * @return whether the aim follows the view of a gunner now
     */
    public boolean isFollowingView() {
        return this.clientAimFollowing && this.clientAimHeldTicks < 0 && getGunner() != null;
    }

    /**
     * Sweeps the aim of a weapon on autopilot (see {@link #setAutopilot}): the turret swings
     * {@value #AUTOPILOT_YAW_SWING} degrees each way and the body tilts between its limits, once every
     * {@value #AUTOPILOT_AIM_PERIOD} ticks, each weapon at its own phase ({@value #AUTOPILOT_PHASE_STEP} ticks apart per
     * entity id, so neighbouring test weapons do not swing in step), and the aim is synced every tick.
     */
    private void tickAutopilotAim() {
        float phase = (this.tickCount + getId() * AUTOPILOT_PHASE_STEP) * Mth.TWO_PI / AUTOPILOT_AIM_PERIOD;

        this.turretYaw = AUTOPILOT_YAW_SWING * Mth.sin(phase);
        this.bodyPitch = Mth.lerp(0.5F + 0.5F * Mth.cos(phase), this.properties.minPitch(), this.properties.maxPitch());
        syncAim();
    }

    /**
     * Drives a drawn weapon on autopilot: in {@link #AUTOPILOT_LIVE} mode it puts a random item of its ammo tag and
     * its propellant on itself at once, then after {@value #AUTOPILOT_HOLD_TICKS} ticks it fires like {@link #tryFire}
     * without a gunner: the firing state and, for a weapon with the fire animation, the fire event. The loaded ammo is
     * launched at {@link SiegeWeaponProperties#launchTicks()}; without ammo the shot is dry.
     */
    private void tickAutopilotLoaded() {
        TagKey<Item> ammoTag = this.properties.ammoTag();

        if (isLiveAutopilot() && ammoTag != null && getLoadedAmmo().isEmpty()) {
            loadRandomAmmo(ammoTag);

            if (getPropellant() != null)
                setLoadedPropellant(1);
        }

        if (this.stateTicks < AUTOPILOT_HOLD_TICKS)
            return;

        setState(STATE_FIRING);

        if (playsFireAnimation())
            level().broadcastEntityEvent(this, FIRE_EVENT);
    }

    /**
     * Puts a random item of the given tag on the weapon as its loaded ammo, without lambdas or optional chains, since
     * it runs on the autopilot's ticks. Leaves the weapon empty when the tag is unknown or empty.
     *
     * @param ammoTag item tag of the ammo the weapon accepts
     */
    private void loadRandomAmmo(TagKey<Item> ammoTag) {
        Optional<HolderSet.Named<Item>> items = BuiltInRegistries.ITEM.getTag(ammoTag);

        if (items.isEmpty() || items.get().size() == 0)
            return;

        HolderSet.Named<Item> tag = items.get();

        setLoadedAmmo(new ItemStack(tag.get(this.random.nextInt(tag.size()))));
    }

    /**
     * Publishes the live aim to clients, so a weapon nobody operates keeps pointing where it was left.
     * The turret yaw is sent in world space, see {@link #getTurretYaw()}.
     */
    private void syncAim() {
        this.entityData.set(DATA_TURRET_YAW, Mth.wrapDegrees(getYRot() + this.turretYaw));
        this.entityData.set(DATA_BODY_PITCH, this.bodyPitch);
    }

    /**
     * Places the weapon and, on the server, syncs its aim along the new base yaw at once. The synced aim is the
     * turret's world yaw (see {@link #getTurretYaw()}), and a weapon placed by {@code SiegeWeaponItem} facing where the
     * player looks would otherwise keep the default world yaw 0 and show its turret turned south. Vanilla sends a new
     * client the synced data cached when the weapon starts being tracked, so the aim must be right before it is added to
     * the level; a value set later arrives a tick after the spawn and the turret visibly turns into place.
     *
     * @param x    x of the new position
     * @param y    y of the new position
     * @param z    z of the new position
     * @param yRot base yaw in degrees
     * @param xRot pitch in degrees
     */
    @Override
    public void moveTo(double x, double y, double z, float yRot, float xRot) {
        super.moveTo(x, y, z, yRot, xRot);

        if (!level().isClientSide)
            syncAim();
    }

    /**
     * Sets the base yaw, kept within 0..360 degrees on the server. Vanilla rounds the yaw down to 1/256 of a turn in
     * the spawn and rotation packets but towards zero in the teleport packet, which the tracker sends when the weapon
     * lands on its first tick and every 400 ticks; for a negative yaw the two differ by one step and clients would turn
     * the base by 1.4 degrees after placing. Clients keep the received yaw as it is, because the base is drawn with
     * the yaw interpolated linearly ({@link #getViewYRot}) and wrapping it would spin the base.
     *
     * @param yRot base yaw in degrees
     */
    @Override
    public void setYRot(float yRot) {
        super.setYRot(level().isClientSide ? yRot : Mth.positiveModulo(yRot, FULL_TURN));
    }

    /**
     * Sets up the weapon on a client from its spawn packet and makes the previous rotation equal to the received one.
     * Vanilla sets only the current rotation and leaves the previous one at 0, so during the first tick the base,
     * drawn with the rotation interpolated between the two ({@link #getViewYRot}), would turn from south to where the
     * weapon faces.
     *
     * @param packet spawn packet received from the server
     */
    @Override
    public void recreateFromPacket(ClientboundAddEntityPacket packet) {
        super.recreateFromPacket(packet);
        this.yRotO = getYRot();
        this.xRotO = getXRot();
    }

    /**
     * Creates the spawn packet for a player who starts tracking the weapon. While a gunner is mounted the synced aim
     * is not updated (clients follow the gunner themselves), so it is refreshed here: vanilla packs the synced data
     * right after this packet, and the new client starts from the server's current aim instead of the aim the weapon
     * had when the gunner mounted, which it would otherwise turn away from at the limited turn speed while shots
     * already fly along the real aim. The ticks already drawn and the wheel angle are refreshed the same way, see
     * {@link #syncDrawTicks()} and {@link #syncWheelAngle()}. The tracker does not pack the current synced data but a
     * copy cached when it last sent changed data, so when a refresh changed anything the cache is rebuilt; otherwise
     * the new client would get the refreshed values a tick after the spawn and show the old aim, reload progress and
     * wheels until then.
     *
     * Called in place of the vanilla {@code getAddEntityPacket()} by the siege {@code ServerEntityMixin}, since the
     * vanilla method of this version is not given the tracker.
     *
     * @param serverEntity server-side tracker of this weapon
     * @return the spawn packet
     */
    public Packet<ClientGamePacketListener> getAddEntityPacket(ServerEntity serverEntity) {
        if (getGunner() != null)
            syncAim();

        if (getState() == STATE_RELOADING || getState() == STATE_FIRING)
            syncDrawTicks();

        syncWheelAngle();

        if (this.entityData.isDirty())
            ((ServerEntityAccessor) serverEntity).obsidia$setTrackedDataValues(this.entityData.getNonDefaultValues());

        return getAddEntityPacket();
    }

    /**
     * Clamps a pitch to this weapon's limits.
     *
     * @param pitch pitch in degrees, negative is up
     * @return the pitch clamped to {@link SiegeWeaponProperties#minPitch()} and {@link SiegeWeaponProperties#maxPitch()}
     */
    public float clampPitch(float pitch) {
        return Mth.clamp(pitch, this.properties.minPitch(), this.properties.maxPitch());
    }

    /**
     * Finds the first inventory stacks this weapon accepts, in inventory order (hotbar first, then the main inventory).
     * This is what the gunner's ammo bar shows. Fills a caller-owned array so that it can be reused without allocating.
     *
     * @param inventory inventory to scan
     * @param slots     array receiving the inventory slot indices; at most its length slots are found
     * @return number of slot indices written to the start of {@code slots}; 0 without scanning for a weapon without
     *         ammo
     */
    public int findAmmoSlots(Inventory inventory, int[] slots) {
        if (!this.properties.usesAmmo())
            return 0;

        int count = 0;

        for (int slot = 0; slot < inventory.items.size() && count < slots.length; slot++) {
            if (isAmmo(inventory.items.get(slot)))
                slots[count++] = slot;
        }

        return count;
    }

    /**
     * Restores health, whether the weapon is drawn, a reload in progress with the ticks already drawn, the ammo on it,
     * the aim, the wheel angle, the autopilot of a load test and a death in progress, so the weapon looks and behaves
     * as before: a weapon saved while
     * dying goes on dying and drops its loaded ammo when it ends. Missing keys of older saves leave the defaults: full
     * health, not drawn, no reload in progress, wheels at rest, alive. Older saves tell only whether propellant is loaded;
     * it is then taken as one item per charge.
     *
     * @param tag saved entity data
     */
    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.contains(HEALTH_TAG))
            setHealth(tag.getFloat(HEALTH_TAG));

        boolean drawn = tag.getBoolean(DRAWN_TAG);
        boolean reloading = !drawn && tag.contains(DRAW_TICKS_TAG);

        setLoadedAmmo(drawn ? ItemStack.of(tag.getCompound(AMMO_TAG)) : ItemStack.EMPTY);

        if (tag.contains(PROPELLANT_COUNT_TAG))
            setLoadedPropellant(Mth.clamp(tag.getInt(PROPELLANT_COUNT_TAG), 0, getChargeCapacity()));
        else
            setLoadedPropellant(drawn && tag.getBoolean(PROPELLANT_TAG) ? Math.max(1, getLoadedAmmo().getCount()) : 0);

        this.entityData.set(DATA_STATE, drawn ? STATE_LOADED : reloading ? STATE_RELOADING : STATE_UNLOADED);
        this.stateTicks = reloading ? Math.max(0, tag.getInt(DRAW_TICKS_TAG)) : 0;
        syncDrawTicks();
        this.turretYaw = tag.getFloat(TURRET_YAW_TAG);
        this.bodyPitch = tag.getFloat(BODY_PITCH_TAG);
        syncAim();
        this.wheelAngle = tag.getFloat(WHEEL_ANGLE_TAG);
        this.wheelAngleO = this.wheelAngle;
        syncWheelAngle();

        if (tag.contains(DEATH_TICKS_TAG)) {
            this.deathTicks = Math.max(0, tag.getInt(DEATH_TICKS_TAG));
            this.entityData.set(DATA_DYING, true);
        }

        setAutopilot(tag.getByte(AUTOPILOT_TAG));
    }

    /**
     * Saves health, whether the weapon is drawn, the ticks already drawn of a reload in progress, the ammo and
     * propellant in it, the aim, the wheel angle, the autopilot of a load test and, while it dies, the ticks of its
     * death already played, so a chunk
     * unloaded during the death keeps the loaded ammo, which drops when the death ends. A weapon fired but not yet launched ({@link #STATE_FIRING} before
     * {@link SiegeWeaponProperties#launchTicks()}) is saved as drawn, so the ammo and propellant on it are not lost and
     * the shot can be fired again after loading; so is a firing weapon with charges left (see
     * {@link #getChargeCapacity()}).
     *
     * @param tag entity data to write into
     */
    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putFloat(HEALTH_TAG, getHealth());
        tag.putBoolean(DRAWN_TAG, isLoaded() || getState() == STATE_FIRING
                && (this.stateTicks < this.properties.launchTicks() || !getLoadedAmmo().isEmpty()));

        if (getState() == STATE_RELOADING)
            tag.putInt(DRAW_TICKS_TAG, this.stateTicks);

        tag.put(AMMO_TAG, getLoadedAmmo().save(new CompoundTag()));
        tag.putInt(PROPELLANT_COUNT_TAG, getLoadedPropellantCount());
        tag.putFloat(TURRET_YAW_TAG, getTurretYaw());
        tag.putFloat(BODY_PITCH_TAG, getBodyPitch());
        tag.putFloat(WHEEL_ANGLE_TAG, this.wheelAngle);

        if (isDying())
            tag.putInt(DEATH_TICKS_TAG, this.deathTicks);

        if (isAutopilot())
            tag.putByte(AUTOPILOT_TAG, this.entityData.get(DATA_AUTOPILOT));
    }

    /**
     * On the client the position is interpolated towards the last one received ({@link #lerpTo}), the wheels are turned
     * by the distance rolled ({@link #tickWheels()}), the aim is derived ({@link #tickClientAim()}) and the reload
     * progress counted with its drawing sounds ({@link #tickClientState()}), and the hit sound and wood particles of
     * breaking by hand are played while the synced break stage shows it ({@link #tickClientBreaking()}).
     * Server side logic:
     * <ul>
     *     <li>Weakens the pushes received since the last tick, see {@link #weakenPush()}.</li>
     *     <li>Applies a changed maximum health, reload length and ammo seat once the settings change, see
     *     {@link #applyChangedSettings()}.</li>
     *     <li>Simple gravity, so the weapon falls when the block below is removed, and rolling by the gunner's movement
     *     keys, see {@link #getRollMotion}, which the recoil of a shot replaces while it lasts, see
     *     {@link #getRecoilMotion}. A weapon resting on the ground with no motion and nobody rolling it checks a thin
     *     layer under it for support every {@link #REST_PHYSICS_INTERVAL} ticks ({@link #isSupported}) and runs the
     *     full movement only when that support is gone and every {@link #REST_FULL_PHYSICS_INTERVAL} ticks. The wheels
     *     are turned by the distance moved, as on clients ({@link #tickWheels()}), so a client that starts tracking the weapon gets their angle.</li>
     *     <li>Advances breaking by a player holding the attack key, see {@link #startBreaking}.</li>
     *     <li>Turns the server-side aim towards the gunner's rotation (see {@link #getTurretYaw()}), at once or at the
     *     limited turning speed of the properties.</li>
     *     <li>Applies at most one ammo swap per tick, however many selection packets arrived.</li>
     *     <li>With auto reload on ({@link ArmedWeaponConfig#autoReload}) an unloaded weapon with a player gunner starts reloading
     *     by itself, as if the gunner pressed the reload key: after every shot and when a player mounts it unloaded.</li>
     *     <li>Reloading draws the weapon empty, pausing while nobody rides it or draws it from outside
     *     ({@link #tickOutsideReload}); after
     *     {@link #getReloadTicks()} ticks of drawing it is drawn
     *     ({@link #STATE_LOADED}) and, if it {@link #loadsAmmoWhenDrawn()}, the ammo from the gunner's selected ammo bar
     *     cell is put on it.</li>
     *     <li>Such a drawn weapon without ammo tries to take ammo from the selected cell every
     *     {@link #AMMO_REFILL_INTERVAL} ticks, e.g. after the gunner picks up arrows or comes back.</li>
     *     <li>Firing launches the projectile, or the passenger of the ammo seat, at
     *     {@link SiegeWeaponProperties#launchTicks()}, the moment the fire animation releases it (a weapon without ammo
     *     strikes then, see {@link #strike}; a dry shot launches nothing, see {@link #launchEmpty()}), and after {@link SiegeWeaponProperties#fireTicks()} leaves the weapon drawn while charges are left (see
     *     {@link #getChargeCapacity()}), otherwise unloaded until the gunner
     *     loads it again, or starts drawing at once when the gunner pressed reload while it was firing. The fire animation itself is triggered in {@link #tryFire}.</li>
     * </ul>
     */
    @Override
    public void tick() {
        if (!level().isClientSide)
            weakenPush();

        super.tick();

        if (level().isClientSide) {
            tickLerp();
            tickClientAim();
            tickWheels();
            tickWheelSound();
            tickClientState();
            tickClientBreaking();
            return;
        }

        applyChangedSettings();

        boolean dying = isDying();
        Entity gunner = getGunner();
        Vec3 recoil = getRecoilMotion();
        Vec3 roll = dying ? Vec3.ZERO : recoil != Vec3.ZERO ? recoil : getRollMotion(gunner);

        boolean resting = onGround() && getDeltaMovement().lengthSqr() == 0.0 && roll == Vec3.ZERO;
        int restPhase = this.tickCount + getId();

        if (!resting || restPhase % REST_FULL_PHYSICS_INTERVAL == 0
                || restPhase % REST_PHYSICS_INTERVAL == 0 && !isSupported()) {
            if (!isNoGravity())
                setDeltaMovement(getDeltaMovement().add(0, -GRAVITY, 0));

            if (roll != Vec3.ZERO && onGround())
                setDeltaMovement(roll.x, getDeltaMovement().y, roll.z);

            move(MoverType.SELF, getDeltaMovement());
            setDeltaMovement(getDeltaMovement().multiply(HORIZONTAL_DRAG, VERTICAL_DRAG, HORIZONTAL_DRAG));

            if (onGround())
                setDeltaMovement(Vec3.ZERO);
        }

        this.ownMotion = getDeltaMovement();
        tickWheels();

        if (dying) {
            if (++this.deathTicks >= DEATH_TICKS) {
                level().broadcastEntityEvent(this, POOF_EVENT);
                dropLoadedItems();
                discard();
            }

            return;
        }

        tickBreaking();

        if (isRemoved())
            return;

        byte autopilot = this.entityData.get(DATA_AUTOPILOT);
        boolean onAutopilot = autopilot != AUTOPILOT_OFF;

        if (gunner != null) {
            this.turretYaw = followYaw(this.turretYaw, gunner, 1);
            this.bodyPitch = followPitch(this.bodyPitch, gunner, 1);
        } else if (onAutopilot) {
            tickAutopilotAim();
        }

        if (this.ammoSwapPending) {
            this.ammoSwapPending = false;

            if (gunner instanceof Player player)
                swapToSelectedAmmo(player);
        }

        tickOutsideReload();

        byte state = getState();

        if (!isDrawingPaused())
            this.stateTicks++;

        switch (state) {
            case STATE_UNLOADED -> {
                if (this.autoReload && gunner instanceof Player player)
                    tryReload(player);
                else if (gunner == null && onAutopilot && this.properties.armed())
                    setState(STATE_RELOADING);
            }
            case STATE_RELOADING -> {
                if (this.stateTicks >= getReloadTicks()) {
                    setState(STATE_LOADED);

                    if (loadsAmmoWhenDrawn() && gunner instanceof Player player)
                        loadMissing(player);
                }
            }
            case STATE_LOADED -> {
                if (loadsAmmoWhenDrawn() && (getLoadedAmmo().isEmpty() || !isPropellantLoaded()) && gunner instanceof Player player
                        && this.tickCount % AMMO_REFILL_INTERVAL == 0)
                    loadMissing(player);
                else if (gunner == null && onAutopilot)
                    tickAutopilotLoaded();
            }
            case STATE_FIRING -> {
                int launchTicks = this.properties.launchTicks();

                if (this.launchPending && this.stateTicks >= launchTicks
                        && (!getLoadedAmmo().isEmpty() || getAmmoSeatPassenger() != null))
                    launchLoadedAmmo();
                else if (this.stateTicks == launchTicks && !this.properties.usesAmmo()
                        && (!onAutopilot || autopilot == AUTOPILOT_LIVE))
                    strike(getPresentFiringGunner());
                else if (this.launchPending && this.stateTicks == launchTicks && this.properties.usesAmmo())
                    launchEmpty();

                if (this.stateTicks >= this.properties.fireTicks()) {
                    this.firingGunner = null;
                    setState(getLoadedAmmo().isEmpty() ? STATE_UNLOADED : STATE_LOADED);

                    if (this.queuedReloader != null && this.queuedReloader == gunner)
                        tryReload(this.queuedReloader);

                    this.queuedReloader = null;
                }
            }
            default -> {
            }
        }
    }

    /**
     * Keeps only {@link #PUSH_SHARE} of the motion others gave the weapon since its last tick, so explosions hardly
     * move it. Motion is immutable, so without a push this is one comparison of references. The motion a weapon is
     * spawned or loaded with is kept whole.
     */
    private void weakenPush() {
        Vec3 motion = getDeltaMovement();

        if (this.ownMotion != null && motion != this.ownMotion)
            setDeltaMovement(this.ownMotion.lerp(motion, PUSH_SHARE));
    }

    /**
     * Computes the horizontal motion the gunner gives a rolling weapon this tick from their forward and back keys,
     * which the server already knows: vanilla clients send them every tick while riding
     * ({@code ServerboundPlayerInputPacket}), clamped to -1..1 by the server. The weapon rolls only along the direction
     * it faces, at the speed of the settings ({@link RollingConfig#getRollSpeed()}, cached on the weapon), like a
     * real gun carriage; to go elsewhere the gunner
     * turns it first. The left and right keys do nothing. The server moves the weapon and clients receive its
     * position, so a client cannot move it on its own.
     *
     * @param gunner the entity riding the weapon, may be null
     * @return motion in blocks per tick, or {@link Vec3#ZERO} (the same instance) when the weapon does not roll now,
     *         also when {@link #canRoll} forbids the motion
     */
    private Vec3 getRollMotion(@Nullable Entity gunner) {
        float speed = this.rollSpeed;

        if (speed <= 0.0F || !(gunner instanceof Player player))
            return Vec3.ZERO;

        float input = player.zza;

        if (Math.abs(input) < ROLL_INPUT_DEADZONE)
            return Vec3.ZERO;

        Vec3 motion = Vec3.directionFromRotation(0.0F, getYRot() + getTurretYaw()).scale(Math.signum(input) * speed);

        return canRoll(motion) ? motion : Vec3.ZERO;
    }

    /**
     * Checks whether the gunner may roll the weapon by a motion this tick, before the collision with blocks and
     * entities, which still applies. Called on the server on every tick the gunner holds a movement key, so it must be
     * cheap.
     *
     * @param motion horizontal motion of this tick, in blocks
     * @return {@code true} unless a subclass stops a part of the model outside its hitbox from rolling into blocks
     */
    protected boolean canRoll(Vec3 motion) {
        return true;
    }

    /**
     * Tells whether something still holds a resting weapon up: a block, an entity collision box or a hitbox of a
     * shaped entity in the layer one gravity step deep under its box. Much cheaper than the full movement, which
     * walks every block of the box several times.
     *
     * @return whether the weapon would not fall this tick
     */
    private boolean isSupported() {
        AABB box = getBoundingBox();
        AABB below = new AABB(box.minX, box.minY - GRAVITY, box.minZ, box.maxX, box.minY, box.maxZ);

        if (level().getBlockCollisions(this, below).iterator().hasNext())
            return true;

        List<VoxelShape> shapes = ShapedEntities.withCollisions(level(), this, below, level().getEntityCollisions(this, below));

        if (shapes.isEmpty())
            return false;

        VoxelShape layer = Shapes.create(below);

        for (int i = 0; i < shapes.size(); i++) {
            if (Shapes.joinIsNotEmpty(shapes.get(i), layer, BooleanOp.AND))
                return true;
        }

        return false;
    }

    /**
     * Refreshes the fluids the weapon touches, and is pushed by them, every {@link #MOVING_FLUID_INTERVAL} ticks while
     * its box changed since the last check (the weapon moves) and every {@link #REST_FULL_PHYSICS_INTERVAL} ticks
     * while it stands still: a moving weapon enters or leaves a fluid at most half a second late, and a weapon
     * standing still touches the same blocks, so only a fluid flowing in or away can change the result, and that is
     * seen within a second. Between checks the fluid heights of the last check are kept, so being in water or lava
     * stays as it was.
     *
     * @return whether the weapon is in water or lava
     */
    @Override
    protected boolean updateInWaterStateAndDoFluidPushing() {
        AABB box = getBoundingBox();
        int interval = box == this.fluidCheckedBox ? REST_FULL_PHYSICS_INTERVAL : MOVING_FLUID_INTERVAL;

        if ((this.tickCount + getId()) % interval != 0)
            return isInWater() || isInLava();

        this.fluidCheckedBox = box;
        return super.updateInWaterStateAndDoFluidPushing();
    }

    /**
     * Computes the horizontal motion of the recoil this tick and counts the recoil down. The speed falls linearly over
     * {@link SiegeWeaponProperties#recoilTicks()}, so the weapon is pushed back the whole distance taken in
     * {@link #startRecoil} and stops smoothly. The server moves the weapon and
     * clients receive its position like any rolling, so the recoil looks the same for everyone.
     *
     * @return motion in blocks per tick, or {@link Vec3#ZERO} (the same instance) when the weapon is not recoiling
     */
    private Vec3 getRecoilMotion() {
        if (this.recoilTicksLeft <= 0)
            return Vec3.ZERO;

        int ticks = this.properties.recoilTicks();
        double share = 2.0 * this.recoilTicksLeft / (ticks * (ticks + 1.0));

        this.recoilTicksLeft--;
        return this.recoilDirection.scale(share);
    }

    /**
     * Starts the recoil of a shot, see {@link #getRecoilMotion}: the weapon will be pushed back horizontally, opposite
     * to where it is aimed, by {@link #getConfiguredRecoilDistance()} in total. Does nothing when that distance is 0.
     */
    private void startRecoil() {
        double distance = getConfiguredRecoilDistance();

        if (distance <= 0.0)
            return;

        this.recoilDirection = Vec3.directionFromRotation(0.0F, getYRot() + getTurretYaw()).scale(-distance);
        this.recoilTicksLeft = this.properties.recoilTicks();
    }

    /**
     * Lets a rolling weapon climb a step of up to {@link #ROLL_STEP_HEIGHT} as it rolls into it, as a horse does.
     *
     * @return {@link #ROLL_STEP_HEIGHT} for weapons that roll, otherwise 0 like a plain entity
     */
    @Override
    public float maxUpStep() {
        return this.properties.rollSpeed() > 0.0F ? ROLL_STEP_HEIGHT : 0.0F;
    }

    /**
     * Remembers a position received from the server and moves there over the given number of ticks
     * ({@link #tickLerp()}), like a boat, instead of jumping there at once as a plain entity does: a rolling weapon gets
     * a new position every tick, and irregular packet arrival would otherwise make it jerk.
     *
     * @param x        target x
     * @param y        target y
     * @param z        target z
     * @param yRot     target yaw in degrees
     * @param xRot     target pitch in degrees
     * @param steps    number of ticks to reach the target in
     * @param teleport whether the packet is a teleport, unused
     */
    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps, boolean teleport) {
        this.lerpX = x;
        this.lerpY = y;
        this.lerpZ = z;
        this.lerpYRot = yRot;
        this.lerpXRot = xRot;
        this.lerpSteps = steps;
    }

    /**
     * Makes one client step towards the position received in {@link #lerpTo}.
     */
    private void tickLerp() {
        if (this.lerpSteps <= 0)
            return;

        double fraction = 1.0 / this.lerpSteps;

        setPos(Mth.lerp(fraction, getX(), this.lerpX), Mth.lerp(fraction, getY(), this.lerpY),
                Mth.lerp(fraction, getZ(), this.lerpZ));
        setRot((float) (getYRot() + fraction * Mth.wrapDegrees(this.lerpYRot - getYRot())),
                (float) Mth.lerp(fraction, getXRot(), this.lerpXRot));
        this.lerpSteps--;
    }

    /**
     * Turns the wheels of a weapon with a {@link SiegeWeaponProperties#wheelRadius()} by the distance it moved this tick
     * along the direction it faces, so they roll without slipping. Both sides count it the same way: clients from the
     * positions they already receive, so it costs no packets, and the server only to hand the angle to a client that
     * starts tracking the weapon ({@link #syncWheelAngle()}). Such a client starts from that angle on its first tick,
     * so its wheels match everyone else's. The angle is kept within one turn in both directions, shifting the previous
     * angle with it so the interpolation does not jump. A weapon that did not move skips the work.
     */
    private void tickWheels() {
        double radius = this.properties.wheelRadius();

        if (radius <= 0.0)
            return;

        if (level().isClientSide && !this.clientWheelsStarted) {
            this.wheelAngle = this.entityData.get(DATA_WHEEL_ANGLE);
            this.clientWheelsStarted = true;
        }

        this.wheelAngleO = this.wheelAngle;

        if (getX() == this.xo && getZ() == this.zo)
            return;

        Vec3 forward = Vec3.directionFromRotation(0.0F, getYRot() + getTurretYaw());
        double distance = (getX() - this.xo) * forward.x + (getZ() - this.zo) * forward.z;

        this.wheelAngle += (float) (distance / radius);

        if (Math.abs(this.wheelAngle) > Mth.TWO_PI) {
            float shift = Math.copySign(Mth.TWO_PI, this.wheelAngle);

            this.wheelAngle -= shift;
            this.wheelAngleO -= shift;
        }
    }

    /**
     * Plays the rolling sound of a weapon with a {@link SiegeWeaponProperties#wheelRadius()} for this client only, from
     * the positions it already receives, so it costs no packets: while the weapon moves on the ground, the low sound
     * of a boat's paddles on land, wood rubbing and scraping over the ground, every {@link #WHEEL_SOUND_INTERVAL} ticks at the same volume
     * and pitch, whatever the weapon, its speed or the ground. It sounds from the gunner seat ({@link #getSeatOffset}),
     * so the gunner hears it equally loud on every weapon, however far the seat is from the weapon's position. The
     * first sound comes as soon as it starts moving; a stop shorter than the interval does not bring the next one
     * forward.
     */
    private void tickWheelSound() {
        if (this.properties.wheelRadius() <= 0.0)
            return;

        if (this.wheelSoundTicks < WHEEL_SOUND_INTERVAL)
            this.wheelSoundTicks++;

        if (this.wheelSoundTicks < WHEEL_SOUND_INTERVAL || !onGround() || getX() == this.xo && getZ() == this.zo)
            return;

        Vec3 seat = position().add(getSeatOffset(getYRot() + getTurretYaw()));

        this.wheelSoundTicks = 0;
        level().playLocalSound(seat.x, seat.y, seat.z, SoundEvents.BOAT_PADDLE_LAND, SoundSource.NEUTRAL, WHEEL_SOUND_VOLUME,
                WHEEL_SOUND_PITCH, false);
    }

    /**
     * Publishes the server's wheel angle for a client that starts tracking the weapon, see {@link #tickWheels()}.
     * Clients that already track it keep counting their own angle and ignore the value, so it is set only from
     * {@link #getAddEntityPacket} and sent only when it changed since the last time.
     */
    private void syncWheelAngle() {
        if (this.properties.wheelRadius() > 0.0)
            this.entityData.set(DATA_WHEEL_ANGLE, this.wheelAngle);
    }

    /**
     * Returns how far the wheels have turned, as counted by this client (see {@link #tickWheels()}).
     * Only meaningful on clients.
     *
     * @param partialTick fraction of the current tick, so the wheels turn smoothly between ticks
     * @return wheel angle in radians, growing while the weapon rolls forward
     */
    public float getWheelAngle(float partialTick) {
        return Mth.lerp(partialTick, this.wheelAngleO, this.wheelAngle);
    }

    /**
     * Client side reload progress and drawing sounds, derived from the synced state so the server sends no packets for
     * them. The reload is counted in ticks from the moment drawing starts (see {@link #getReloadProgress}).
     * If the weapon has {@link #getReloadSounds()}, their repeated sound plays every {@link ReloadSounds#interval()}
     * ticks while drawing, the finishing sound {@link #DRAW_END_SOUND_TICKS} ticks before the end and the closing
     * sound when the state switches from drawing to drawn. Drawing seen from its middle (the weapon came into view)
     * continues from the ticks the server has already drawn ({@link #syncDrawTicks()}), so it looks and sounds the same
     * as for everyone else; only the network delay may shift it. While drawing is paused (see
     * {@link #isDrawingPaused()}) the counter stands still at the ticks the server published, so drawing in many short
     * goes never drifts apart between clients, and no sound plays. When the client sees drawing start it
     * releases the held last frame of the previous shot, so the state-driven reload animation takes over (see
     * {@link #showsFireAnimation()}); derived from the synced state, this needs no packet from the server.
     */
    private void tickClientState() {
        byte state = getState();

        if (state == STATE_RELOADING && this.lastClientState == STATE_RELOADING && isDrawingPaused()) {
            int drawn = this.entityData.get(DATA_DRAW_TICKS);

            if (drawn > 0)
                this.clientReloadTicks = drawn;

            return;
        }

        if (state == STATE_RELOADING && this.lastClientState != STATE_RELOADING)
            this.clientShowsFire = false;

        if (state == STATE_RELOADING)
            this.clientReloadTicks = this.lastClientState == STATE_RELOADING ? this.clientReloadTicks + 1 : this.entityData.get(DATA_DRAW_TICKS);

        ReloadSounds sounds = getReloadSounds();

        if (sounds != null)
            playDrawSounds(state, sounds);

        this.lastClientState = state;
    }

    /**
     * Plays the drawing sounds for the current client state, see {@link #tickClientState()}.
     *
     * @param state  current synced state; the previous one is still in {@code lastClientState}
     * @param sounds sounds of this weapon's reload
     */
    private void playDrawSounds(byte state, ReloadSounds sounds) {
        if (state == STATE_RELOADING) {
            int endSoundTick = getReloadTicks() - DRAW_END_SOUND_TICKS;
            int interval = sounds.interval();

            if (this.clientReloadTicks == endSoundTick)
                playLocalSound(sounds.finish(), sounds.finishPitch());
            else if (this.clientReloadTicks % interval == 0 && this.clientReloadTicks + interval <= endSoundTick)
                playLocalSound(sounds.repeat(), sounds.repeatPitch());
        } else if (state == STATE_LOADED && this.lastClientState == STATE_RELOADING) {
            playLocalSound(sounds.closing(), sounds.closingPitch());
        }
    }

    /**
     * Returns how far the reload has come, as counted by this client (see {@link #tickClientState()} and
     * {@link #getClientDrawTicks()}). Only meaningful on clients.
     *
     * @param partialTick fraction of the current tick, so the progress moves smoothly between ticks
     * @return 1 when drawn, the drawn fraction from 0 to 1 while reloading, 0 when unloaded or firing
     */
    public float getReloadProgress(float partialTick) {
        return switch (getState()) {
            case STATE_LOADED -> 1.0F;
            case STATE_RELOADING -> {
                float ticks = getClientDrawTicks() + (isDrawingPaused() ? 0.0F : partialTick);

                yield Mth.clamp(ticks / getReloadTicks(), 0.0F, 1.0F);
            }
            default -> 0.0F;
        };
    }

    /**
     * Returns the ticks drawn as this client counts them while the weapon is drawing. The synced state arrives between
     * client ticks, so until this client has ticked the weapon in the drawing state its own count still holds the end
     * of the previous reload; the synced ticks are used then, so the reload ring and the animation do not show the
     * weapon drawn for a frame before drawing starts.
     *
     * @return ticks drawn by this client, or the server's synced count before the client's first tick of drawing
     */
    private int getClientDrawTicks() {
        return this.lastClientState == STATE_RELOADING ? this.clientReloadTicks : this.entityData.get(DATA_DRAW_TICKS);
    }

    /**
     * Returns the time of the reload animation at the frame being rendered: the ticks drawn as counted by this client
     * (see {@link #tickClientState()}), the same count as the reload ring, plus the fraction of the current tick unless
     * drawing is paused. Before this client has ticked the weapon in the drawing state the synced ticks are used, so
     * the animation of a weapon that has just come into view starts where the server's drawing is. Being derived from
     * the tick counter, the animation stays right even after frames in which the weapon was not drawn. Only meaningful
     * on clients.
     *
     * @param partialTick fraction of the current tick
     * @return ticks drawn at this frame while the weapon is drawing, otherwise -1
     */
    public double getReloadAnimationTicks(float partialTick) {
        if (getState() != STATE_RELOADING)
            return -1.0;

        int ticks = getClientDrawTicks();

        if (isDrawingPaused())
            return ticks;

        return ticks + Mth.clamp(partialTick, 0.0F, 1.0F);
    }

    /**
     * Tells whether this client shows the fire animation: from the fire event of a shot ({@link #tryFire}) until the
     * client sees drawing start again ({@link #tickClientState()}), the fire animation plays and then holds its last
     * frame, the released pose. Otherwise, once it ends, the animation would fall back to the synced state: a client
     * that has not yet learned the weapon is unloaded would show the drawn pose again. Only meaningful on clients.
     *
     * @return whether the fire animation is shown instead of the state-driven reload animation
     */
    public boolean showsFireAnimation() {
        return this.clientShowsFire;
    }

    /**
     * Returns how many shots this client has seen the fire event of, so a renderer can start the fire animation once
     * per shot. Only meaningful on clients.
     *
     * @return number of fire events received
     */
    public int getClientShots() {
        return this.clientShots;
    }

    /**
     * Plays a reload sound at the weapon position for this client only.
     *
     * @param sound sound to play, or null to play nothing
     * @param pitch pitch of the sound
     */
    private void playLocalSound(@Nullable SoundEvent sound, float pitch) {
        if (sound != null)
            level().playLocalSound(getX(), getY(), getZ(), sound, SoundSource.PLAYERS, DRAW_SOUND_VOLUME, pitch, false);
    }

    /**
     * Returns the crack stage synced to clients.
     * Only the stage is synced, not the exact progress, so breaking sends at most {@link #BREAK_STAGES} updates.
     *
     * @return the crack stage to draw, 0 to {@link #BREAK_STAGES} - 1, or -1 when nobody is breaking the weapon
     */
    public int getBreakStage() {
        return this.entityData.get(DATA_BREAK_STAGE);
    }

    /**
     * Syncs the crack stage matching a breaking progress.
     *
     * @param progress breaking progress from 0 to 1, or a negative value when nobody is breaking the weapon
     */
    private void setBreakStage(float progress) {
        this.entityData.set(DATA_BREAK_STAGE, (byte) (progress < 0.0F ? -1 : Math.min((int) (progress * BREAK_STAGES), BREAK_STAGES - 1)));
    }

    /**
     * Returns the block the weapon behaves like when broken by hand.
     *
     * @return the block whose tool rules and particles the weapon uses when broken by hand (axes are the effective tool)
     */
    protected BlockState getBreakingReferenceState() {
        return Blocks.OAK_PLANKS.defaultBlockState();
    }

    /**
     * Starts breaking the weapon like a block while the player holds the attack key. As with vanilla blocks, every
     * player has their own progress: several players break the weapon independently and the first one to finish
     * breaks it. Called on the server from the client's breaking packets, so the game mode and reach are checked
     * right away.
     *
     * @param player player holding the attack key on the weapon
     */
    public void startBreaking(Player player) {
        if (level().isClientSide || isDying() || player.isCreative() || findBreaker(player) != null || !canKeepBreaking(player))
            return;

        this.breakers.add(new Breaker(player));
    }

    /**
     * Stops the player's breaking and drops their progress, like releasing the attack key on a block.
     * The progress of other players breaking the weapon is kept; when nobody is left breaking, the cracks disappear.
     *
     * @param player player who released the attack key; ignored unless they are breaking the weapon
     */
    public void stopBreaking(Player player) {
        Breaker breaker = findBreaker(player);

        if (breaker == null)
            return;

        this.breakers.remove(breaker);

        if (this.breakers.isEmpty())
            setBreakStage(-1.0F);
    }

    /**
     * Finds the breaking state of a player.
     *
     * @param player player to look for
     * @return the player's breaking state, or {@code null} when they are not breaking the weapon
     */
    @Nullable
    private Breaker findBreaker(Player player) {
        for (Breaker breaker : this.breakers) {
            if (breaker.player == player)
                return breaker;
        }

        return null;
    }

    /**
     * Checks whether a player may go on breaking the weapon: breakable by the settings ({@link SiegeWeaponConfig#breakable}), the player alive, in the weapon's level, allowed to build (not in
     * adventure or spectator mode), not riding it and within reach.
     *
     * @param player player breaking the weapon
     * @return whether the player's breaking continues
     */
    private boolean canKeepBreaking(Player player) {
        return this.breakable && player.isAlive() && !player.isRemoved() && player.level() == level() && !player.isSpectator() && player.mayBuild()
                && player.getVehicle() != this && PlayerReach.canReachEntity(player, this, BREAK_REACH_MARGIN);
    }

    /**
     * Drops the progress of every player breaking the weapon.
     */
    private void resetBreaking() {
        this.breakers.clear();
        setBreakStage(-1.0F);
    }

    /**
     * Advances every player's breaking at the speed a block of the cached {@link SiegeWeaponConfig#breakHardness}, or of
     * {@link SiegeWeaponConfig#occupiedBreakHardness} while anyone rides the weapon, would break with that
     * player's tool, effects and enchantments (the same formula as vanilla blocks; hardness 0 breaks it at once). A player's breaking is cancelled
     * when they leave reach, mount the weapon or may no longer build. The cracks show the largest progress, like
     * vanilla blocks broken by several players. The hit sounds and wood particles are not sent from here: every client
     * plays them from the synced crack stage, see {@link #tickClientBreaking()}. When any progress completes the weapon
     * drops as an item together with its loaded ammo.
     */
    private void tickBreaking() {
        if (this.breakers.isEmpty())
            return;

        for (int i = this.breakers.size() - 1; i >= 0; i--) {
            if (!canKeepBreaking(this.breakers.get(i).player))
                this.breakers.remove(i);
        }

        if (this.breakers.isEmpty()) {
            setBreakStage(-1.0F);
            return;
        }

        BlockState reference = getBreakingReferenceState();
        float hardness = isVehicle() ? this.occupiedBreakHardness : this.breakHardness;
        float maxProgress = 0.0F;

        for (int i = 0; i < this.breakers.size(); i++) {
            Breaker breaker = this.breakers.get(i);
            Player player = breaker.player;

            breaker.progress += hardness == 0.0F ? 1.0F : player.getDestroySpeed(reference) / hardness
                    / (player.hasCorrectToolForDrops(reference) ? CORRECT_TOOL_BREAK_DIVISOR : WRONG_TOOL_BREAK_DIVISOR);
            maxProgress = Math.max(maxProgress, breaker.progress);
        }

        if (maxProgress >= 1.0F) {
            this.breakers.clear();
            destroy(true);
            return;
        }

        setBreakStage(maxProgress);
    }

    /**
     * Plays the hit sound and wood particles of breaking by hand on this client every {@link #BREAK_EFFECT_INTERVAL}
     * ticks while the synced crack stage shows that someone is breaking the weapon, the same for every player who sees
     * it, without any packet from the server. The particle option is created once per weapon and reused.
     */
    private void tickClientBreaking() {
        if (getBreakStage() < 0 || this.tickCount % BREAK_EFFECT_INTERVAL != 0)
            return;

        if (this.breakParticle == null)
            this.breakParticle = new BlockParticleOption(ParticleTypes.BLOCK, getBreakingReferenceState());

        double spreadSideways = getBbWidth() * BREAK_PARTICLE_SPREAD;
        double spreadUp = getBbHeight() * BREAK_PARTICLE_SPREAD;
        double centerY = getY() + getBbHeight() / 2;

        level().playLocalSound(getX(), getY(), getZ(), SoundEvents.WOOD_HIT, SoundSource.BLOCKS, BREAK_SOUND_VOLUME, BREAK_SOUND_PITCH,
                false);

        for (int i = 0; i < BREAK_PARTICLES; i++) {
            level().addParticle(this.breakParticle, getX() + this.random.nextGaussian() * spreadSideways,
                    centerY + this.random.nextGaussian() * spreadUp, getZ() + this.random.nextGaussian() * spreadSideways,
                    0.0, 0.0, 0.0);
        }
    }

    /**
     * Starts drawing (reloading) the empty weapon. The ammo is put on it only when drawing ends. Clients release the held
     * last frame of the previous shot themselves when they see drawing start, see {@link #tickClientState()}.
     * Called on the server when the gunner presses the reload key. Pressed while the weapon is still firing (its fire
     * animation playing), the reload is remembered and starts when firing ends, if the same player is still the gunner.
     * An unarmed weapon ({@link SiegeWeaponProperties#armed()} false) never draws.
     *
     * @param gunner player who pressed the reload key; must be in the gunner seat
     * @return whether drawing started
     */
    public boolean tryReload(Player gunner) {
        if (level().isClientSide || getGunner() != gunner || !this.properties.armed())
            return false;

        if (getState() == STATE_FIRING) {
            this.queuedReloader = gunner;
            return false;
        }

        if (getState() != STATE_UNLOADED)
            return false;

        setState(STATE_RELOADING);

        return true;
    }

    /**
     * Tells whether a player can reload, fire or adjust the weapon now: its gunner, or anyone who may do so from outside
     * ({@link #canOperateFromOutside}).
     *
     * @param player the player
     * @return whether the player operates the weapon
     */
    public boolean canOperate(Player player) {
        return getGunner() == player || canOperateFromOutside(player);
    }

    /**
     * Tells whether a player can reload, fire or adjust the weapon without sitting at it: nobody is in the gunner seat,
     * the weapon is not dying and the player is alive, in reach, rides no siege weapon and has free hands. Turning and
     * rolling the weapon needs the gunner seat. The same on both sides; the client also checks that the player aims at
     * the weapon.
     *
     * @param player the player
     * @return whether the player may operate the weapon from outside
     */
    public boolean canOperateFromOutside(Player player) {
        return getGunner() == null && !isDying() && player.isAlive() && !player.isRemoved() && !player.isSpectator()
                && player.level() == level() && !(player.getVehicle() instanceof SiegeWeaponEntity) && !LockedPassengers.isLocked(player)
                && !BoundHands.isBound(player) && PlayerReach.canReachEntity(player, this, OPERATE_REACH_MARGIN);
    }

    /**
     * Tells whether other mods, such as those that protect claimed land, let a player use the weapon from outside. They see
     * the click that mounts or loads a weapon, but not the keys, so they are asked as if the player clicked it. Asked only
     * when a key would do something; the answer is kept for {@value #PERMISSION_TICKS} ticks, so spammed packets do not
     * repeat the question. The gunner was asked when mounting. Called on the server.
     *
     * @param player player who may operate the weapon ({@link #canOperate})
     * @return whether no mod refuses it
     */
    protected boolean isPermitted(Player player) {
        if (getGunner() == player || !(player instanceof ServerPlayer operator))
            return true;

        if (this.permissionPlayer != player.getId() || this.tickCount - this.permissionTick >= PERMISSION_TICKS) {
            this.permissionPlayer = player.getId();
            this.permissionTick = this.tickCount;
            this.permitted = ObsidiaPlatform.INSTANCE.mayUseEntity(operator, this);
        }

        return this.permitted;
    }

    /**
     * Starts or goes on drawing the weapon for a player who stands next to it and holds the reload key aiming at it. It
     * continues from where drawing stopped before, whoever drew. Called on the server when the key is pressed and now
     * and then while it is held, so drawing also starts once a shot has ended or another player has stopped.
     *
     * @param player player holding the key; ignored unless {@link #canOperateFromOutside} and {@link #isPermitted}
     */
    public void startOutsideReload(Player player) {
        if (level().isClientSide || this.outsideReloader != null || !this.properties.armed() || !canOperateFromOutside(player))
            return;

        if (getState() != STATE_UNLOADED && getState() != STATE_RELOADING || !isPermitted(player))
            return;

        if (getState() == STATE_UNLOADED)
            setState(STATE_RELOADING);

        setOutsideReloader(player);
    }

    /**
     * Pauses drawing when the player drawing the weapon from outside releases the key or looks away.
     *
     * @param player player who stopped; ignored unless they draw the weapon
     */
    public void stopOutsideReload(Player player) {
        if (this.outsideReloader == player)
            setOutsideReloader(null);
    }

    /**
     * Remembers who draws the weapon from outside and publishes whether anyone does, and the ticks drawn when drawing
     * stops, so every client pauses at the same point.
     *
     * @param player the player, or null when nobody draws it from outside any more
     */
    private void setOutsideReloader(@Nullable Player player) {
        this.outsideReloader = player;
        this.entityData.set(DATA_OUTSIDE_RELOAD, player != null);

        if (player == null && getState() == STATE_RELOADING)
            syncDrawTicks();
    }

    /**
     * Ends the drawing from outside once the weapon is drawn, somebody sits at it or the player may no longer operate
     * it. Costs one comparison while nobody draws the weapon from outside.
     */
    private void tickOutsideReload() {
        if (this.outsideReloader != null && (getState() != STATE_RELOADING || !canOperateFromOutside(this.outsideReloader)))
            setOutsideReloader(null);
    }

    /**
     * Remembers which ammo bar cell the gunner selected. On a drawn weapon the ammo is swapped on the next tick, without
     * the reload animation: the current ammo goes back to the inventory and one item from the new cell takes its place
     * (an empty cell leaves the weapon drawn but empty). Deferring to the tick coalesces a burst of selection packets
     * into a single swap.
     * <p>
     * The first selection after taking the gunner seat only syncs the cell, so a new gunner does not swap the ammo left
     * by the previous one. Called on the server when the gunner changes the selection and right after taking the
     * gunner seat.
     *
     * @param gunner player who selected the cell; must be in the gunner seat
     * @param cell   ammo bar cell, 0 to {@link #AMMO_BAR_SIZE} - 1
     */
    public void selectAmmoCell(Player gunner, int cell) {
        if (level().isClientSide || getGunner() != gunner || cell < 0 || cell >= AMMO_BAR_SIZE)
            return;

        boolean firstSync = this.selectedCell < 0;

        this.selectedCell = cell;

        if (!firstSync && isLoaded() && loadsAmmoWhenDrawn() && getChargeCapacity() == 1)
            this.ammoSwapPending = true;
    }

    /**
     * Swaps the ammo on a drawn weapon for one item from the selected cell, unless it is already the same ammo or a
     * passenger sits in the ammo seat.
     *
     * @param gunner gunner whose inventory takes back the old ammo and provides the new one
     */
    private void swapToSelectedAmmo(Player gunner) {
        if (!isLoaded() || getAmmoSeatPassenger() != null)
            return;

        ItemStack wanted = getSelectedAmmoStack(gunner);

        if (!wanted.isEmpty() && ItemStack.isSameItemSameTags(wanted, getLoadedAmmo()))
            return;

        returnLoadedAmmo(gunner);
        placeSelectedAmmo(gunner);
    }

    /**
     * Resolves the selected ammo bar cell to the gunner's inventory stack.
     *
     * @param gunner gunner whose inventory is searched
     * @return the inventory stack in the gunner's selected ammo bar cell, or an empty stack
     */
    protected ItemStack getSelectedAmmoStack(Player gunner) {
        if (this.selectedCell < 0)
            return ItemStack.EMPTY;

        List<ItemStack> items = gunner.getInventory().items;
        int found = 0;

        for (int slot = 0; slot < items.size(); slot++) {
            ItemStack stack = items.get(slot);

            if (isAmmo(stack) && found++ == this.selectedCell)
                return stack;
        }

        return ItemStack.EMPTY;
    }

    /**
     * Takes one item from the selected ammo bar cell and puts it on the weapon. Creative players do not spend ammo.
     *
     * @param gunner gunner whose inventory provides the ammo
     */
    private void placeSelectedAmmo(Player gunner) {
        ItemStack stack = getSelectedAmmoStack(gunner);

        if (stack.isEmpty())
            return;

        setLoadedAmmo(stack.copyWithCount(1));

        if (!gunner.getAbilities().instabuild)
            stack.shrink(1);

        playAmmoSound(SoundEvents.CHISELED_BOOKSHELF_INSERT);
    }

    /**
     * Plays the sound of ammo put on or taken from the weapon to everyone near, at most once per
     * {@link #SWAP_SOUND_COOLDOWN} ticks, so fast swapping or clicking cannot spam nearby players.
     *
     * @param sound the sound
     */
    private void playAmmoSound(SoundEvent sound) {
        if (this.tickCount - this.lastSwapSoundTick < SWAP_SOUND_COOLDOWN)
            return;

        this.lastSwapSoundTick = this.tickCount;
        level().playSound(null, getX(), getY(), getZ(), sound, SoundSource.PLAYERS, AMMO_PLACE_SOUND_VOLUME, AMMO_PLACE_SOUND_PITCH);
    }

    /**
     * Puts whatever the next shot still lacks on the weapon: one item from the selected ammo bar cell if no ammo lies on
     * it and nobody sits in the ammo seat, and one {@link #getPropellant() propellant} from the inventory if the weapon needs one and holds none. Each is
     * taken on its own, so a missing ball does not stop the powder from being loaded and the other way round.
     *
     * @param gunner gunner whose inventory provides the ammo and the propellant
     */
    protected void loadMissing(Player gunner) {
        if (getLoadedAmmo().isEmpty() && getAmmoSeatPassenger() == null)
            placeSelectedAmmo(gunner);

        if (isPropellantLoaded())
            return;

        ItemStack propellant = findPropellant(gunner.getInventory());

        if (propellant.isEmpty())
            return;

        setLoadedPropellant(1);

        if (!gunner.getAbilities().instabuild)
            propellant.shrink(1);
    }

    /**
     * Takes what a shot still lacks from the inventory of the player who fires, see {@link #loadMissing}. Only the
     * gunner's inventory is used; a player firing from outside loads the weapon by hand ({@link #loadFrom}).
     *
     * @param player player who pressed the fire key
     */
    protected void loadForShot(Player player) {
        if (getGunner() == player)
            loadMissing(player);
    }

    /**
     * Tells how many items of a stack a right click puts into the weapon at most. Told from synced state, so a client
     * answers the same as the server.
     *
     * @param stack the clicking item
     * @return free places for it: ammo and propellant go only into a drawn weapon, ammo only next to the same ammo and
     *         not while somebody sits in the ammo seat; 0 for any other item
     */
    public int getLoadRoom(ItemStack stack) {
        if (stack.isEmpty() || !isLoaded() || isDying())
            return 0;

        if (isAmmo(stack)) {
            ItemStack loaded = getLoadedAmmo();

            if (getAmmoSeatPassenger() != null || !loaded.isEmpty() && !ItemStack.isSameItemSameTags(loaded, stack))
                return 0;

            return Math.max(0, getChargeCapacity() - loaded.getCount());
        }

        Item propellant = getPropellant();

        return propellant != null && stack.is(propellant) ? Math.max(0, getChargeCapacity() - getLoadedPropellantCount()) : 0;
    }

    /**
     * Finds the hand whose item a right click puts into the weapon, the main hand first. A player leading a prisoner
     * loads a weapon with a passenger seat only from the main hand, since any other click seats the prisoner.
     *
     * @param player the player
     * @return the hand, or null when neither item can be loaded now
     */
    @Nullable
    private InteractionHand getLoadingHand(Player player) {
        if (getLoadRoom(player.getMainHandItem()) > 0)
            return InteractionHand.MAIN_HAND;

        boolean seatsPrisoner = player.isVehicle() && hasPassengerSeat() && !player.isSecondaryUseActive();

        return !seatsPrisoner && getLoadRoom(player.getOffhandItem()) > 0 ? InteractionHand.OFF_HAND : null;
    }

    /**
     * Tells whether a right click takes the ammo and the propellant out of the weapon: the player sneaks with an empty
     * main hand, something lies in the weapon, it is not firing and nobody sits at it. The same on both sides.
     *
     * @param player the player
     * @return whether the click unloads the weapon
     */
    public boolean canUnload(Player player) {
        return player.isSecondaryUseActive() && player.getMainHandItem().isEmpty() && getGunner() == null && !isDying()
                && !(player.getVehicle() instanceof SiegeWeaponEntity) && getState() != STATE_FIRING
                && (!getLoadedAmmo().isEmpty() || getLoadedPropellantCount() > 0);
    }

    /**
     * Tells whether a right click puts an item of the player's hands into the weapon. The same on both sides.
     *
     * @param player the player
     * @return whether the click loads the weapon; not for a player who rides a siege weapon or repairs this one with a
     *         hammer
     */
    public boolean canLoad(Player player) {
        return !(player.getVehicle() instanceof SiegeWeaponEntity)
                && !(player.getMainHandItem().getItem() instanceof RepairHammerItem && RepairHammerItem.needsRepair(this, player))
                && getLoadingHand(player) != null;
    }

    /**
     * Puts as many items of a stack into the weapon as fit ({@link #getLoadRoom}), heard by everyone near. Creative
     * players fill it without spending anything. Called on the server.
     *
     * @param player player who loads the weapon
     * @param stack  ammo or propellant in the player's hand
     */
    private void loadFrom(Player player, ItemStack stack) {
        boolean creative = player.getAbilities().instabuild;
        int room = getLoadRoom(stack);
        int count = creative ? room : Math.min(room, stack.getCount());

        if (isAmmo(stack))
            setLoadedAmmo(stack.copyWithCount(getLoadedAmmo().getCount() + count));
        else
            setLoadedPropellant(getLoadedPropellantCount() + count);

        if (!creative)
            stack.shrink(count);

        playAmmoSound(SoundEvents.CHISELED_BOOKSHELF_INSERT);
    }

    /**
     * Gives the ammo and the propellant in the weapon to a player, heard by everyone near. The weapon stays drawn.
     * Creative players get nothing, as in {@link #returnLoadedAmmo}. Called on the server.
     *
     * @param player player who unloads the weapon
     */
    private void unload(Player player) {
        Item propellant = getPropellant();
        int count = getLoadedPropellantCount();

        returnLoadedAmmo(player);
        setLoadedPropellant(0);

        if (propellant != null && count > 0)
            giveBack(player, new ItemStack(propellant, count));

        playAmmoSound(SoundEvents.CHISELED_BOOKSHELF_PICKUP);
    }

    /**
     * Finds the first {@link #getPropellant() propellant} stack, in inventory order (hotbar first), the offhand last.
     *
     * @param inventory inventory to search
     * @return the inventory stack to take the propellant from, or an empty stack (also for a weapon without one)
     */
    protected ItemStack findPropellant(Inventory inventory) {
        Item propellant = getPropellant();

        if (propellant == null)
            return ItemStack.EMPTY;

        for (ItemStack stack : inventory.items) {
            if (stack.is(propellant))
                return stack;
        }

        for (ItemStack stack : inventory.offhand) {
            if (stack.is(propellant))
                return stack;
        }

        return ItemStack.EMPTY;
    }

    /**
     * Drops the ammo and the propellant loaded in the weapon and clears both.
     */
    private void dropLoadedItems() {
        if (!getLoadedAmmo().isEmpty())
            spawnAtLocation(getLoadedAmmo().copy());

        Item propellant = getPropellant();
        int propellantCount = getLoadedPropellantCount();

        if (propellantCount > 0 && propellant != null)
            spawnAtLocation(new ItemStack(propellant, propellantCount));

        setLoadedAmmo(ItemStack.EMPTY);
        setLoadedPropellant(0);
    }

    /**
     * Gives the ammo on the weapon back to the gunner (dropped if the inventory is full).
     * Creative players get nothing back, since they did not spend it.
     *
     * @param gunner gunner who receives the ammo
     */
    private void returnLoadedAmmo(Player gunner) {
        ItemStack ammo = getLoadedAmmo();

        if (ammo.isEmpty())
            return;

        setLoadedAmmo(ItemStack.EMPTY);
        giveBack(gunner, ammo.copy());
    }

    /**
     * Puts items taken out of the weapon into a player's inventory and drops what does not fit. Creative players get
     * nothing.
     *
     * @param player player who gets the items
     * @param stack  the items, emptied by this call
     */
    private void giveBack(Player player, ItemStack stack) {
        if (player.getAbilities().instabuild)
            return;

        player.getInventory().add(stack);

        if (!stack.isEmpty())
            player.drop(stack, false);
    }

    /**
     * Seats a mounting player on the server: in the gunner seat when it is free, otherwise in the ammo seat
     * ({@link #canAddPassenger} lets nobody in without a free seat). An entity put there by a player
     * ({@link #seatPassenger}) always gets the ammo seat; so does one that is no player and mounts by itself, as a mob
     * loaded together with the weapon does, unless ammo lies there. Clients receive the seat as synced data.
     * Everyone near hears it, but not for a weapon loaded together with its passengers.
     *
     * @param passenger entity that mounts the weapon
     */
    @Override
    protected void addPassenger(Entity passenger) {
        super.addPassenger(passenger);
        refreshSeatPassengers();

        if (level().isClientSide)
            return;

        if (this.tickCount > 0)
            playSeatSound(passenger, MOUNT_SOUND_PITCH);

        if (this.seatingPlayer != null) {
            takeAmmoSeat(passenger, this.seatingPlayer);
            return;
        }

        if (!(passenger instanceof Player player)) {
            if (isSeatFree(SEAT_AMMO) && getLoadedAmmo().isEmpty())
                this.entityData.set(DATA_AMMO_SEAT_PASSENGER, passenger.getId());

            return;
        }

        if (isSeatFree(SEAT_GUNNER))
            seatGunner(player);
        else
            takeAmmoSeat(player, player);
    }

    /**
     * Puts a mounting player into the gunner seat and tells their client at once, see {@link #sendSeat}.
     *
     * @param player the mounting player
     */
    private void seatGunner(Player player) {
        setGunner(player);

        if (player instanceof ServerPlayer serverPlayer)
            sendSeat(serverPlayer);
    }

    /**
     * Tells a new gunner that they ride the weapon and sit in the gunner seat, ahead of the position and rotation that
     * follow, see {@link EasedSeat#announce}.
     *
     * @param player the new gunner
     */
    private void sendSeat(ServerPlayer player) {
        if (EasedSeat.announce(this, player))
            player.connection.send(new ClientboundSetEntityDataPacket(getId(),
                    List.of(SynchedEntityData.DataValue.create(DATA_GUNNER, player.getId()))));
    }

    /**
     * The view of a new gunner is eased to the gunner seat; the ammo seat does not turn it.
     *
     * @param passenger the passenger
     * @return whether the passenger is the gunner
     */
    @Override
    public boolean easesView(Entity passenger) {
        return getGunner() == passenger;
    }

    /**
     * The passenger seat of a weapon is its ammo seat.
     *
     * @return whether the ammo seat is enabled
     */
    @Override
    public boolean hasPassengerSeat() {
        return isAmmoSeatEnabled();
    }

    /**
     * The ammo seat can be taken only while the weapon is drawn, see {@link #isSeatFree}.
     *
     * @return whether the ammo seat is free
     */
    @Override
    public boolean isPassengerSeatFree() {
        return !isDying() && isSeatFree(SEAT_AMMO);
    }

    /**
     * Tells whether an entity sits in the ammo seat.
     *
     * @param passenger the entity
     * @return whether it is the passenger of the ammo seat
     */
    @Override
    public boolean isInPassengerSeat(Entity passenger) {
        return getSeat(passenger) == SEAT_AMMO;
    }

    /**
     * A click with the repair hammer repairs the weapon, one with ammo or propellant it lacks loads it.
     *
     * @param stack the clicking item
     * @return whether it is a repair hammer or can be loaded now
     */
    @Override
    public boolean isUsedWith(ItemStack stack) {
        return stack.getItem() instanceof RepairHammerItem || getLoadRoom(stack) > 0;
    }

    /**
     * Puts an entity, also one that is no player, into the ammo seat, even while the gunner seat is free.
     *
     * @param passenger the entity
     * @param player    player who puts it there, given the ammo lying on the slot when there is no gunner
     * @return whether it sits there now
     */
    @Override
    public boolean seatPassenger(LivingEntity passenger, Player player) {
        if (level().isClientSide || !isPassengerSeatFree())
            return false;

        this.seatingPlayer = player;

        try {
            return passenger.startRiding(this, true);
        } finally {
            this.seatingPlayer = null;
        }
    }

    /**
     * Plays the sound of getting on or off at the passenger, sent once by the server.
     *
     * @param passenger the passenger
     * @param pitch     pitch of the sound
     */
    private void playSeatSound(Entity passenger, float pitch) {
        level().playSound(null, passenger.getX(), passenger.getY(), passenger.getZ(), SoundEvents.ARMOR_EQUIP_LEATHER, SoundSource.PLAYERS,
                SEAT_SOUND_VOLUME, pitch);
    }

    /**
     * Empties the seat of a passenger who leaves the weapon; a leaving gunner also resets the selection and publishes
     * the final aim, see {@link #setGunner}. Heard by everyone near, but not when the weapon throws them, breaks or is
     * unloaded, nor when they died or left the game.
     *
     * @param passenger entity that leaves the weapon
     */
    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        refreshSeatPassengers();

        if (level().isClientSide)
            return;

        boolean left = passenger instanceof ServerPlayer player && player.hasDisconnected();

        if (!this.launchingPassenger && !left && !isRemoved() && !isDying() && passenger.isAlive())
            playSeatSound(passenger, DISMOUNT_SOUND_PITCH);

        if (this.entityData.get(DATA_GUNNER) == passenger.getId())
            setGunner(null);

        if (this.entityData.get(DATA_AMMO_SEAT_PASSENGER) == passenger.getId())
            this.entityData.set(DATA_AMMO_SEAT_PASSENGER, NO_SEAT);
    }

    /**
     * Starts the fire animation if the weapon is drawn and {@link #prepareShot} allows the shot. The projectile stays
     * on the weapon until the animation releases it ({@link SiegeWeaponProperties#launchTicks()}) and is then launched
     * by {@link #tick()}. The fire animation is triggered only for a weapon that {@link #playsFireAnimation()}. Called
     * on the server when the gunner, or a player aiming at the weapon from outside while nobody sits at it, presses the
     * fire key; only the first attempt in a tick is handled, so spammed fire
     * packets do not repeat the inventory search of {@link #prepareShot}. An unarmed weapon
     * ({@link SiegeWeaponProperties#armed()} false) never fires. An attempt on an undrawn or still drawing weapon only
     * tells the gunner that it is not loaded ({@link #reportNotLoaded}).
     *
     * @param gunner player who pressed the fire key; ignored unless {@link #canOperate} and {@link #isPermitted}
     * @return whether firing started
     */
    public boolean tryFire(Player gunner) {
        if (level().isClientSide || this.lastFireAttemptTick == this.tickCount || !this.properties.armed() || !canOperate(gunner))
            return false;

        this.lastFireAttemptTick = this.tickCount;

        if (!isLoaded()) {
            if (getState() != STATE_FIRING)
                reportNotLoaded(gunner);

            return false;
        }

        if (!isPermitted(gunner) || !prepareShot(gunner))
            return false;

        this.firingGunner = gunner;
        setState(STATE_FIRING);

        if (playsFireAnimation())
            level().broadcastEntityEvent(this, FIRE_EVENT);

        return true;
    }

    /**
     * Makes the ammo ready right before a shot of a drawn weapon. A drawn weapon without ammo first takes it from the
     * selected cell (and a missing propellant from the inventory, see {@link #loadForShot}), so firing between two
     * refill attempts ({@link #AMMO_REFILL_INTERVAL}) still launches it. A passenger in the ammo seat is launched instead
     * of ammo. If there is still neither, firing is a dry shot: the animation plays, the weapon ends up undrawn, the gunner sees what is
     * missing above the hotbar ({@link #reportMissing}) and the dry shot sound plays ({@link #playDryShotSound()}). Weapons that take their ammo at the shot override this to take
     * it and put it on the weapon with {@link #setLoadedAmmo}, or to refuse the shot.
     *
     * @param gunner player who pressed the fire key
     * @return whether the shot goes ahead; always {@code true} here, dry shots included
     */
    protected boolean prepareShot(Player gunner) {
        loadForShot(gunner);

        if (getLoadedAmmo().isEmpty() && getAmmoSeatPassenger() == null) {
            reportMissing(gunner, true, false);
            playDryShotSound();
        }

        return true;
    }

    /**
     * Plays the sound of a dry shot when the gunner fires a weapon without ammo, see {@link #prepareShot}: a high
     * crossbow click sent once by the server.
     */
    protected void playDryShotSound() {
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.CROSSBOW_SHOOT, SoundSource.PLAYERS, DRY_FIRE_SOUND_VOLUME,
                DRY_FIRE_SOUND_PITCH);
    }

    /**
     * Called once instead of a launch when a dry shot of a weapon that uses ammo reaches
     * {@link SiegeWeaponProperties#launchTicks()}: the fire animation releases, but there is neither ammo nor a
     * passenger to launch. Called on the server.
     */
    protected void launchEmpty() {
    }

    /**
     * Tells the gunner what is missing for a shot, in red above the hotbar with a failure click, both only for the
     * gunner and at most once per {@link #MISSING_FEEDBACK_COOLDOWN} ticks. The ammo messages are shared by every
     * weapon: {@code message.obsidia_siege.no_ammo} (no accepted ammo in the inventory at all),
     * {@code message.obsidia_siege.ammo_not_selected} (the selected ammo bar cell is empty) and, for a player firing from
     * outside, {@code message.obsidia_siege.ammo_not_loaded}; the propellant ones belong
     * to the weapon: {@code message.obsidia_siege.<name>.no_propellant} and {@code .missing_both} (an ammo message and
     * the propellant message joined), where {@code <name>} is {@link SiegeWeaponProperties#name()}.
     *
     * @param gunner            gunner who tried to fire
     * @param missingAmmo       whether the selected ammo bar cell holds no ammo
     * @param missingPropellant whether the inventory holds no {@link #getPropellant() propellant}
     */
    protected void reportMissing(Player gunner, boolean missingAmmo, boolean missingPropellant) {
        String shared = "message." + ObsidiaSiege.MOD_ID + ".";
        String prefix = shared + this.properties.name() + ".";
        MutableComponent message = null;

        if (missingAmmo)
            message = Component.translatable(shared + (getGunner() != gunner ? "ammo_not_loaded"
                    : hasAnyAmmo(gunner.getInventory()) ? "ammo_not_selected" : "no_ammo"));

        if (missingPropellant) {
            MutableComponent propellant = Component.translatable(prefix + "no_propellant");

            message = message == null ? propellant : Component.translatable(prefix + "missing_both", message, propellant);
        }

        if (message != null)
            reportFailure(gunner, message);
    }

    /**
     * Tells the gunner that the weapon cannot fire because it is not drawn, in red above the hotbar with a failure click
     * like {@link #reportMissing}. The message is {@code message.obsidia_siege.<name>.not_loaded}, where
     * {@code <name>} is {@link SiegeWeaponProperties#name()}.
     *
     * @param gunner gunner who tried to fire
     */
    protected void reportNotLoaded(Player gunner) {
        reportFailure(gunner, Component.translatable("message." + ObsidiaSiege.MOD_ID + "." + this.properties.name() + ".not_loaded"));
    }

    /**
     * Tells a player that the empty ammo seat cannot be taken because the weapon is not drawn, in red above the hotbar
     * with a failure click like {@link #reportMissing}. The message is
     * {@code message.obsidia_siege.<name>.ammo_seat_not_ready}, where {@code <name>} is
     * {@link SiegeWeaponProperties#name()}. Nothing is reported when the ammo seat is off or taken.
     *
     * @param player player who tried to take the ammo seat
     */
    protected void reportAmmoSeatNotReady(Player player) {
        if (!isAmmoSeatEnabled() || getAmmoSeatPassenger() != null || isLoaded())
            return;

        reportFailure(player, Component.translatable("message." + ObsidiaSiege.MOD_ID + "." + this.properties.name() + ".ammo_seat_not_ready"));
    }

    /**
     * Shows a failure message to one player, in red above the hotbar (action bar) with a failure click, both only for
     * that player and at most once per {@link #MISSING_FEEDBACK_COOLDOWN} ticks.
     *
     * @param player  player to tell
     * @param message message to show
     */
    private void reportFailure(Player player, MutableComponent message) {
        if (this.tickCount - this.lastMissingFeedbackTick < MISSING_FEEDBACK_COOLDOWN)
            return;

        this.lastMissingFeedbackTick = this.tickCount;
        player.displayClientMessage(message.withStyle(ChatFormatting.RED), true);
        player.playNotifySound(SoundEvents.DISPENSER_FAIL, SoundSource.PLAYERS, FAILURE_SOUND_VOLUME, FAILURE_SOUND_PITCH);
    }

    /**
     * Checks whether the inventory holds any ammo this weapon accepts.
     *
     * @param inventory inventory to search
     * @return whether any main inventory stack is ammo
     */
    private boolean hasAnyAmmo(Inventory inventory) {
        for (ItemStack stack : inventory.items) {
            if (isAmmo(stack))
                return true;
        }

        return false;
    }

    /**
     * Launches the loaded ammo from the ammo slot towards the point the weapon is aimed at, see
     * {@link #getLaunchDirection}, or the passenger of the ammo seat ({@link #launchPassenger}), and starts the
     * recoil ({@link #startRecoil}). The weapon stays in the firing state until the fire animation ends.
     */
    private void launchLoadedAmmo() {
        ItemStack ammo = getLoadedAmmo();
        Entity passenger = getAmmoSeatPassenger();

        if (passenger != null || !ammo.isEmpty()) {
            Player gunner = getPresentFiringGunner();
            Vec3 slot = getAmmoSlotPosition();
            Vec3 direction = getLaunchDirection(gunner, slot);

            if (passenger != null) {
                this.launchingPassenger = true;
                launchPassenger(gunner, passenger, slot, direction);
                this.launchingPassenger = false;
            } else {
                launch(gunner, ammo, slot, direction);
            }

            startRecoil();
        }

        this.firingGunner = null;
        this.launchPending = false;
        spendLoadedShot();
    }

    /**
     * Takes the launched shot out of the weapon. Called on the server right after every launch. A weapon loaded with
     * one shot loses its ammo and propellant; a weapon holding several charges (see {@link #getChargeCapacity()})
     * overrides it to spend one of them, and stays drawn after the shot while charges are left.
     */
    protected void spendLoadedShot() {
        setLoadedAmmo(ItemStack.EMPTY);
        setLoadedPropellant(0);
    }

    /**
     * Returns how many shots the weapon holds when fully loaded; the loaded ammo stack counts the shots left, the HUD
     * shows them next to the propellant when it is more than one.
     *
     * @return 1 unless a subclass loads several charges at once
     */
    public int getChargeCapacity() {
        return 1;
    }

    /**
     * Strikes with a weapon without ammo ({@link SiegeWeaponProperties#usesAmmo()} false), once per shot, at
     * {@link SiegeWeaponProperties#launchTicks()} of the firing state, the moment its fire animation hits. Called on the
     * server.
     *
     * @param gunner the player who fired if they are still in this weapon's level, otherwise null
     */
    protected void strike(@Nullable Player gunner) {
    }

    /**
     * Returns the player who fired the current shot if they are still in this weapon's level; a player who left the
     * game or the dimension between the shot and the launch no longer owns it.
     *
     * @return the player who fired, or null when they are gone
     */
    @Nullable
    private Player getPresentFiringGunner() {
        Player gunner = this.firingGunner;

        return gunner != null && !gunner.isRemoved() && gunner.level() == level() ? gunner : null;
    }

    /**
     * Launches the passenger of the ammo seat. Called on the server when the shot leaves, instead of {@link #launch}.
     * Here the passenger only gets off, unless a subclass throws them.
     *
     * @param gunner    the player who fired, may be null if they left the world meanwhile
     * @param passenger the passenger of the ammo seat
     * @param slot      world position of the ammo slot at launch, see {@link #getAmmoSlotPosition()}
     * @param direction normalized launch direction
     */
    protected void launchPassenger(@Nullable Player gunner, Entity passenger, Vec3 slot, Vec3 direction) {
        passenger.stopRiding();
    }

    /**
     * Returns how far the weapon is drawn, as the server counts it, or this client (see {@link #getReloadProgress}).
     *
     * @return 1 when drawn, the drawn fraction from 0 to 1 while reloading, 0 when unloaded or firing
     */
    protected float getDrawProgress() {
        if (level().isClientSide)
            return getReloadProgress(0.0F);

        return switch (getState()) {
            case STATE_LOADED -> 1.0F;
            case STATE_RELOADING -> Mth.clamp((float) this.stateTicks / getReloadTicks(), 0.0F, 1.0F);
            default -> 0.0F;
        };
    }

    /**
     * Computes where the passenger of the ammo seat sits relative to the weapon's position, the point their vehicle
     * attachment (where a sitting player sits) is put on.
     *
     * @return the ammo slot offset, see {@link #getAmmoSlotPosition()}, unless a subclass moves it with an animated part
     */
    protected Vec3 getAmmoSeatOffset() {
        return getAmmoSlotPosition().subtract(position());
    }

    /**
     * Computes the aim direction from the base yaw, turret yaw and body pitch. A throwing weapon
     * ({@link SiegeWeaponProperties#lobAngle()}) is always aimed at its fixed elevation instead of the body pitch.
     *
     * @return normalized direction the weapon is aimed at
     */
    public Vec3 getAimDirection() {
        float pitch = isThrowing() ? -this.properties.lobAngle() : getBodyPitch();

        return Vec3.directionFromRotation(pitch, getYRot() + getTurretYaw());
    }

    /**
     * Tells whether the weapon throws at a fixed elevation with a speed chosen to reach the point under the crosshair
     * instead of aiming with its body pitch, see {@link SiegeWeaponProperties#lobAngle()}.
     *
     * @return whether the properties give a throwing angle
     */
    public boolean isThrowing() {
        return this.properties.lobAngle() > 0.0F;
    }

    /**
     * Finds the point a throwing weapon throws at: the line from the gunner's camera along the view (the weapon's yaw
     * and the body pitch, which follows the view within its limits) is traced once up to
     * {@link #getAimDistance} against blocks and then against pickable entities other than the weapon and the
     * gunner, see {@link #traceCrosshair}. For a weapon turning with a delay this is where the crosshair will be once
     * the weapon has caught up. For a player who fired from outside the line starts where their camera would be at the
     * weapon, so the throw lands where the weapon was left aimed.
     *
     * @param gunner the player who fired, may be null
     * @return the nearest hit or the end of the line, or null without a player
     */
    @Nullable
    protected Vec3 getThrowTarget(@Nullable Player gunner) {
        if (gunner == null)
            return null;

        Vec3 view = Vec3.directionFromRotation(getBodyPitch(), getYRot() + getTurretYaw());

        return traceCrosshair(gunner, view, getAimDistance());
    }

    /**
     * Computes the direction the projectile leaves the ammo slot in, so it converges on the crosshair instead of
     * flying parallel to the view below it. The line from the gunner's camera along the weapon's aim (for a weapon
     * turning with a delay, where the crosshair will be once the weapon has caught up) is traced once, see
     * {@link #traceCrosshair}; the projectile is aimed from the slot straight at the nearest hit, or at the end of the
     * line ({@link #getAimDistance}), without allowing for its fall, like a vanilla arrow: it leaves on the crosshair,
     * never rises above it and sinks below it with distance, a weak gravity keeping that drop small. A shot fired from
     * outside flies the same way, as if the player sat at the weapon. Without a player, or when the point lies less than {@link #MIN_CONVERGENCE_AHEAD} in front of the slot, it leaves
     * along the aim. A throwing weapon
     * ({@link #isThrowing()}) gets the aim too and aims at {@link #getThrowTarget} by itself in
     * {@link #launch}.
     *
     * @param gunner the player who fired, may be null
     * @param slot   world position of the ammo slot the projectile leaves from
     * @return normalized launch direction
     */
    private Vec3 getLaunchDirection(@Nullable Player gunner, Vec3 slot) {
        Vec3 aim = getAimDirection();

        if (gunner == null || isThrowing())
            return aim;

        Vec3 target = traceCrosshair(gunner, aim, getAimDistance());

        if (target.subtract(slot).dot(aim) < MIN_CONVERGENCE_AHEAD)
            return aim;

        return target.subtract(slot).normalize();
    }

    /**
     * Follows a projectile tick by tick, as an arrow flies (each tick it moves by its velocity, which then keeps
     * {@link #AIR_DRAG} of itself and falls by the gravity), and returns its height where it passes the given
     * horizontal distance, between two ticks on the straight line it moves along.
     *
     * @param speed      launch speed in blocks per tick
     * @param horizontal horizontal part of the normalized launch direction
     * @param vertical   vertical part of the normalized launch direction
     * @param distance   horizontal distance from the launch point, in blocks
     * @param gravity    downward acceleration of the projectile per tick
     * @return height above the launch point there, or negative infinity when the projectile falls without reaching it
     */
    protected static double heightOver(float speed, double horizontal, double vertical, double distance, double gravity) {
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
            velocityY = velocityY * AIR_DRAG - gravity;
        }

        return Double.NEGATIVE_INFINITY;
    }

    /**
     * Traces a line from the gunner's camera against blocks and then against pickable entities other than the weapon
     * and its passengers, see {@link #clipEntities}. The line ends before the first chunk that is not loaded
     * ({@link #clipToLoadedChunks}), so a shot never loads or generates chunks. The camera is rebuilt from the seat at
     * the current aim instead of the gunner's position: on the server the gunner is moved around the weapon only after
     * the weapon ticks, so while the gunner turns that position still belongs to the previous yaw.
     *
     * @param gunner    the player who fired, in the gunner seat or outside; only their size matters
     * @param direction normalized direction of the line
     * @param distance  length of the line, in blocks
     * @return the nearest hit, or the end of the line
     */
    private Vec3 traceCrosshair(Player gunner, Vec3 direction, double distance) {
        float seatYaw = getYRot() + getTurretYaw();
        Vec3 camera = position()
                .add(getSeatOffset(seatYaw))
                .subtract(0, vehicleAttachmentY(gunner), 0)
                .add(0, gunner.getEyeHeight(Pose.STANDING), 0)
                .add(getCameraOffset(gunner, seatYaw, getBodyPitch()));
        Vec3 end = clipToLoadedChunks(camera, camera.add(direction.scale(distance)));
        HitResult blockHit = level().clip(new ClipContext(camera, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, gunner));

        if (blockHit.getType() != HitResult.Type.MISS)
            end = blockHit.getLocation();

        return clipEntities(gunner, camera, end);
    }

    /**
     * Shortens a line so that it ends {@link #LOADED_EDGE_MARGIN} before the first chunk along it that is not loaded.
     * Reading a block of such a chunk would load it from disk, or generate it, on the server thread. The chunks are
     * walked as the cells of the line scaled down to chunk size and only looked up, never loaded.
     *
     * @param from start of the line, in a loaded chunk
     * @param to   end of the line
     * @return {@code to} when every chunk along the line is loaded, otherwise the point just before the first one
     *         that is not
     */
    private Vec3 clipToLoadedChunks(Vec3 from, Vec3 to) {
        double minY = Math.min(from.y, to.y) - CHUNK_BOX_HEIGHT_MARGIN;
        double maxY = Math.max(from.y, to.y) + CHUNK_BOX_HEIGHT_MARGIN;
        double scale = 1.0 / SectionPos.SECTION_SIZE;

        return BlockGetter.traverseBlocks(from.scale(scale), to.scale(scale), level().getChunkSource(), (ChunkSource chunks, BlockPos chunk) -> {
            if (chunks.getChunkNow(chunk.getX(), chunk.getZ()) != null)
                return null;

            double x = SectionPos.sectionToBlockCoord(chunk.getX());
            double z = SectionPos.sectionToBlockCoord(chunk.getZ());
            Optional<Vec3> entry = new AABB(x, minY, z, x + SectionPos.SECTION_SIZE, maxY, z + SectionPos.SECTION_SIZE).clip(from, to);

            if (entry.isEmpty())
                return from;

            double ahead = Math.max(0.0, from.distanceTo(entry.get()) - LOADED_EDGE_MARGIN);

            return from.add(to.subtract(from).scale(ahead / from.distanceTo(to)));
        }, chunks -> to);
    }

    /**
     * Finds where a line first enters the hitbox of a pickable entity, the hitbox grown by the entity's pick radius as
     * for the crosshair; a {@link ShapedEntity} is met by the hitboxes of its model. Unlike {@code ProjectileUtil.getEntityHitResult}, whose result lies at the entity's feet, this
     * returns the point on the hitbox the line reaches. The line is searched in pieces of
     * {@link #ENTITY_SEARCH_SEGMENT}, nearest first, and the search stops after the piece the nearest hit lies in, so
     * a long line does not look up every entity in the box around all of it.
     *
     * @param gunner the gunner, who is skipped along with spectators, unpickable entities, this weapon and its other
     *               passengers
     * @param from   start of the line
     * @param to     end of the line
     * @return the nearest point where the line enters an entity's hitbox, or {@code to} when it enters none
     */
    private Vec3 clipEntities(Player gunner, Vec3 from, Vec3 to) {
        Vec3 nearest = to;
        double length = from.distanceTo(to);
        double nearestDistance = length * length;
        Vec3 direction = length > 0.0 ? to.subtract(from).scale(1.0 / length) : Vec3.ZERO;

        for (double start = 0.0; start < length; start += ENTITY_SEARCH_SEGMENT) {
            double end = Math.min(start + ENTITY_SEARCH_SEGMENT, length);
            AABB segment = new AABB(from.add(direction.scale(start)), from.add(direction.scale(end))).inflate(ENTITY_SEARCH_MARGIN);
            Predicate<Entity> pickable = entity -> entity != this && !hasPassenger(entity) && !entity.isSpectator() && entity.isPickable();
            List<Entity> entities = ShapedEntities.findRayCandidates(level(), gunner, segment, pickable);

            if (entities == null)
                entities = level().getEntities(gunner, segment, pickable);

            for (Entity entity : entities) {
                Optional<Vec3> hit = ShapedEntities.hitBox(entity).inflate(entity.getPickRadius()).clip(from, to);

                if (hit.isPresent() && from.distanceToSqr(hit.get()) < nearestDistance) {
                    nearest = hit.get();
                    nearestDistance = from.distanceToSqr(nearest);
                }
            }

            if (nearestDistance <= end * end)
                break;
        }

        return nearest;
    }

    /**
     * Computes where the ammo lies in the world from the properties and the current aim. A throwing weapon
     * ({@link #isThrowing()}) has no pitch bone, so its slot only turns with the yaw.
     *
     * @return world position of the {@code projectile_slot} bone, following the turret yaw and body pitch
     */
    public Vec3 getAmmoSlotPosition() {
        float yaw = getYRot() + getTurretYaw();
        float pitch = isThrowing() ? 0.0F : getBodyPitch();
        Vec3 forward = Vec3.directionFromRotation(pitch, yaw);
        Vec3 up = Vec3.directionFromRotation(pitch - RIGHT_ANGLE, yaw);
        Vec3 back = Vec3.directionFromRotation(0.0F, yaw).scale(-this.properties.pitchPivotBack());

        return position()
                .add(getYawPivotOffset())
                .add(0, this.properties.pitchPivotHeight(), 0)
                .add(back)
                .add(forward.scale(this.properties.ammoSlotForward()))
                .add(up.scale(this.properties.ammoSlotUp()));
    }

    /**
     * Computes where the yaw bone turns, relative to the weapon's position; it turns with the base only.
     *
     * @return offset of the yaw pivot, {@link SiegeWeaponProperties#yawPivotBack()} behind the origin along the base yaw
     */
    private Vec3 getYawPivotOffset() {
        return new Vec3(0, 0, -this.properties.yawPivotBack()).yRot(-getYRot() * Mth.DEG_TO_RAD);
    }

    /**
     * Right click with a {@link RepairHammerItem} repairs a damaged weapon, also while sneaking
     * ({@link RepairHammerItem#repair}). Ammo or propellant in a hand goes into a drawn weapon that lacks it
     * ({@link #canLoad}), and sneaking with an empty hand takes both out ({@link #canUnload}). Otherwise right click mounts the weapon, see {@link #addPassenger} for the
     * seat. Sneaking players, a weapon without a free seat and a dying weapon are ignored; a player who finds only the
     * empty ammo seat of an undrawn weapon is told so, see {@link #reportAmmoSeatNotReady}.
     *
     * @param player player who right clicked the weapon
     * @param hand   hand used for the click, the hammer is looked for in it
     * @return the result of the repair when the hammer repaired or waits for its cooldown, success when the weapon was
     * loaded or unloaded, otherwise {@code PASS}
     * when ignored or mounting failed, {@code CONSUME} when mounted on the server, {@code SUCCESS} on the client
     */
    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (player.getItemInHand(hand).getItem() instanceof RepairHammerItem hammer) {
            InteractionResult result = hammer.repair(this, player, hand);

            if (result != InteractionResult.PASS)
                return result;
        }

        if (hand == InteractionHand.MAIN_HAND && (canUnload(player) || canLoad(player))) {
            if (!level().isClientSide)
                loadOrUnload(player);

            return InteractionResult.sidedSuccess(level().isClientSide);
        }

        if (!canMount(player)) {
            if (!level().isClientSide && !player.isSecondaryUseActive() && !isDying() && player.getVehicle() != this)
                reportAmmoSeatNotReady(player);

            return InteractionResult.PASS;
        }

        if (!level().isClientSide)
            return player.startRiding(this) ? InteractionResult.CONSUME : InteractionResult.PASS;

        return InteractionResult.SUCCESS;
    }

    /**
     * Carries out a click that loads or unloads the weapon. Called on the server.
     *
     * @param player player for whom {@link #canUnload} or {@link #canLoad} is true
     */
    private void loadOrUnload(Player player) {
        InteractionHand hand = canUnload(player) ? null : getLoadingHand(player);

        if (hand == null)
            unload(player);
        else
            loadFrom(player, player.getItemInHand(hand));
    }

    /**
     * Tells whether a right click of a player who neither holds the repair hammer nor loads the weapon mounts it. The
     * same on every side.
     *
     * @param player the player
     * @return whether the player neither sneaks nor rides the weapon and a seat is free
     */
    public boolean canMount(Player player) {
        return !player.isSecondaryUseActive() && player.getVehicle() != this && canAddPassenger(player);
    }

    /**
     * Only players can mount, one per seat, and not while the weapon is dying.
     *
     * @param passenger entity trying to mount
     * @return whether the entity is a player, the weapon is not dying and the gunner seat or the ammo seat is free
     */
    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return passenger instanceof Player && !isDying() && (isSeatFree(SEAT_GUNNER) || isSeatFree(SEAT_AMMO));
    }

    /**
     * Computes where the gunner stands relative to the weapon's position.
     *
     * @param yaw yaw in degrees the seat is placed behind
     * @return the gunner's position offset: behind the yaw pivot along the given yaw, shifted sideways by
     *         {@link SiegeWeaponProperties#seatRight()}
     */
    protected Vec3 getSeatOffset(float yaw) {
        return getYawPivotOffset()
                .add(new Vec3(-this.properties.seatRight(), this.properties.seatHeight(), -this.properties.seatDistance()).yRot(-yaw * Mth.DEG_TO_RAD));
    }

    /**
     * Computes how far the gunner's first-person camera is moved from the gunner's eyes: by
     * {@link SiegeWeaponProperties#cameraOffset()} turned to the given yaw and, for a weapon with
     * {@link SiegeWeaponProperties#cameraFollowsPitch()}, then turned around the pitch pivot by the given pitch, the
     * same way as the ammo slot (see {@link #getAmmoSlotPosition()}).
     *
     * @param gunner the gunner, whose attachment point and eye height place the eyes
     * @param yaw    yaw in degrees the seat is placed behind
     * @param pitch  body pitch in degrees, negative is up
     * @return world offset to add to the gunner's eye position
     */
    private Vec3 getCameraOffset(Entity gunner, float yaw, float pitch) {
        Vec3 offset = this.properties.cameraOffset();
        Vec3 forward = Vec3.directionFromRotation(0.0F, yaw);
        Vec3 right = Vec3.directionFromRotation(0.0F, yaw + RIGHT_ANGLE);
        Vec3 sideways = right.scale(offset.x);

        if (!this.properties.cameraFollowsPitch())
            return sideways.add(0, offset.y, 0).add(forward.scale(offset.z));

        double eyeForward = this.properties.pitchPivotBack() - this.properties.seatDistance();
        double eyeUp = this.properties.seatHeight() - vehicleAttachmentY(gunner) + gunner.getEyeHeight(Pose.STANDING)
                - this.properties.pitchPivotHeight();
        Vec3 pitchedForward = Vec3.directionFromRotation(pitch, yaw);
        Vec3 pitchedUp = Vec3.directionFromRotation(pitch - RIGHT_ANGLE, yaw);

        return sideways
                .add(pitchedForward.scale(eyeForward + offset.z))
                .add(pitchedUp.scale(eyeUp + offset.y))
                .subtract(forward.scale(eyeForward))
                .subtract(0, eyeUp, 0);
    }

    /**
     * Computes the offset of the gunner's first-person camera from the gunner's eyes for rendering, so the view stays
     * {@link SiegeWeaponProperties#cameraOffset()} away from the gunner, who is drawn elsewhere, and turns around the
     * pitch pivot with {@link SiegeWeaponProperties#cameraFollowsPitch()}. Interpolated like the gunner's position, so
     * the camera moves smoothly while the weapon turns; a weapon following the view instantly uses the gunner's view
     * of this frame, so the camera keeps up with the mouse.
     *
     * @param passenger   the gunner
     * @param partialTick fraction of the current tick
     * @return world offset to add to the camera position; zero when the weapon has no camera offset
     */
    public Vec3 getGunnerCameraOffset(Entity passenger, float partialTick) {
        if (this.properties.cameraOffset().equals(Vec3.ZERO) && !this.properties.cameraFollowsPitch())
            return Vec3.ZERO;

        float yaw = this.properties.yawSpeed() > 0.0F
                ? Mth.rotLerp(partialTick, this.yRotO, getYRot()) + getTurretYaw(partialTick)
                : passenger.getViewYRot(partialTick);
        float pitch = this.properties.pitchSpeed() > 0.0F
                ? getBodyPitch(partialTick)
                : clampPitch(passenger.getViewXRot(partialTick));

        return getCameraOffset(passenger, yaw, pitch);
    }

    /**
     * Returns the yaw the gunner stands behind. A weapon following the view instantly keeps the gunner behind their
     * own view, as before; one turning at a limited speed keeps the gunner behind the turret, which lags behind the
     * view, so the gunner walks around the weapon together with it.
     *
     * @param passenger the gunner
     * @return yaw in degrees the seat is placed behind
     */
    private float getSeatYaw(Entity passenger) {
        boolean held = level().isClientSide && this.clientAimHeldTicks >= 0;

        return this.properties.yawSpeed() > 0.0F || held ? getYRot() + getTurretYaw() : passenger.getYRot() + this.clientYawOffset;
    }

    /**
     * Vertical render offset that puts a standing gunner's feet on the weapon's ground level
     * (the gunner is drawn standing, see the client {@code LivingEntityRendererMixin}).
     * The riding position is chosen for the camera (see {@link SiegeWeaponProperties#seatHeight()}) and, together with
     * the passenger's vehicle attachment (0.6 for players), leaves the feet below the ground; renderers lift the model
     * by this amount without moving the entity or its camera.
     *
     * @param passenger the gunner being rendered
     * @return the upward render offset, in blocks
     */
    public double getStandingGunnerRenderOffset(Entity passenger) {
        double feetY = getY() + this.properties.seatHeight() - vehicleAttachmentY(passenger);

        return getY() - feetY;
    }

    /**
     * Returns the point a passenger rides at, relative to the weapon position: the gunner behind the turret, so the
     * gunner walks around the weapon together with the turret, and the passenger of the ammo seat on the ammo slot
     * ({@link #getAmmoSeatOffset()}).
     *
     * @param passenger the passenger
     * @return the seat offset behind the turret, see {@link #getSeatYaw}, or the ammo seat offset
     */
    protected Vec3 getPassengerAttachmentPoint(Entity passenger) {
        return getSeat(passenger) == SEAT_AMMO ? getAmmoSeatOffset() : getSeatOffset(getSeatYaw(passenger));
    }

    /**
     * Returns how far a passenger's feet lie below the point it rides at. The seats are tuned to the player's value
     * of later versions ({@link #PLAYER_VEHICLE_ATTACHMENT}), so players keep it and the camera stays where the seat
     * puts it; every other entity uses its own vanilla riding offset.
     *
     * @param passenger the passenger
     * @return the drop of the feet below the riding point, in blocks
     */
    public static double vehicleAttachmentY(Entity passenger) {
        return passenger instanceof Player ? PLAYER_VEHICLE_ATTACHMENT : -passenger.getMyRidingOffset();
    }

    /**
     * Puts a dismounting passenger on the ground behind the weapon, at the gunner seat position. Tries the seat block,
     * one above and one below; falls back to vanilla behaviour if all of them are obstructed.
     *
     * @param passenger the dismounting passenger; its pose is set to the one that fits
     * @return world position the passenger is put at
     */
    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        Vec3 seat = position().add(getSeatOffset(getSeatYaw(passenger)).multiply(1, 0, 1));
        BlockPos seatPos = BlockPos.containing(seat);

        for (BlockPos pos : new BlockPos[]{seatPos, seatPos.above(), seatPos.below()}) {
            double floor = level().getBlockFloorHeight(pos);

            if (!DismountHelper.isBlockFloorValid(floor))
                continue;

            Vec3 target = new Vec3(seat.x, pos.getY() + floor, seat.z);

            for (Pose pose : passenger.getDismountPoses()) {
                if (DismountHelper.canDismountTo(level(), passenger, passenger.getLocalBoundsForPose(pose).move(target))) {
                    passenger.setPose(pose);
                    return target;
                }
            }
        }

        return super.getDismountLocationForPassenger(passenger);
    }

    /**
     * Clamps the view of a passenger. Called on the client when the passenger moves the mouse and on both sides every
     * tick ({@link #positionRider}). The gunner's pitch stays within the weapon limits. The passenger of the ammo seat,
     * whose body is held facing where the weapon is aimed, turns at most {@link #MAX_HEAD_TURN} aside, like vanilla
     * limits it in a boat; only a player and only on clients, the server gets the limited view from the player's client.
     *
     * @param passenger the passenger whose view is clamped
     */
    @Override
    public void onPassengerTurned(Entity passenger) {
        if (getSeat(passenger) == SEAT_AMMO) {
            if (level().isClientSide && passenger instanceof Player)
                limitHeadTurn(passenger);

            return;
        }

        passenger.setXRot(clampPitch(passenger.getXRot()));
        passenger.xRotO = clampPitch(passenger.xRotO);
    }

    /**
     * Brings the view of the passenger of the ammo seat back within {@link #MAX_HEAD_TURN} of the way the weapon is
     * aimed, moving the view of the last tick by as much, so the camera does not jump.
     *
     * @param passenger the passenger of the ammo seat
     */
    private void limitHeadTurn(Entity passenger) {
        float turn = Mth.wrapDegrees(passenger.getYRot() - getYRot() - getTurretYaw());
        float excess = Mth.clamp(turn, -MAX_HEAD_TURN, MAX_HEAD_TURN) - turn;

        if (excess == 0.0F)
            return;

        passenger.yRotO += excess;
        passenger.setYRot(passenger.getYRot() + excess);
        passenger.setYHeadRot(passenger.getYRot());
    }

    /**
     * Positions a passenger and keeps the gunner's pitch clamp applied on both sides. On clients the gunner's body is
     * also turned to the yaw the seat lies behind ({@link #getSeatYaw}), so the gunner stands squarely behind the
     * weapon: vanilla turns a standing body only once the head is far off, which left it at an angle to the weapon.
     * The body of the passenger of the ammo seat faces where the weapon is aimed. This runs after the passenger's own
     * tick, so it overrides that turn every tick; the head still follows the view.
     *
     * @param passenger    the passenger
     * @param moveFunction function that moves the passenger to its seat
     */
    @Override
    protected void positionRider(Entity passenger, MoveFunction moveFunction) {
        if (!hasPassenger(passenger))
            return;

        Vec3 seat = getPassengerAttachmentPoint(passenger);

        moveFunction.accept(passenger, getX() + seat.x, getY() + seat.y - vehicleAttachmentY(passenger), getZ() + seat.z);
        onPassengerTurned(passenger);

        if (level().isClientSide && passenger instanceof LivingEntity living)
            living.setYBodyRot(getSeat(passenger) == SEAT_AMMO ? getYRot() + getTurretYaw() : getSeatYaw(passenger));
    }

    /**
     * Lets players target the weapon to mount or damage it.
     *
     * @return whether the weapon is neither removed nor dying
     */
    @Override
    public boolean isPickable() {
        return !isRemoved() && !isDying();
    }

    /**
     * The weapon cannot be pushed by entities.
     *
     * @return always {@code false}
     */
    @Override
    public boolean isPushable() {
        return false;
    }

    /**
     * Middle click in creative gives the weapon item.
     *
     * @return a new stack of the weapon item
     */
    @Override
    public ItemStack getPickResult() {
        return new ItemStack(getItem());
    }

    /**
     * Damage from projectiles, explosions, mobs, fire and so on reduces health, also when caused by a creative player;
     * at zero the weapon dies ({@link #startDying}). A dying weapon takes no more damage. A survival player's melee
     * hit does no damage: players take the weapon apart by holding the attack key instead ({@link #startBreaking}).
     * A creative player's melee hit breaks it at once, dropping the weapon item and the loaded ammo, but not a melee hit
     * of its own rider. Its riders damage it with their projectiles and explosions like anyone else. The hurt event, after which every client plays the flash and the sound itself
     * ({@link #handleEntityEvent}), is sent at most once per {@link #HURT_FLASH_TICKS} ticks, so damage every tick
     * (lava, cactus) or a volley of arrows does not flood clients with it.
     *
     * @param source source of the damage
     * @param amount amount of damage
     * @return whether the damage was accepted: {@code false} for invulnerability, a dying weapon, melee hits of its
     * riders and survival melee hits, {@code true} otherwise
     */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isInvulnerableTo(source) || isDying())
            return false;

        if (level().isClientSide || isRemoved())
            return true;

        Entity attacker = source.getEntity();

        if (attacker != null && !source.isIndirect() && hasPassenger(attacker))
            return false;

        if (attacker instanceof Player player && player.getAbilities().instabuild && !source.isIndirect()) {
            destroy(true);
            return true;
        }

        if (attacker instanceof Player && !source.isIndirect())
            return false;

        setHealth(getHealth() - amount);
        gameEvent(GameEvent.ENTITY_DAMAGE, attacker);

        if (this.tickCount - this.lastHurtEffectTick >= HURT_FLASH_TICKS) {
            this.lastHurtEffectTick = this.tickCount;
            level().broadcastEntityEvent(this, HURT_EVENT);
        }

        if (getHealth() <= 0.0F)
            startDying();

        return true;
    }

    /**
     * Starts the death of a weapon destroyed by damage, like the death of a mob without the fall over: the gunner is
     * dismounted, the weapon stays red for {@link #DEATH_TICKS} ticks and then vanishes in a puff of smoke, dropping
     * only its loaded ammo, if any ({@link #tick}).
     */
    private void startDying() {
        this.deathTicks = 0;
        this.entityData.set(DATA_DYING, true);
        resetBreaking();
        ejectPassengers();
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.WOOD_BREAK, SoundSource.NEUTRAL, DESTROY_SOUND_VOLUME, DESTROY_SOUND_PITCH);
    }

    /**
     * Checks whether the weapon was destroyed by damage and is playing its death. Synced to clients as state, not as
     * a one-shot event, so a player who starts tracking a dying weapon also sees it red and cannot target it.
     *
     * @return whether the weapon is dying
     */
    public boolean isDying() {
        return this.entityData.get(DATA_DYING);
    }

    /**
     * A dying weapon no longer counts as alive, so projectiles fly through it as through a dying mob.
     *
     * @return whether the weapon is neither removed nor dying
     */
    @Override
    public boolean isAlive() {
        return super.isAlive() && !isDying();
    }

    /**
     * Never counts the weapon as a vehicle of exactly one player. Vanilla saves such a vehicle into the player's data
     * and takes it out of the world when that player logs out (and does not save it with its chunk while they ride
     * it), as for boats and horses; a siege weapon is shared by every player, so it always stays in the world and is
     * saved with its chunk, and a gunner who logs out just leaves it.
     *
     * @return {@code false}
     */
    @Override
    public boolean hasExactlyOnePlayerPassenger() {
        return false;
    }

    /**
     * Sends the repair event to every player tracking the weapon, whose clients play the hammer sound and spawn the
     * repair particles themselves ({@link #handleEntityEvent}). Called on the server after a repair with the hammer.
     *
     * @param player player who repaired the weapon, reported with the game event
     */
    public void playRepairEffects(Player player) {
        level().broadcastEntityEvent(this, REPAIR_EVENT);
        gameEvent(GameEvent.ENTITY_INTERACT, player);
    }

    /**
     * Handles entity events sent by the server: the hurt event starts the red damage flash and plays the hit sound,
     * the poof event spawns the smoke the weapon vanishes in, as for mobs, and the repair event plays the hammer's
     * sound and particles. The fire event of a shot starts the fire animation, see {@link #showsFireAnimation()};
     * like the trigger of a one-shot animation it reaches every client tracking the weapon as one small packet,
     * while the firing state often lasts a single tick and may never be synced.
     *
     * @param id event id
     */
    @Override
    public void handleEntityEvent(byte id) {
        switch (id) {
            case HURT_EVENT -> makeHurtEffects();
            case POOF_EVENT -> makePoofParticles();
            case REPAIR_EVENT -> makeRepairEffects();
            case FIRE_EVENT -> {
                this.clientShots++;
                this.clientShowsFire = true;
            }
            default -> super.handleEntityEvent(id);
        }
    }

    /**
     * Starts the red damage flash and plays the hit sound of damage at the weapon. Runs on clients only.
     */
    private void makeHurtEffects() {
        this.lastHurtTick = this.tickCount;
        level().playLocalSound(getX(), getY(), getZ(), SoundEvents.WOOD_HIT, SoundSource.NEUTRAL, HURT_SOUND_VOLUME, HURT_SOUND_PITCH,
                false);
    }

    /**
     * Plays the sound of a repair with the hammer at the weapon and spawns green sparkles over its bounding box.
     * Runs on clients only.
     */
    private void makeRepairEffects() {
        level().playLocalSound(getX(), getY(), getZ(), SoundEvents.SMITHING_TABLE_USE, SoundSource.NEUTRAL, REPAIR_SOUND_VOLUME,
                REPAIR_SOUND_PITCH, false);

        for (int i = 0; i < REPAIR_PARTICLES; i++) {
            level().addParticle(ParticleTypes.HAPPY_VILLAGER, getRandomX(1.0), getRandomY(), getRandomZ(1.0), 0.0, 0.0, 0.0);
        }
    }

    /**
     * Spawns the smoke a dead mob vanishes in, over the weapon's bounding box.
     */
    private void makePoofParticles() {
        for (int i = 0; i < POOF_PARTICLES; i++) {
            level().addParticle(ParticleTypes.POOF, getRandomX(1.0), getRandomY(), getRandomZ(1.0),
                    this.random.nextGaussian() * POOF_PARTICLE_SPEED, this.random.nextGaussian() * POOF_PARTICLE_SPEED,
                    this.random.nextGaussian() * POOF_PARTICLE_SPEED);
        }
    }

    /**
     * Checks whether the weapon is flashing red after taking damage. Only meaningful on clients.
     *
     * @return whether damage was taken less than {@link #HURT_FLASH_TICKS} ticks ago
     */
    public boolean isHurtFlashing() {
        return this.tickCount - this.lastHurtTick < HURT_FLASH_TICKS;
    }

    /**
     * Removes the weapon and dismounts the gunner.
     *
     * @param dropItems whether to drop the weapon item and the loaded ammo and propellant, if any
     */
    protected void destroy(boolean dropItems) {
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.WOOD_BREAK, SoundSource.NEUTRAL, DESTROY_SOUND_VOLUME, DESTROY_SOUND_PITCH);

        if (dropItems) {
            spawnAtLocation(new ItemStack(getItem()));
            dropLoadedItems();
        }

        setLoadedAmmo(ItemStack.EMPTY);
        setLoadedPropellant(0);

        ejectPassengers();
        discard();
    }

    /**
     * Returns the hitboxes of the weapon's model, {@code hitboxes/entity/<name>.json} with the model and animations of
     * the same name, loaded once per weapon type.
     *
     * @return the model shape of this weapon type
     */
    @Override
    public ModelShape getModelShape() {
        return this.weaponShape.shape();
    }

    /**
     * Loads the model shapes of the given weapon types from the mod jar. Called once at mod initialization for every
     * weapon type, so no file is read or parsed when the first weapon of a type appears during play.
     *
     * @param types tuning of every weapon type: its asset name and the bones turned by the aim
     */
    public static void loadShapes(SiegeWeaponProperties... types) {
        for (SiegeWeaponProperties properties : types) {
            SHAPES.put(properties.name(), WeaponShape.load(properties));
        }
    }

    /**
     * Returns the model shape of a weapon type loaded by {@link #loadShapes}.
     *
     * @param properties tuning of the weapon type
     * @return the shape of this weapon type with the bones and the animation its pose uses
     * @throws IllegalStateException when the shape of the type was not loaded at mod initialization
     */
    private static WeaponShape shapeOf(SiegeWeaponProperties properties) {
        WeaponShape shape = SHAPES.get(properties.name());

        if (shape == null)
            throw new IllegalStateException("Shape of siege weapon " + properties.name() + " was not loaded at initialization");

        return shape;
    }

    /**
     * The pose depends on the turret yaw, the body pitch and how far the weapon is drawn.
     *
     * @return {@value #POSE_KEY_SIZE}
     */
    @Override
    protected int getPoseKeySize() {
        return POSE_KEY_SIZE;
    }

    /**
     * Writes the synced turret yaw and body pitch and the drawing progress ({@link #getDrawProgress()}, counted by the
     * server or this client). The pitch is written as 0 for a throwing weapon and a model without a pitch bone, whose
     * pose it does not change, so the gunner looking up and down never poses the hitboxes again.
     *
     * @param key array the three numbers are written to
     */
    @Override
    protected void writePoseKey(float[] key) {
        key[0] = getTurretYaw();
        key[1] = isThrowing() || this.weaponShape.pitchBone() < 0 ? 0.0F : getBodyPitch();
        key[2] = getDrawProgress();
    }

    /**
     * Poses the model like the renderer does, from synced state only: the yaw bone turns by the turret yaw, the pitch
     * bone, if the model has one, tilts by the body pitch, and the reload animation stands at the drawing progress, so
     * a drawn catapult arm or ram beam is met where it is drawn. The fire animation is left out: it lasts a fraction
     * of a second and ends in the rest pose. The wheels keep their rest pose; they are round, so turning does not
     * change what they cover.
     *
     * @param pose pose of the model, reset to the rest pose
     */
    @Override
    protected void poseModel(ModelPose pose) {
        WeaponShape shape = this.weaponShape;
        float drawn = getDrawProgress();

        pose.rotate(shape.yawBone(), 0.0F, -getTurretYaw() * Mth.DEG_TO_RAD, 0.0F);
        pose.rotate(shape.pitchBone(), -getBodyPitch() * Mth.DEG_TO_RAD, 0.0F, 0.0F);

        if (shape.reload() != null && drawn > 0.0F)
            shape.reload().apply(pose, drawn * shape.reload().lengthTicks());
    }

    /**
     * Model shape of a weapon type with what {@link #poseModel} needs from it, looked up once per type instead of on
     * every pose: the indices of the yaw and pitch bones and the reload animation.
     *
     * @param shape     hitboxes, skeleton and animations of the model
     * @param yawBone   index of the bone turned by the turret yaw
     * @param pitchBone index of the bone tilted by the body pitch, -1 for a model without one (ignored by
     *                  {@link ModelPose#rotate})
     * @param reload    the reload animation, or null for a model without one
     */
    private record WeaponShape(ModelShape shape, int yawBone, int pitchBone, @Nullable ModelAnimation reload) {
        /**
         * Loads the shape of a weapon type.
         *
         * @param properties tuning of the weapon: its asset name and the bones turned by the aim
         * @return the shape with the bones and the reload animation found
         */
        private static WeaponShape load(SiegeWeaponProperties properties) {
            ModelShape shape = ModelShape.load(ObsidiaSiege.MOD_ID, properties.name());
            ModelSkeleton skeleton = shape.skeleton();
            String pitchBone = properties.pitchBone();

            return new WeaponShape(shape, skeleton.indexOf(properties.yawBone()), pitchBone != null ? skeleton.indexOf(pitchBone) : -1,
                    shape.animation("animation." + properties.name() + ".reload"));
        }
    }

    /**
     * Server-side breaking state of one player holding the attack key on the weapon.
     */
    private static final class Breaker {
        private final Player player;
        private float progress;

        /**
         * Creates the state of a player who has just started breaking the weapon; the breaking progress goes from 0
         * to 1.
         *
         * @param player player breaking the weapon
         */
        private Breaker(Player player) {
            this.player = player;
        }
    }
}
