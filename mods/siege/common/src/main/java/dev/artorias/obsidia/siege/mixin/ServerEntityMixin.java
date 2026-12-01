package dev.artorias.obsidia.siege.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.artorias.obsidia.siege.entity.siege.base.SiegeWeaponEntity;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Common mixin into the server-side entity tracker: builds the spawn packet of a siege weapon with
 * {@link SiegeWeaponEntity#getAddEntityPacket(ServerEntity)}, which refreshes the weapon's synced data for the client
 * that starts tracking it and needs the tracker for that; the vanilla method of this version is not given it. Every
 * other entity keeps the vanilla packet.
 */
@Mixin(ServerEntity.class)
public abstract class ServerEntityMixin {
    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private ServerEntityMixin() {
    }

    /**
     * Builds the spawn packet sent to a player who starts tracking the entity.
     *
     * @param entity   the tracked entity
     * @param original the vanilla packet call
     * @return the spawn packet
     */
    @WrapOperation(
            method = "sendPairingData",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getAddEntityPacket()Lnet/minecraft/network/protocol/Packet;")
    )
    private Packet<ClientGamePacketListener> obsidia$siegeWeaponSpawnPacket(Entity entity,
                                                                           Operation<Packet<ClientGamePacketListener>> original) {
        if (entity instanceof SiegeWeaponEntity weapon)
            return weapon.getAddEntityPacket((ServerEntity) (Object) this);

        return original.call(entity);
    }
}
