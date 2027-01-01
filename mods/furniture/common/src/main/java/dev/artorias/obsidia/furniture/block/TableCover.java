package dev.artorias.obsidia.furniture.block;

import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/**
 * What lies on a table: nothing, or a runner or a tablecloth in one of the patterns. The colour is kept by {@code ClothBlockEntity}.
 */
public enum TableCover implements StringRepresentable {
    /**
     * The bare table.
     */
    NONE("none"),
    /**
     * Runner of one colour.
     */
    RUNNER_PLAIN("runner_plain"),
    /**
     * Runner with a leafy twig between lines.
     */
    RUNNER_BORDER("runner_border"),
    /**
     * Runner with an oval wreath and twigs.
     */
    RUNNER_WREATH("runner_wreath"),
    /**
     * Runner with pomegranates among stems.
     */
    RUNNER_POMEGRANATE("runner_pomegranate"),
    /**
     * Runner with a small oval and curling arms.
     */
    RUNNER_ARABESQUE("runner_arabesque"),
    /**
     * Runner with a sun and stems around flowers.
     */
    RUNNER_SUN("runner_sun"),
    /**
     * Tablecloth of one colour.
     */
    TABLECLOTH_PLAIN("tablecloth_plain"),
    /**
     * Tablecloth with a border of scrolling leaves.
     */
    TABLECLOTH_BORDER("tablecloth_border"),
    /**
     * Tablecloth with an oval wreath and bouquets in the corners.
     */
    TABLECLOTH_WREATH("tablecloth_wreath"),
    /**
     * Tablecloth with stems that roll up around pomegranates.
     */
    TABLECLOTH_POMEGRANATE("tablecloth_pomegranate"),
    /**
     * Tablecloth with thin curling arms around an oval.
     */
    TABLECLOTH_ARABESQUE("tablecloth_arabesque"),
    /**
     * Tablecloth with a sun among hearts of gold braid.
     */
    TABLECLOTH_SUN("tablecloth_sun");

    /**
     * State of the tables with the cloth on them.
     */
    public static final EnumProperty<TableCover> PROPERTY = EnumProperty.create("cover", TableCover.class);

    private final String name;

    /**
     * Creates the value.
     *
     * @param name name in the block state, also the id of the item
     */
    TableCover(String name) {
        this.name = name;
    }

    /**
     * Returns the name in the block state, which is also the path of the item id.
     *
     * @return the name
     */
    @Override
    public String getSerializedName() {
        return this.name;
    }
}
