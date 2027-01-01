package dev.artorias.obsidia.torture.neoforge.mixin;

import dev.artorias.obsidia.torture.capture.Sacks;
import dev.artorias.obsidia.torture.capture.Shackles;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.npc.Villager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Hands the shackles and the sack of a villager struck by lightning over to the witch it turns into, as {@link MobMixin} does for
 * other conversions.
 */
@Mixin(Villager.class)
public abstract class VillagerMixin {
    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private VillagerMixin() {
    }

    /**
     * Hands the worn things over to the witch.
     *
     * @param witch the witch
     * @return the witch
     */
    @ModifyArg(method = "thunderHit", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;addFreshEntityWithPassengers(Lnet/minecraft/world/entity/Entity;)V"))
    private Entity obsidia$handOver(Entity witch) {
        Villager self = (Villager) (Object) this;

        Shackles.onConversion(self, (Mob) witch);
        Sacks.onConversion(self, (Mob) witch);
        return witch;
    }
}
