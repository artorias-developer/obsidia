package dev.artorias.obsidia.siege.client.render.particle;

import dev.artorias.obsidia.siege.entity.CannonSmokeCloudEntity;
import dev.artorias.obsidia.siege.particle.SmokeCloudParticleOptions;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.util.Mth;

/**
 * Puff of the dense smoke of a smoke cloud ({@link CannonSmokeCloudEntity}): a large, dark grey, opaque puff with a
 * campfire smoke sprite, of the size and life given in its {@link SmokeCloudParticleOptions}. The sprite has only fully
 * transparent and fully opaque pixels, so the puff is drawn opaque with its transparent pixels cut out: shader packs draw
 * translucent particles in their own pass with their own blending, where the smoke would be see-through. It appears by growing from {@link #START_SCALE} of its size over
 * {@link #GROW_TICKS}, hangs still and vanishes by shrinking over its last {@link #SHRINK_TICKS}. A puff given a speed
 * flies, slowed by
 * {@link CannonSmokeCloudEntity#PUFF_FRICTION} every tick, and stops at blocks; once it stands still it no longer moves
 * or checks for collisions.
 */
public class SmokeCloudParticle extends TextureSheetParticle {
    private static final float MIN_GREY = 0.35F;
    private static final float GREY_SPREAD = 0.1F;
    private static final float GROW_TICKS = 10.0F;
    private static final float SHRINK_TICKS = 20.0F;
    private static final float START_SCALE = 0.3F;
    private static final double STILL_SPEED_SQR = 1.0E-6;
    private static final float HITBOX_SIZE = 0.25F;

    private final float fullSize;

    /**
     * Creates a puff with a random tone and turn.
     *
     * @param level   level the puff is drawn in
     * @param x       x position
     * @param y       y position
     * @param z       z position
     * @param xd      x speed, in blocks per tick
     * @param yd      y speed, in blocks per tick
     * @param zd      z speed, in blocks per tick
     * @param options size and life of the puff
     * @param sprites campfire smoke sprites, one picked at random
     */
    protected SmokeCloudParticle(ClientLevel level, double x, double y, double z, double xd, double yd, double zd,
            SmokeCloudParticleOptions options, SpriteSet sprites) {
        super(level, x, y, z);
        this.xd = xd;
        this.yd = yd;
        this.zd = zd;
        this.friction = CannonSmokeCloudEntity.PUFF_FRICTION;
        this.gravity = 0.0F;
        this.lifetime = Math.max(1, options.lifetime());
        this.fullSize = options.size() / 2.0F;
        this.quadSize = this.fullSize;
        this.roll = this.random.nextFloat() * Mth.TWO_PI;
        this.oRoll = this.roll;
        float grey = MIN_GREY + this.random.nextFloat() * GREY_SPREAD;
        setColor(grey, grey, grey);
        setSize(HITBOX_SIZE, HITBOX_SIZE);
        pickSprite(sprites);
    }

    /**
     * Moves the puff while it still has speed and removes it at the end of its life.
     */
    @Override
    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;

        if (this.age++ >= this.lifetime) {
            remove();
            return;
        }

        if (this.xd * this.xd + this.yd * this.yd + this.zd * this.zd > STILL_SPEED_SQR) {
            move(this.xd, this.yd, this.zd);
            this.xd *= this.friction;
            this.yd *= this.friction;
            this.zd *= this.friction;
        }
    }

    /**
     * Half width of the puff this frame: growing from {@link #START_SCALE} of the full size over {@link #GROW_TICKS},
     * full, then shrinking to nothing over the last {@link #SHRINK_TICKS} of its life, eased at both ends.
     *
     * @param partialTick share of the tick passed since the last tick
     * @return half width of the drawn square, in blocks
     */
    @Override
    public float getQuadSize(float partialTick) {
        float age = this.age + partialTick;
        float grow = Mth.clamp(age / GROW_TICKS, 0.0F, 1.0F);
        float shrink = Mth.clamp((this.lifetime - age) / SHRINK_TICKS, 0.0F, 1.0F);
        float scale = Math.min(START_SCALE + (1.0F - START_SCALE) * grow * (2.0F - grow), shrink * (2.0F - shrink));

        return this.fullSize * scale;
    }

    /**
     * Drawn opaque with the transparent pixels of the sprite cut out, so the smoke hides everything behind it with and
     * without shader packs.
     *
     * @return {@link ParticleRenderType#PARTICLE_SHEET_OPAQUE}
     */
    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_OPAQUE;
    }

    /**
     * Provider of smoke cloud puffs.
     */
    public static class Provider implements ParticleProvider<SmokeCloudParticleOptions> {
        private final SpriteSet sprites;

        /**
         * Creates the provider.
         *
         * @param sprites sprites of the particle, from {@code particles/smoke_cloud.json}
         */
        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        /**
         * Creates a puff.
         *
         * @param options size and life of the puff
         * @param level   level the puff is drawn in
         * @param x       x position
         * @param y       y position
         * @param z       z position
         * @param xd      x speed, in blocks per tick
         * @param yd      y speed, in blocks per tick
         * @param zd      z speed, in blocks per tick
         * @return the new puff
         */
        @Override
        public Particle createParticle(SmokeCloudParticleOptions options, ClientLevel level, double x, double y, double z, double xd,
                double yd, double zd) {
            return new SmokeCloudParticle(level, x, y, z, xd, yd, zd, options, this.sprites);
        }
    }
}
