package dev.artorias.obsidia.siege.client.compat;

import dev.artorias.obsidia.siege.ObsidiaSiege;
import dev.artorias.obsidia.siege.entity.siege.base.SiegeWeaponEntity;
import net.minecraft.resources.ResourceLocation;
import snownee.jade.api.EntityAccessor;
import snownee.jade.api.IEntityComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;
import snownee.jade.impl.ui.HealthElement;

/**
 * Jade integration: shows the health of the siege weapon the player looks at with the same hearts Jade draws for mobs,
 * whose built-in health line covers only living entities. Registered through the {@code jade} entrypoint, which is only
 * read when Jade is installed, so Jade stays an optional dependency. Client only: the health and maximum health are
 * already synced to clients, so the server sends nothing for it.
 */
@WailaPlugin
public class JadeIntegration implements IWailaPlugin {
    /**
     * Creates the integration. Jade instantiates it through the {@code jade} entrypoint in the mod metadata of every
     * loader part.
     */
    public JadeIntegration() {
    }

    /**
     * Registers the health line for every siege weapon.
     *
     * @param registration Jade client registration
     */
    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerEntityComponent(HealthProvider.INSTANCE, SiegeWeaponEntity.class);
    }

    /**
     * Adds the hearts of a siege weapon to the Jade tooltip; can be turned off in the Jade settings
     * ({@code config.jade.plugin_obsidia_siege.siege_weapon_health}).
     */
    private enum HealthProvider implements IEntityComponentProvider {
        /**
         * The only instance.
         */
        INSTANCE;

        private static final ResourceLocation UID = ResourceLocation.fromNamespaceAndPath(ObsidiaSiege.MOD_ID, "siege_weapon_health");
        private static final int PRIORITY = -4500;

        /**
         * Adds a line with the weapon's current and maximum health as Jade hearts, which follow Jade's own entity
         * health settings (icons per line, maximum for icons, fractions).
         *
         * @param tooltip  tooltip to add to
         * @param accessor the entity the player looks at, a siege weapon
         * @param config   Jade plugin settings, unused
         */
        @Override
        public void appendTooltip(ITooltip tooltip, EntityAccessor accessor, IPluginConfig config) {
            SiegeWeaponEntity weapon = (SiegeWeaponEntity) accessor.getEntity();

            tooltip.add(new HealthElement(weapon.getMaxHealth(), weapon.getHealth()).tag(UID));
        }

        /**
         * Returns the id of the line, also the key of its on/off setting in Jade.
         *
         * @return {@code obsidia_siege:siege_weapon_health}
         */
        @Override
        public ResourceLocation getUid() {
            return UID;
        }

        /**
         * Places the line where Jade puts the health of mobs.
         *
         * @return the priority of Jade's own entity health line
         */
        @Override
        public int getDefaultPriority() {
            return PRIORITY;
        }
    }
}
