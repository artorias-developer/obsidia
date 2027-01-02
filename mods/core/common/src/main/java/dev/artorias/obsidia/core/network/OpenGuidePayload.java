package dev.artorias.obsidia.core.network;

import dev.artorias.obsidia.core.ObsidiaCore;
import dev.artorias.obsidia.core.api.ObsidiaPayload;
import dev.artorias.obsidia.core.api.PayloadType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.Item;

/**
 * Lets the client open a guide book ({@code GuideBookItem}).
 *
 * @param book     the item
 * @param settings settings of the server as JSON, empty for a mod without any
 */
public record OpenGuidePayload(Item book, String settings) implements ObsidiaPayload {
    /**
     * Payload type, which the client registers with its handler.
     */
    public static final PayloadType<OpenGuidePayload> TYPE = new PayloadType<>(ObsidiaCore.REGISTRAR.id("open_guide"), OpenGuidePayload::read);

    /**
     * Writes the payload: the item and the settings.
     *
     * @param buf buffer to write into
     */
    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeId(BuiltInRegistries.ITEM, this.book);
        buf.writeUtf(this.settings);
    }

    /**
     * Reads a payload written by {@link #write(FriendlyByteBuf)}.
     *
     * @param buf received data
     * @return the payload
     */
    private static OpenGuidePayload read(FriendlyByteBuf buf) {
        return new OpenGuidePayload(buf.readById(BuiltInRegistries.ITEM), buf.readUtf());
    }

    /**
     * Identifies this payload on the network.
     *
     * @return {@link #TYPE}
     */
    @Override
    public PayloadType<?> type() {
        return TYPE;
    }
}
