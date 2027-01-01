package dev.artorias.obsidia.core.forge;

import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import dev.artorias.obsidia.core.api.EntityAttachment;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

/**
 * Entity attachment kept in {@link AttachedValues} and saved with the entity. It follows the entity into another dimension and a player
 * recreated alive, and is dropped on death and mob conversion, which make a new entity.
 *
 * @param id    id of the attachment, also its key in the saved data
 * @param codec codec writing and reading the value in the saved data
 * @param <T>   type of the attached value
 */
public record ForgeEntityAttachment<T>(ResourceLocation id, Codec<T> codec) implements EntityAttachment<T> {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Map<ResourceLocation, ForgeEntityAttachment<?>> ATTACHMENTS = new HashMap<>();

    /**
     * Creates an attachment and remembers it for reading the saved data of entities.
     *
     * @param id    id of the attachment
     * @param codec codec of the value
     * @param <T>   type of the attached value
     * @return the attachment
     */
    static <T> ForgeEntityAttachment<T> create(ResourceLocation id, Codec<T> codec) {
        ForgeEntityAttachment<T> attachment = new ForgeEntityAttachment<>(id, codec);

        ATTACHMENTS.put(id, attachment);
        return attachment;
    }

    /**
     * Reads the attachment of the entity.
     *
     * @param entity the entity
     * @return the attached value, or {@code null} if the entity has none
     */
    @Override
    @SuppressWarnings("unchecked")
    public @Nullable T get(Entity entity) {
        Map<ForgeEntityAttachment<?>, Object> values = ((AttachedValues) entity).obsidia$getAttachedValues();

        return values == null ? null : (T) values.get(this);
    }

    /**
     * Attaches the value to the entity.
     *
     * @param entity the entity
     * @param value  value to attach
     */
    @Override
    public void set(Entity entity, T value) {
        AttachedValues holder = (AttachedValues) entity;
        Map<ForgeEntityAttachment<?>, Object> values = holder.obsidia$getAttachedValues();

        if (values == null) {
            values = new IdentityHashMap<>();
            holder.obsidia$setAttachedValues(values);
        }

        values.put(this, value);
    }

    /**
     * Removes the attachment of the entity.
     *
     * @param entity the entity
     * @return the removed value, or {@code null} if the entity had none
     */
    @Override
    @SuppressWarnings("unchecked")
    public @Nullable T remove(Entity entity) {
        AttachedValues holder = (AttachedValues) entity;
        Map<ForgeEntityAttachment<?>, Object> values = holder.obsidia$getAttachedValues();

        if (values == null)
            return null;

        T removed = (T) values.remove(this);

        if (values.isEmpty())
            holder.obsidia$setAttachedValues(null);

        return removed;
    }

    /**
     * Writes the values of an entity.
     *
     * @param values the values by their attachment
     * @return the saved values by the ids of their attachments
     */
    public static CompoundTag save(Map<ForgeEntityAttachment<?>, Object> values) {
        CompoundTag tag = new CompoundTag();

        values.forEach((attachment, value) -> attachment.write(tag, value));
        return tag;
    }

    /**
     * Reads the values of an entity. Values of mods that are gone are left out.
     *
     * @param tag the saved values by the ids of their attachments
     * @return the values by their attachment, or {@code null} if there are none
     */
    public static @Nullable Map<ForgeEntityAttachment<?>, Object> load(CompoundTag tag) {
        Map<ForgeEntityAttachment<?>, Object> values = new IdentityHashMap<>();

        for (String key : tag.getAllKeys()) {
            ForgeEntityAttachment<?> attachment = ATTACHMENTS.get(ResourceLocation.tryParse(key));

            if (attachment != null)
                attachment.codec.parse(NbtOps.INSTANCE, tag.get(key)).resultOrPartial(LOGGER::error).ifPresent(value -> values.put(attachment, value));
        }

        return values.isEmpty() ? null : values;
    }

    /**
     * Writes a value of this attachment.
     *
     * @param tag   the saved values
     * @param value the value
     */
    @SuppressWarnings("unchecked")
    private void write(CompoundTag tag, Object value) {
        this.codec.encodeStart(NbtOps.INSTANCE, (T) value).resultOrPartial(LOGGER::error).ifPresent(saved -> tag.put(this.id.toString(), saved));
    }

    /**
     * Compares by identity: every attachment is created once.
     *
     * @param other the other object
     * @return {@code true} for the same attachment
     */
    @Override
    public boolean equals(Object other) {
        return this == other;
    }

    /**
     * Returns the hash of the identity, see {@link #equals}.
     *
     * @return the hash
     */
    @Override
    public int hashCode() {
        return System.identityHashCode(this);
    }
}
