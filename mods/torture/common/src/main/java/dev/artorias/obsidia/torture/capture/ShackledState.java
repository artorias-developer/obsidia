package dev.artorias.obsidia.torture.capture;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * State of a shackled entity, attached to it on the server and saved with it ({@code ModAttachments.SHACKLED}): the
 * lock of the shackles it wears. Clients never get it; what they need to know (that the entity is
 * shackled) they read from its attribute modifiers, see {@link Shackles#isShackled}.
 *
 * @param lock lock of the worn shackles, which only its key opens
 */
public record ShackledState(Lock lock) {
    /**
     * Codec of the state in the saved data of the entity.
     */
    public static final Codec<ShackledState> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Lock.CODEC.fieldOf("lock").forGetter(ShackledState::lock)
    ).apply(instance, ShackledState::new));
}
