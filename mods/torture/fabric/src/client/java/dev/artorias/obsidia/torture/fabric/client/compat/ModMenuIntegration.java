package dev.artorias.obsidia.torture.fabric.client.compat;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import dev.artorias.obsidia.torture.client.config.TortureConfigScreen;

/**
 * Mod Menu integration: opens {@link TortureConfigScreen} from the mod list. Registered through the {@code modmenu}
 * entrypoint, which is only read when Mod Menu is installed, so Mod Menu stays an optional dependency.
 */
public class ModMenuIntegration implements ModMenuApi {
    /**
     * Creates the integration. Mod Menu instantiates it through the {@code modmenu} entrypoint.
     */
    public ModMenuIntegration() {
    }

    /**
     * Returns the factory of the settings screen.
     *
     * @return a factory creating {@link TortureConfigScreen} on top of the Mod Menu screen
     */
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return TortureConfigScreen::createMenu;
    }
}
