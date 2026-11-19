package dev.artorias.obsidia.core.mixin;

import dev.artorias.obsidia.core.block.BlockDamage;
import dev.artorias.obsidia.core.block.BlockDamageHolder;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/**
 * Common mixin into the server level: gives every level its own {@link BlockDamage}.
 */
@Mixin(ServerLevel.class)
public abstract class ServerLevelMixin implements BlockDamageHolder {
    @Unique
    private BlockDamage obsidia$blockDamage;

    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private ServerLevelMixin() {
    }

    /**
     * Returns the block damage of this level, creating it on first use. Called on the server thread only.
     *
     * @return the block damage of this level
     */
    @Override
    public BlockDamage obsidia$getBlockDamage() {
        if (this.obsidia$blockDamage == null)
            this.obsidia$blockDamage = new BlockDamage((ServerLevel) (Object) this);

        return this.obsidia$blockDamage;
    }
}
