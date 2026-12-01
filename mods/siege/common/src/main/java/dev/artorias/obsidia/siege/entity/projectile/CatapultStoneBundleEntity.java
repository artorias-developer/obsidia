package dev.artorias.obsidia.siege.entity.projectile;

import dev.artorias.obsidia.core.api.ModelUnits;
import dev.artorias.obsidia.siege.config.SiegeConfig;
import dev.artorias.obsidia.siege.registry.ModEntities;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Stone bundle thrown by the catapult: stones tied with rope that break apart at the top of the flight. Until then it
 * flies like a {@link CatapultStoneFragmentEntity} and hits like one. On the first server tick it no longer rises it breaks
 * into {@link #FRAGMENTS} fragments ({@link #split}) that scatter over about
 * {@link dev.artorias.obsidia.siege.config.CatapultConfig#fragmentRadius} blocks around the
 * spot it would have landed on, each hitting on its own.
 */
public class CatapultStoneBundleEntity extends CatapultStoneFragmentEntity {
    /**
     * Number of fragments the bundle breaks into.
     */
    public static final int FRAGMENTS = 8;
    /**
     * Distance from the origin, the centre of the bundle, back to its surface, in blocks (the model reaches 5 pixels
     * behind its centre).
     */
    public static final double TAIL_OFFSET = 5.0 / ModelUnits.PIXELS_PER_BLOCK;
    /**
     * How far the bottom of the hitbox lies below the entity position, in blocks; the hitbox covers the whole bundle,
     * whose centre lies on the entity position.
     */
    public static final double HITBOX_DROP = 4.75 / ModelUnits.PIXELS_PER_BLOCK;

    private static final byte SPLIT_EVENT = 62;
    private static final int SPLIT_PARTICLES = 24;
    private static final double SPLIT_PARTICLE_SPREAD = 0.3;
    private static final float SPLIT_SOUND_VOLUME = 2.0F;
    private static final float SPLIT_SOUND_PITCH = 0.7F;

    /**
     * Constructor used by the entity type (client spawn packets, loading from disk).
     *
     * @param type  entity type of the bundle
     * @param level level the bundle exists in
     */
    public CatapultStoneBundleEntity(EntityType<? extends CatapultStoneBundleEntity> type, Level level) {
        super(type, level);
    }

    /**
     * Creates a bundle made from one item of the given ammo. Its damage, which every fragment keeps, is set by the
     * catapult when launched.
     *
     * @param type  entity type of the bundle
     * @param level level the bundle is created in
     * @param ammo  ammo stack the bundle is made from; one item of it is copied
     */
    public CatapultStoneBundleEntity(EntityType<? extends CatapultStoneBundleEntity> type, Level level, ItemStack ammo) {
        super(type, level, ammo);
    }

    /**
     * The bundle's back lies {@link #TAIL_OFFSET} behind the centre.
     *
     * @return {@link #TAIL_OFFSET}, in blocks
     */
    @Override
    public double getTailOffset() {
        return TAIL_OFFSET;
    }

    /**
     * The hitbox is lowered so it covers the whole bundle, whose centre lies on the entity position.
     *
     * @return {@link #HITBOX_DROP}, in blocks
     */
    @Override
    protected double getHitboxDrop() {
        return HITBOX_DROP;
    }

    /**
     * Ticks like a fragment; on the server breaks apart ({@link #split}) once the bundle stops rising.
     */
    @Override
    public void tick() {
        super.tick();

        if (!level().isClientSide && !isRemoved() && !this.inGround && getDeltaMovement().y <= 0.0)
            split();
    }

    /**
     * Breaks the bundle into {@link #FRAGMENTS} fragments at its position and removes it. Each fragment keeps the
     * bundle's velocity, owner and base damage plus a random horizontal push, evenly spread over a disc whose radius is
     * {@link dev.artorias.obsidia.siege.config.CatapultConfig#fragmentRadius} divided by the ticks flown so far: the way
     * down from the top takes about as long as the way up, so the fragments land about that far apart whatever the
     * throw. Clients play the snap of the rope and a puff of
     * stone dust themselves from one entity event ({@link #handleEntityEvent}).
     */
    private void split() {
        Vec3 motion = getDeltaMovement();
        double push = SiegeConfig.get().catapult.fragmentRadius / Math.max(this.tickCount, 1);

        for (int i = 0; i < FRAGMENTS; i++) {
            CatapultStoneFragmentEntity fragment = new CatapultStoneFragmentEntity(ModEntities.CATAPULT_STONE_FRAGMENT, level());
            double angle = this.random.nextDouble() * Mth.TWO_PI;
            double distance = push * Math.sqrt(this.random.nextDouble());
            Vec3 velocity = motion.add(Math.cos(angle) * distance, 0.0, Math.sin(angle) * distance);

            fragment.setPos(position());
            fragment.setOwner(getOwner());
            fragment.setBaseDamage(getBaseDamage());
            fragment.shoot(velocity.x, velocity.y, velocity.z, (float) velocity.length(), 0.0F);
            level().addFreshEntity(fragment);
        }

        level().broadcastEntityEvent(this, SPLIT_EVENT);
        discard();
    }

    /**
     * Plays the effects of breaking apart on a client, see {@link #split}.
     *
     * @param id entity event id
     */
    @Override
    public void handleEntityEvent(byte id) {
        if (id != SPLIT_EVENT) {
            super.handleEntityEvent(id);
            return;
        }

        level().playLocalSound(getX(), getY(), getZ(), SoundEvents.LEASH_KNOT_BREAK, SoundSource.NEUTRAL, SPLIT_SOUND_VOLUME,
                SPLIT_SOUND_PITCH, false);

        BlockParticleOption dust = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState());

        for (int i = 0; i < SPLIT_PARTICLES; i++) {
            level().addParticle(dust, getX() + this.random.nextGaussian() * SPLIT_PARTICLE_SPREAD,
                    getY() + this.random.nextGaussian() * SPLIT_PARTICLE_SPREAD,
                    getZ() + this.random.nextGaussian() * SPLIT_PARTICLE_SPREAD, 0.0, 0.0, 0.0);
        }
    }
}
