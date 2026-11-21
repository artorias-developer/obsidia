package dev.artorias.obsidia.siege.mixin;

import dev.artorias.obsidia.siege.entity.projectile.ExplosiveProjectileEntity;
import net.minecraft.world.level.Explosion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Common mixin into explosions: lets an explosive siege projectile (cannon ball, catapult boulder) shrink the list of blocks its explosion destroys once vanilla has
 * computed it, so the blocks are chosen exactly like TNT's and only their number changes.
 */
@Mixin(Explosion.class)
public abstract class ExplosionMixin {
    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private ExplosionMixin() {
    }

    /**
     * After vanilla has computed the blocks to destroy and hit the entities, hands the explosion to the explosive
     * projectile that caused it, see {@link ExplosiveProjectileEntity#limitBlocksToBlow}. This runs before the blocks are destroyed and
     * before the server sends the list to clients, so they get the reduced list. Explosions on the client, built from
     * that packet, have no source entity and are left alone.
     *
     * @param info callback of the injection, unused
     */
    @Inject(method = "explode()V", at = @At("TAIL"))
    private void obsidia$limitProjectileBlocks(CallbackInfo info) {
        Explosion explosion = (Explosion) (Object) this;

        if (explosion.getDirectSourceEntity() instanceof ExplosiveProjectileEntity projectile)
            projectile.limitBlocksToBlow(explosion);
    }
}
