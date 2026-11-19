package dev.artorias.obsidia.siege.entity.siege;

import dev.artorias.obsidia.core.api.ModelUnits;
import dev.artorias.obsidia.core.block.BlockDamage;
import dev.artorias.obsidia.siege.config.RamConfig;
import dev.artorias.obsidia.siege.config.SiegeConfig;
import dev.artorias.obsidia.siege.entity.projectile.SiegeProjectileEntity;
import dev.artorias.obsidia.siege.registry.ModDamageTypes;
import dev.artorias.obsidia.siege.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Battering ram: 120 health by default, takes no ammo. The gunner pulls the beam back with the reload key for
 * 3 seconds by default; the fire key swings it forward and it strikes the blocks in front of its head
 * ({@link #strike}) and hurts the mobs and players its head hits. Every strike cracks the blocks it hits a little more,
 * like vanilla breaking, and the strike that reaches {@link RamConfig#hitsToBreak} (3 by default) breaks them without
 * drops, see {@link BlockDamage}. The whole
 * ram turns after the gunner's view at a limited speed and the gunner rolls it with the movement keys; its head never
 * rolls into a block ({@link #canRoll}). Health, break hardness, reload length, rolling speed, the hits that break a
 * block and the damage of a strike come from {@link RamConfig}.
 */
public class RamEntity extends SiegeWeaponEntity {
    /**
     * Tuning of the ram. Positions match {@code geo/entity/ram.geo.json} in its rest pose: the {@code ram} bone turns
     * around the origin and {@code projectile_slot}, the front of the beam's head, lies 18 pixels high and 43 pixels
     * in front of it. The wheel bones turn around the axles 6.1 pixels high, the rims are 6 pixels from them. The
     * gunner stands behind the frame, between the left side beam and the beam of the ram (9.5 pixels left of the
     * middle, halfway between the beam at 4 pixels and the inside of the side frame at 15 pixels), and looks past the
     * beam through the open back; the first-person camera stays at the gunner's eyes.
     * Its health, break hardness and reload length are the defaults of {@link RamConfig}. The reload is as long as the
     * {@code reload} animation and the firing state as the {@code fire} animation, whose beam reaches the front at
     * 0.25 seconds.
     */
    public static final SiegeWeaponProperties PROPERTIES = SiegeWeaponProperties.builder("ram")
            .reloadSeconds(3)
            .fireSeconds(0.875F)
            .launchSeconds(0.25F)
            .pitch(0, 0)
            .turnSpeed(30, 0)
            .rolling(1.0F, 6.0)
            .seat(3.0, 0.5, -9.5 / ModelUnits.PIXELS_PER_BLOCK)
            .ammoSlotPixels(18, 43, 0)
            .maxHealth(120)
            .breakHardness(5)
            .build();
    /**
     * How far the beam's head swings out beyond {@code projectile_slot} when it strikes, in blocks: the farthest
     * forward position of the {@code beam} bone in the {@code fire} animation (4.56 px).
     */
    public static final double STRIKE_REACH = 4.5568 / ModelUnits.PIXELS_PER_BLOCK;
    /**
     * Width and height of the square middle of the area a strike hits, in blocks; the bottom row lies at the height of
     * the wheels.
     */
    public static final int STRIKE_SIZE = 4;
    /**
     * Height of the column the area reaches beyond each side of its square middle, in blocks, centred on it.
     */
    public static final int STRIKE_SIDE_HEIGHT = 2;
    /**
     * How many blocks beyond the block the head strikes into the area reaches: each of its points hits the first
     * block with a collision shape this deep at most, so rounded and uneven walls are hit too.
     */
    public static final int STRIKE_DEPTH = 2;

    /**
     * Half the size of the beam's head across the beam, in blocks (8 px square): how far around its path mobs and
     * players are hit.
     */
    public static final double HEAD_HALF_SIZE = 4.0 / ModelUnits.PIXELS_PER_BLOCK;
    /**
     * Length of the beam's head along the beam, in blocks (8 px): the head's path starts this far behind
     * {@code projectile_slot}.
     */
    public static final double HEAD_LENGTH = 8.0 / ModelUnits.PIXELS_PER_BLOCK;
    /**
     * Strength of the knockback of a strike, as for vanilla attacks (a sword with Knockback I adds 0.5).
     */
    public static final float STRIKE_KNOCKBACK = 1.0F;

    private static final double FEET_EPSILON = 1.0E-4;
    private static final float STRIKE_SOUND_VOLUME = 1.5F;
    private static final float STRIKE_SOUND_PITCH = 0.6F;
    private static final int STRIKE_PARTICLES = 20;
    private static final double STRIKE_PARTICLE_SPREAD = 0.5;
    private static final double STRIKE_PARTICLE_SPEED = 0.1;

    /**
     * Creates a ram with {@link #PROPERTIES}.
     *
     * @param type  entity type of the ram
     * @param level level the ram exists in
     */
    public RamEntity(EntityType<? extends RamEntity> type, Level level) {
        super(type, level, PROPERTIES);
    }

    /**
     * Returns the ram section of the settings.
     *
     * @return {@code SiegeConfig.get().ram}
     */
    @Override
    protected RamConfig getConfig() {
        return SiegeConfig.get().ram;
    }

    /**
     * Returns the item that places a ram.
     *
     * @return the ram item
     */
    @Override
    protected Item getItem() {
        return ModItems.RAM;
    }

    /**
     * Never called: the ram accepts no ammo ({@link #isAmmo} is always {@code false}), so no ammo ever lies on it.
     *
     * @param ammo ammo item the projectile would be made from
     * @return never returns
     * @throws UnsupportedOperationException always
     */
    @Override
    public SiegeProjectileEntity createProjectile(ItemStack ammo) {
        throw new UnsupportedOperationException("The ram takes no ammo");
    }

    /**
     * Never called: the ram strikes instead of launching ammo, see {@link #strike}.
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
     * The ram launches nothing.
     *
     * @return 0
     */
    @Override
    protected float getLaunchSpeed() {
        return 0.0F;
    }

    /**
     * The ram launches nothing.
     *
     * @return 0
     */
    @Override
    protected double getProjectileGravity() {
        return 0.0;
    }

    /**
     * The ram aims at nothing beyond its head.
     *
     * @return 0
     */
    @Override
    protected double getAimDistance() {
        return 0.0;
    }

    /**
     * The ram takes no ammo when drawn, so a drawn ram never searches the gunner's inventory.
     *
     * @return always {@code false}
     */
    @Override
    protected boolean loadsAmmoWhenDrawn() {
        return false;
    }

    /**
     * The ram has no ammo to show.
     *
     * @return always {@code false}
     */
    @Override
    public boolean showsLoadedAmmo() {
        return false;
    }

    /**
     * The beam is pulled back by hand, without a string or ratchet to hear.
     *
     * @return always {@code false}
     */
    @Override
    protected boolean playsDrawSounds() {
        return false;
    }

    /**
     * A drawn ram always swings: it needs no ammo, so nothing is reported missing.
     *
     * @param gunner player who pressed the fire key, riding this ram
     * @return always {@code true}
     */
    @Override
    protected boolean prepareShot(Player gunner) {
        return true;
    }

    /**
     * Stops the gunner from rolling the ram forward once the head of its beam, which reaches past the hitbox, would
     * enter the collision shape of a block, so the ram stops with its head at the wall it strikes. One block is read
     * per tick, only while the gunner rolls the ram forward.
     *
     * @param motion horizontal motion of this tick, in blocks
     * @return whether the head stays out of blocks after the motion, always {@code true} when rolling back
     */
    @Override
    protected boolean canRoll(Vec3 motion) {
        if (motion.dot(getAimDirection()) <= 0.0)
            return true;

        Vec3 head = getAmmoSlotPosition().add(motion);
        BlockPos pos = BlockPos.containing(head);
        VoxelShape shape = level().getBlockState(pos).getCollisionShape(level(), pos);

        return shape.isEmpty() || !shape.bounds().move(pos).contains(head);
    }

    /**
     * Strikes when the {@code fire} animation swings the beam out: hurts the mobs and players the head hits
     * ({@link #strikeEntities}) and damages the blocks in front of it ({@link #findStruckBlocks}). Blocks are damaged
     * only for a gunner who may build (not in adventure mode); mobs and players are hurt for any gunner. A strike that
     * hits anything plays the thud of a zombie hitting a wooden door, and one that touches a block also sends one burst
     * of that block's particles; a strike that hits nothing swings in the air silently.
     *
     * @param gunner the player who fired if they are still in the ram's level, otherwise null: nothing is struck
     */
    @Override
    protected void strike(@Nullable Player gunner) {
        if (gunner == null || !(level() instanceof ServerLevel level))
            return;

        float yaw = getYRot() + getTurretYaw();
        Vec3 forward = Vec3.directionFromRotation(0.0F, yaw);
        Vec3 slot = getAmmoSlotPosition();
        Vec3 point = slot.add(forward.scale(STRIKE_REACH));
        RamConfig config = getConfig();
        boolean hitEntity = strikeEntities(level, gunner, slot.subtract(forward.scale(HEAD_LENGTH)), point, forward, config.strikeDamage);
        BlockState struck = findStruckBlocks(level, gunner, yaw, point, config.hitsToBreak);

        if (!hitEntity && struck == null)
            return;

        level.playSound(null, point.x, point.y, point.z, SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, SoundSource.BLOCKS, STRIKE_SOUND_VOLUME,
                STRIKE_SOUND_PITCH);

        if (struck != null)
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, struck), point.x, point.y, point.z, STRIKE_PARTICLES,
                    STRIKE_PARTICLE_SPREAD, STRIKE_PARTICLE_SPREAD, STRIKE_PARTICLE_SPREAD, STRIKE_PARTICLE_SPEED);
    }

    /**
     * Hurts every living entity the head of the beam hits: whose hitbox meets the head's path, a box turned with the
     * ram, from the back of the head at rest to its front swung out and as wide and high as the head
     * ({@link #HEAD_HALF_SIZE} to each side), see {@link #headPathHits}. The entities are first searched in the
     * world-aligned box around that path, then each is checked against the turned box exactly. Each
     * takes the damage of {@link RamConfig#strikeDamage} as {@link ModDamageTypes#RAM} caused by the gunner, so armor,
     * shields, PvP rules and the cooldown after a hit apply as for a melee hit, and is knocked back along the ram's
     * facing like by a knockback hit. The ram's own passengers and spectators are never hit. One entity search in a
     * box of about one block, once per strike.
     *
     * @param level   level of the ram
     * @param gunner  the player who fired, credited with the damage
     * @param from    back of the head at rest
     * @param to      front of the head swung out
     * @param forward horizontal facing of the ram
     * @param damage  damage in health points
     * @return whether any entity was hurt
     */
    private boolean strikeEntities(ServerLevel level, Player gunner, Vec3 from, Vec3 to, Vec3 forward, float damage) {
        AABB box = new AABB(from, to).inflate(HEAD_HALF_SIZE);
        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, box,
                entity -> entity.isAlive() && !entity.isSpectator() && !hasPassenger(entity));
        DamageSource source = damageSources().source(ModDamageTypes.RAM, this, gunner);
        boolean hit = false;

        Vec3 center = from.add(to).scale(0.5);
        double halfLength = from.distanceTo(to) / 2.0;

        for (int i = 0; i < targets.size(); i++) {
            LivingEntity target = targets.get(i);

            if (!headPathHits(target.getBoundingBox(), center, forward, halfLength))
                continue;

            if (target.hurt(source, damage)) {
                target.knockback(STRIKE_KNOCKBACK, -forward.x, -forward.z);
                hit = true;
            }
        }

        return hit;
    }

    /**
     * Checks exactly whether a hitbox meets the head's path: a box turned around the vertical axis with the ram, along
     * its facing, {@link #HEAD_HALF_SIZE} to each side and above and below the path. The heights are compared
     * directly; across the ground the turned rectangle and the hitbox are separated if they do not overlap along the
     * world's x or z axis or along the ram's facing or its side (separating axis test).
     *
     * @param box        hitbox to check
     * @param center     middle of the head's path
     * @param forward    horizontal facing of the ram, normalized
     * @param halfLength half the length of the head's path, in blocks
     * @return whether the hitbox meets the path
     */
    private static boolean headPathHits(AABB box, Vec3 center, Vec3 forward, double halfLength) {
        if (box.maxY < center.y - HEAD_HALF_SIZE || box.minY > center.y + HEAD_HALF_SIZE)
            return false;

        double halfX = box.getXsize() / 2.0;
        double halfZ = box.getZsize() / 2.0;
        double dx = (box.minX + box.maxX) / 2.0 - center.x;
        double dz = (box.minZ + box.maxZ) / 2.0 - center.z;
        double forwardX = Math.abs(forward.x);
        double forwardZ = Math.abs(forward.z);

        if (Math.abs(dx) > halfX + halfLength * forwardX + HEAD_HALF_SIZE * forwardZ)
            return false;

        if (Math.abs(dz) > halfZ + halfLength * forwardZ + HEAD_HALF_SIZE * forwardX)
            return false;

        if (Math.abs(dx * forward.x + dz * forward.z) > halfLength + halfX * forwardX + halfZ * forwardZ)
            return false;

        return Math.abs(dz * forward.x - dx * forward.z) <= HEAD_HALF_SIZE + halfX * forwardZ + halfZ * forwardX;
    }

    /**
     * Finds the blocks in front of the beam's head and, for a gunner who may build, damages them. The area is a face
     * across the ram's facing, snapped to the nearest horizontal direction: a square of {@link #STRIKE_SIZE} by
     * {@link #STRIKE_SIZE} blocks with a column of {@link #STRIKE_SIDE_HEIGHT} blocks centred on each side (rows of
     * 4, 6, 6 and 4 blocks), its bottom row at the height of the wheels, its middle on the block edge nearest to the
     * head across the facing, so the hole lies as evenly around the ram as the blocks allow. Each point of the area
     * hits the first block with a collision shape from the first block in front of the ram's hitbox up to
     * {@link #STRIKE_DEPTH} blocks beyond the block the swung out head reaches ({@link #STRIKE_REACH}); blocks
     * without a collision shape (plants, torches, fluids) are passed. Starting at the hitbox, the blocks left under
     * the beam between the hitbox and the head are hit too, instead of being skipped or climbed by the wheels. Nothing
     * is hit unless some point finds a block before the head or right where it reaches, so a ram short of a wall
     * swings in the air. Every hit
     * block takes a hit of {@link BlockDamage} and breaks without drops once it took {@link RamConfig#hitsToBreak};
     * blocks that cannot be broken (negative hardness, such as bedrock) stop their point but take no hits, and blocks
     * the gunner may not change (spawn protection, world border) are left alone. The area lies within a few blocks of
     * the ram, in chunks next to the one it ticks in, which are always loaded.
     *
     * @param level       level of the ram
     * @param gunner      the player who fired
     * @param yaw         yaw the ram faces, in degrees
     * @param point       front of the head swung out
     * @param hitsToBreak number of strikes that break a block
     * @return the state of a block found before the head or where it reaches, or null when there is none
     */
    @Nullable
    private BlockState findStruckBlocks(ServerLevel level, Player gunner, float yaw, Vec3 point, int hitsToBreak) {
        Direction forward = Direction.fromYRot(yaw);
        Direction.Axis across = forward.getClockWise().getAxis();
        BlockPos head = BlockPos.containing(point);
        int edge = (int) Math.round(point.get(across));
        int bottom = Mth.floor(getY() + FEET_EPSILON);
        int step = forward.getAxisDirection().getStep();
        double hitboxFront = position().get(forward.getAxis()) + step * getBbWidth() / 2.0;
        int firstInFront = step > 0 ? Mth.floor(hitboxFront) : Mth.ceil(hitboxFront) - 1;
        int first = -Math.max(0, step * (head.get(forward.getAxis()) - firstInFront));
        int width = STRIKE_SIZE + 2;
        int sideBottom = (STRIKE_SIZE - STRIKE_SIDE_HEIGHT) / 2;
        int points = width * STRIKE_SIZE;
        BlockPos[] targets = new BlockPos[points];
        BlockState[] states = new BlockState[points];
        BlockState struck = null;
        int count = 0;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

        for (int i = 0; i < points; i++) {
            int side = i % width;
            int up = i / width;

            if ((side == 0 || side == width - 1) && (up < sideBottom || up >= sideBottom + STRIKE_SIDE_HEIGHT))
                continue;

            int column = edge - width / 2 + side;
            int row = bottom + up;

            for (int depth = first; depth <= STRIKE_DEPTH; depth++) {
                pos.set(across == Direction.Axis.X ? column : head.getX(), row, across == Direction.Axis.Z ? column : head.getZ())
                        .move(forward, depth);

                BlockState state = level.getBlockState(pos);

                if (state.isAir() || state.getCollisionShape(level, pos).isEmpty())
                    continue;

                if (depth <= 0 && struck == null)
                    struck = state;

                targets[count] = pos.immutable();
                states[count++] = state;
                break;
            }
        }

        if (struck == null || !gunner.mayBuild())
            return struck;

        BlockDamage damage = BlockDamage.of(level);

        for (int i = 0; i < count; i++) {
            BlockPos target = targets[i];

            if (states[i].getDestroySpeed(level, target) < 0.0F || !level.mayInteract(gunner, target))
                continue;

            if (damage.hit(target, states[i], hitsToBreak))
                level.destroyBlock(target, false, gunner);
        }

        return struck;
    }
}
