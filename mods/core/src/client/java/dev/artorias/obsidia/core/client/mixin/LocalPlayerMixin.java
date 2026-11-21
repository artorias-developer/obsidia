package dev.artorias.obsidia.core.client.mixin;

import dev.artorias.obsidia.core.model.ShapeSupport;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Client mixin into {@code LocalPlayer}: the player standing on a shaped entity (a siege weapon) is carried along
 * when it moves or turns ({@link ShapeSupport}). The client moves its own player, so only it does the work; other
 * players see the result through the usual position updates.
 */
@Mixin(LocalPlayer.class)
public abstract class LocalPlayerMixin {
    @Unique
    private final ShapeSupport obsidia$support = new ShapeSupport();

    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private LocalPlayerMixin() {
    }

    /**
     * Carries the player by what the hitbox under its feet did since the last tick, before its own movement, after
     * the previous position was stored, so the step is drawn interpolated.
     *
     * @param info callback of the injected method, unused
     */
    @Inject(method = "tick", at = @At("HEAD"))
    private void obsidia$carry(CallbackInfo info) {
        this.obsidia$support.carry((LocalPlayer) (Object) this);
    }

    /**
     * Remembers the hitbox under the player's feet after its own movement.
     *
     * @param info callback of the injected method, unused
     */
    @Inject(method = "tick", at = @At("TAIL"))
    private void obsidia$anchor(CallbackInfo info) {
        this.obsidia$support.anchor((LocalPlayer) (Object) this);
    }
}
