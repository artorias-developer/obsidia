package dev.artorias.obsidia.siege.entity.projectile;

import dev.artorias.obsidia.core.api.ModelUnits;
import dev.artorias.obsidia.siege.entity.projectile.base.ExplosiveProjectileEntity;
import dev.artorias.obsidia.siege.entity.projectile.base.SiegeProjectileEntity;
import dev.artorias.obsidia.siege.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Stone fragment of a {@link CatapultStoneBundleEntity} that broke apart in flight: a small stone with arrow physics, falling as
 * fast as an arrow, drawn with its own AzureLib model. On its first hit it vanishes: an entity takes the arrow damage
 * the bundle was thrown with; a block breaks together with up to two more behind it along the flight
 * ({@link #breakBlocks}), but only blocks TNT can break ({@link #canBreak}). It is never picked up and leaves no arrow
 * stuck in the entity it hits.
 */
public class CatapultStoneFragmentEntity extends SiegeProjectileEntity {
    /**
     * Gravity of the fragment: the same as the boulder's, so the catapult aims both alike.
     */
    public static final double GRAVITY = CatapultBoulderEntity.GRAVITY;
    /**
     * Distance from the origin, the centre of the fragment, back to its surface, in blocks (the model reaches 2.25
     * pixels behind its centre).
     */
    public static final double TAIL_OFFSET = 2.25 / ModelUnits.PIXELS_PER_BLOCK;
    /**
     * How far the bottom of the hitbox lies below the entity position, in blocks; the hitbox covers the whole fragment,
     * whose centre lies on the entity position.
     */
    public static final double HITBOX_DROP = 2.0 / ModelUnits.PIXELS_PER_BLOCK;
    /**
     * Largest number of blocks one hit breaks; each hit breaks between one and this many, at random.
     */
    public static final int MAX_BROKEN_BLOCKS = 3;
    /**
     * How far behind the hit point, along the flight, blocks are broken, in blocks.
     */
    public static final double BREAK_DEPTH = 3.0;
    private static final float STRONGEST_RAY = 1.3F;
    private static final float RAY_STEP = 0.3F;
    private static final float RAY_RESISTANCE_OFFSET = 0.3F;
    /**
     * Highest blast resistance of a block TNT can break: its strongest ray starts with {@code STRONGEST_RAY} (1.3) times
     * the power of {@link ExplosiveProjectileEntity#EXPLOSION_POWER} and loses
     * {@code (resistance + RAY_RESISTANCE_OFFSET) * RAY_STEP} (both 0.3) in the first block.
     */
    public static final float MAX_BLAST_RESISTANCE = ExplosiveProjectileEntity.EXPLOSION_POWER * STRONGEST_RAY / RAY_STEP - RAY_RESISTANCE_OFFSET;

    private static final double PAST_HIT_POINT = 1.0E-4;

    /**
     * Constructor used by the entity type (client spawn packets, loading from disk) and by the bundle that breaks
     * apart.
     *
     * @param type  entity type of the fragment
     * @param level level the fragment exists in
     */
    public CatapultStoneFragmentEntity(EntityType<? extends CatapultStoneFragmentEntity> type, Level level) {
        super(type, level);
    }

    /**
     * Creates a projectile made from one item of the given ammo. Its damage is set by the weapon when launched.
     *
     * @param type  entity type of the projectile
     * @param level level the projectile is created in
     * @param ammo  ammo stack the projectile is made from; one item of it is copied
     */
    protected CatapultStoneFragmentEntity(EntityType<? extends CatapultStoneFragmentEntity> type, Level level, ItemStack ammo) {
        super(type, level, ammo);
    }

    /**
     * Falls as fast as the boulder.
     *
     * @return the downward acceleration per tick, {@link #GRAVITY}
     */
    @Override
    protected double getDefaultGravity() {
        return GRAVITY;
    }

    /**
     * The fragment's back lies {@link #TAIL_OFFSET} behind the centre.
     *
     * @return {@link #TAIL_OFFSET}, in blocks
     */
    @Override
    public double getTailOffset() {
        return TAIL_OFFSET;
    }

    /**
     * The hitbox is lowered so it covers the whole fragment, whose centre lies on the entity position.
     *
     * @return {@link #HITBOX_DROP}, in blocks
     */
    @Override
    protected double getHitboxDrop() {
        return HITBOX_DROP;
    }

    /**
     * A stone knocks on what it hits.
     *
     * @return the stone hit sound
     */
    @Override
    protected SoundEvent getDefaultHitGroundSoundEvent() {
        return SoundEvents.STONE_HIT;
    }

    /**
     * Deals the arrow damage to the entity, then vanishes.
     *
     * @param result the entity that was hit
     */
    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);

        if (!level().isClientSide)
            discard();
    }

    /**
     * Breaks the hit block and up to two more behind it ({@link #breakBlocks}), then vanishes. A client stops the
     * fragment at the hit like a vanilla arrow, so it does not fly on into the block until the server removes it.
     *
     * @param result the block that was hit
     */
    @Override
    protected void onHitBlock(BlockHitResult result) {
        if (level().isClientSide) {
            super.onHitBlock(result);
            return;
        }

        breakBlocks(result);
        discard();
    }

    /**
     * Breaks between one and {@link #MAX_BROKEN_BLOCKS} blocks, at random: the hit block, then the blocks the flight
     * line enters behind it up to {@link #BREAK_DEPTH}, skipping air. The first block the fragment cannot break
     * ({@link #canBreak}) stops it, so a fragment never breaks through a block TNT could not, nor through a block
     * whoever fired it may not break ({@link #mayBreak}). Blocks are destroyed
     * without drops, with the vanilla break particles and sound.
     *
     * @param result the block that was hit
     */
    private void breakBlocks(BlockHitResult result) {
        BlockPos hit = result.getBlockPos();
        int count = 1 + this.random.nextInt(MAX_BROKEN_BLOCKS);
        List<BlockPos> broken = new ArrayList<>(count);
        Entity owner = getOwner();

        if (!collect(hit, broken, count, owner)) {
            Vec3 direction = getDeltaMovement().normalize();
            Vec3 from = result.getLocation().add(direction.scale(PAST_HIT_POINT));
            Vec3 to = from.add(direction.scale(BREAK_DEPTH));

            BlockGetter.traverseBlocks(from, to, broken, (list, pos) -> pos.equals(hit) || !collect(pos, list, count, owner) ? null : list,
                    list -> list);
        }

        for (BlockPos pos : broken) {
            level().destroyBlock(pos, false, owner);
        }
    }

    /**
     * Adds a block to the blocks to break unless it is air.
     *
     * @param pos    position of the block
     * @param broken blocks to break so far
     * @param count  how many blocks the hit breaks
     * @param owner  whoever fired the fragment, or {@code null}
     * @return whether the search ends here: the block cannot be broken, or enough blocks are found
     */
    private boolean collect(BlockPos pos, List<BlockPos> broken, int count, @Nullable Entity owner) {
        BlockState state = level().getBlockState(pos);

        if (state.isAir())
            return false;

        if (!canBreak(pos, state) || !mayBreak(owner, pos))
            return true;

        broken.add(pos.immutable());
        return broken.size() >= count;
    }

    /**
     * Checks whether TNT going off right next to a block could break it: the block lies within the build height and
     * its blast resistance, or that of the fluid in it, is below {@link #MAX_BLAST_RESISTANCE}.
     *
     * @param pos   position of the block
     * @param state the block
     * @return whether the fragment may break the block
     */
    private boolean canBreak(BlockPos pos, BlockState state) {
        float resistance = Math.max(state.getBlock().getExplosionResistance(), state.getFluidState().getExplosionResistance());

        return level().isInWorldBounds(pos) && resistance < MAX_BLAST_RESISTANCE;
    }

    /**
     * Fallback item of the fragment; it is never picked up.
     *
     * @return a single stone bundle item
     */
    @Override
    protected ItemStack getDefaultPickupItem() {
        return new ItemStack(ModItems.CATAPULT_STONE_BUNDLE);
    }
}
