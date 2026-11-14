package dev.artorias.obsidia.entity.siege;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.List;

/**
 * Base class for mountable, aimable weapons placed in the world (ballista, catapult, cannon...).
 * <p>
 * It handles mounting, aiming ({@code turret} bone follows the gunner's yaw, {@code trough} bone the pitch),
 * health, manual loading from the gunner's inventory, the reload/fire state machine with its animations,
 * breaking by hand, dismounting behind the weapon and saving. Subclasses provide the item, the accepted ammo and
 * the projectile.
 */
public abstract class SiegeWeaponEntity extends Entity implements GeoEntity {
	/**
	 * State: not drawn; the gunner can start reloading.
	 */
	public static final byte STATE_UNLOADED = 0;
	/**
	 * State: being drawn, lasts {@link SiegeWeaponProperties#reloadTicks()} ticks with a gunner on it; drawing pauses
	 * while nobody rides the weapon, see {@link #isDrawingPaused()}.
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
	 * Distance below the gunner's view line the projectile starts at, in blocks (as in Siege Machines).
	 */
	public static final double LAUNCH_BELOW_VIEW = 0.21;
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
	 * How often a resting weapon checks whether it should start falling, in ticks; a weapon in motion moves every tick.
	 */
	public static final int REST_PHYSICS_INTERVAL = 4;
	/**
	 * How long the weapon stays red after being destroyed by damage before it vanishes in smoke, in ticks,
	 * as long as the death of mobs.
	 */
	public static final int DEATH_TICKS = 20;

	private static final String CONTROLLER = "main";
	private static final String FIRE_TRIGGER = "fire";
	private static final byte HURT_EVENT = 2;
	private static final byte DEATH_EVENT = 3;
	private static final byte POOF_EVENT = 60;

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
	private static final EntityDataAccessor<ItemStack> DATA_AMMO =
			SynchedEntityData.defineId(SiegeWeaponEntity.class, EntityDataSerializers.ITEM_STACK);
	private static final EntityDataAccessor<Byte> DATA_BREAK_STAGE =
			SynchedEntityData.defineId(SiegeWeaponEntity.class, EntityDataSerializers.BYTE);

	/**
	 * Tuning of this weapon.
	 */
	protected final SiegeWeaponProperties properties;
	private final RawAnimation reloadAnimation;
	private final RawAnimation fireAnimation;
	private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

	private int stateTicks;
	private int selectedCell = -1;
	private boolean ammoSwapPending;
	private int lastSwapSoundTick = -SWAP_SOUND_COOLDOWN;
	private float turretYaw;
	private float bodyPitch;
	private float breakProgress = -1.0F;
	@Nullable
	private Player firingGunner;
	@Nullable
	private Player breaker;
	private int lastHurtTick = -HURT_FLASH_TICKS;
	private int lastHurtEffectTick = -HURT_FLASH_TICKS;
	private int deathTicks = -1;
	private byte lastSoundState = STATE_UNLOADED;
	private int drawSoundTicks;

	/**
	 * Creates the weapon at full health (from {@link #getConfiguredMaxHealth()}, which subclasses may only base on the
	 * properties and static data because it is called from this constructor) and builds its reload and fire animations from the asset name.
	 *
	 * @param type       entity type of the weapon
	 * @param level      level the weapon exists in
	 * @param properties tuning of the weapon
	 */
	protected SiegeWeaponEntity(EntityType<? extends SiegeWeaponEntity> type, Level level, SiegeWeaponProperties properties) {
		super(type, level);
		this.properties = properties;
		this.reloadAnimation = RawAnimation.begin().thenPlayAndHold("animation." + properties.name() + ".reload");
		this.fireAnimation = RawAnimation.begin().thenPlayAndHold("animation." + properties.name() + ".fire");
		this.blocksBuilding = true;
		this.entityData.set(DATA_MAX_HEALTH, getConfiguredMaxHealth());
		this.entityData.set(DATA_HEALTH, getMaxHealth());
	}

	/**
	 * Returns the item of this weapon.
	 *
	 * @return the item that places this weapon; dropped when broken and given by middle click
	 */
	protected abstract Item getItem();

	/**
	 * Checks whether a stack is accepted ammo.
	 *
	 * @param stack stack to check
	 * @return whether the stack can be loaded into this weapon
	 */
	public abstract boolean isAmmo(ItemStack stack);

	/**
	 * Creates the projectile for one item of ammo without positioning or spawning it.
	 * Also used on the client to render the ammo lying on the weapon, so it must not have side effects.
	 *
	 * @param ammo ammo item the projectile is made from
	 * @return a new, not yet positioned or spawned projectile
	 */
	public abstract Projectile createProjectile(ItemStack ammo);

	/**
	 * Positions, aims and spawns the projectile. Called on the server when the fire animation ends.
	 *
	 * @param gunner    the player who fired, may be null if they left the world meanwhile
	 * @param ammo      the loaded ammo item
	 * @param tail      world position of the projectile's tail at launch, see {@link #getLaunchTail}
	 * @param direction normalized aim direction
	 */
	protected abstract void launch(@Nullable Player gunner, ItemStack ammo, Vec3 tail, Vec3 direction);

	/**
	 * Defines synced data: loading state, the resting aim (turret yaw in world space and body pitch, degrees),
	 * health and maximum health (the server's settings may differ from the client's), the ammo currently lying on the
	 * weapon and the breaking stage. All of it changes rarely, so with
	 * vanilla's change-only syncing these cost almost no bandwidth.
	 *
	 * @param builder synced data builder the entries are added to
	 */
	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(DATA_STATE, STATE_UNLOADED);
		builder.define(DATA_TURRET_YAW, 0.0F);
		builder.define(DATA_BODY_PITCH, 0.0F);
		builder.define(DATA_HEALTH, 1.0F);
		builder.define(DATA_MAX_HEALTH, 1.0F);
		builder.define(DATA_AMMO, ItemStack.EMPTY);
		builder.define(DATA_BREAK_STAGE, (byte)-1);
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
	 * Checks whether drawing is paused because the gunner left the weapon in the middle of it. Derived from the synced
	 * state and passengers, so clients freeze the animation and the drawing sounds without extra packets.
	 *
	 * @return whether the weapon is being drawn and nobody rides it
	 */
	public boolean isDrawingPaused() {
		return getState() == STATE_RELOADING && !isVehicle();
	}

	/**
	 * Switches the state and restarts the tick counter of the new state.
	 *
	 * @param state new state, one of the {@code STATE_*} constants
	 */
	protected void setState(byte state) {
		this.entityData.set(DATA_STATE, state);
		this.stateTicks = 0;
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
	 * Returns the maximum health the weapon should have according to the settings. Called on the server every tick
	 * and from the constructor, so it must be cheap and must not read subclass fields.
	 *
	 * @return maximum health points; {@link SiegeWeaponProperties#maxHealth()} unless a subclass reads it from its config
	 */
	protected float getConfiguredMaxHealth() {
		return this.properties.maxHealth();
	}

	/**
	 * Returns the hardness used for breaking the weapon by hand, see {@link #tickBreaking()}.
	 *
	 * @return block-like hardness; {@link SiegeWeaponProperties#breakHardness()} unless a subclass reads it from its config
	 */
	protected float getBreakHardness() {
		return this.properties.breakHardness();
	}

	/**
	 * Applies a changed maximum health from the settings, lowering the current health if it is above the new maximum.
	 * Synced data only sends a value when it changes, so this costs nothing while the settings stay the same.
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
	 * Turret yaw relative to the base, in degrees. The server tracks the live aim every tick; clients only receive it
	 * when the gunner leaves (while someone is mounted, clients draw the turret from the gunner's own rotation,
	 * which they already get), so aiming does not cost a packet per tick.
	 * <p>
	 * The synced value is the turret's world yaw, not the relative one: clients receive the base yaw rounded to
	 * 1/256 of a turn, so a relative yaw computed against the server's exact base yaw would turn the turret by up to
	 * 1.4 degrees once the gunner leaves.
	 *
	 * @return turret yaw relative to the base, in degrees
	 */
	public float getTurretYaw() {
		return level().isClientSide ? Mth.wrapDegrees(this.entityData.get(DATA_TURRET_YAW) - getYRot()) : this.turretYaw;
	}

	/**
	 * Body pitch in degrees, negative is up. Synced like {@link #getTurretYaw()}.
	 *
	 * @return body pitch in degrees
	 */
	public float getBodyPitch() {
		return level().isClientSide ? this.entityData.get(DATA_BODY_PITCH) : this.bodyPitch;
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
	 * @return number of slot indices written to the start of {@code slots}
	 */
	public int findAmmoSlots(Inventory inventory, int[] slots) {
		int count = 0;

		for (int slot = 0; slot < inventory.items.size() && count < slots.length; slot++) {
			if (isAmmo(inventory.items.get(slot)))
				slots[count++] = slot;
		}

		return count;
	}

	/**
	 * Restores health, whether the weapon is drawn, the ammo on it and the aim.
	 * A reload in progress is not saved, the weapon comes back undrawn.
	 *
	 * @param tag saved entity data
	 */
	@Override
	protected void readAdditionalSaveData(CompoundTag tag) {
		if (tag.contains("Health"))
			setHealth(tag.getFloat("Health"));

		boolean drawn = tag.getBoolean("Drawn");

		setLoadedAmmo(drawn ? ItemStack.parseOptional(registryAccess(), tag.getCompound("Ammo")) : ItemStack.EMPTY);
		this.entityData.set(DATA_STATE, drawn ? STATE_LOADED : STATE_UNLOADED);
		this.turretYaw = tag.getFloat("TurretYaw");
		this.bodyPitch = tag.getFloat("BodyPitch");
		syncAim();
	}

	/**
	 * Saves health, whether the weapon is drawn, the ammo on it and the aim.
	 *
	 * @param tag entity data to write into
	 */
	@Override
	protected void addAdditionalSaveData(CompoundTag tag) {
		tag.putFloat("Health", getHealth());
		tag.putBoolean("Drawn", isLoaded());
		tag.put("Ammo", getLoadedAmmo().saveOptional(registryAccess()));
		tag.putFloat("TurretYaw", getTurretYaw());
		tag.putFloat("BodyPitch", getBodyPitch());
	}

	/**
	 * On the client only the drawing sounds are played, see {@link #tickDrawSounds()}. Server side logic:
	 * <ul>
	 *     <li>Applies a changed maximum health from the settings, see {@link #updateMaxHealth()}.</li>
	 *     <li>Simple gravity, so the weapon falls when the block below is removed. A weapon resting on the ground
	 *     with no motion runs the collision check only every {@link #REST_PHYSICS_INTERVAL} ticks.</li>
	 *     <li>Advances breaking by a player holding the attack key, see {@link #startBreaking}.</li>
	 *     <li>Copies the gunner's rotation into the server-side aim (see {@link #getTurretYaw()}).</li>
	 *     <li>Applies at most one ammo swap per tick, however many selection packets arrived.</li>
	 *     <li>Reloading draws the weapon empty, pausing while nobody rides it; after
	 *     {@link SiegeWeaponProperties#reloadTicks()} ticks of drawing it is drawn
	 *     ({@link #STATE_LOADED}) and the ammo from the gunner's selected ammo bar cell is put on it.</li>
	 *     <li>A drawn weapon without ammo tries to take ammo from the selected cell every {@link #AMMO_REFILL_INTERVAL}
	 *     ticks, e.g. after the gunner picks up arrows or comes back.</li>
	 *     <li>Firing launches the projectile at {@link SiegeWeaponProperties#launchTicks()}, the moment the fire animation
	 *     releases it, and after {@link SiegeWeaponProperties#fireTicks()} leaves the weapon unloaded until the gunner
	 *     loads it again. The fire animation itself is triggered in {@link #tryFire}.</li>
	 * </ul>
	 */
	@Override
	public void tick() {
		super.tick();

		if (isDying())
			this.deathTicks++;

		if (level().isClientSide) {
			tickDrawSounds();
			return;
		}

		updateMaxHealth();

		if (!onGround() || getDeltaMovement().lengthSqr() > 0.0 || (this.tickCount + getId()) % REST_PHYSICS_INTERVAL == 0) {
			if (!isNoGravity())
				setDeltaMovement(getDeltaMovement().add(0, -0.04, 0));

			move(MoverType.SELF, getDeltaMovement());
			setDeltaMovement(getDeltaMovement().multiply(0.5, 0.98, 0.5));

			if (onGround())
				setDeltaMovement(Vec3.ZERO);
		}

		if (isDying()) {
			if (this.deathTicks >= DEATH_TICKS) {
				level().broadcastEntityEvent(this, POOF_EVENT);

				if (!getLoadedAmmo().isEmpty())
					spawnAtLocation(getLoadedAmmo().copy());

				setLoadedAmmo(ItemStack.EMPTY);
				discard();
			}

			return;
		}

		Entity gunner = getFirstPassenger();

		tickBreaking();

		if (isRemoved())
			return;

		if (gunner != null) {
			this.turretYaw = Mth.wrapDegrees(gunner.getYRot() - getYRot());
			this.bodyPitch = clampPitch(gunner.getXRot());
		}

		if (this.ammoSwapPending) {
			this.ammoSwapPending = false;

			if (gunner instanceof Player player)
				swapToSelectedAmmo(player);
		}

		if (!isDrawingPaused())
			this.stateTicks++;

		switch (getState()) {
			case STATE_RELOADING -> {
				if (this.stateTicks >= this.properties.reloadTicks()) {
					setState(STATE_LOADED);

					if (gunner instanceof Player player)
						placeSelectedAmmo(player);
				}
			}
			case STATE_LOADED -> {
				if (getLoadedAmmo().isEmpty() && gunner instanceof Player player && this.tickCount % AMMO_REFILL_INTERVAL == 0)
					placeSelectedAmmo(player);
			}
			case STATE_FIRING -> {
				if (this.stateTicks >= this.properties.launchTicks() && !getLoadedAmmo().isEmpty())
					launchLoadedAmmo();

				if (this.stateTicks >= this.properties.fireTicks())
					setState(STATE_UNLOADED);
			}
			default -> {}
		}
	}

	/**
	 * Client side drawing sounds, derived from the synced state so the server sends no sound packets for them.
	 * While drawing the drawing sound repeats every {@link #DRAW_SOUND_INTERVAL} ticks from the moment drawing starts,
	 * the ratchet sound plays {@link #DRAW_END_SOUND_TICKS} ticks before the end and the closing sound plays when the
	 * state switches from drawing to drawn. Drawing seen from its middle (the weapon came into view) starts counting
	 * from there, and all sounds may be shifted by the network delay, which is not noticeable. While drawing is paused
	 * (see {@link #isDrawingPaused()}) the counter stands still and no sound plays.
	 */
	private void tickDrawSounds() {
		byte state = getState();

		if (state == STATE_RELOADING && this.lastSoundState == STATE_RELOADING && isDrawingPaused()) {
			return;
		} else if (state == STATE_RELOADING) {
			this.drawSoundTicks = this.lastSoundState == STATE_RELOADING ? this.drawSoundTicks + 1 : 0;
			int endSoundTick = this.properties.reloadTicks() - DRAW_END_SOUND_TICKS;

			if (this.drawSoundTicks == endSoundTick)
				playLocalSound(SoundEvents.CROSSBOW_LOADING_MIDDLE.value(), 0.8F);
			else if (this.drawSoundTicks % DRAW_SOUND_INTERVAL == 0 && this.drawSoundTicks + DRAW_SOUND_INTERVAL <= endSoundTick)
				playLocalSound(SoundEvents.CROSSBOW_LOADING_START.value(), 0.6F);
		} else if (state == STATE_LOADED && this.lastSoundState == STATE_RELOADING) {
			playLocalSound(SoundEvents.CROSSBOW_LOADING_END.value(), 0.6F);
		}

		this.lastSoundState = state;
	}

	/**
	 * Plays a weapon sound at the weapon position for this client only.
	 *
	 * @param sound sound to play
	 * @param pitch pitch of the sound
	 */
	private void playLocalSound(SoundEvent sound, float pitch) {
		level().playLocalSound(getX(), getY(), getZ(), sound, SoundSource.PLAYERS, 1.0F, pitch, false);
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
	 * Stores the breaking progress on the server and syncs the matching crack stage.
	 *
	 * @param progress breaking progress from 0 to 1, or a negative value when nobody is breaking the weapon
	 */
	private void setBreakProgress(float progress) {
		this.breakProgress = progress;
		this.entityData.set(DATA_BREAK_STAGE, (byte)(progress < 0.0F ? -1 : Math.min((int)(progress * BREAK_STAGES), BREAK_STAGES - 1)));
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
	 * Starts breaking the weapon like a block while the player holds the attack key. Another player taking over
	 * restarts the progress. Called on the server from the client's breaking packets, so reach is checked right away.
	 *
	 * @param player player holding the attack key on the weapon
	 */
	public void startBreaking(Player player) {
		if (level().isClientSide || isDying() || player.isCreative() || player.isSpectator() || player.getVehicle() == this
				|| this.breaker == player || !player.canInteractWithEntity(this, 1.0))
			return;

		this.breaker = player;
		setBreakProgress(0.0F);
	}

	/**
	 * Stops breaking and resets the progress, like releasing the attack key on a block.
	 *
	 * @param player player who released the attack key; ignored unless it is the current breaker
	 */
	public void stopBreaking(Player player) {
		if (this.breaker == player)
			resetBreaking();
	}

	/**
	 * Clears the breaker and the progress.
	 */
	private void resetBreaking() {
		this.breaker = null;
		setBreakProgress(-1.0F);
	}

	/**
	 * Advances breaking at the speed a block of {@link #getBreakHardness()} would break with the
	 * breaker's tool, effects and enchantments (the same formula as vanilla blocks). Plays hit sounds and wood
	 * particles every 4 ticks. Breaking is cancelled when the breaker leaves reach or mounts the weapon; when it
	 * completes the weapon drops as an item together with its loaded ammo.
	 */
	private void tickBreaking() {
		Player player = this.breaker;

		if (player == null)
			return;

		if (!player.isAlive() || player.isRemoved() || player.getVehicle() == this || !player.canInteractWithEntity(this, 1.0)) {
			resetBreaking();
			return;
		}

		BlockState reference = getBreakingReferenceState();
		float perTick = player.getDestroySpeed(reference) / getBreakHardness()
				/ (player.hasCorrectToolForDrops(reference) ? 30.0F : 100.0F);
		float progress = this.breakProgress + perTick;

		if (this.tickCount % 4 == 0) {
			level().playSound(null, getX(), getY(), getZ(), SoundEvents.WOOD_HIT, SoundSource.BLOCKS, 0.5F, 0.6F);

			if (level() instanceof ServerLevel serverLevel) {
				serverLevel.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, reference),
						getX(), getY() + getBbHeight() / 2, getZ(), 4, getBbWidth() / 4, getBbHeight() / 4, getBbWidth() / 4, 0.0);
			}
		}

		if (progress >= 1.0F) {
			destroy(true);
			return;
		}

		setBreakProgress(progress);
	}

	/**
	 * Starts drawing the empty weapon. The ammo is put on it only when drawing ends. Releases the held last frame of
	 * the previous shot first, so the state-driven reload animation takes over (see {@link #registerControllers}).
	 * Called on the server when the gunner presses the reload key.
	 *
	 * @param gunner player who pressed the reload key; must be riding this weapon
	 * @return whether drawing started
	 */
	public boolean tryReload(Player gunner) {
		if (level().isClientSide || getState() != STATE_UNLOADED || gunner.getVehicle() != this)
			return false;

		stopTriggeredAnim(CONTROLLER, FIRE_TRIGGER);
		setState(STATE_RELOADING);

		return true;
	}

	/**
	 * Remembers which ammo bar cell the gunner selected. On a drawn weapon the ammo is swapped on the next tick, without
	 * the reload animation: the current ammo goes back to the inventory and one item from the new cell takes its place
	 * (an empty cell leaves the weapon drawn but empty). Deferring to the tick coalesces a burst of selection packets
	 * into a single swap.
	 * <p>
	 * The first selection after mounting only syncs the cell, so a new gunner does not swap the ammo left by the previous one.
	 * Called on the server when the gunner changes the selection and right after mounting.
	 *
	 * @param gunner player who selected the cell; must be riding this weapon
	 * @param cell   ammo bar cell, 0 to {@link #AMMO_BAR_SIZE} - 1
	 */
	public void selectAmmoCell(Player gunner, int cell) {
		if (level().isClientSide || gunner.getVehicle() != this || cell < 0 || cell >= AMMO_BAR_SIZE)
			return;

		boolean firstSync = this.selectedCell < 0;

		this.selectedCell = cell;

		if (!firstSync && isLoaded())
			this.ammoSwapPending = true;
	}

	/**
	 * Swaps the ammo on a drawn weapon for one item from the selected cell, unless it is already the same ammo.
	 *
	 * @param gunner gunner whose inventory takes back the old ammo and provides the new one
	 */
	private void swapToSelectedAmmo(Player gunner) {
		if (!isLoaded())
			return;

		ItemStack wanted = getSelectedAmmoStack(gunner);

		if (!wanted.isEmpty() && ItemStack.isSameItemSameComponents(wanted, getLoadedAmmo()))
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
	private ItemStack getSelectedAmmoStack(Player gunner) {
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
	 * The sound plays at most once per {@link #SWAP_SOUND_COOLDOWN} ticks, so fast swapping cannot spam nearby players.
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

		if (this.tickCount - this.lastSwapSoundTick >= SWAP_SOUND_COOLDOWN) {
			this.lastSwapSoundTick = this.tickCount;
			level().playSound(null, getX(), getY(), getZ(), SoundEvents.CHISELED_BOOKSHELF_INSERT, SoundSource.PLAYERS, 1.0F, 0.8F);
		}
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

		if (!gunner.getAbilities().instabuild && !gunner.getInventory().add(ammo.copy()))
			gunner.drop(ammo.copy(), false);
	}

	/**
	 * Forgets the ammo bar selection when the gunner changes, see {@link #selectAmmoCell}.
	 *
	 * @param passenger entity that mounts the weapon
	 */
	@Override
	protected void addPassenger(Entity passenger) {
		super.addPassenger(passenger);
		this.selectedCell = -1;
	}

	/**
	 * Forgets the ammo bar selection when the gunner leaves (see {@link #selectAmmoCell}) and publishes the final aim,
	 * since clients stop following the gunner's rotation now.
	 *
	 * @param passenger entity that leaves the weapon
	 */
	@Override
	protected void removePassenger(Entity passenger) {
		super.removePassenger(passenger);
		this.selectedCell = -1;
		this.ammoSwapPending = false;

		if (!level().isClientSide)
			syncAim();
	}

	/**
	 * Starts the fire animation if the weapon is drawn. The projectile stays on the weapon until the animation
	 * releases it ({@link SiegeWeaponProperties#launchTicks()}) and is then launched by {@link #tick()}.
	 * A drawn weapon without ammo first takes it from the selected cell, so firing between two refill attempts
	 * ({@link #AMMO_REFILL_INTERVAL}) still launches it. If there is still no ammo, firing is a dry shot: the animation
	 * plays, the weapon ends up undrawn and the gunner gets a red chat message. Called on the server when the gunner
	 * presses the fire key.
	 *
	 * @param gunner player who pressed the fire key; must be riding this weapon
	 * @return whether firing started
	 */
	public boolean tryFire(Player gunner) {
		if (level().isClientSide || !isLoaded() || gunner.getVehicle() != this)
			return false;

		if (getLoadedAmmo().isEmpty())
			placeSelectedAmmo(gunner);

		if (getLoadedAmmo().isEmpty()) {
			gunner.sendSystemMessage(Component.translatable("message.obsidia.no_ammo_selected").withStyle(ChatFormatting.RED));
			level().playSound(null, getX(), getY(), getZ(), SoundEvents.CROSSBOW_SHOOT, SoundSource.PLAYERS, 0.8F, 1.2F);
		}

		this.firingGunner = gunner;
		setState(STATE_FIRING);
		triggerAnim(CONTROLLER, FIRE_TRIGGER);

		return true;
	}

	/**
	 * Launches the loaded ammo along the current aim (parallel to the gunner's view). With a gunner riding the weapon
	 * the projectile starts {@link #LAUNCH_BELOW_VIEW} below the gunner's view line, on the way from the ammo slot to
	 * that line, so it flies just under the crosshair; without a gunner it starts on the ammo slot. The weapon stays in
	 * the firing state until the fire animation ends.
	 */
	private void launchLoadedAmmo() {
		ItemStack ammo = getLoadedAmmo();

		if (!ammo.isEmpty())
			launch(this.firingGunner, ammo, getLaunchTail(this.firingGunner), getAimDirection());

		this.firingGunner = null;
		setLoadedAmmo(ItemStack.EMPTY);
	}

	/**
	 * Computes the aim direction from the base yaw, turret yaw and body pitch.
	 *
	 * @return normalized direction the weapon is aimed at
	 */
	public Vec3 getAimDirection() {
		return Vec3.directionFromRotation(getBodyPitch(), getYRot() + getTurretYaw());
	}

	/**
	 * Computes where the projectile's tail starts: the ammo slot moved towards the gunner's view line until it is
	 * {@link #LAUNCH_BELOW_VIEW} away from it. A slot already that close, or no gunner, leaves the slot unchanged.
	 * The view line is rebuilt from the seat at the current aim instead of the gunner's position: on the server the
	 * gunner is moved around the weapon only after the weapon ticks, so while the gunner turns that position still
	 * belongs to the previous yaw and would shift the line sideways.
	 *
	 * @param gunner the player who fired, may be null
	 * @return world position of the projectile's tail at launch
	 */
	protected Vec3 getLaunchTail(@Nullable Player gunner) {
		Vec3 slot = getAmmoSlotPosition();

		if (gunner == null || gunner.getVehicle() != this)
			return slot;

		Vec3 view = getAimDirection();
		Vec3 eye = position()
				.add(getSeatOffset(getYRot() + getTurretYaw()))
				.subtract(gunner.getVehicleAttachmentPoint(this))
				.add(0, gunner.getEyeHeight(), 0);
		Vec3 onView = eye.add(view.scale(slot.subtract(eye).dot(view)));
		Vec3 toSlot = slot.subtract(onView);
		double distance = toSlot.length();

		if (distance <= LAUNCH_BELOW_VIEW)
			return slot;

		return onView.add(toSlot.scale(LAUNCH_BELOW_VIEW / distance));
	}

	/**
	 * Computes where the ammo lies in the world from the properties and the current aim.
	 *
	 * @return world position of the {@code bolt_slot} bone, following the turret yaw and body pitch
	 */
	public Vec3 getAmmoSlotPosition() {
		float yaw = getYRot() + getTurretYaw();
		Vec3 forward = Vec3.directionFromRotation(getBodyPitch(), yaw);
		Vec3 up = Vec3.directionFromRotation(getBodyPitch() - 90.0F, yaw);

		return position()
				.add(0, this.properties.pitchPivotHeight(), 0)
				.add(forward.scale(this.properties.ammoSlotForward()))
				.add(up.scale(this.properties.ammoSlotUp()));
	}

	/**
	 * Right click mounts the weapon. Sneaking players, an occupied weapon and a dying weapon are ignored.
	 *
	 * @param player player who right clicked the weapon
	 * @param hand   hand used for the click, unused
	 * @return {@code PASS} when ignored or mounting failed, {@code CONSUME} when mounted on the server,
	 * {@code SUCCESS} on the client
	 */
	@Override
	public InteractionResult interact(Player player, InteractionHand hand) {
		if (player.isSecondaryUseActive() || isVehicle() || isDying())
			return InteractionResult.PASS;

		if (!level().isClientSide)
			return player.startRiding(this) ? InteractionResult.CONSUME : InteractionResult.PASS;

		return InteractionResult.SUCCESS;
	}

	/**
	 * Only a single player can operate the weapon, and not while it is dying.
	 *
	 * @param passenger entity trying to mount
	 * @return whether the weapon is free and not dying and the entity is a player
	 */
	@Override
	protected boolean canAddPassenger(Entity passenger) {
		return !isVehicle() && !isDying() && passenger instanceof Player;
	}

	/**
	 * Computes where the gunner stands relative to the weapon's position.
	 *
	 * @param yaw yaw in degrees the seat is placed behind
	 * @return the gunner's position offset: behind the turret along the given yaw
	 */
	protected Vec3 getSeatOffset(float yaw) {
		return new Vec3(0, this.properties.seatHeight(), -this.properties.seatDistance()).yRot(-yaw * Mth.DEG_TO_RAD);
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
		double feetY = getY() + this.properties.seatHeight() - passenger.getVehicleAttachmentPoint(this).y;

		return getY() - feetY;
	}

	/**
	 * Places the gunner behind the turret, so the gunner walks around the weapon together with the turret.
	 *
	 * @param passenger  the gunner
	 * @param dimensions dimensions of the weapon, unused
	 * @param scale      scale of the weapon, unused
	 * @return the seat offset behind the turret along the gunner's yaw
	 */
	@Override
	protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
		return getSeatOffset(passenger.getYRot());
	}

	/**
	 * Puts the dismounting gunner on the ground behind the weapon, at the seat position. Tries the seat block,
	 * one above and one below; falls back to vanilla behaviour if all of them are obstructed.
	 *
	 * @param passenger the dismounting gunner; its pose is set to the one that fits
	 * @return world position the gunner is put at
	 */
	@Override
	public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
		Vec3 seat = position().add(getSeatOffset(passenger.getYRot()).multiply(1, 0, 1));
		BlockPos seatPos = BlockPos.containing(seat);

		for (BlockPos pos : new BlockPos[] {seatPos, seatPos.above(), seatPos.below()}) {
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
	 * Clamps the gunner's pitch to the weapon limits. Called on the client when the gunner moves the mouse.
	 *
	 * @param passenger the gunner whose pitch is clamped
	 */
	@Override
	public void onPassengerTurned(Entity passenger) {
		passenger.setXRot(clampPitch(passenger.getXRot()));
		passenger.xRotO = clampPitch(passenger.xRotO);
	}

	/**
	 * Positions the gunner and keeps the pitch clamp applied on both sides.
	 *
	 * @param passenger    the gunner
	 * @param moveFunction function that moves the passenger to its attachment position
	 */
	@Override
	protected void positionRider(Entity passenger, MoveFunction moveFunction) {
		super.positionRider(passenger, moveFunction);
		onPassengerTurned(passenger);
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
	 * The weapon is solid, like a boat.
	 *
	 * @return always {@code true}
	 */
	@Override
	public boolean canBeCollidedWith() {
		return true;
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
	 * A creative player's melee hit breaks it at once, dropping the weapon item and the loaded ammo. The gunner cannot
	 * damage their own weapon. The hurt flash event and sound are sent at most once per {@link #HURT_FLASH_TICKS}
	 * ticks, so damage every tick (lava, cactus) or a volley of arrows does not flood clients with them.
	 *
	 * @param source source of the damage
	 * @param amount amount of damage
	 * @return whether the damage was accepted: {@code false} for invulnerability, a dying weapon, the gunner's own hits
	 * and survival melee hits, {@code true} otherwise
	 */
	@Override
	public boolean hurt(DamageSource source, float amount) {
		if (isInvulnerableTo(source) || isDying())
			return false;

		if (level().isClientSide || isRemoved())
			return true;

		Entity attacker = source.getEntity();

		if (attacker != null && hasPassenger(attacker))
			return false;

		if (attacker instanceof Player player && player.getAbilities().instabuild && source.isDirect()) {
			destroy(true);
			return true;
		}

		if (attacker instanceof Player && source.isDirect())
			return false;

		setHealth(getHealth() - amount);
		gameEvent(GameEvent.ENTITY_DAMAGE, attacker);

		if (this.tickCount - this.lastHurtEffectTick >= HURT_FLASH_TICKS) {
			this.lastHurtEffectTick = this.tickCount;
			level().broadcastEntityEvent(this, HURT_EVENT);
			level().playSound(null, getX(), getY(), getZ(), SoundEvents.WOOD_HIT, SoundSource.NEUTRAL, 1.0F, 1.0F);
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
		resetBreaking();
		ejectPassengers();
		level().broadcastEntityEvent(this, DEATH_EVENT);
		level().playSound(null, getX(), getY(), getZ(), SoundEvents.WOOD_BREAK, SoundSource.NEUTRAL, 1.0F, 1.0F);
	}

	/**
	 * Checks whether the weapon was destroyed by damage and is playing its death. Known to clients through an entity
	 * event.
	 *
	 * @return whether the weapon is dying
	 */
	public boolean isDying() {
		return this.deathTicks >= 0;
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
	 * A dying weapon is not saved, so it does not come back with zero health after the chunk reloads.
	 *
	 * @return whether the weapon should be saved
	 */
	@Override
	public boolean shouldBeSaved() {
		return super.shouldBeSaved() && !isDying();
	}

	/**
	 * Handles entity events sent by the server: the hurt event starts the red damage flash, the death event starts
	 * the death on clients and the poof event spawns the smoke the weapon vanishes in, as for mobs.
	 *
	 * @param id event id
	 */
	@Override
	public void handleEntityEvent(byte id) {
		switch (id) {
			case HURT_EVENT -> this.lastHurtTick = this.tickCount;
			case DEATH_EVENT -> this.deathTicks = 0;
			case POOF_EVENT -> makePoofParticles();
			default -> super.handleEntityEvent(id);
		}
	}

	/**
	 * Spawns the smoke a dead mob vanishes in, over the weapon's bounding box.
	 */
	private void makePoofParticles() {
		for (int i = 0; i < 20; i++) {
			level().addParticle(ParticleTypes.POOF, getRandomX(1.0), getRandomY(), getRandomZ(1.0),
					this.random.nextGaussian() * 0.02, this.random.nextGaussian() * 0.02, this.random.nextGaussian() * 0.02);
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
	 * @param dropItems whether to drop the weapon item and the loaded ammo, if any
	 */
	protected void destroy(boolean dropItems) {
		level().playSound(null, getX(), getY(), getZ(), SoundEvents.WOOD_BREAK, SoundSource.NEUTRAL, 1.0F, 1.0F);

		if (dropItems) {
			spawnAtLocation(new ItemStack(getItem()));

			if (!getLoadedAmmo().isEmpty())
				spawnAtLocation(getLoadedAmmo().copy());
		}

		setLoadedAmmo(ItemStack.EMPTY);

		ejectPassengers();
		discard();
	}

	/**
	 * A single controller drives both animations.
	 * <ul>
	 *     <li>{@link #STATE_UNLOADED}: no animation; the controller is reset so the next reload starts from the beginning.</li>
	 *     <li>{@link #STATE_RELOADING}: plays the reload animation and holds its last frame. The animation freezes on
	 *     its current frame while drawing is paused ({@link #isDrawingPaused()}) and continues from it afterwards.</li>
	 *     <li>{@link #STATE_LOADED}: the same reload animation at a huge speed, so it jumps straight to the last frame.</li>
	 *     <li>Firing: the fire animation is a GeckoLib triggered animation started on the server ({@link #tryFire}),
	 *     the usual way to play one-shot animations: the trigger reaches clients as its own packet, while the firing
	 *     state often lasts a single tick and may never be synced. It holds its last frame (the released pose) until
	 *     {@link #tryReload} stops it. Otherwise, once it ends, the controller would fall back to the synced state:
	 *     a client that has not yet learned the weapon is unloaded would show the drawn pose again, and stopping the
	 *     controller afterwards makes GeckoLib ease the bones back to rest over several ticks, a slowed down ending.
	 *     The speed-up is off while the triggered animation plays, for the same reason.</li>
	 * </ul>
	 *
	 * @param controllers registrar the animation controller is added to
	 */
	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
		AnimationController<SiegeWeaponEntity> controller = new PausableAnimationController<>(this, CONTROLLER, 0, SiegeWeaponEntity::isDrawingPaused, state -> switch (getState()) {
			case STATE_RELOADING, STATE_LOADED -> state.setAndContinue(this.reloadAnimation);
			case STATE_FIRING -> state.setAndContinue(this.fireAnimation);
			default -> {
				state.getController().forceAnimationReset();
				yield PlayState.STOP;
			}
		});

		controller.triggerableAnim(FIRE_TRIGGER, this.fireAnimation);
		controller.setAnimationSpeedHandler(weapon -> weapon.isLoaded() && !controller.isPlayingTriggeredAnimation() ? 10000.0 : 1.0);
		controllers.add(controller);
	}

	/**
	 * Keeps GeckoLib updating the animation time while the game is paused. The time comes from the entity's tick count,
	 * which is frozen on pause anyway, so nothing moves; but without it GeckoLib stops updating the time shared by the
	 * model of all weapons of a type, and every weapon is posed with the time of the last one drawn before the pause
	 * (a drawn weapon could show its relaxed pose behind the pause menu).
	 *
	 * @return always {@code true}
	 */
	@Override
	public boolean shouldPlayAnimsWhileGamePaused() {
		return true;
	}

	/**
	 * Returns the GeckoLib animation cache.
	 *
	 * @return the GeckoLib animation cache of this weapon
	 */
	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return this.geoCache;
	}
}
