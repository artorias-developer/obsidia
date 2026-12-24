package dev.artorias.obsidia.siege.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.artorias.obsidia.siege.entity.EntangledEntity;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Common mixin into entities: an entangled living entity cannot get on anything (mounts, boats, minecarts, siege
 * weapons), on every side. Forced riding (commands) skips the check like every vanilla one.
 */
@Mixin(Entity.class)
public abstract class EntityMixin {
    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private EntityMixin() {
    }

    /**
     * Refuses riding anything while the entity is entangled; otherwise vanilla's answer stays.
     *
     * @param canRide vanilla's answer
     * @return {@code false} for an entangled entity, otherwise vanilla's answer
     */
    @ModifyReturnValue(method = "canRide", at = @At("RETURN"))
    private boolean obsidia$noEntangledRiding(boolean canRide) {
        return canRide && !((Object) this instanceof EntangledEntity entangled && entangled.obsidia$isEntangled());
    }
}
