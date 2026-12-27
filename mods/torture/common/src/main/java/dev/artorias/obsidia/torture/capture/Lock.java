package dev.artorias.obsidia.torture.capture;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringUtil;
import org.jetbrains.annotations.Nullable;

/**
 * Lock of one pair of shackles (later also of one cage) and of the one key bound to it: a random id that the key must
 * match, the name the player gave it when binding and the difficulty given by the metal of the key. Kept in the item component {@code obsidia_torture:lock} of the
 * bound key and shackles and in the state of a shackled entity; never changed after binding.
 *
 * @param id   random id of the lock, which the key must carry to open it
 * @param name name given when binding, shown in the tooltips
 * @param difficulty how hard it is to pick
 */
public record Lock(UUID id, String name, LockDifficulty difficulty) {
    /**
     * Longest name of a lock, in characters.
     */
    public static final int MAX_NAME_LENGTH = 32;
    /**
     * Codec of the lock in saved data (item components, entity state). A lock saved without a difficulty is a medium one.
     */
    public static final Codec<Lock> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            UUIDUtil.CODEC.fieldOf("id").forGetter(Lock::id),
            Codec.STRING.fieldOf("name").forGetter(Lock::name),
            LockDifficulty.CODEC.optionalFieldOf("difficulty", LockDifficulty.MEDIUM).forGetter(Lock::difficulty)
    ).apply(instance, Lock::new));
    /**
     * Codec of the lock in packets, so clients can show the name in the tooltips.
     */
    public static final StreamCodec<ByteBuf, Lock> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, Lock::id,
            ByteBufCodecs.STRING_UTF8, Lock::name,
            LockDifficulty.STREAM_CODEC, Lock::difficulty,
            Lock::new
    );

    private static final String TOOLTIP_KEY = "tooltip.obsidia_torture.lock";

    /**
     * Turns the text a player typed into the name of a lock: control characters removed and spaces at the ends
     * trimmed. Used by the server on the received text, which a modified client may have filled with anything.
     *
     * @param text typed text
     * @return the name, or {@code null} if nothing is left or it is longer than {@link #MAX_NAME_LENGTH}
     */
    public static @Nullable String toName(String text) {
        String name = StringUtil.filterText(text).strip();

        return name.isEmpty() || name.length() > MAX_NAME_LENGTH ? null : name;
    }

    /**
     * Adds the lines with the name and the difficulty of the lock to the tooltip of a bound item.
     *
     * @param lock  lock of the item, or {@code null} for an item not bound yet, which gets no lines
     * @param lines tooltip lines to add to
     */
    public static void addTooltip(@Nullable Lock lock, List<Component> lines) {
        if (lock == null)
            return;

        lines.add(Component.translatable(TOOLTIP_KEY, Component.literal(lock.name()).withStyle(ChatFormatting.WHITE))
                .withStyle(ChatFormatting.GRAY));
        lines.add(lock.difficulty().getTooltip());
    }
}
