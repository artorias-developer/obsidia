package dev.artorias.obsidia.core.api;

import java.util.function.Function;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

/**
 * Type of an {@link ObsidiaPayload}: the channel it is sent on and how it is read.
 *
 * @param id     channel id, in the mod's namespace
 * @param reader reads a payload written by {@link ObsidiaPayload#write(FriendlyByteBuf)}
 * @param <T>    payload class
 */
public record PayloadType<T extends ObsidiaPayload>(ResourceLocation id, Function<FriendlyByteBuf, T> reader) {
}
