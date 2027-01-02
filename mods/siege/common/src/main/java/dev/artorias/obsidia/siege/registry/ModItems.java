package dev.artorias.obsidia.siege.registry;

import dev.artorias.obsidia.core.api.GuideBookItem;
import dev.artorias.obsidia.core.api.ObsidiaCreativeTab;
import dev.artorias.obsidia.siege.ObsidiaSiege;
import dev.artorias.obsidia.siege.config.SiegeConfig;
import dev.artorias.obsidia.siege.entity.siege.BallistaEntity;
import dev.artorias.obsidia.siege.entity.siege.BatteringRamEntity;
import dev.artorias.obsidia.siege.entity.siege.CannonEntity;
import dev.artorias.obsidia.siege.entity.siege.CatapultEntity;
import dev.artorias.obsidia.siege.entity.siege.CloudLadderEntity;
import dev.artorias.obsidia.siege.entity.siege.MantletEntity;
import dev.artorias.obsidia.siege.entity.siege.MultiBarrelCannonEntity;
import dev.artorias.obsidia.siege.item.RepairHammerItem;
import dev.artorias.obsidia.siege.item.SiegeWeaponItem;
import net.minecraft.world.item.Item;

/**
 * Registry of the mod's items: the siege weapons, their ammo and the repair hammer.
 */
public final class ModItems {
    /**
     * Guide book of the mod, only in the creative tab.
     */
    public static final GuideBookItem GUIDE = ObsidiaSiege.REGISTRAR.item("guide",
            new GuideBookItem(new Item.Properties().stacksTo(1), SiegeConfig.FILE));

    /**
     * Item that places a ballista.
     */
    public static final SiegeWeaponItem BALLISTA = ObsidiaSiege.REGISTRAR.item("ballista",
            new SiegeWeaponItem(ModEntities.BALLISTA, BallistaEntity.PROPERTIES, new Item.Properties().stacksTo(1)));

    /**
     * Dedicated ballista ammo.
     */
    public static final Item BALLISTA_ARROW = ObsidiaSiege.REGISTRAR.item("ballista_arrow", new Item(new Item.Properties()));

    /**
     * Ballista ammo that binds the legs of the entity it hits.
     */
    public static final Item BALLISTA_BOLA = ObsidiaSiege.REGISTRAR.item("ballista_bola", new Item(new Item.Properties()));

    /**
     * Item that places a cannon.
     */
    public static final SiegeWeaponItem CANNON = ObsidiaSiege.REGISTRAR.item("cannon",
            new SiegeWeaponItem(ModEntities.CANNON, CannonEntity.PROPERTIES, new Item.Properties().stacksTo(1)));

    /**
     * Cannon ammo.
     */
    public static final Item CANNON_BALL = ObsidiaSiege.REGISTRAR.item("cannon_ball", new Item(new Item.Properties()));

    /**
     * Cannon ammo that leaves a cloud of blinding smoke where it hits.
     */
    public static final Item CANNON_SMOKE_SHELL = ObsidiaSiege.REGISTRAR.item("cannon_smoke_shell", new Item(new Item.Properties()));

    /**
     * Cannon ammo that scatters into small iron pellets at the muzzle.
     */
    public static final Item CANNON_GRAPESHOT = ObsidiaSiege.REGISTRAR.item("cannon_grapeshot", new Item(new Item.Properties()));

    /**
     * Item that places a multi-barrel cannon.
     */
    public static final SiegeWeaponItem MULTI_BARREL_CANNON = ObsidiaSiege.REGISTRAR.item("multi_barrel_cannon",
            new SiegeWeaponItem(ModEntities.MULTI_BARREL_CANNON, MultiBarrelCannonEntity.PROPERTIES, new Item.Properties().stacksTo(1)));

    /**
     * Multi-barrel cannon ammo.
     */
    public static final Item MULTI_BARREL_CANNON_BALL = ObsidiaSiege.REGISTRAR.item("multi_barrel_cannon_ball", new Item(new Item.Properties()));

    /**
     * Item that places a catapult.
     */
    public static final SiegeWeaponItem CATAPULT = ObsidiaSiege.REGISTRAR.item("catapult",
            new SiegeWeaponItem(ModEntities.CATAPULT, CatapultEntity.PROPERTIES, new Item.Properties().stacksTo(1)));

    /**
     * Catapult ammo.
     */
    public static final Item CATAPULT_BOULDER = ObsidiaSiege.REGISTRAR.item("catapult_boulder", new Item(new Item.Properties()));

    /**
     * Catapult ammo that breaks apart in flight.
     */
    public static final Item CATAPULT_STONE_BUNDLE = ObsidiaSiege.REGISTRAR.item("catapult_stone_bundle", new Item(new Item.Properties()));

    /**
     * Catapult ammo that sets the ground around its impact on fire.
     */
    public static final Item CATAPULT_FIRE_POT = ObsidiaSiege.REGISTRAR.item("catapult_fire_pot", new Item(new Item.Properties()));

    /**
     * Catapult ammo that releases angry bees where it hits.
     */
    public static final Item CATAPULT_BEEHIVE = ObsidiaSiege.REGISTRAR.item("catapult_beehive", new Item(new Item.Properties()));

    /**
     * Item that places a battering ram.
     */
    public static final SiegeWeaponItem BATTERING_RAM = ObsidiaSiege.REGISTRAR.item("battering_ram",
            new SiegeWeaponItem(ModEntities.BATTERING_RAM, BatteringRamEntity.PROPERTIES, new Item.Properties().stacksTo(1)));

    /**
     * Item that places a mantlet.
     */
    public static final SiegeWeaponItem MANTLET = ObsidiaSiege.REGISTRAR.item("mantlet",
            new SiegeWeaponItem(ModEntities.MANTLET, MantletEntity.PROPERTIES, new Item.Properties().stacksTo(1)));

    /**
     * Item that places a cloud ladder.
     */
    public static final SiegeWeaponItem CLOUD_LADDER = ObsidiaSiege.REGISTRAR.item("cloud_ladder",
            new SiegeWeaponItem(ModEntities.CLOUD_LADDER, CloudLadderEntity.PROPERTIES, new Item.Properties().stacksTo(1)));

    /**
     * Hammer that repairs every siege weapon.
     */
    public static final RepairHammerItem REPAIR_HAMMER = ObsidiaSiege.REGISTRAR.item("repair_hammer",
            new RepairHammerItem(new Item.Properties()));

    /**
     * Prevents instantiation; the class only holds static registrations.
     */
    private ModItems() {
    }

    /**
     * Registers the items and adds them to their sections of the Obsidia creative tab: the guide book first, the repair hammer to the tools,
     * the weapons, the mantlet and the cloud ladder to the spawn items and the ammo to the ammo.
     */
    public static void init() {
        ObsidiaCreativeTab.add(ObsidiaCreativeTab.Section.GUIDES, GUIDE);
        ObsidiaCreativeTab.add(ObsidiaCreativeTab.Section.TOOLS, REPAIR_HAMMER);
        ObsidiaCreativeTab.add(ObsidiaCreativeTab.Section.SPAWN_ITEMS, BALLISTA, CANNON, MULTI_BARREL_CANNON, CATAPULT, BATTERING_RAM, MANTLET, CLOUD_LADDER);
        ObsidiaCreativeTab.add(ObsidiaCreativeTab.Section.AMMO, BALLISTA_ARROW, BALLISTA_BOLA, CANNON_BALL, CANNON_SMOKE_SHELL, CANNON_GRAPESHOT, MULTI_BARREL_CANNON_BALL, CATAPULT_BOULDER, CATAPULT_STONE_BUNDLE, CATAPULT_FIRE_POT,
                CATAPULT_BEEHIVE);
    }
}
