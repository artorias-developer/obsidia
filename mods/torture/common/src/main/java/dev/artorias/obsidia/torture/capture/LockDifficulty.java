package dev.artorias.obsidia.torture.capture;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.Locale;
import java.util.function.IntFunction;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;

/**
 * How hard a lock is to pick, given by the metal of the key it was bound with: how close to the right angle the pick has to be
 * ({@link Lockpicking#getReach}). Only the server uses the numbers.
 */
public enum LockDifficulty implements StringRepresentable {
    /**
     * Lock of a copper key.
     */
    EASY(10.0F, 60.0F),
    /**
     * Lock of an iron key.
     */
    MEDIUM(5.0F, 45.0F),
    /**
     * Lock of a golden key.
     */
    HARD(2.5F, 25.0F);

    /**
     * Codec of the difficulty in saved data, by name.
     */
    public static final Codec<LockDifficulty> CODEC = StringRepresentable.fromEnum(LockDifficulty::values);
    /**
     * Codec of the difficulty in packets, by ordinal.
     */
    public static final StreamCodec<ByteBuf, LockDifficulty> STREAM_CODEC;

    private static final String TOOLTIP_KEY = "tooltip.obsidia_torture.difficulty";

    static {
        IntFunction<LockDifficulty> byId = ByIdMap.continuous(LockDifficulty::ordinal, values(), ByIdMap.OutOfBoundsStrategy.CLAMP);

        STREAM_CODEC = ByteBufCodecs.idMapper(byId, LockDifficulty::ordinal);
    }

    private final float tolerance;
    private final float falloff;
    private final String name = name().toLowerCase(Locale.ROOT);

    /**
     * Creates the difficulty.
     *
     * @param tolerance distance from the right angle within which the lock turns fully, in degrees
     * @param falloff   distance beyond the tolerance at which it no longer turns at all, in degrees
     */
    LockDifficulty(float tolerance, float falloff) {
        this.tolerance = tolerance;
        this.falloff = falloff;
    }

    /**
     * Returns how far from the right angle the lock still turns fully.
     *
     * @return the distance in degrees
     */
    public float getTolerance() {
        return this.tolerance;
    }

    /**
     * Returns how far beyond the tolerance the lock no longer turns at all.
     *
     * @return the distance in degrees
     */
    public float getFalloff() {
        return this.falloff;
    }

    /**
     * Returns the tooltip line of the difficulty.
     *
     * @return the line
     */
    public Component getTooltip() {
        return Component.translatable(TOOLTIP_KEY, Component.translatable(TOOLTIP_KEY + "." + this.name).withStyle(ChatFormatting.WHITE))
                .withStyle(ChatFormatting.GRAY);
    }

    /**
     * Returns the name in saved data and translation keys.
     *
     * @return the name in lower case
     */
    @Override
    public String getSerializedName() {
        return this.name;
    }
}
