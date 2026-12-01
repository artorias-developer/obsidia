package dev.artorias.obsidia.core.api;

import net.minecraft.network.FriendlyByteBuf;

/**
 * Play payload of an Obsidia mod, sent on its own channel named by its {@link PayloadType}.
 */
public interface ObsidiaPayload {
    /**
     * Identifies this payload on the network.
     *
     * @return the type of the payload
     */
    PayloadType<?> type();

    /**
     * Writes the data of the payload; {@link PayloadType#reader()} reads it back in the same order.
     *
     * @param buf buffer to write into
     */
    void write(FriendlyByteBuf buf);
}
