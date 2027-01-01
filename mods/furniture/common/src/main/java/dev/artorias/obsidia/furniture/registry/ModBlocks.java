package dev.artorias.obsidia.furniture.registry;

import dev.artorias.obsidia.furniture.ObsidiaFurniture;
import dev.artorias.obsidia.furniture.block.ArmchairType;
import dev.artorias.obsidia.furniture.block.BenchBlock;
import dev.artorias.obsidia.furniture.block.ChairType;
import dev.artorias.obsidia.furniture.block.FeastTableBlock;
import dev.artorias.obsidia.furniture.block.FurnitureWood;
import dev.artorias.obsidia.furniture.block.SeatBlock;
import dev.artorias.obsidia.furniture.block.SeatType;
import dev.artorias.obsidia.furniture.block.StoolType;
import dev.artorias.obsidia.furniture.block.TableBlock;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.stream.Stream;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;

/**
 * Registry of the mod's blocks.
 */
public final class ModBlocks {
    private static final float HARDNESS = 2.0F;
    private static final float RESISTANCE = 3.0F;

    /**
     * The armchairs by their type, in the order of the creative tab.
     */
    public static final Map<ArmchairType, SeatBlock> ARMCHAIRS = registerSeats(ArmchairType.class);
    /**
     * The chairs without arms by their type, in the order of the creative tab.
     */
    public static final Map<ChairType, SeatBlock> CHAIRS = registerSeats(ChairType.class);
    /**
     * The stools by their wood, in the order of the creative tab.
     */
    public static final Map<FurnitureWood, SeatBlock> STOOLS = registerWoods("stool", (properties, wood) -> new SeatBlock(properties, new StoolType(wood)));
    /**
     * The benches by their wood, in the order of the creative tab.
     */
    public static final Map<FurnitureWood, BenchBlock> BENCHES = registerWoods("bench", (properties, wood) -> new BenchBlock(tearable(properties)));
    /**
     * The tables by their wood, in the order of the creative tab.
     */
    public static final Map<FurnitureWood, TableBlock> TABLES = registerWoods("table", (properties, wood) -> new TableBlock(tearable(properties)));
    /**
     * The feast tables by their wood, in the order of the creative tab.
     */
    public static final Map<FurnitureWood, FeastTableBlock> FEAST_TABLES =
            registerWoods("feast_table", (properties, wood) -> new FeastTableBlock(tearable(properties)));

    /**
     * Prevents instantiation; the class only holds the registered blocks.
     */
    private ModBlocks() {
    }

    /**
     * Registers a seat of every type.
     *
     * @param types class of the types
     * @param <T>   the types
     * @return the seats
     */
    private static <T extends Enum<T> & SeatType> Map<T, SeatBlock> registerSeats(Class<T> types) {
        Map<T, SeatBlock> seats = new EnumMap<>(types);

        for (T type : types.getEnumConstants()) {
            seats.put(type, ObsidiaFurniture.REGISTRAR.register(BuiltInRegistries.BLOCK, type.getPath(), new SeatBlock(createProperties(type.getPlanks()), type)));
        }

        return Collections.unmodifiableMap(seats);
    }

    /**
     * Registers a piece of every wood.
     *
     * @param kind    end of the block id after the name of the wood
     * @param factory creates the block from its properties and its wood
     * @param <T>     type of the block
     * @return the pieces
     */
    private static <T extends Block> Map<FurnitureWood, T> registerWoods(String kind, BiFunction<BlockBehaviour.Properties, FurnitureWood, T> factory) {
        Map<FurnitureWood, T> pieces = new EnumMap<>(FurnitureWood.class);

        for (FurnitureWood wood : FurnitureWood.values()) {
            T block = factory.apply(createProperties(wood.getPlanks()), wood);

            pieces.put(wood, ObsidiaFurniture.REGISTRAR.register(BuiltInRegistries.BLOCK, wood.getName() + "_" + kind, block));
        }

        return Collections.unmodifiableMap(pieces);
    }

    /**
     * Lets pistons break a piece of several blocks, as they would tear it apart.
     *
     * @param properties properties of the piece
     * @return the same properties
     */
    private static BlockBehaviour.Properties tearable(BlockBehaviour.Properties properties) {
        return properties.pushReaction(PushReaction.DESTROY);
    }

    /**
     * Creates the properties of a piece with the sounds and the map colour of its planks.
     *
     * @param planks the planks
     * @return the properties
     */
    private static BlockBehaviour.Properties createProperties(Block planks) {
        return BlockBehaviour.Properties.ofFullCopy(planks).strength(HARDNESS, RESISTANCE).noOcclusion();
    }

    /**
     * Returns every piece of furniture.
     *
     * @return armchairs, chairs, stools, benches, tables, then feast tables
     */
    public static List<Block> getAll() {
        return Stream.of(ARMCHAIRS, CHAIRS, STOOLS, BENCHES, TABLES, FEAST_TABLES).<Block>flatMap(blocks -> blocks.values().stream()).toList();
    }

    /**
     * Loads the class, which registers the blocks. Called by {@code ObsidiaFurniture.init()}.
     */
    public static void init() {
    }
}
