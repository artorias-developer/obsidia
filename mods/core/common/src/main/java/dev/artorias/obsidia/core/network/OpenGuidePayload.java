package dev.artorias.obsidia.core.network;

import dev.artorias.obsidia.core.ObsidiaCore;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.Item;

/**
 * Lets the client open a guide book ({@code GuideBookItem}).
 *
 * @param book     the item
 * @param settings settings of the server as JSON, empty for a mod without any
 */
public record OpenGuidePayload(Item book, String settings) implements CustomPacketPayload {
    /**
     * Payload type, registered by the initializer of the core.
     */
    public static final Type<OpenGuidePayload> TYPE = new Type<>(ObsidiaCore.REGISTRAR.id("open_guide"));
    /**
     * Codec of the payload: the item and the settings.
     */
    public static final StreamCodec<RegistryFriendlyByteBuf, OpenGuidePayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.registry(Registries.ITEM), OpenGuidePayload::book,
            ByteBufCodecs.STRING_UTF8, OpenGuidePayload::settings,
            OpenGuidePayload::new
    );

    /**
     * Identifies this payload on the network.
     *
     * @return {@link #TYPE}
     */
    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
