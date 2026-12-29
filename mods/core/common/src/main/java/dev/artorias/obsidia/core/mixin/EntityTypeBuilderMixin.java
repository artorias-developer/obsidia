package dev.artorias.obsidia.core.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.datafixers.DSL.TypeReference;
import com.mojang.datafixers.types.Type;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Lets an entity type be built without a name: vanilla uses the name only to look for a data fixer, which it has for its
 * own entities alone, and logs an error for any other.
 */
@Mixin(EntityType.Builder.class)
public abstract class EntityTypeBuilderMixin {
    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private EntityTypeBuilderMixin() {
    }

    /**
     * Skips the search for a data fixer of an entity type without a name; named ones are searched as usual.
     *
     * @param reference kind of the data
     * @param name      name of the entity type, or {@code null}
     * @param original  vanilla's search
     * @return {@code null} without a name, otherwise vanilla's result
     */
    @WrapOperation(method = "build", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/Util;fetchChoiceType(Lcom/mojang/datafixers/DSL$TypeReference;Ljava/lang/String;)Lcom/mojang/datafixers/types/Type;"))
    private @Nullable Type<?> obsidia$skipDataFixer(TypeReference reference, @Nullable String name, Operation<Type<?>> original) {
        return name == null ? null : original.call(reference, name);
    }
}
