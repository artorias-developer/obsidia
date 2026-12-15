package dev.artorias.obsidia.torture.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.artorias.obsidia.torture.capture.Seats;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.camel.Camel;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.vehicle.Boat;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Keeps a seated prisoner from controlling its vehicle: vanilla gives a boat or a camel to its first passenger (a camel
 * with a method of its own in this version). Both
 * sides ask the same method, so the prisoner's client does not steer and the server refuses its moves.
 */
@Mixin({Boat.class, AbstractHorse.class, Camel.class})
public abstract class ControlledVehicleMixin {
    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target classes.
     */
    private ControlledVehicleMixin() {
    }

    /**
     * Answers that nobody controls a vehicle whose first passenger is a seated prisoner. A vehicle without a controlling
     * passenger costs nothing more.
     *
     * @param controlling vanilla's answer
     * @return {@code null} for a seated prisoner, otherwise vanilla's answer
     */
    @ModifyReturnValue(method = "getControllingPassenger", at = @At("RETURN"))
    private @Nullable LivingEntity obsidia$refuseSeatedPrisoner(@Nullable LivingEntity controlling) {
        return controlling != null && Seats.isSeated(controlling, (Entity) (Object) this) ? null : controlling;
    }
}
