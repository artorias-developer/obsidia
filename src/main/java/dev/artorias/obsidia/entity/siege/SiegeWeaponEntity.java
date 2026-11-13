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

import java.util.Arrays;

public abstract class SiegeWeaponEntity extends Entity implements GeoEntity {
	public static final byte STATE_UNLOADED = 0;
	public static final byte STATE_RELOADING = 1;
	public static final byte STATE_LOADED = 2;
	public static final byte STATE_FIRING = 3;

	public static final int AMMO_BAR_SIZE = 4;
	public static final int AMMO_REFILL_INTERVAL = 5;
	public static final int SWAP_SOUND_COOLDOWN = 4;
	public static final int BREAK_STAGES = 10;

	private static final String CONTROLLER = "main";
	private static final String FIRE_TRIGGER = "fire";

	private static final EntityDataAccessor<Byte> DATA_STATE =
			SynchedEntityData.defineId(SiegeWeaponEntity.class, EntityDataSerializers.BYTE);
	private static final EntityDataAccessor<Float> DATA_TURRET_YAW =
			SynchedEntityData.defineId(SiegeWeaponEntity.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Float> DATA_BODY_PITCH =
			SynchedEntityData.defineId(SiegeWeaponEntity.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Float> DATA_HEALTH =
			SynchedEntityData.defineId(SiegeWeaponEntity.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<ItemStack> DATA_AMMO =
			SynchedEntityData.defineId(SiegeWeaponEntity.class, EntityDataSerializers.ITEM_STACK);
	private static final EntityDataAccessor<Byte> DATA_BREAK_STAGE =
			SynchedEntityData.defineId(SiegeWeaponEntity.class, EntityDataSerializers.BYTE);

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

	/**
	 * Base class for mountable, aimable weapons placed in the world (ballista, catapult, cannon...).
	 * <p>
	 * It handles mounting, aiming ({@code turret} bone follows the gunner's yaw, {@code body} bone the pitch),
	 * health, manual loading from the gunner's inventory, the reload/fire state machine with its animations,
	 * dismounting behind the weapon and saving. Subclasses provide the item, the accepted ammo and the projectile.
	 */
	protected SiegeWeaponEntity(EntityType<? extends SiegeWeaponEntity> type, Level level, SiegeWeaponProperties properties) {
		super(type, level);
		this.properties = properties;
		this.reloadAnimation = RawAnimation.begin().thenPlayAndHold("animation." + properties.name() + ".reload");
		this.fireAnimation = RawAnimation.begin().thenPlayAndHold("animation." + properties.name() + ".fire");
		this.blocksBuilding = true;
		this.entityData.set(DATA_HEALTH, properties.maxHealth());
	}

	/**
	 * @return the item that places this weapon; dropped when broken and given by middle click
	 */
	protected abstract Item getItem();

	/**
	 * @return whether the stack can be loaded into this weapon
	 */
	public abstract boolean isAmmo(ItemStack stack);

	/**
	 * Creates the projectile for one item of ammo without positioning or spawning it.
	 * Also used on the client to render the ammo lying on the weapon, so it must not have side effects.
	 */
	public abstract Projectile createProjectile(ItemStack ammo);

	/**
	 * Positions, aims and spawns the projectile. Called on the server when the fire animation ends.
	 *
	 * @param gunner    the player who fired, may be null if they left the world meanwhile
	 * @param ammo      the loaded ammo item
	 * @param tail      world position of the ammo slot, where the projectile's tail lies
	 * @param direction normalized aim direction
	 */
	protected abstract void launch(@Nullable Player gunner, ItemStack ammo, Vec3 tail, Vec3 direction);

	/**
	 * Defines synced data: loading state, the resting aim (turret yaw in world space and body pitch, degrees),
	 * health, the ammo currently lying on the weapon and the breaking stage. All of it changes rarely, so with
	 * vanilla's change-only syncing these cost almost no bandwidth.
	 */
	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(DATA_STATE, STATE_UNLOADED);
		builder.define(DATA_TURRET_YAW, 0.0F);
		builder.define(DATA_BODY_PITCH, 0.0F);
		builder.define(DATA_HEALTH, 1.0F);
		builder.define(DATA_AMMO, ItemStack.EMPTY);
		builder.define(DATA_BREAK_STAGE, (byte)-1);
	}

	/**
	 * @return one of {@link #STATE_UNLOADED}, {@link #STATE_RELOADING}, {@link #STATE_LOADED}, {@link #STATE_FIRING}
	 */
	public byte getState() {
		return this.entityData.get(DATA_STATE);
	}

	/**
	 * Switches the state and restarts the tick counter of the new state.
	 */
	protected void setState(byte state) {
		this.entityData.set(DATA_STATE, state);
		this.stateTicks = 0;
	}

	/**
	 * @return whether the weapon is drawn; it can fire once ammo is on it
	 */
	public boolean isLoaded() {
		return getState() == STATE_LOADED;
	}

	/**
	 * @return the ammo lying on the weapon from the end of drawing until it is launched, or an empty stack
	 */
	public ItemStack getLoadedAmmo() {
		return this.entityData.get(DATA_AMMO);
	}

	/**
	 * Sets the ammo lying on the weapon.
	 */
	protected void setLoadedAmmo(ItemStack ammo) {
		this.entityData.set(DATA_AMMO, ammo);
	}

	/**
	 * @return current health points
	 */
	public float getHealth() {
		return this.entityData.get(DATA_HEALTH);
	}

	/**
	 * Sets health, clamped between 0 and the maximum.
	 */
	public void setHealth(float health) {
		this.entityData.set(DATA_HEALTH, Mth.clamp(health, 0.0F, getMaxHealth()));
	}

	/**
	 * @return maximum health points
	 */
	public float getMaxHealth() {
		return this.properties.maxHealth();
	}

	/**
	 * Turret yaw relative to the base, in degrees. The server tracks the live aim every tick; clients only receive it
	 * when the gunner leaves (while someone is mounted, clients draw the turret from the gunner's own rotation,
	 * which they already get), so aiming does not cost a packet per tick.
	 * <p>
	 * The synced value is the turret's world yaw, not the relative one: clients receive the base yaw rounded to
	 * 1/256 of a turn, so a relative yaw computed against the server's exact base yaw would turn the turret by up to
	 * 1.4 degrees once the gunner leaves.
	 */
	public float getTurretYaw() {
		return level().isClientSide ? Mth.wrapDegrees(this.entityData.get(DATA_TURRET_YAW) - getYRot()) : this.turretYaw;
	}

	/**
	 * Body pitch in degrees, negative is up. Synced like {@link #getTurretYaw()}.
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
	 */
	public float clampPitch(float pitch) {
		return Mth.clamp(pitch, this.properties.minPitch(), this.properties.maxPitch());
	}

	/**
	 * Finds the first {@link #AMMO_BAR_SIZE} inventory stacks this weapon accepts, in inventory order
	 * (hotbar first, then the main inventory). This is what the gunner's ammo bar shows.
	 *
	 * @return inventory slot indices, at most {@link #AMMO_BAR_SIZE}
	 */
	public int[] findAmmoSlots(Inventory inventory) {
		int[] slots = new int[AMMO_BAR_SIZE];
		int count = 0;

		for (int slot = 0; slot < inventory.items.size() && count < AMMO_BAR_SIZE; slot++) {
			if (isAmmo(inventory.items.get(slot)))
				slots[count++] = slot;
		}

		return Arrays.copyOf(slots, count);
	}

	/**
	 * Restores health, whether the weapon is drawn, the ammo on it and the aim.
	 * A reload in progress is not saved, the weapon comes back undrawn.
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
	 * Server side logic.
	 * <ul>
	 *     <li>Simple gravity, so the weapon falls when the block below is removed.</li>
	 *     <li>Advances breaking by a player holding the attack key, see {@link #startBreaking}.</li>
	 *     <li>Copies the gunner's rotation into the server-side aim (see {@link #getTurretYaw()}).</li>
	 *     <li>Applies at most one ammo swap per tick, however many selection packets arrived.</li>
	 *     <li>Reloading draws the weapon empty; after {@link SiegeWeaponProperties#reloadTicks()} it is drawn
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

		if (level().isClientSide)
			return;

		if (!isNoGravity())
			setDeltaMovement(getDeltaMovement().add(0, -0.04, 0));

		move(MoverType.SELF, getDeltaMovement());
		setDeltaMovement(getDeltaMovement().multiply(0.5, 0.98, 0.5));

		if (onGround())
			setDeltaMovement(Vec3.ZERO);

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

		this.stateTicks++;

		switch (getState()) {
			case STATE_RELOADING -> {
				if (this.stateTicks >= this.properties.reloadTicks()) {
					setState(STATE_LOADED);
					level().playSound(null, getX(), getY(), getZ(), SoundEvents.CROSSBOW_LOADING_END, SoundSource.PLAYERS, 1.0F, 0.6F);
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
	 * @return the crack stage to draw, 0 to {@link #BREAK_STAGES} - 1, or -1 when nobody is breaking the weapon.
	 * Only the stage is synced, not the exact progress, so breaking sends at most {@link #BREAK_STAGES} updates.
	 */
	public int getBreakStage() {
		return this.entityData.get(DATA_BREAK_STAGE);
	}

	/**
	 * Stores the breaking progress on the server and syncs the matching crack stage.
	 */
	private void setBreakProgress(float progress) {
		this.breakProgress = progress;
		this.entityData.set(DATA_BREAK_STAGE, (byte)(progress < 0.0F ? -1 : Math.min((int)(progress * BREAK_STAGES), BREAK_STAGES - 1)));
	}

	/**
	 * @return the block whose tool rules and particles the weapon uses when broken by hand (axes are the effective tool)
	 */
	protected BlockState getBreakingReferenceState() {
		return Blocks.OAK_PLANKS.defaultBlockState();
	}

	/**
	 * Starts breaking the weapon like a block while the player holds the attack key. Another player taking over
	 * restarts the progress. Called on the server from the client's breaking packets, so reach is checked right away.
	 */
	public void startBreaking(Player player) {
		if (level().isClientSide || player.isCreative() || player.isSpectator() || player.getVehicle() == this
				|| this.breaker == player || !player.canInteractWithEntity(this, 1.0))
			return;

		this.breaker = player;
		setBreakProgress(0.0F);
	}

	/**
	 * Stops breaking and resets the progress, like releasing the attack key on a block.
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
	 * Advances breaking at the speed a block of {@link SiegeWeaponProperties#breakHardness()} would break with the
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
		float perTick = player.getDestroySpeed(reference) / this.properties.breakHardness()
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
	 * @return whether drawing started
	 */
	public boolean tryReload(Player gunner) {
		if (level().isClientSide || getState() != STATE_UNLOADED || gunner.getVehicle() != this)
			return false;

		stopTriggeredAnim(CONTROLLER, FIRE_TRIGGER);
		setState(STATE_RELOADING);
		level().playSound(null, getX(), getY(), getZ(), SoundEvents.CROSSBOW_LOADING_START.value(), SoundSource.PLAYERS, 1.0F, 0.6F);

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
	 * @param cell ammo bar cell, 0 to {@link #AMMO_BAR_SIZE} - 1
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
	 * @return the inventory stack in the gunner's selected ammo bar cell, or an empty stack
	 */
	private ItemStack getSelectedAmmoStack(Player gunner) {
		int[] slots = findAmmoSlots(gunner.getInventory());

		return this.selectedCell >= 0 && this.selectedCell < slots.length
				? gunner.getInventory().items.get(slots[this.selectedCell])
				: ItemStack.EMPTY;
	}

	/**
	 * Takes one item from the selected ammo bar cell and puts it on the weapon. Creative players do not spend ammo.
	 * The sound plays at most once per {@link #SWAP_SOUND_COOLDOWN} ticks, so fast swapping cannot spam nearby players.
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
			level().playSound(null, getX(), getY(), getZ(), SoundEvents.CROSSBOW_LOADING_MIDDLE.value(), SoundSource.PLAYERS, 1.0F, 0.8F);
		}
	}

	/**
	 * Gives the ammo on the weapon back to the gunner (dropped if the inventory is full).
	 * Creative players get nothing back, since they did not spend it.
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
	 */
	@Override
	protected void addPassenger(Entity passenger) {
		super.addPassenger(passenger);
		this.selectedCell = -1;
	}

	/**
	 * Forgets the ammo bar selection when the gunner leaves (see {@link #selectAmmoCell}) and publishes the final aim,
	 * since clients stop following the gunner's rotation now.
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
	 * Firing a drawn weapon without ammo is a dry shot: the animation plays, the weapon ends up undrawn
	 * and the gunner gets a red chat message. Called on the server when the gunner presses the fire key.
	 *
	 * @return whether firing started
	 */
	public boolean tryFire(Player gunner) {
		if (level().isClientSide || !isLoaded() || gunner.getVehicle() != this)
			return false;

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
	 * Launches the loaded ammo from the ammo slot along the current aim. The weapon stays in the firing state
	 * until the fire animation ends.
	 */
	private void launchLoadedAmmo() {
		ItemStack ammo = getLoadedAmmo();

		if (!ammo.isEmpty())
			launch(this.firingGunner, ammo, getAmmoSlotPosition(), getAimDirection());

		this.firingGunner = null;
		setLoadedAmmo(ItemStack.EMPTY);
	}

	/**
	 * @return normalized direction the weapon is aimed at
	 */
	public Vec3 getAimDirection() {
		return Vec3.directionFromRotation(getBodyPitch(), getYRot() + getTurretYaw());
	}

	/**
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
	 * Right click mounts the weapon. Sneaking players and an occupied weapon are ignored.
	 */
	@Override
	public InteractionResult interact(Player player, InteractionHand hand) {
		if (player.isSecondaryUseActive() || isVehicle())
			return InteractionResult.PASS;

		if (!level().isClientSide)
			return player.startRiding(this) ? InteractionResult.CONSUME : InteractionResult.PASS;

		return InteractionResult.SUCCESS;
	}

	/**
	 * Only a single player can operate the weapon.
	 */
	@Override
	protected boolean canAddPassenger(Entity passenger) {
		return !isVehicle() && passenger instanceof Player;
	}

	/**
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
	 */
	public double getStandingGunnerRenderOffset(Entity passenger) {
		double feetY = getY() + this.properties.seatHeight() - passenger.getVehicleAttachmentPoint(this).y;

		return getY() - feetY;
	}

	/**
	 * Places the gunner behind the turret, so the gunner walks around the weapon together with the turret.
	 */
	@Override
	protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
		return getSeatOffset(passenger.getYRot());
	}

	/**
	 * Puts the dismounting gunner on the ground behind the weapon, at the seat position. Tries the seat block,
	 * one above and one below; falls back to vanilla behaviour if all of them are obstructed.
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
	 */
	@Override
	public void onPassengerTurned(Entity passenger) {
		passenger.setXRot(clampPitch(passenger.getXRot()));
		passenger.xRotO = clampPitch(passenger.xRotO);
	}

	/**
	 * Positions the gunner and keeps the pitch clamp applied on both sides.
	 */
	@Override
	protected void positionRider(Entity passenger, MoveFunction moveFunction) {
		super.positionRider(passenger, moveFunction);
		onPassengerTurned(passenger);
	}

	/**
	 * Lets players target the weapon to mount or damage it.
	 */
	@Override
	public boolean isPickable() {
		return !isRemoved();
	}

	/**
	 * The weapon is solid, like a boat.
	 */
	@Override
	public boolean canBeCollidedWith() {
		return true;
	}

	/**
	 * The weapon cannot be pushed by entities.
	 */
	@Override
	public boolean isPushable() {
		return false;
	}

	/**
	 * Middle click in creative gives the weapon item.
	 */
	@Override
	public ItemStack getPickResult() {
		return new ItemStack(getItem());
	}

	/**
	 * Damage from projectiles, explosions, mobs, fire and so on reduces health; at zero the weapon is destroyed
	 * completely and drops nothing. A survival player's melee hit does no damage: players take the weapon apart
	 * by holding the attack key instead ({@link #startBreaking}). A creative player breaks it with one hit,
	 * dropping the weapon item and the loaded ammo. The gunner cannot damage their own weapon.
	 */
	@Override
	public boolean hurt(DamageSource source, float amount) {
		if (isInvulnerableTo(source))
			return false;

		if (level().isClientSide || isRemoved())
			return true;

		Entity attacker = source.getEntity();

		if (attacker != null && hasPassenger(attacker))
			return false;

		if (attacker instanceof Player player && player.getAbilities().instabuild) {
			destroy(true);
			return true;
		}

		if (attacker instanceof Player && source.isDirect())
			return false;

		setHealth(getHealth() - amount);
		gameEvent(GameEvent.ENTITY_DAMAGE, attacker);
		level().playSound(null, getX(), getY(), getZ(), SoundEvents.WOOD_HIT, SoundSource.NEUTRAL, 1.0F, 1.0F);

		if (getHealth() <= 0.0F)
			destroy(false);

		return true;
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
	 *     <li>{@link #STATE_RELOADING}: plays the reload animation and holds its last frame.</li>
	 *     <li>{@link #STATE_LOADED}: the same reload animation at a huge speed, so it jumps straight to the last frame.</li>
	 *     <li>Firing: the fire animation is a GeckoLib triggered animation started on the server ({@link #tryFire}),
	 *     the usual way to play one-shot animations: the trigger reaches clients as its own packet, while the firing
	 *     state often lasts a single tick and may never be synced. It holds its last frame (the released pose) until
	 *     {@link #tryReload} stops it. Otherwise, once it ends, the controller would fall back to the synced state:
	 *     a client that has not yet learned the weapon is unloaded would show the drawn pose again, and stopping the
	 *     controller afterwards makes GeckoLib ease the bones back to rest over several ticks, a slowed down ending.
	 *     The speed-up is off while the triggered animation plays, for the same reason.</li>
	 * </ul>
	 */
	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
		AnimationController<SiegeWeaponEntity> controller = new AnimationController<>(this, CONTROLLER, 0, state -> switch (getState()) {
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
	 */
	@Override
	public boolean shouldPlayAnimsWhileGamePaused() {
		return true;
	}

	/**
	 * @return the GeckoLib animation cache of this weapon
	 */
	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return this.geoCache;
	}
}
