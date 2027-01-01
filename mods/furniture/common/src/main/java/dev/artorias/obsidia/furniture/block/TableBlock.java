package dev.artorias.obsidia.furniture.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.AABB;

/**
 * Table of two blocks beside each other. Its top fills both, so things can stand on it and tables in a row join.
 */
public class TableBlock extends ClothedTableBlock {
    private static final IntegerProperty PART = IntegerProperty.create("part", 0, 1);

    /**
     * Creates the block.
     *
     * @param properties block properties
     */
    public TableBlock(Properties properties) {
        super(properties, 2, 1, new AABB(0.0, 12.0, 0.0, 32.0, 16.0, 16.0), new AABB(1.0, 0.0, 1.0, 6.0, 12.0, 15.0), new AABB(26.0, 0.0, 1.0, 31.0, 12.0, 15.0));
    }

    /**
     * Returns the codec of the block.
     *
     * @return the codec
     */
    @Override
    protected MapCodec<? extends TableBlock> codec() {
        return simpleCodec(TableBlock::new);
    }

    /**
     * Returns the property with the number of the part.
     *
     * @return the property
     */
    @Override
    protected IntegerProperty getPartProperty() {
        return PART;
    }
}
