package dev.artorias.obsidia.torture.fabric.client.compat;

import dev.artorias.obsidia.torture.ObsidiaTorture;
import dev.artorias.obsidia.torture.block.CageBlock;
import dev.artorias.obsidia.torture.block.GuillotineBlock;
import dev.artorias.obsidia.torture.block.IronMaidenBlock;
import dev.artorias.obsidia.torture.block.PilloryBlock;
import dev.artorias.obsidia.torture.block.entity.PrisonBlockEntity;
import dev.artorias.obsidia.torture.capture.Lock;
import dev.artorias.obsidia.torture.capture.Prisons;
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
 * Jade integration: shows the name of the lock of the cage, the pillory, the guillotine or the iron maiden the player looks at. Registered through the {@code jade}
 * entrypoint, which is only read when Jade is installed, so Jade stays an optional dependency. Client only: the lock
 * is already synced with the block, so the server sends nothing for it.
 */
@WailaPlugin
public class JadeIntegration implements IWailaPlugin {
    /**
     * Creates the integration. Jade instantiates it through the {@code jade} entrypoint.
     */
    public JadeIntegration() {
    }

    /**
     * Registers the lock line for every part of the cage, the pillory, the guillotine and the iron maiden.
     *
     * @param registration Jade client registration
     */
    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(LockProvider.CAGE, CageBlock.class);
        registration.registerBlockComponent(LockProvider.PILLORY, PilloryBlock.class);
        registration.registerBlockComponent(LockProvider.GUILLOTINE, GuillotineBlock.class);
        registration.registerBlockComponent(LockProvider.IRON_MAIDEN, IronMaidenBlock.class);
    }

    /**
     * Adds the name of the block's lock to the Jade tooltip; can be turned off for each block in the Jade settings
     * ({@code config.jade.plugin_obsidia_torture.<name>}).
     */
    private enum LockProvider implements IBlockComponentProvider {
        /**
         * Line of the cage.
         */
        CAGE("cage_lock"),
        /**
         * Line of the pillory.
         */
        PILLORY("pillory_lock"),
        /**
         * Line of the guillotine.
         */
        GUILLOTINE("guillotine_lock"),
        /**
         * Line of the iron maiden.
         */
        IRON_MAIDEN("iron_maiden_lock");

        private final ResourceLocation uid;

        /**
         * Creates the line of one block.
         *
         * @param name name of the line
         */
        LockProvider(String name) {
            this.uid = ResourceLocation.fromNamespaceAndPath(ObsidiaTorture.MOD_ID, name);
        }

        /**
         * Adds the line of the item tooltip with the name of the lock, for a block bound to a key.
         *
         * @param tooltip  tooltip to add to
         * @param accessor the block the player looks at, any part of it
         * @param config   Jade plugin settings, unused
         */
        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            PrisonBlockEntity prison = Prisons.getPrison(accessor.getLevel(), accessor.getPosition());

            if (prison == null || prison.getLock() == null)
                return;

            List<Component> lines = new ArrayList<>(1);

            Lock.addTooltip(prison.getLock(), lines);
            lines.forEach(tooltip::add);
        }

        /**
         * Returns the id of the line, also the key of its on/off setting in Jade.
         *
         * @return the id, e.g. {@code obsidia_torture:cage_lock}
         */
        @Override
        public ResourceLocation getUid() {
            return this.uid;
        }
    }
}
