package dev.artorias.obsidia.torture.block;

import dev.artorias.obsidia.torture.block.entity.PrisonBlockEntity;
import dev.artorias.obsidia.torture.capture.Prisons;
import dev.artorias.obsidia.torture.registry.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Block that holds a prisoner and, unless it has no lock (the gallows), locks with a key (a cage, a pillory, a
 * guillotine, an iron maiden). It is made of several blocks with one block entity ({@link PrisonBlockEntity}) and has vanilla's
 * {@code open} property; the rules shared by all of them are in {@link Prisons}.
 */
public interface PrisonBlock {
    /**
     * Returns the position of the part that holds the block entity.
     *
     * @param pos   position of any part
     * @param state state of that part
     * @return the position of the main part
     */
    BlockPos getMainPos(BlockPos pos, BlockState state);

    /**
     * Returns the name of the message shown when the block is locked.
     *
     * @return name of the failure message
     */
    String getLockedMessage();

    /**
     * Returns the entities the block can hold.
     *
     * @return {@link ModTags#IMPRISONABLE} by default
     */
    default TagKey<EntityType<?>> getPrisoners() {
        return ModTags.IMPRISONABLE;
    }

    /**
     * Tells whether the block can be bound to a key and locked.
     *
     * @return {@code true} by default
     */
    default boolean isLockable() {
        return true;
    }

    /**
     * Tells why an unlocked block cannot take a prisoner now. Both sides decide the same from synced state.
     *
     * @param prison   block entity of the block
     * @param prisoner the led prisoner
     * @return the name of the failure message, or {@code null} if the prisoner can go in
     */
    @Nullable
    String getFailure(PrisonBlockEntity prison, LivingEntity prisoner);

    /**
     * Tells whether a captor's click only opens the block, and the prisoner goes in with the next one.
     *
     * @param prison block entity of the block
     * @return {@code true} while a block with a moving part is closed
     */
    default boolean mustOpenFirst(PrisonBlockEntity prison) {
        return prison.hasMoveSounds() && !prison.isOpen();
    }

    /**
     * Puts a led prisoner in and closes the block, unless closing it is the execution (the iron maiden). Runs on the server after every check.
     *
     * @param level    level of the block
     * @param prison   block entity of the block
     * @param captor   the captor
     * @param prisoner the led prisoner
     */
    void imprison(ServerLevel level, PrisonBlockEntity prison, Player captor, LivingEntity prisoner);

    /**
     * Tells whether the open block can close now. Asked on both sides before a click closes it.
     *
     * @param level  level of the block
     * @param prison block entity of the block
     * @return {@code true} by default
     */
    default boolean canClose(Level level, PrisonBlockEntity prison) {
        return true;
    }

    /**
     * Runs on the server right after the block closed.
     *
     * @param level  level of the block
     * @param prison block entity of the block
     * @param player player who closed it, or {@code null}
     */
    default void onClosed(ServerLevel level, PrisonBlockEntity prison, @Nullable Player player) {
    }
}
