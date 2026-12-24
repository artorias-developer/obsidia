package dev.artorias.obsidia.siege.mixin;

import dev.artorias.obsidia.siege.entity.EntangledEntity;
import dev.artorias.obsidia.siege.registry.ModMobEffects;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Common mixin into living entities: syncs whether the entity is entangled
 * ({@link ModMobEffects#ENTANGLED}) to every client tracking it, since vanilla sends effects only to the entity itself
 * (when it is a player) and to its riders. One boolean of synced data, set by the server when the effect starts, ends,
 * is cleared or is loaded with the entity; it is sent only when it changes and, as a non-default value, to clients that
 * start tracking an entangled entity, so the ropes look the same for every player. An entangled entity cannot jump; it
 * runs on every side, so the local player does not jump either.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin implements EntangledEntity {
    /**
     * Synced entangled state. Defined in the static initializer of {@link LivingEntity}, before any subclass defines
     * its own entries, so the ids of all entries stay unique.
     */
    @Unique
    private static final EntityDataAccessor<Boolean> OBSIDIA$ENTANGLED = SynchedEntityData.defineId(LivingEntity.class,
            EntityDataSerializers.BOOLEAN);

    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private LivingEntityMixin() {
    }

    /**
     * Reads the synced entangled state.
     *
     * @return whether the entity is entangled
     */
    @Override
    public boolean obsidia$isEntangled() {
        return obsidia$self().getEntityData().get(OBSIDIA$ENTANGLED);
    }

    /**
     * Adds the entangled state to the synced data, off by default.
     *
     * @param builder synced data builder of the entity
     * @param info    callback info, unused
     */
    @Inject(method = "defineSynchedData", at = @At("TAIL"))
    private void obsidia$defineEntangled(SynchedEntityData.Builder builder, CallbackInfo info) {
        builder.define(OBSIDIA$ENTANGLED, false);
    }

    /**
     * Marks the entity entangled when the effect starts on the server.
     *
     * @param effect the effect that started
     * @param source entity that applied it, unused
     * @param info   callback info, unused
     */
    @Inject(method = "onEffectAdded", at = @At("TAIL"))
    private void obsidia$entangle(MobEffectInstance effect, @Nullable Entity source, CallbackInfo info) {
        if (!obsidia$self().level().isClientSide && effect.is(ModMobEffects.ENTANGLED))
            obsidia$self().getEntityData().set(OBSIDIA$ENTANGLED, true);
    }

    /**
     * Clears the entangled state when the effect ends or is removed on the server (timeout, milk, commands).
     *
     * @param effect the effect that ended
     * @param info   callback info, unused
     */
    @Inject(method = "onEffectRemoved", at = @At("TAIL"))
    private void obsidia$release(MobEffectInstance effect, CallbackInfo info) {
        if (!obsidia$self().level().isClientSide && effect.is(ModMobEffects.ENTANGLED))
            obsidia$self().getEntityData().set(OBSIDIA$ENTANGLED, false);
    }

    /**
     * Restores the entangled state from the loaded effects, which vanilla puts back without
     * {@code onEffectAdded}.
     *
     * @param tag  saved entity data, unused
     * @param info callback info, unused
     */
    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void obsidia$loadEntangled(CompoundTag tag, CallbackInfo info) {
        obsidia$self().getEntityData().set(OBSIDIA$ENTANGLED, obsidia$self().hasEffect(ModMobEffects.ENTANGLED));
    }

    /**
     * Cancels the jump of an entangled entity; players are stopped earlier by {@code PlayerMixin}, whose override also
     * counts the jump.
     *
     * @param info callback info, cancelled for an entangled entity
     */
    @Inject(method = "jumpFromGround", at = @At("HEAD"), cancellable = true)
    private void obsidia$noEntangledJump(CallbackInfo info) {
        if (obsidia$isEntangled())
            info.cancel();
    }

    /**
     * Returns the entity this mixin is merged into.
     *
     * @return this living entity
     */
    @Unique
    private LivingEntity obsidia$self() {
        return (LivingEntity) (Object) this;
    }
}
