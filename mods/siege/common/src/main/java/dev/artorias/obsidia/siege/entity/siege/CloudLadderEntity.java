package dev.artorias.obsidia.siege.entity.siege;

import dev.artorias.obsidia.core.api.ModelUnits;
import dev.artorias.obsidia.core.model.ModelAnimation;
import dev.artorias.obsidia.core.model.ModelPose;
import dev.artorias.obsidia.siege.config.CloudLadderConfig;
import dev.artorias.obsidia.siege.config.SiegeConfig;
import dev.artorias.obsidia.siege.entity.projectile.base.SiegeProjectileEntity;
import dev.artorias.obsidia.siege.entity.siege.base.AdjustableWeapon;
import dev.artorias.obsidia.siege.entity.siege.base.ReloadSounds;
import dev.artorias.obsidia.siege.entity.siege.base.SiegeWeaponEntity;
import dev.artorias.obsidia.siege.entity.siege.base.SiegeWeaponProperties;
import dev.artorias.obsidia.siege.registry.ModItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Cloud ladder: a wheeled cart carrying a two-part ladder whose upper part slides out along the lower one. It is
 * unarmed ({@link SiegeWeaponProperties#armed()} false): its gunner stands beside the cart, turns it after the view
 * at a limited speed, rolls it with the movement keys and changes the length of the ladder while holding the increase
 * or the decrease key ({@link AdjustableWeapon}).
 * <p>
 * The length is the extension, 0 (the upper part rests on the lower one) to 1 (the upper part slid out by
 * {@link #EXTENSION_PIXELS} until its shoe meets the collar). The server changes it every tick while the gunner holds a
 * key, at the speed of the settings ({@link CloudLadderConfig#lengthChangeSpeed}), and syncs only the extension where
 * a change started or stopped, the direction and the speed; every client changes its own copy at the same speed from
 * them, so nothing is sent while the ladder moves and every player sees it move alike. The model ({@code extend}
 * animation) and the hitboxes of the upper part follow the extension.
 */
public class CloudLadderEntity extends SiegeWeaponEntity implements AdjustableWeapon {
    /**
     * Tuning of the cloud ladder. Positions match {@code geo/entity/cloud_ladder.geo.json} in its rest pose: the whole
     * cart turns with its root bone {@code cloud_ladder} around the origin, the wheels (radius 6 pixels, like the ram's)
     * turn around their axles. The gunner stands on the ground behind the cart on its left: 44 pixels behind the
     * origin, clear of the push bar (its back 39 pixels behind it), and 23 pixels left of it. The model has no pitch bone, so
     * the pitch limits only let the gunner look up and down freely. The weapon is unarmed, so the reload and fire
     * timings stay at their unused defaults.
     */
    public static final SiegeWeaponProperties PROPERTIES = SiegeWeaponProperties.builder("cloud_ladder")
            .aimBones("cloud_ladder", null)
            .unarmed()
            .pitch(-90, 90)
            .turnSpeed(30, 0)
            .rolling(1.0F, 6.0)
            .seat(44.0 / ModelUnits.PIXELS_PER_BLOCK, 0.6, -23.0 / ModelUnits.PIXELS_PER_BLOCK)
            .maxHealth(160)
            .build();
    /**
     * How far the upper part slides out along the ladder at full extension, in pixels: the movement of
     * {@code ladder_top} in the {@code extend} animation.
     */
    public static final double EXTENSION_PIXELS = 54.0;
    /**
     * Name of the animation that slides the upper part out, played from its first to its last frame as the extension
     * goes from 0 to 1.
     */
    public static final String EXTEND_ANIMATION = "animation.cloud_ladder.extend";
    /**
     * Ticks a ladder on autopilot without a gunner rests at either end before it starts sliding the other way.
     */
    public static final int AUTOPILOT_HOLD_TICKS = 20;
    /**
     * Distance between two rungs of the ladder, in pixels: every time the upper part slides this far, clients play the
     * sounds of a rung passing ({@link #playSlideSounds()}).
     */
    public static final double RUNG_SPACING_PIXELS = 8.0;

    private static final EntityDataAccessor<Float> DATA_EXTENSION =
            SynchedEntityData.defineId(CloudLadderEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Byte> DATA_LENGTH_CHANGE =
            SynchedEntityData.defineId(CloudLadderEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Float> DATA_LENGTH_CHANGE_STEP =
            SynchedEntityData.defineId(CloudLadderEntity.class, EntityDataSerializers.FLOAT);
    private static final float RATCHET_SOUND_VOLUME = 0.6F;
    private static final float RATCHET_OUT_SOUND_PITCH = 0.9F;
    private static final float RATCHET_IN_SOUND_PITCH = 0.7F;
    private static final float STOP_SOUND_VOLUME = 1.0F;
    private static final float STOP_SOUND_PITCH = 0.7F;
    private static final String EXTENSION_TAG = "Extension";

    @Nullable
    private final ModelAnimation extendAnimation;
    private float extension;
    private int lengthChange;
    @Nullable
    private Player adjustingPlayer;
    private int lengthSettingsVersion;
    private int autopilotHoldTicks;
    private float clientExtension;
    private float clientExtensionO;
    private boolean clientSliding;

    /**
     * Creates a cloud ladder with {@link #PROPERTIES}, folded. On the server the speed of the length change is taken
     * from the settings and synced.
     *
     * @param type  entity type of the cloud ladder
     * @param level level the cloud ladder exists in
     */
    public CloudLadderEntity(EntityType<? extends CloudLadderEntity> type, Level level) {
        super(type, level, PROPERTIES);
        this.extendAnimation = getModelShape().animation(EXTEND_ANIMATION);

        if (!level.isClientSide)
            applyLengthSettings();
    }

    /**
     * Defines the synced data of the base and of the length: the extension where the last change started or stopped,
     * the direction of the change (1 out, -1 in, 0 none) and the change of the extension per tick. They change only
     * when the gunner presses or releases a key, the ladder reaches a limit or the settings change.
     *
     * @param builder synced data builder the entries are added to
     */
    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_EXTENSION, 0.0F);
        builder.define(DATA_LENGTH_CHANGE, (byte) 0);
        builder.define(DATA_LENGTH_CHANGE_STEP, 0.0F);
    }

    /**
     * On a client, a new extension or direction of the change sets the client's own extension to the synced one, from
     * where it goes on changing by itself; before the first tick (the data a client gets with a ladder it starts
     * tracking) also the previous one, so the ladder is drawn where it is instead of sliding out from 0.
     *
     * @param key synced data entry that changed
     */
    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);

        if (!level().isClientSide || !DATA_EXTENSION.equals(key) && !DATA_LENGTH_CHANGE.equals(key))
            return;

        this.clientExtension = this.entityData.get(DATA_EXTENSION);

        if (this.tickCount == 0)
            this.clientExtensionO = this.clientExtension;
    }

    /**
     * Starts or stops changing the length for the gunner or a player operating the ladder from outside; the keys of a
     * second player outside do nothing while the first one changes it. A direction towards a limit already reached does
     * nothing.
     *
     * @param player    player who pressed or released the keys; ignored unless {@link #canOperate} and {@link #isPermitted}
     * @param direction 1 to slide the upper part out, -1 to slide it in, 0 to stop
     */
    @Override
    public void adjust(Player player, int direction) {
        if (isDying() || !canOperate(player) || this.adjustingPlayer != null && this.adjustingPlayer != player && getGunner() != player)
            return;

        int wanted = Integer.signum(direction);

        if (wanted > 0 && this.extension >= 1.0F || wanted < 0 && this.extension <= 0.0F)
            wanted = 0;

        if (wanted != 0 && !isPermitted(player))
            wanted = 0;

        this.adjustingPlayer = wanted != 0 ? player : null;
        setLengthChange(wanted);
    }

    /**
     * Sets the direction of the length change and syncs it with the extension it starts or stops at.
     *
     * @param direction 1 out, -1 in, 0 none
     */
    private void setLengthChange(int direction) {
        if (direction == this.lengthChange)
            return;

        this.lengthChange = direction;
        this.entityData.set(DATA_EXTENSION, this.extension);
        this.entityData.set(DATA_LENGTH_CHANGE, (byte) direction);
    }

    /**
     * Takes the speed of the length change from the settings, remembering their version, and syncs it as the change
     * of the extension per tick.
     */
    private void applyLengthSettings() {
        this.lengthSettingsVersion = SiegeConfig.FILE.getVersion();
        this.entityData.set(DATA_LENGTH_CHANGE_STEP, (float) (getConfig().getLengthChangeSpeedPerTick() * ModelUnits.PIXELS_PER_BLOCK
                / EXTENSION_PIXELS));
    }

    /**
     * Runs the base tick, then changes the length: on the server while the player who started the change may still
     * operate the ladder ({@link #canOperate}; for a change of the autopilot: while nobody does) and the ladder is alive, stopping at the
     * limits, and slides a resting ladder on autopilot ({@link #tickAutopilotLength()}); on a client by the synced direction and
     * speed alone, stopping at the limits too, and playing the sliding sounds ({@link #playSlideSounds()}). A changed speed in the settings is applied on the server once it
     * changes, comparing one number per tick.
     */
    @Override
    public void tick() {
        super.tick();

        if (isRemoved())
            return;

        if (level().isClientSide) {
            this.clientExtensionO = this.clientExtension;
            this.clientExtension = step(this.clientExtension, this.entityData.get(DATA_LENGTH_CHANGE));
            playSlideSounds();
            return;
        }

        if (this.lengthSettingsVersion != SiegeConfig.FILE.getVersion())
            applyLengthSettings();

        if (this.lengthChange == 0) {
            tickAutopilotLength();
            return;
        }

        if (isDying() || (this.adjustingPlayer != null ? !canOperate(this.adjustingPlayer) : getGunner() != null)) {
            this.adjustingPlayer = null;
            setLengthChange(0);
            return;
        }

        this.extension = step(this.extension, this.lengthChange);

        if (this.extension <= 0.0F || this.extension >= 1.0F) {
            this.adjustingPlayer = null;
            setLengthChange(0);
        }
    }

    /**
     * Plays the sounds of the upper part sliding on this client, derived from its own extension, so the server sends
     * nothing for them and every player hears them at the same rungs: on the first tick the upper part slides and each
     * time the extension of this tick passes a rung ({@link #RUNG_SPACING_PIXELS}), a ratchet click, higher when
     * sliding out than when sliding in, so the sound starts with the movement; when it
     * reaches either end, the thud of scaffolding set down. A synced extension taken in
     * between ({@link #onSyncedDataUpdated}) is never heard, because only the change made by the tick counts.
     */
    private void playSlideSounds() {
        boolean started = !this.clientSliding;

        this.clientSliding = this.clientExtension != this.clientExtensionO;

        if (!this.clientSliding)
            return;

        if (this.clientExtension <= 0.0F || this.clientExtension >= 1.0F) {
            level().playLocalSound(getX(), getY(), getZ(), SoundEvents.SCAFFOLDING_PLACE, SoundSource.NEUTRAL, STOP_SOUND_VOLUME,
                    STOP_SOUND_PITCH, false);
            return;
        }

        double rungs = EXTENSION_PIXELS / RUNG_SPACING_PIXELS;

        if (!started && Mth.floor(this.clientExtension * rungs) == Mth.floor(this.clientExtensionO * rungs))
            return;

        float ratchetPitch = this.clientExtension > this.clientExtensionO ? RATCHET_OUT_SOUND_PITCH : RATCHET_IN_SOUND_PITCH;

        level().playLocalSound(getX(), getY(), getZ(), SoundEvents.CROSSBOW_LOADING_MIDDLE.value(), SoundSource.NEUTRAL,
                RATCHET_SOUND_VOLUME, ratchetPitch, false);
    }

    /**
     * Slides the ladder of a load test out and in by itself: a ladder on autopilot ({@link #isAutopilot()}) without a
     * gunner that rests at an end for {@link #AUTOPILOT_HOLD_TICKS} starts moving to the other end, through the same
     * synced change as a gunner's, so clients follow it without further packets. Called on the server only while the
     * length does not change.
     */
    private void tickAutopilotLength() {
        if (!isAutopilot() || getGunner() != null || isDying()) {
            this.autopilotHoldTicks = 0;
            return;
        }

        if (++this.autopilotHoldTicks < AUTOPILOT_HOLD_TICKS)
            return;

        this.autopilotHoldTicks = 0;
        this.adjustingPlayer = null;
        setLengthChange(this.extension >= 1.0F ? -1 : 1);
    }

    /**
     * Changes an extension by one tick of the synced speed.
     *
     * @param extension extension before the tick
     * @param direction 1 out, -1 in, 0 none
     * @return the extension after the tick, 0 to 1
     */
    private float step(float extension, int direction) {
        if (direction == 0)
            return extension;

        return Mth.clamp(extension + direction * this.entityData.get(DATA_LENGTH_CHANGE_STEP), 0.0F, 1.0F);
    }

    /**
     * Returns how far the upper part is slid out, as the server counts it, or this client.
     *
     * @return the extension, 0 to 1
     */
    public float getExtension() {
        return level().isClientSide ? this.clientExtension : this.extension;
    }

    /**
     * Returns how far the upper part is slid out on this client between two ticks, for drawing.
     *
     * @param partialTick fraction of the current tick
     * @return the extension interpolated between the last two client ticks, 0 to 1
     */
    public float getExtension(float partialTick) {
        return Mth.lerp(partialTick, this.clientExtensionO, this.clientExtension);
    }

    /**
     * Refreshes the synced extension while the length changes, so a client that starts tracking the ladder now
     * starts from where it is; the base then rebuilds the tracker's cached data when anything changed and builds the
     * spawn packet.
     *
     * @param serverEntity server-side tracker of this ladder
     * @return the spawn packet
     */
    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket(ServerEntity serverEntity) {
        if (this.lengthChange != 0)
            this.entityData.set(DATA_EXTENSION, this.extension);

        return super.getAddEntityPacket(serverEntity);
    }

    /**
     * Loads the base data and the extension; the length is not changing after loading.
     *
     * @param tag saved entity data
     */
    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.extension = Mth.clamp(tag.getFloat(EXTENSION_TAG), 0.0F, 1.0F);
        this.lengthChange = 0;
        this.adjustingPlayer = null;
        this.entityData.set(DATA_EXTENSION, this.extension);
        this.entityData.set(DATA_LENGTH_CHANGE, (byte) 0);
    }

    /**
     * Saves the base data and the extension.
     *
     * @param tag entity data to write into
     */
    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putFloat(EXTENSION_TAG, this.extension);
    }

    /**
     * The pose also depends on the extension.
     *
     * @return the size of the base key plus one
     */
    @Override
    protected int getPoseKeySize() {
        return super.getPoseKeySize() + 1;
    }

    /**
     * Writes the numbers of the base and the extension ({@link #getExtension()}).
     *
     * @param key array the numbers are written to
     */
    @Override
    protected void writePoseKey(float[] key) {
        super.writePoseKey(key);
        key[super.getPoseKeySize()] = getExtension();
    }

    /**
     * Poses the model like the base and stands the {@code extend} animation at the extension, so the hitboxes of the
     * upper part are met where it is slid out.
     *
     * @param pose pose of the model, reset to the rest pose
     */
    @Override
    protected void poseModel(ModelPose pose) {
        super.poseModel(pose);

        float extension = getExtension();

        if (this.extendAnimation != null && extension > 0.0F)
            this.extendAnimation.apply(pose, extension * this.extendAnimation.lengthTicks());
    }

    /**
     * Returns the cloud ladder section of the settings.
     *
     * @return {@code SiegeConfig.get().cloudLadder}
     */
    @Override
    protected CloudLadderConfig getConfig() {
        return SiegeConfig.get().cloudLadder;
    }

    /**
     * Returns the item that places a cloud ladder.
     *
     * @return the cloud ladder item
     */
    @Override
    protected Item getItem() {
        return ModItems.CLOUD_LADDER;
    }

    /**
     * Never called: the cloud ladder accepts no ammo ({@link #isAmmo} is always {@code false}).
     *
     * @param ammo ammo item the projectile would be made from
     * @return never returns
     * @throws UnsupportedOperationException always
     */
    @Override
    public SiegeProjectileEntity createProjectile(ItemStack ammo) {
        throw new UnsupportedOperationException("The cloud ladder takes no ammo");
    }

    /**
     * Never called: the cloud ladder never fires.
     *
     * @param gunner    the player who fired, unused
     * @param ammo      the loaded ammo item, unused
     * @param tail      world position of the ammo slot, unused
     * @param direction normalized aim direction, unused
     */
    @Override
    protected void launch(@Nullable Player gunner, ItemStack ammo, Vec3 tail, Vec3 direction) {
    }

    /**
     * The cloud ladder aims at nothing.
     *
     * @return 0
     */
    @Override
    protected double getAimDistance() {
        return 0.0;
    }

    /**
     * The cloud ladder never takes ammo, so it never searches the gunner's inventory.
     *
     * @return always {@code false}
     */
    @Override
    protected boolean loadsAmmoWhenDrawn() {
        return false;
    }

    /**
     * The cloud ladder has no ammo to show.
     *
     * @return always {@code false}
     */
    @Override
    public boolean showsLoadedAmmo() {
        return false;
    }

    /**
     * The cloud ladder is never drawn, so it has no reload sounds.
     *
     * @return always null
     */
    @Nullable
    @Override
    protected ReloadSounds getReloadSounds() {
        return null;
    }

    /**
     * The cloud ladder never fires, so no fire event is ever sent for it.
     *
     * @return always {@code false}
     */
    @Override
    protected boolean playsFireAnimation() {
        return false;
    }
}
