package dev.artorias.obsidia.core.forge.mixin;

import dev.artorias.obsidia.core.forge.AttachedValues;
import dev.artorias.obsidia.core.forge.ForgeEntityAttachment;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Lets entities hold the values Obsidia mods attach to them ({@link AttachedValues}) and saves the values with the entity.
 */
@Mixin(Entity.class)
public abstract class EntityMixin implements AttachedValues {
    @Unique
    private static final String OBSIDIA$ATTACHED_VALUES = "obsidia_core:attached_values";
    @Unique
    private @Nullable Map<ForgeEntityAttachment<?>, Object> obsidia$attachedValues;

    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private EntityMixin() {
    }

    /**
     * Returns the values attached to this entity.
     *
     * @return the values by their attachment, or {@code null} for none
     */
    @Override
    public @Nullable Map<ForgeEntityAttachment<?>, Object> obsidia$getAttachedValues() {
        return this.obsidia$attachedValues;
    }

    /**
     * Replaces the values attached to this entity.
     *
     * @param values the values by their attachment, or {@code null} for none
     */
    @Override
    public void obsidia$setAttachedValues(@Nullable Map<ForgeEntityAttachment<?>, Object> values) {
        this.obsidia$attachedValues = values;
    }

    /**
     * Saves the values before the data of the class of the entity.
     *
     * @param tag  saved data of the entity
     * @param info callback of the injection, unused
     */
    @Inject(method = "saveWithoutId", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;addAdditionalSaveData(Lnet/minecraft/nbt/CompoundTag;)V"))
    private void obsidia$saveAttachedValues(CompoundTag tag, CallbackInfoReturnable<CompoundTag> info) {
        if (this.obsidia$attachedValues != null)
            tag.put(OBSIDIA$ATTACHED_VALUES, ForgeEntityAttachment.save(this.obsidia$attachedValues));
    }

    /**
     * Reads the values before the data of the class of the entity.
     *
     * @param tag  saved data of the entity
     * @param info callback of the injection, unused
     */
    @Inject(method = "load", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;readAdditionalSaveData(Lnet/minecraft/nbt/CompoundTag;)V"))
    private void obsidia$loadAttachedValues(CompoundTag tag, CallbackInfo info) {
        this.obsidia$attachedValues = tag.contains(OBSIDIA$ATTACHED_VALUES) ? ForgeEntityAttachment.load(tag.getCompound(OBSIDIA$ATTACHED_VALUES)) : null;
    }
}
