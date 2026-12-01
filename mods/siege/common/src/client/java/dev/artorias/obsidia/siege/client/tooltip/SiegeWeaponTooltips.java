package dev.artorias.obsidia.siege.client.tooltip;

import dev.artorias.obsidia.core.client.tooltip.ItemDescriptions;
import dev.artorias.obsidia.siege.entity.siege.base.SiegeWeaponProperties;
import dev.artorias.obsidia.siege.item.SiegeWeaponItem;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

import java.util.ArrayList;
import java.util.List;

/**
 * Lists the ammo a siege weapon accepts in the tooltip of its item, below the description and a gap line: a gray
 * {@code tooltip.obsidia_siege.ammo} header, the name of every item in the weapon's ammo tag, in the tag order, and
 * {@code tooltip.obsidia_siege.ammo_player} for a weapon with an ammo seat that throws a player. The seat can be turned
 * off in the server config, which clients do not know, so the line follows {@link SiegeWeaponProperties#ammoSeat()}.
 * The lines are cached by {@link ItemDescriptions} and rebuilt when tags are synced, so a data pack that changes an
 * ammo tag is shown as well. The gap line holds a single space, because recipe viewers such as JEI wrap every line
 * and drop the ones that are empty after wrapping.
 */
public final class SiegeWeaponTooltips {
    private static final String AMMO_KEY = "tooltip.obsidia_siege.ammo";
    private static final String AMMO_PLAYER_KEY = "tooltip.obsidia_siege.ammo_player";
    private static final String AMMO_PREFIX = " - ";
    private static final Component GAP = Component.literal(" ");

    /**
     * Prevents instantiation; the class only holds static logic.
     */
    private SiegeWeaponTooltips() {
    }

    /**
     * Adds the ammo lines to the item descriptions; called once from the client initializer.
     */
    public static void init() {
        ItemDescriptions.addExtraLines(SiegeWeaponTooltips::buildAmmoLines);
    }

    /**
     * Builds the ammo lines of an item.
     *
     * @param item item to describe
     * @return the gap line, the header and one line per ammo item and for the ammo seat, empty for items other than
     *         siege weapons and weapons without ammo
     */
    private static List<Component> buildAmmoLines(Item item) {
        if (!(item instanceof SiegeWeaponItem weapon))
            return List.of();

        SiegeWeaponProperties properties = weapon.getWeaponProperties();
        TagKey<Item> tag = properties.ammoTag();

        if (tag == null)
            return List.of();

        List<Component> lines = new ArrayList<>();

        for (Holder<Item> ammo : BuiltInRegistries.ITEM.getTagOrEmpty(tag)) {
            lines.add(ammoLine(ammo.value().getDescription()));
        }

        if (properties.ammoSeat())
            lines.add(ammoLine(Component.translatable(AMMO_PLAYER_KEY)));

        if (lines.isEmpty())
            return List.of();

        lines.addFirst(Component.translatable(AMMO_KEY).withStyle(ChatFormatting.GRAY));
        lines.addFirst(GAP);

        return lines;
    }

    /**
     * Builds one gray line of the ammo list.
     *
     * @param name name of the ammo
     * @return the name after the list prefix
     */
    private static Component ammoLine(Component name) {
        return Component.literal(AMMO_PREFIX).append(name).withStyle(ChatFormatting.GRAY);
    }
}
