package dev.artorias.obsidia.torture.fabric.client.compat;

import dev.artorias.obsidia.torture.ObsidiaTorture;
import dev.artorias.obsidia.torture.block.CageBlock;
import dev.artorias.obsidia.torture.block.entity.CageBlockEntity;
import dev.artorias.obsidia.torture.capture.Cages;
import dev.artorias.obsidia.torture.capture.Lock;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;

/**
 * Jade integration: shows the name of the lock of the cage the player looks at. Registered through the {@code jade}
 * entrypoint, which is only read when Jade is installed, so Jade stays an optional dependency. Client only: the lock
 * is already synced with the cage, so the server sends nothing for it.
 */
@WailaPlugin
public class JadeIntegration implements IWailaPlugin {
    /**
     * Creates the integration. Jade instantiates it through the {@code jade} entrypoint.
     */
    public JadeIntegration() {
    }

    /**
     * Registers the lock line for both halves of the cage.
     *
     * @param registration Jade client registration
     */
    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(LockProvider.INSTANCE, CageBlock.class);
    }

    /**
     * Adds the name of the cage's lock to the Jade tooltip; can be turned off in the Jade settings
     * ({@code config.jade.plugin_obsidia_torture.cage_lock}).
     */
    private enum LockProvider implements IBlockComponentProvider {
        /**
         * The only instance.
         */
        INSTANCE;

        private static final ResourceLocation UID = ResourceLocation.fromNamespaceAndPath(ObsidiaTorture.MOD_ID, "cage_lock");

        /**
         * Adds the line of the item tooltip with the name of the lock, for a cage bound to a key.
         *
         * @param tooltip  tooltip to add to
         * @param accessor the block the player looks at, either half of a cage
         * @param config   Jade plugin settings, unused
         */
        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            CageBlockEntity cage = Cages.getCage(accessor.getLevel(), accessor.getPosition());

            if (cage == null || cage.getLock() == null)
                return;

            List<Component> lines = new ArrayList<>(1);

            Lock.addTooltip(cage.getLock(), lines);
            lines.forEach(tooltip::add);
        }

        /**
         * Returns the id of the line, also the key of its on/off setting in Jade.
         *
         * @return {@code obsidia_torture:cage_lock}
         */
        @Override
        public ResourceLocation getUid() {
            return UID;
        }
    }
}
