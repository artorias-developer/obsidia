package dev.artorias.obsidia.siege.registry;

import dev.artorias.obsidia.siege.ObsidiaSiege;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageType;

/**
 * Keys of the mod's damage types. The types themselves are data ({@code data/obsidia_siege/damage_type/}), and the
 * vanilla damage type tags they join are in {@code data/minecraft/tags/damage_type/}.
 */
public final class ModDamageTypes {
    /**
     * Damage a player thrown by a catapult takes on landing: a share of their current health, so armor, shields,
     * enchantments, effects, the cooldown after a hit and knockback do not change it.
     */
    public static final ResourceKey<DamageType> CATAPULT_LANDING =
            ResourceKey.create(Registries.DAMAGE_TYPE, ObsidiaSiege.REGISTRAR.id("catapult_landing"));

    /**
     * Damage of a battering ram's strike to the mobs and players its beam's head hits, caused by the gunner; armor,
     * shields, enchantments and knockback apply as for a melee hit.
     */
    public static final ResourceKey<DamageType> RAM = ResourceKey.create(Registries.DAMAGE_TYPE, ObsidiaSiege.REGISTRAR.id("ram"));

    /**
     * Prevents instantiation; the class only holds static keys.
     */
    private ModDamageTypes() {
    }
}
