package dev.artorias.obsidia.torture.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.artorias.obsidia.torture.capture.Leading;
import dev.artorias.obsidia.torture.capture.Seats;
import dev.artorias.obsidia.torture.capture.Shackles;
import dev.artorias.obsidia.torture.entity.PrisonSeatEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Places a led prisoner in front of its captor instead of on top of them, while it rides and when it gets off
 * ({@link Leading#getLedPosition}). Every other rider keeps vanilla's placement.
 * Also gives the first place in a vehicle to a free player over a seated prisoner, and lets rain reach a prisoner held by
 * a pillory or a guillotine, and keeps a shackled entity from swimming, so a sprinting player cannot swim up.
 */
@Mixin(Entity.class)
public abstract class EntityMixin {
    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private EntityMixin() {
    }

    /**
     * Moves a prisoner led by this player to its place in front of them, on every side every tick it rides. Riders of
     * other vehicles cost one type check.
     *
     * @param passenger    the rider
     * @param moveFunction moves the rider
     * @param info         callback of the injection, cancelled for a led prisoner
     */
    @Inject(method = "positionRider(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity$MoveFunction;)V",
            at = @At("HEAD"), cancellable = true)
    private void obsidia$placeLedPrisoner(Entity passenger, Entity.MoveFunction moveFunction, CallbackInfo info) {
        Entity self = (Entity) (Object) this;

        if (!(self instanceof Player) || !Leading.isLedBy(passenger, self))
            return;

        Vec3 position = Leading.getLedPosition(self, passenger);

        moveFunction.accept(passenger, position.x, position.y, position.z);
        info.cancel();
    }

    /**
     * Lets a shackled prisoner get off where it was led, in front of the player, instead of on the player's head.
     * Shackled entities ride players only while led, and vanilla asks after the prisoner has already left; one that died has
     * already dropped its shackles.
     *
     * @param passenger the entity getting off
     * @param info      callback of the injection, given the place in front of the player for a shackled or dead entity
     */
    @Inject(method = "getDismountLocationForPassenger", at = @At("HEAD"), cancellable = true)
    private void obsidia$dismountInFront(LivingEntity passenger, CallbackInfoReturnable<Vec3> info) {
        Entity self = (Entity) (Object) this;

        if (self instanceof Player && (Shackles.isShackled(passenger) || passenger.isDeadOrDying()))
            info.setReturnValue(Leading.getLedPosition(self, passenger));
    }

    /**
     * Lets a free player who boards a vehicle with a seated prisoner take the first place, the one that controls it:
     * vanilla puts a boarding player before a mob, but after another player. Runs on the server once per boarding
     * player.
     *
     * @param first     the first passenger
     * @param passenger the boarding player
     * @return {@code null} if the first passenger is a seated prisoner and the boarding player is not shackled, so
     * vanilla puts the player before it, otherwise the first passenger
     */
    @ModifyExpressionValue(method = "addPassenger",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getFirstPassenger()Lnet/minecraft/world/entity/Entity;", ordinal = 0))
    private @Nullable Entity obsidia$boardBeforePrisoner(@Nullable Entity first, @Local(argsOnly = true) Entity passenger) {
        if (first == null || !Seats.isSeated(first, (Entity) (Object) this))
            return first;

        return passenger instanceof LivingEntity boarding && Shackles.isShackled(boarding) ? first : null;
    }

    /**
     * Counts a prisoner held by a pillory or a guillotine as in the rain when rain falls on top of its block: vanilla
     * looks at the blocks of its feet and the top of its hitbox, which lie under the block or inside it, so the rain
     * would neither keep undead from burning in daylight nor put out a fire. Costs nothing more while vanilla finds rain
     * or it does not rain in the level, otherwise a field read, a type check and a call. A caged prisoner stays dry
     * ({@link PrisonSeatEntity#letsRainIn}).
     *
     * @param inRain vanilla's answer
     * @return {@code true} also for a held prisoner under the rain falling on its block
     */
    @ModifyReturnValue(method = "isInRain", at = @At("RETURN"))
    private boolean obsidia$wetHeldPrisoner(boolean inRain) {
        Entity self = (Entity) (Object) this;
        Level level = self.level();

        if (inRain || !level.isRaining() || !(self.getVehicle() instanceof PrisonSeatEntity seat) || !seat.letsRainIn())
            return inRain;

        return level.isRainingAt(level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, seat.blockPosition()));
    }

    /**
     * Keeps a shackled entity out of the swimming state. Only an entity that would swim costs the check.
     *
     * @param swimming vanilla's answer
     * @return {@code false} for a shackled entity, otherwise vanilla's answer
     */
    @ModifyArg(method = "updateSwimming", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;setSwimming(Z)V"))
    private boolean obsidia$keepShackledFromSwimming(boolean swimming) {
        return swimming && !((Object) this instanceof LivingEntity living && Shackles.isShackled(living));
    }
}
