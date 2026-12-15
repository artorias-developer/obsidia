package dev.artorias.obsidia.torture.registry;

import dev.artorias.obsidia.torture.ObsidiaTorture;
import dev.artorias.obsidia.torture.menu.SearchMenu;
import net.minecraft.world.inventory.MenuType;

/**
 * Menu types of the mod: one search menu per layout of the searched entity's slots ({@link SearchMenu.Layout}), so a
 * client builds the right slots from the type in vanilla's open packet without extra data.
 */
public final class ModMenus {
    /**
     * Search of a shackled player.
     */
    public static final MenuType<SearchMenu> SEARCH_PLAYER = register("search_player", SearchMenu.Layout.PLAYER);
    /**
     * Search of a shackled mob.
     */
    public static final MenuType<SearchMenu> SEARCH_MOB = register("search_mob", SearchMenu.Layout.MOB);
    /**
     * Search of a shackled villager.
     */
    public static final MenuType<SearchMenu> SEARCH_VILLAGER = register("search_villager", SearchMenu.Layout.VILLAGER);

    /**
     * Prevents instantiation; the class only holds static registration.
     */
    private ModMenus() {
    }

    /**
     * Registers a search menu type whose client copy has the given layout.
     *
     * @param path   path of the id
     * @param layout layout of the searched entity's slots
     * @return the registered type
     */
    private static MenuType<SearchMenu> register(String path, SearchMenu.Layout layout) {
        return ObsidiaTorture.REGISTRAR.menuType(path, (id, inventory) -> SearchMenu.client(layout, id, inventory));
    }

    /**
     * Loads the class, which registers the menu types.
     */
    public static void init() {
    }
}
