package dev.artorias.obsidia.core.neoforge.client.mixin;

import dev.artorias.obsidia.core.model.ShapedEntities;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Marks the chunks of the shaped entities the client level starts to track, see {@link ShapedEntities}.
 */
@Mixin(targets = "net.minecraft.client.multiplayer.ClientLevel$EntityCallbacks")
public abstract class ClientEntityCallbacksMixin {
    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private ClientEntityCallbacksMixin() {
    }

    /**
     * Marks the chunks of the entity once the level tracks it.
     *
     * @param entity the entity
     * @param info   callback of the injection, unused
     */
    @Inject(method = "onTrackingStart(Lnet/minecraft/world/entity/Entity;)V", at = @At("TAIL"))
    private void obsidia$load(Entity entity, CallbackInfo info) {
        ShapedEntities.onLoad(entity, entity.level());
    }
}
