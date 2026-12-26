package dev.artorias.obsidia.torture.capture;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * Lock of the shackles of an entity saved by a version up to 1.1.1, attached to it ({@code ModAttachments.SHACKLED}). Now
 * the shackles are the item in the boots slot, see {@link Shackles#onLoad}.
 *
 * @param lock the lock of the shackles
 */
public record ShackledState(Lock lock) {
    /**
     * Codec of the state in the saved data of the entity.
     */
    public static final Codec<ShackledState> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Lock.CODEC.fieldOf("lock").forGetter(ShackledState::lock)
    ).apply(instance, ShackledState::new));
}
