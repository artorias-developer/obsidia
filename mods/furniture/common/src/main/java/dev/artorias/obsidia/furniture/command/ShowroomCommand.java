package dev.artorias.obsidia.furniture.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import dev.artorias.obsidia.furniture.ObsidiaFurniture;
import dev.artorias.obsidia.furniture.block.ClothedTableBlock;
import dev.artorias.obsidia.furniture.block.FurnitureWood;
import dev.artorias.obsidia.furniture.block.TableCover;
import dev.artorias.obsidia.furniture.block.WideBlock;
import dev.artorias.obsidia.furniture.registry.ModBlocks;
import dev.artorias.obsidia.furniture.registry.ModItems;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Test command {@code /obsidia_furniture}, registered only in the development environment: {@code showroom} places every piece with its
 * name above it in front of the player, {@code clear} or {@code showroom clear} removes them again. Needs permission level 2.
 */
public final class ShowroomCommand {
    private static final String LABEL_TAG = "obsidia_furniture.showroom";
    private static final int DISTANCE = 4;
    private static final int GAP = 2;
    private static final int ROW = 4;
    private static final int LABEL_HEIGHT = 2;
    private static final double LABEL_OFFSET = 0.3;

    /**
     * Prevents instantiation; the class only holds the static commands.
     */
    private ShowroomCommand() {
    }

    /**
     * Adds the commands. Called by the loader part of the mod, only in the development environment.
     *
     * @param dispatcher command dispatcher of the server
     */
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("obsidia_furniture")
                .requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.literal("showroom").executes(ShowroomCommand::build)
                        .then(Commands.literal("clear").executes(ShowroomCommand::clear)))
                .then(Commands.literal("clear").executes(ShowroomCommand::clear)));
    }

    /**
     * Places the pieces in rows of {@value #ROW} with the fronts to the player, or nothing if a block is in the way. Wide pieces get wider
     * places, deep ones deeper rows.
     *
     * @param context command context
     * @return number of placed pieces
     */
    private static int build(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        ServerLevel level = source.getLevel();
        Direction forward = Direction.fromYRot(source.getRotation().y);
        BlockPos row = BlockPos.containing(source.getPosition()).relative(forward, DISTANCE);
        List<Block> blocks = new ArrayList<>(ModBlocks.getAll());
        int bare = blocks.size();

        for (int i = 0; i < ModItems.CLOTHS.size(); i++) {
            blocks.add(ModBlocks.TABLES.get(FurnitureWood.values()[i % FurnitureWood.values().length]));
            blocks.add(ModBlocks.FEAST_TABLES.get(FurnitureWood.values()[i % FurnitureWood.values().length]));
        }

        Map<BlockPos, BlockState> pieces = new LinkedHashMap<>();
        List<BlockPos> clothed = new ArrayList<>();

        for (int first = 0; first < blocks.size(); first += ROW) {
            List<Block> line = blocks.subList(first, Math.min(first + ROW, blocks.size()));
            int step = line.stream().mapToInt(ShowroomCommand::getWidth).max().orElse(1) + GAP;

            for (int i = 0; i < line.size(); i++) {
                BlockState state = line.get(i).defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, forward.getOpposite());
                BlockPos pos = row.relative(forward.getClockWise(), i * step - (ROW - 1) * step / 2);

                for (BlockPos part : getParts(state, pos)) {
                    for (int height = 0; height <= LABEL_HEIGHT; height++) {
                        if (!level.getBlockState(part.above(height)).canBeReplaced()) {
                            source.sendFailure(Component.literal("No room for the furniture, a block is in the way: " + part.above(height).toShortString()));
                            return 0;
                        }
                    }
                }

                pieces.put(pos, state);

                if (first + i >= bare)
                    clothed.add(pos);
            }

            row = row.relative(forward, line.stream().mapToInt(ShowroomCommand::getDepth).max().orElse(1) + GAP);
        }

        pieces.forEach((pos, state) -> {
            level.setBlockAndUpdate(pos, state);
            state.getBlock().setPlacedBy(level, pos, state, null, ItemStack.EMPTY);
            addLabel(level, getParts(state, pos), state.getBlock().getName());
        });
        layCloths(level, clothed);
        source.sendSuccess(() -> Component.literal("Placed " + pieces.size() + " pieces of furniture"), true);

        return pieces.size();
    }

    /**
     * Lays every cloth on two tables beside each other, each pair in the next colours.
     *
     * @param level  level of the tables
     * @param tables positions of their main parts, two for every cloth
     */
    private static void layCloths(ServerLevel level, List<BlockPos> tables) {
        List<TableCover> covers = List.copyOf(ModItems.CLOTHS.keySet());

        for (int i = 0; i < tables.size(); i++) {
            BlockState state = level.getBlockState(tables.get(i));

            if (state.getBlock() instanceof ClothedTableBlock table)
                table.cover(state, level, tables.get(i), covers.get(i / 2), DyeColor.byId(i % DyeColor.values().length));
        }
    }

    /**
     * Returns the width of a piece.
     *
     * @param block the piece
     * @return blocks from side to side
     */
    private static int getWidth(Block block) {
        return block instanceof WideBlock wide ? wide.getWidth() : 1;
    }

    /**
     * Returns the depth of a piece.
     *
     * @param block the piece
     * @return blocks from the front to the back
     */
    private static int getDepth(Block block) {
        return block instanceof WideBlock wide ? wide.getDepth() : 1;
    }

    /**
     * Returns the positions a piece takes.
     *
     * @param state state of its main part
     * @param pos   position of the main part
     * @return the positions
     */
    private static List<BlockPos> getParts(BlockState state, BlockPos pos) {
        return state.getBlock() instanceof WideBlock wide ? wide.getParts(state, pos) : List.of(pos);
    }

    /**
     * Shows a name above the middle of a piece. The label also marks the piece for {@code clear}.
     *
     * @param level level of the piece
     * @param parts positions it takes
     * @param name  its name
     */
    private static void addLabel(ServerLevel level, List<BlockPos> parts, Component name) {
        Display.TextDisplay label = EntityType.TEXT_DISPLAY.create(level);

        if (label == null)
            return;

        CompoundTag data = new CompoundTag();

        data.putString("text", Component.Serializer.toJson(name, level.registryAccess()));
        data.putString("billboard", "center");
        label.load(data);
        label.addTag(LABEL_TAG);
        label.setPos(Vec3.atBottomCenterOf(parts.getFirst()).add(Vec3.atBottomCenterOf(parts.getLast())).scale(0.5).add(0.0, LABEL_HEIGHT + LABEL_OFFSET, 0.0));
        level.addFreshEntity(label);
    }

    /**
     * Removes the pieces of every showroom in the loaded part of the level, without drops, and their labels.
     *
     * @param context command context
     * @return number of removed pieces
     */
    private static int clear(CommandContext<CommandSourceStack> context) {
        ServerLevel level = context.getSource().getLevel();
        List<? extends Entity> labels = level.getEntities(EntityType.TEXT_DISPLAY, label -> label.getTags().contains(LABEL_TAG));

        for (Entity label : labels) {
            BlockPos pos = label.blockPosition().below(LABEL_HEIGHT);

            if (BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock()).getNamespace().equals(ObsidiaFurniture.MOD_ID))
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);

            label.discard();
        }

        context.getSource().sendSuccess(() -> Component.literal("Removed " + labels.size() + " pieces of furniture"), true);

        return labels.size();
    }
}
