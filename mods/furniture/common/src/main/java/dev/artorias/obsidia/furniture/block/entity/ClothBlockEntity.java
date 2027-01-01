package dev.artorias.obsidia.furniture.block.entity;

import dev.artorias.obsidia.furniture.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Colour of the cloth on one block of a table. Only covered tables have it. It never ticks and has no renderer: the colour tints the
 * block model when the chunk is built, so it costs nothing per tick and per frame.
 */
public class ClothBlockEntity extends BlockEntity {
    private static final String COLOR_KEY = "color";

    private DyeColor color = DyeColor.WHITE;

    /**
     * Creates the block entity.
     *
     * @param pos   position of the block
     * @param state state of the block
     */
    public ClothBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CLOTH, pos, state);
    }

    /**
     * Returns the colour of the cloth.
     *
     * @return the colour
     */
    public DyeColor getColor() {
        return this.color;
    }

    /**
     * Changes the colour and sends it to the players around. Called on the server.
     *
     * @param color the new colour
     */
    public void setColor(DyeColor color) {
        this.color = color;
        setChanged();

        if (this.level != null)
            this.level.sendBlockUpdated(this.worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    /**
     * Reads the colour. On the client the block is built again with it.
     *
     * @param tag        saved or received data
     * @param registries registries of the level
     */
    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.color = DyeColor.byId(tag.getByte(COLOR_KEY));

        if (this.level != null && this.level.isClientSide)
            this.level.sendBlockUpdated(this.worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    /**
     * Writes the colour.
     *
     * @param tag        data to write to
     * @param registries registries of the level
     */
    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putByte(COLOR_KEY, (byte) this.color.getId());
    }

    /**
     * Gives the colour to the loot table, which copies it to the dropped cloth.
     *
     * @param components components of the block entity
     */
    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        components.set(DataComponents.BASE_COLOR, this.color);
    }

    /**
     * Returns the data sent with the chunk.
     *
     * @param registries registries of the level
     * @return the data with the colour
     */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    /**
     * Returns the packet sent when the colour changes.
     *
     * @return the packet
     */
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
