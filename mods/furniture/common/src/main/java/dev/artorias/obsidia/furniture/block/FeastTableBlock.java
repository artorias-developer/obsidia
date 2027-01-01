package dev.artorias.obsidia.furniture.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.AABB;

/**
 * Feast table of four by two blocks. Its top fills them all, so things can stand on it and tables in a row join.
 */
public class FeastTableBlock extends ClothedTableBlock {
    private static final IntegerProperty PART = IntegerProperty.create("part", 0, 7);

    /**
     * Creates the block.
     *
     * @param properties block properties
     */
    public FeastTableBlock(Properties properties) {
        super(properties, 4, 2, new AABB(0.0, 11.0, 0.0, 64.0, 16.0, 32.0), new AABB(2.0, 0.0, 2.0, 8.0, 11.0, 30.0),
                new AABB(56.0, 0.0, 2.0, 62.0, 11.0, 30.0));
    }

    /**
     * Returns the codec of the block.
     *
     * @return the codec
     */
    @Override
    protected MapCodec<? extends FeastTableBlock> codec() {
        return simpleCodec(FeastTableBlock::new);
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
