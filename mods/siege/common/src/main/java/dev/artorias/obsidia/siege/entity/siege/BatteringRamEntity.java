package dev.artorias.obsidia.siege.entity.siege;

import dev.artorias.obsidia.core.api.ModelUnits;
import dev.artorias.obsidia.core.block.BlockDamage;
import dev.artorias.obsidia.core.mixin.DamageSourcesAccessor;
import dev.artorias.obsidia.siege.config.BatteringRamConfig;
import dev.artorias.obsidia.siege.config.SiegeConfig;
import dev.artorias.obsidia.siege.entity.projectile.base.SiegeProjectileEntity;
import dev.artorias.obsidia.siege.entity.siege.base.ReloadSounds;
import dev.artorias.obsidia.siege.entity.siege.base.SiegeWeaponEntity;
import dev.artorias.obsidia.siege.entity.siege.base.SiegeWeaponProperties;
import dev.artorias.obsidia.siege.registry.ModDamageTypes;
import dev.artorias.obsidia.siege.registry.ModItems;
import net.minecraft.core.BlockPos;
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
 * Battering ram: 300 health by default, takes no ammo. The gunner pulls the beam back with the reload key for
 * 3 seconds by default; the fire key swings it forward and it strikes the blocks in front of its head
 * ({@link #strike}) and hurts the mobs and players its head hits. Every strike cracks the blocks it hits a little more,
 * like vanilla breaking, and the strike that reaches {@link BatteringRamConfig#hitsToBreak} (3 by default) breaks them without
 * drops, see {@link BlockDamage}. The whole
 * ram turns after the gunner's view at a limited speed and the gunner rolls it with the movement keys; its head never
 * rolls into a block ({@link #canRoll}). Health, break hardness, reload length, rolling speed, the hits that break a
 * block and the damage of a strike come from {@link BatteringRamConfig}.
 */
public class BatteringRamEntity extends SiegeWeaponEntity {
    /**
     * Tuning of the ram. Positions match {@code geo/entity/ram.geo.json} in its rest pose: the {@code ram} bone turns
     * around the origin and {@code projectile_slot}, the front of the beam's head, lies 18 pixels high and 43 pixels
     * in front of it. The wheel bones turn around the axles 6.1 pixels high, the rims are 6 pixels from them. The
     * gunner stands behind the frame, between the left side beam and the beam of the ram (9.5 pixels left of the
     * middle, halfway between the beam at 4 pixels and the inside of the side frame at 15 pixels), and looks past the
     * beam through the open back; the first-person camera stays at the gunner's eyes.
     * Its health, break hardness and reload length are the defaults of {@link BatteringRamConfig}. The reload is as long as the
     * {@code reload} animation and the firing state as the {@code fire} animation, whose beam reaches the front at
     * 0.25 seconds.
     */
    public static final SiegeWeaponProperties PROPERTIES = SiegeWeaponProperties.builder("battering_ram")
            .aimBones("battering_ram", null)
            .reloadSeconds(3)
            .fireSeconds(0.875F)
            .launchSeconds(0.25F)
            .pitch(0, 0)
            .turnSpeed(30, 0)
            .rolling(1.0F, 6.0)
            .seat(3.0, 0.5, -9.5 / ModelUnits.PIXELS_PER_BLOCK)
            .ammoSlotPixels(18, 43, 0)
            .maxHealth(300)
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
     * How far beyond the swung out head the lines of the area reach, in blocks: each line finds the first block with a
     * collision shape this far beyond the head at most; the hole spreads to it only through blocks touching each
     * other, so a ram standing against a wall at an angle hits its whole stepped face, not only the blocks the head
     * reaches.
     */
    public static final double STRIKE_DEPTH = 2.0;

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
    private static final float SWING_SOUND_VOLUME = 1.0F;
    private static final float SWING_SOUND_PITCH = 0.5F;
    private static final int STRIKE_PARTICLES = 20;
    private static final double STRIKE_PARTICLE_SPREAD = 0.5;
    private static final double STRIKE_PARTICLE_SPEED = 0.1;

    /**
     * Creates a ram with {@link #PROPERTIES}.
     *
     * @param type  entity type of the ram
     * @param level level the ram exists in
     */
    public BatteringRamEntity(EntityType<? extends BatteringRamEntity> type, Level level) {
        super(type, level, PROPERTIES);
    }

    /**
     * Returns the ram section of the settings.
     *
     * @return {@code SiegeConfig.get().batteringRam}
     */
    @Override
    protected BatteringRamConfig getConfig() {
        return SiegeConfig.get().batteringRam;
    }

    /**
     * Returns the item that places a ram.
     *
     * @return the ram item
     */
    @Override
    protected Item getItem() {
        return ModItems.BATTERING_RAM;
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
     * The beam is pulled back on its ropes by hand, so it creaks deeply while it reloads.
     *
     * @return {@link ReloadSounds#ROPE}
     */
    @Override
    protected ReloadSounds getReloadSounds() {
        return ReloadSounds.ROPE;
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
     * of that block's particles; a strike that hits nothing swings in the air with a deep whoosh of a sweeping attack.
     *
     * A ram on the live autopilot of a load test ({@link #isLiveAutopilot()}) strikes without a gunner: nobody is
     * credited with the damage and the blocks are damaged without a player's build checks.
     *
     * @param gunner the player who fired if they are still in the ram's level, otherwise null: nothing is struck,
     *               unless the ram is on the live autopilot
     */
    @Override
    protected void strike(@Nullable Player gunner) {
        if (gunner == null && !isLiveAutopilot() || !(level() instanceof ServerLevel level))
            return;

        float yaw = getYRot() + getTurretYaw();
        Vec3 forward = Vec3.directionFromRotation(0.0F, yaw);
        Vec3 slot = getAmmoSlotPosition();
        Vec3 point = slot.add(forward.scale(STRIKE_REACH));
        BatteringRamConfig config = getConfig();
        boolean hitEntity = strikeEntities(level, gunner, slot.subtract(forward.scale(HEAD_LENGTH)), point, forward, config.strikeDamage);
        BlockState struck = findStruckBlocks(level, gunner, forward, point, config.hitsToBreak);

        if (!hitEntity && struck == null) {
            level.playSound(null, point.x, point.y, point.z, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.BLOCKS, SWING_SOUND_VOLUME,
                    SWING_SOUND_PITCH);
            return;
        }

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
     * takes the damage of {@link BatteringRamConfig#strikeDamage} as {@link ModDamageTypes#BATTERING_RAM} caused by the gunner, so armor,
     * shields, PvP rules and the cooldown after a hit apply as for a melee hit, and is knocked back along the ram's
     * facing like by a knockback hit. The ram's own passengers and spectators are never hit. One entity search in a
     * box of about one block, once per strike.
     *
     * @param level   level of the ram
     * @param gunner  the player who fired, credited with the damage, or null on the autopilot
     * @param from    back of the head at rest
     * @param to      front of the head swung out
     * @param forward horizontal facing of the ram
     * @param damage  damage in health points
     * @return whether any entity was hurt
     */
    private boolean strikeEntities(ServerLevel level, @Nullable Player gunner, Vec3 from, Vec3 to, Vec3 forward, float damage) {
        AABB box = new AABB(from, to).inflate(HEAD_HALF_SIZE);
        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, box,
                entity -> entity.isAlive() && !entity.isSpectator() && !hasPassenger(entity));
        DamageSource source = ((DamageSourcesAccessor) damageSources()).obsidia$source(ModDamageTypes.BATTERING_RAM, this, gunner);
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
     * across the ram's facing, turned with the ram exactly as it faces: a square of {@link #STRIKE_SIZE} by
     * {@link #STRIKE_SIZE} points with a column of {@link #STRIKE_SIDE_HEIGHT} points centred on each side (rows of 4,
     * 6, 6 and 4 points one block apart), its bottom row at the height of the wheels, its middle on the beam, so the
     * hole lies evenly around the ram. From each point a line runs along the facing from the front of the ram's
     * hitbox to {@link #STRIKE_DEPTH} blocks beyond the swung out head ({@link #STRIKE_REACH}) and finds the first
     * block on it with a collision shape; blocks without one (plants, torches, fluids) are passed, and a block two
     * lines meet counts once. Starting at the hitbox, the blocks left under the beam between the hitbox and the head
     * are found too, instead of being skipped or climbed by the wheels. The found blocks the head reaches are struck,
     * and the hole spreads from them through the wall ({@link #spreadFromImpact}): every found block touching a
     * struck one by a face, an edge or a corner is struck too. So a ram against a wall at an angle to the grid hits
     * its whole stepped face, while a block standing apart behind the wall, found by a line passing beside it, is
     * left alone. Nothing is hit unless some line finds a block the head reaches, so a ram short of a wall swings in
     * the air. Every struck block takes a hit of {@link BlockDamage} and breaks without drops once it took
     * {@link BatteringRamConfig#hitsToBreak}; blocks that cannot be broken (negative hardness, such as bedrock) stop their line
     * and pass the hole on but take no hits, and blocks the gunner may not change (spawn protection, world border) are
     * left alone. The area lies within a few blocks of the ram, in chunks next to the one it ticks in, which are always
     * loaded.
     *
     * @param level       level of the ram
     * @param gunner      the player who fired, or null on the autopilot, which skips the player's build checks
     * @param forward     horizontal facing of the ram, normalized
     * @param point       front of the head swung out
     * @param hitsToBreak number of strikes that break a block
     * @return the state of the first block the head reaches, or null when there is none
     */
    @Nullable
    private BlockState findStruckBlocks(ServerLevel level, @Nullable Player gunner, Vec3 forward, Vec3 point, int hitsToBreak) {
        double front = getBbWidth() / 2.0;
        double reach = (point.x - getX()) * forward.x + (point.z - getZ()) * forward.z - front;
        double startX = getX() + forward.x * front;
        double startZ = getZ() + forward.z * front;
        int bottom = Mth.floor(getY() + FEET_EPSILON);
        int width = STRIKE_SIZE + 2;
        int sideBottom = (STRIKE_SIZE - STRIKE_SIDE_HEIGHT) / 2;
        int points = width * STRIKE_SIZE;
        BlockPos[] targets = new BlockPos[points];
        BlockState[] states = new BlockState[points];
        boolean[] struckBlocks = new boolean[points];
        BlockState struck = null;
        int count = 0;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

        for (int i = 0; i < points; i++) {
            int side = i % width;
            int up = i / width;

            if ((side == 0 || side == width - 1) && (up < sideBottom || up >= sideBottom + STRIKE_SIDE_HEIGHT))
                continue;

            double offset = side - (width - 1) / 2.0;
            double distance = findFirstSolid(level, pos, startX - forward.z * offset, bottom + up, startZ + forward.x * offset,
                    forward.x, forward.z, reach + STRIKE_DEPTH, states, count);

            if (distance < 0.0 || contains(targets, count, pos))
                continue;

            if (distance <= reach) {
                struckBlocks[count] = true;

                if (struck == null)
                    struck = states[count];
            }

            targets[count++] = pos.immutable();
        }

        if (struck == null || gunner != null && !gunner.mayBuild())
            return struck;

        spreadFromImpact(targets, struckBlocks, count);
        BlockDamage damage = BlockDamage.of(level);

        for (int i = 0; i < count; i++) {
            BlockPos target = targets[i];

            if (!struckBlocks[i] || states[i].getDestroySpeed(level, target) < 0.0F || gunner != null && !level.mayInteract(gunner, target))
                continue;

            if (damage.hit(target, states[i], hitsToBreak))
                level.destroyBlock(target, false, gunner);
        }

        return struck;
    }

    /**
     * Spreads the hole from the blocks the head reaches through the wall: marks every found block that touches a
     * marked one by a face, an edge or a corner, again and again until no more are marked. Only positions are
     * compared, no blocks are read; with at most 20 found blocks this takes a few hundred comparisons once per strike.
     *
     * @param targets      found blocks
     * @param struckBlocks marks of the struck blocks, set beforehand for the blocks the head reaches and extended here
     * @param count        number of found blocks
     */
    private static void spreadFromImpact(BlockPos[] targets, boolean[] struckBlocks, int count) {
        boolean spread = true;

        while (spread) {
            spread = false;

            for (int i = 0; i < count; i++) {
                if (struckBlocks[i])
                    continue;

                for (int j = 0; j < count; j++) {
                    if (struckBlocks[j] && touches(targets[i], targets[j])) {
                        struckBlocks[i] = true;
                        spread = true;
                        break;
                    }
                }
            }
        }
    }

    /**
     * Checks whether two different blocks touch by a face, an edge or a corner.
     *
     * @param first  one block
     * @param second the other block
     * @return whether they are at most one block apart along every axis
     */
    private static boolean touches(BlockPos first, BlockPos second) {
        return Math.abs(first.getX() - second.getX()) <= 1 && Math.abs(first.getY() - second.getY()) <= 1
                && Math.abs(first.getZ() - second.getZ()) <= 1;
    }

    /**
     * Walks the blocks a horizontal line crosses at one block height, in order, and finds the first one with a
     * collision shape. Every block the line touches is visited once (grid traversal), so none is skipped however the
     * line is turned; a line of about three and a half blocks reads at most seven blocks.
     *
     * @param level  level to read
     * @param pos    set to the found block; its position is undefined when nothing is found
     * @param x      x of the start of the line
     * @param y      block height of the line
     * @param z      z of the start of the line
     * @param dirX   x of the line's horizontal direction, normalized together with {@code dirZ}
     * @param dirZ   z of the line's horizontal direction
     * @param length length of the line, in blocks
     * @param states array the state of the found block is written to
     * @param index  index in {@code states} to write it at
     * @return how far along the line it enters the found block, in blocks, or -1 when there is none
     */
    private static double findFirstSolid(ServerLevel level, BlockPos.MutableBlockPos pos, double x, int y, double z, double dirX,
            double dirZ, double length, BlockState[] states, int index) {
        int cellX = Mth.floor(x);
        int cellZ = Mth.floor(z);
        int stepX = dirX > 0.0 ? 1 : -1;
        int stepZ = dirZ > 0.0 ? 1 : -1;
        double deltaX = dirX == 0.0 ? Double.POSITIVE_INFINITY : 1.0 / Math.abs(dirX);
        double deltaZ = dirZ == 0.0 ? Double.POSITIVE_INFINITY : 1.0 / Math.abs(dirZ);
        double nextX = dirX == 0.0 ? Double.POSITIVE_INFINITY : (dirX > 0.0 ? cellX + 1 - x : x - cellX) * deltaX;
        double nextZ = dirZ == 0.0 ? Double.POSITIVE_INFINITY : (dirZ > 0.0 ? cellZ + 1 - z : z - cellZ) * deltaZ;
        double entered = 0.0;

        while (true) {
            pos.set(cellX, y, cellZ);
            BlockState state = level.getBlockState(pos);

            if (!state.isAir() && !state.getCollisionShape(level, pos).isEmpty()) {
                states[index] = state;
                return entered;
            }

            if (nextX < nextZ) {
                if (nextX > length)
                    return -1.0;

                entered = nextX;
                cellX += stepX;
                nextX += deltaX;
            } else {
                if (nextZ > length)
                    return -1.0;

                entered = nextZ;
                cellZ += stepZ;
                nextZ += deltaZ;
            }
        }
    }

    /**
     * Checks whether a block is already among the first entries of an array.
     *
     * @param targets blocks found so far
     * @param count   number of entries in use
     * @param pos     block to look for
     * @return whether the block is among them
     */
    private static boolean contains(BlockPos[] targets, int count, BlockPos pos) {
        for (int i = 0; i < count; i++) {
            if (targets[i].equals(pos))
                return true;
        }

        return false;
    }
}
