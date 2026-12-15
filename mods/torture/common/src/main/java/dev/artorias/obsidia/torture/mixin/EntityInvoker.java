package dev.artorias.obsidia.torture.mixin;

import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * Opens vanilla's check whether a vehicle has room for one more passenger.
 */
@Mixin(Entity.class)
public interface EntityInvoker {
    /**
     * Calls {@code canAddPassenger} of the vehicle, also when its class overrides it.
     *
     * @param passenger the entity about to ride it
     * @return whether there is room
     */
    @Invoker("canAddPassenger")
    boolean obsidia$canAddPassenger(Entity passenger);
}
