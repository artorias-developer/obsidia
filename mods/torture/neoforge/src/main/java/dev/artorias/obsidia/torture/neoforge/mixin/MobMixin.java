package dev.artorias.obsidia.torture.neoforge.mixin;

import dev.artorias.obsidia.torture.capture.Sacks;
import dev.artorias.obsidia.torture.capture.Shackles;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Hands the shackles and the sack of a mob over to the mob it turns into before that one enters the level; the conversion event
 * of NeoForge comes after the old mob is gone.
 */
@Mixin(Mob.class)
public abstract class MobMixin {
    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private MobMixin() {
    }

    /**
     * Hands the worn things over to the new mob.
     *
     * @param converted the new mob
     * @return the new mob
     */
    @ModifyArg(method = "convertTo", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"))
    private Entity obsidia$handOver(Entity converted) {
        Mob self = (Mob) (Object) this;

        Shackles.onConversion(self, (Mob) converted);
        Sacks.onConversion(self, (Mob) converted);
        return converted;
    }
}
