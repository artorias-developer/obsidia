package dev.artorias.obsidia.siege.entity.siege;

import dev.artorias.obsidia.core.api.ModelUnits;
import dev.artorias.obsidia.siege.config.MultiBarrelCannonConfig;
import dev.artorias.obsidia.siege.config.SiegeConfig;
import dev.artorias.obsidia.siege.entity.projectile.MultiBarrelCannonBallEntity;
import dev.artorias.obsidia.siege.entity.projectile.base.SiegeProjectileEntity;
import dev.artorias.obsidia.siege.entity.siege.base.ReloadSounds;
import dev.artorias.obsidia.siege.entity.siege.base.SiegeWeaponEntity;
import dev.artorias.obsidia.siege.entity.siege.base.SiegeWeaponProperties;
import dev.artorias.obsidia.siege.registry.ModEntities;
import dev.artorias.obsidia.siege.registry.ModItems;
import dev.artorias.obsidia.siege.registry.ModTags;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Multi-barrel cannon: a disc of {@link #BARREL_COUNT} barrels on a two-wheeled cart, 160 health by default. When the
 * reload (12 seconds by default) ends, every barrel takes one small cannon ball from the selected ammo bar cell and one
 * {@link CannonEntity#PROPELLANT} from the inventory, as many barrels as both last for; the HUD shows the charges left
 * left of the ammo bar. Every shot launches one {@link MultiBarrelCannonBallEntity} from the front barrel, after
 * which the disc turns the next barrel to the front ({@link #TURN_SECONDS}); the cannon stays drawn and fires again
 * until no charge is left, then it is reloaded. It turns, tilts slightly and rolls like the cannon, and recoils only when the settings give it a recoil. Health,
 * break hardness, reload length, spread, damage and recoil (none by default) come from {@link MultiBarrelCannonConfig}.
 */
public class MultiBarrelCannonEntity extends SiegeWeaponEntity {
    /**
     * Number of barrels on the disc, the charges of a full load.
     */
    public static final int BARREL_COUNT = 16;
    /**
     * Angle between two neighbouring barrels, the turn of the disc after every shot, in degrees.
     */
    public static final float TURN_DEGREES = 360.0F / BARREL_COUNT;
    /**
     * How long the disc takes to turn the next barrel to the front after a shot, in seconds; the least time between
     * two shots.
     */
    public static final float TURN_SECONDS = 0.5F;
    /**
     * When the ball leaves after the fire key, in seconds; the disc turns after it.
     */
    public static final float LAUNCH_SECONDS = 0.05F;
    /**
     * Tuning of the multi-barrel cannon. Positions match {@code geo/entity/multi_barrel_cannon.geo.json} in its rest
     * pose: the root bone {@code turret} turns around the origin; the pitch bone {@code multi_barrel_cannon}, the
     * whole cannon but the wheels, tilts around the wheel axis 6.67 pixels high and 3.21 pixels behind it, and
     * {@code projectile_slot} is 12.025 pixels in front of that axis and 9.86 pixels above it, in the middle of the
     * front muzzle. The trail is raised so its end touches the ground only at the highest tilt. The wheel rims are
     * 6.64 pixels from the axle. The gunner stands on the ground behind the disc on its left, 19.21 pixels behind the
     * origin and 10 pixels left of the middle (clear of the disc and the trail); the first-person camera is moved to the middle,
     * 22.4 pixels behind the origin behind the disc, and 2 pixels lower than the eyes. The cannon only tilts a little.
     */
    public static final SiegeWeaponProperties PROPERTIES = SiegeWeaponProperties.builder("multi_barrel_cannon")
            .aimBones("turret", "multi_barrel_cannon")
            .ammo(ModTags.MULTI_BARREL_CANNON_AMMO)
            .reloadSeconds(12)
            .fireSeconds(LAUNCH_SECONDS + TURN_SECONDS)
            .launchSeconds(LAUNCH_SECONDS)
            .pitch(-5, 5)
            .turnSpeed(90, 45)
            .rolling(1.5F, 6.64)
            .recoil(0.0, 0.25F)
            .seat(19.21207 / ModelUnits.PIXELS_PER_BLOCK, 0.6, -10.0 / ModelUnits.PIXELS_PER_BLOCK)
            .cameraOffset(10.0 / ModelUnits.PIXELS_PER_BLOCK, -2.0 / ModelUnits.PIXELS_PER_BLOCK, -3.18793 / ModelUnits.PIXELS_PER_BLOCK)
            .pivotOffsetPixels(0, 3.21207)
            .ammoSlotPixels(6.67409, 12.025, 9.86409)
            .maxHealth(160)
            .build();

    /**
     * Launch speed of the small ball, in blocks per tick, lower than the cannon's {@link CannonEntity#BALL_SPEED}, so
     * the multi-barrel cannon reaches a little less far.
     */
    public static final float BALL_SPEED = 3.0F;

    private static final float SHOT_SOUND_VOLUME = 1.5F;
    private static final float SHOT_SOUND_PITCH = 1.6F;
    private static final float LOAD_SOUND_VOLUME = 1.0F;
    private static final float LOAD_SOUND_PITCH = 0.8F;
    private static final int SMOKE_PARTICLES = 5;
    private static final double SMOKE_SPREAD = 0.08;
    private static final double SMOKE_SPEED = 0.02;
    private static final String DRUM_TAG = "Drum";
    private static final EntityDataAccessor<Byte> DATA_DRUM =
            SynchedEntityData.defineId(MultiBarrelCannonEntity.class, EntityDataSerializers.BYTE);

    private byte lastClientState = STATE_UNLOADED;
    private int lastClientDrum = -1;
    private int clientFiringTicks;

    /**
     * Creates a multi-barrel cannon with {@link #PROPERTIES}.
     *
     * @param type  entity type of the cannon
     * @param level level the cannon exists in
     */
    public MultiBarrelCannonEntity(EntityType<? extends MultiBarrelCannonEntity> type, Level level) {
        super(type, level, PROPERTIES);
    }

    /**
     * Adds the barrel turned to the front, synced so every client turns the disc alike, also one that starts tracking
     * the cannon later.
     *
     * @param builder synced data builder the entries are added to
     */
    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_DRUM, (byte) 0);
    }

    /**
     * Returns the multi-barrel cannon section of the settings.
     *
     * @return {@code SiegeConfig.get().multiBarrelCannon}
     */
    @Override
    protected MultiBarrelCannonConfig getConfig() {
        return SiegeConfig.get().multiBarrelCannon;
    }

    /**
     * Returns the item that places a multi-barrel cannon.
     *
     * @return the multi-barrel cannon item
     */
    @Override
    protected Item getItem() {
        return ModItems.MULTI_BARREL_CANNON;
    }

    /**
     * Every ammo item becomes a small cannon ball.
     *
     * @param ammo ammo item the projectile is made from
     * @return a new, not yet positioned or spawned small cannon ball
     */
    @Override
    public SiegeProjectileEntity createProjectile(ItemStack ammo) {
        return new MultiBarrelCannonBallEntity(ModEntities.MULTI_BARREL_CANNON_BALL, level(), ammo);
    }

    /**
     * The shots are aimed at the crosshair point as far as the cannon's.
     *
     * @return {@link CannonEntity#AIM_DISTANCE}, in blocks
     */
    @Override
    protected double getAimDistance() {
        return CannonEntity.AIM_DISTANCE;
    }

    /**
     * The loaded balls lie inside the barrels, so they are not drawn.
     *
     * @return always {@code false}
     */
    @Override
    public boolean showsLoadedAmmo() {
        return false;
    }

    /**
     * The cannon is swabbed and rammed, so it sounds of iron while it reloads.
     *
     * @return {@link ReloadSounds#IRON}
     */
    @Override
    protected ReloadSounds getReloadSounds() {
        return ReloadSounds.IRON;
    }

    /**
     * The cannon has no animations; the disc is turned from the synced state, so shots send no animation packet.
     *
     * @return always {@code false}
     */
    @Override
    protected boolean playsFireAnimation() {
        return false;
    }

    /**
     * Every charge holds gunpowder.
     *
     * @return {@link CannonEntity#PROPELLANT}
     */
    @Override
    public Item getPropellant() {
        return CannonEntity.PROPELLANT;
    }

    /**
     * A full load is one charge per barrel.
     *
     * @return {@link #BARREL_COUNT}
     */
    @Override
    public int getChargeCapacity() {
        return BARREL_COUNT;
    }

    /**
     * Takes the recoil distance from {@link MultiBarrelCannonConfig#recoilDistance}.
     *
     * @return distance every shot pushes the cannon back, in blocks, from the settings
     */
    @Override
    protected double getConfiguredRecoilDistance() {
        return getConfig().recoilDistance;
    }

    /**
     * Loads the empty barrels: as many as both the selected ammo bar cell and the gunpowder in the inventory last for,
     * at most {@link #BARREL_COUNT}, one ball and one gunpowder each, the gunpowder taken from the stacks in inventory
     * order. Creative players load every barrel without spending anything, but need both items. Nothing is loaded
     * while charges are left, so the barrels are filled only once per reload. Balls or gunpowder put in by hand without
     * the other are completed: balls get the gunpowder they lack, gunpowder already inside is not taken again.
     *
     * @param gunner gunner whose inventory provides the balls and the gunpowder
     */
    @Override
    protected void loadMissing(Player gunner) {
        int loadedBalls = getLoadedAmmo().getCount();
        int loadedPowder = getLoadedPropellantCount();

        if (loadedBalls > 0 && loadedPowder > 0)
            return;

        boolean creative = gunner.getAbilities().instabuild;
        ItemStack balls = loadedBalls > 0 ? ItemStack.EMPTY : getSelectedAmmoStack(gunner);
        Inventory inventory = gunner.getInventory();
        int carriedPowder = countPropellant(inventory);
        int powder = creative && carriedPowder > 0 ? BARREL_COUNT : loadedPowder + carriedPowder;
        int ballCount = loadedBalls > 0 ? loadedBalls : creative && !balls.isEmpty() ? BARREL_COUNT : balls.getCount();
        int charges = Math.min(BARREL_COUNT, Math.min(ballCount, powder));

        if (charges == 0)
            return;

        if (loadedBalls == 0)
            setLoadedAmmo(balls.copyWithCount(charges));

        setLoadedPropellant(Math.max(loadedPowder, charges));
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.CHISELED_BOOKSHELF_INSERT, SoundSource.PLAYERS, LOAD_SOUND_VOLUME,
                LOAD_SOUND_PITCH);

        if (creative)
            return;

        if (loadedBalls == 0)
            balls.shrink(charges);

        spendPropellant(inventory.offhand, spendPropellant(inventory.items, Math.max(0, charges - loadedPowder)));
    }

    /**
     * Counts the gunpowder in the main inventory and the offhand.
     *
     * @param inventory inventory to count in
     * @return number of gunpowder items
     */
    private int countPropellant(Inventory inventory) {
        int count = 0;

        for (ItemStack stack : inventory.items) {
            if (stack.is(CannonEntity.PROPELLANT))
                count += stack.getCount();
        }

        for (ItemStack stack : inventory.offhand) {
            if (stack.is(CannonEntity.PROPELLANT))
                count += stack.getCount();
        }

        return count;
    }

    /**
     * Takes gunpowder from a list of stacks in order; called for the main inventory first and then for the offhand
     * with what is still missing, like {@link #findPropellant} searches.
     *
     * @param stacks stacks to take from
     * @param amount how many items to take
     * @return how many items are still to be taken
     */
    private int spendPropellant(List<ItemStack> stacks, int amount) {
        int left = amount;

        for (int i = 0; i < stacks.size() && left > 0; i++) {
            ItemStack stack = stacks.get(i);

            if (!stack.is(CannonEntity.PROPELLANT))
                continue;

            int taken = Math.min(left, stack.getCount());

            stack.shrink(taken);
            left -= taken;
        }

        return left;
    }

    /**
     * Fires only with a loaded charge, a ball and its gunpowder. Empty barrels are first loaded from the gunner's
     * inventory as in {@link #loadForShot}; if a charge is still missing the shot does not happen and the player sees
     * what is missing above the hotbar ({@link #reportMissing}): no balls, a selected cell without balls, no gunpowder,
     * or both.
     *
     * @param gunner player who pressed the fire key, from the gunner seat or from outside
     * @return whether a charge is loaded and the shot goes ahead
     */
    @Override
    protected boolean prepareShot(Player gunner) {
        loadForShot(gunner);

        boolean missingBalls = getLoadedAmmo().isEmpty();
        boolean missingPowder = !isPropellantLoaded();

        if (!missingBalls && !missingPowder)
            return true;

        if (getGunner() == gunner) {
            missingBalls = missingBalls && getSelectedAmmoStack(gunner).isEmpty();
            missingPowder = missingPowder && findPropellant(gunner.getInventory()).isEmpty();
        }

        reportMissing(gunner, missingBalls, missingPowder);

        return false;
    }

    /**
     * Spends one charge, one ball and one gunpowder. Balls or gunpowder left without the other stay inside.
     */
    @Override
    protected void spendLoadedShot() {
        ItemStack loaded = getLoadedAmmo();

        setLoadedAmmo(loaded.getCount() <= 1 ? ItemStack.EMPTY : loaded.copyWithCount(loaded.getCount() - 1));
        setLoadedPropellant(Math.max(0, getLoadedPropellantCount() - 1));
    }

    /**
     * Switches the state; every shot also turns the next barrel to the front, so clients turn the disc from the synced
     * barrel and the time spent firing (see {@link #getDrumAngle}). Called on the server only.
     *
     * @param state new state, one of the {@code STATE_*} constants
     */
    @Override
    protected void setState(byte state) {
        super.setState(state);

        if (state == STATE_FIRING)
            this.entityData.set(DATA_DRUM, (byte) ((this.entityData.get(DATA_DRUM) + 1) % BARREL_COUNT));
    }

    /**
     * Launches one small ball from the front muzzle at {@link #BALL_SPEED}, with the spread and damage of
     * {@link MultiBarrelCannonConfig}, with a lighter boom and a smaller puff of smoke than the cannon's, sent once by
     * the server. The ball vanishes on its first hit without exploding, so it is never picked up.
     *
     * @param gunner    the player who fired, may be null if they left the world meanwhile
     * @param ammo      the loaded charges; one ball is launched
     * @param tail      world position of the ball's back at launch
     * @param direction normalized aim direction
     */
    @Override
    protected void launch(@Nullable Player gunner, ItemStack ammo, Vec3 tail, Vec3 direction) {
        MultiBarrelCannonConfig config = getConfig();
        SiegeProjectileEntity projectile = createProjectile(ammo);
        Vec3 origin = tail.add(direction.scale(projectile.getTailOffset()));

        projectile.setBaseDamage(config.ballDamage);
        shootProjectile(projectile, origin, gunner, direction, BALL_SPEED, config.ballInaccuracy);
        level().playSound(null, tail.x, tail.y, tail.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, SHOT_SOUND_VOLUME,
                SHOT_SOUND_PITCH);

        if (level() instanceof ServerLevel serverLevel)
            serverLevel.sendParticles(ParticleTypes.LARGE_SMOKE, tail.x, tail.y, tail.z, SMOKE_PARTICLES, SMOKE_SPREAD, SMOKE_SPREAD,
                    SMOKE_SPREAD, SMOKE_SPEED);
    }

    /**
     * Besides the weapon's own ticking, a client counts how long the current shot has been firing, starting from the
     * server's count when it first sees the shot, so the disc turns alike on every client. A shot is new when the
     * client sees the cannon start firing or the barrel at the front change: with fast shots the drawn state between
     * two of them may last a single tick, and a client whose packets of both arrive together never sees it, so the
     * count of the previous shot would go on and the turn would be skipped.
     */
    @Override
    public void tick() {
        super.tick();

        if (!level().isClientSide)
            return;

        byte state = getState();
        int drum = this.entityData.get(DATA_DRUM);

        if (state == STATE_FIRING)
            this.clientFiringTicks = isCountedShot(drum) ? this.clientFiringTicks + 1 : getSyncedStateTicks();

        this.lastClientState = state;
        this.lastClientDrum = drum;
    }

    /**
     * Tells whether this client already counts the ticks of the shot turning a barrel to the front.
     *
     * @param drum barrel at the front now
     * @return whether the client saw the cannon firing on its last tick with the same barrel at the front
     */
    private boolean isCountedShot(int drum) {
        return this.lastClientState == STATE_FIRING && this.lastClientDrum == drum;
    }

    /**
     * Returns how far the disc is turned from its rest pose at the frame being rendered: one {@link #TURN_DEGREES}
     * per barrel turned to the front so far, and while firing the turn from the previous barrel to the current one,
     * from the launch to the end of firing. Only meaningful on clients.
     *
     * @param partialTick fraction of the current tick
     * @return turn of the disc in degrees, 0 up to 360
     */
    public float getDrumAngle(float partialTick) {
        int drum = this.entityData.get(DATA_DRUM);

        if (getState() != STATE_FIRING)
            return drum * TURN_DEGREES;

        int ticks = isCountedShot(drum) ? this.clientFiringTicks : getSyncedStateTicks();
        float launch = this.properties.launchTicks();
        float turned = Mth.clamp((ticks + partialTick - launch) / (this.properties.fireTicks() - launch), 0.0F, 1.0F);

        return (drum - 1 + turned) * TURN_DEGREES;
    }

    /**
     * Restores the barrel turned to the front.
     *
     * @param tag saved entity data
     */
    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.entityData.set(DATA_DRUM, (byte) Math.floorMod(tag.getByte(DRUM_TAG), BARREL_COUNT));
    }

    /**
     * Saves the barrel turned to the front; a shot not yet launched is saved as drawn (see
     * {@link SiegeWeaponEntity#addAdditionalSaveData}), so its turn is not saved either.
     *
     * @param tag entity data to write into
     */
    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);

        int drum = this.entityData.get(DATA_DRUM);
        boolean unlaunched = getState() == STATE_FIRING && getStateTicks() < this.properties.launchTicks();

        tag.putByte(DRUM_TAG, (byte) Math.floorMod(unlaunched ? drum - 1 : drum, BARREL_COUNT));
    }
}
