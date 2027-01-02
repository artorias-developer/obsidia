package dev.artorias.obsidia.siege.client;

import dev.artorias.obsidia.core.client.guide.Guide;
import dev.artorias.obsidia.core.client.guide.GuideChapter;
import dev.artorias.obsidia.core.client.guide.GuideModel;
import dev.artorias.obsidia.siege.ObsidiaSiege;
import dev.artorias.obsidia.siege.client.registry.ModKeyMappings;
import dev.artorias.obsidia.siege.config.SiegeConfig;
import dev.artorias.obsidia.siege.config.base.ArmedWeaponConfig;
import dev.artorias.obsidia.siege.config.base.SiegeWeaponConfig;
import dev.artorias.obsidia.siege.entity.projectile.CatapultStoneBundleEntity;
import dev.artorias.obsidia.siege.entity.siege.CannonEntity;
import dev.artorias.obsidia.siege.item.RepairHammerItem;
import dev.artorias.obsidia.siege.registry.ModEntities;
import dev.artorias.obsidia.siege.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;

/**
 * Content of the guide book of the mod: using siege weapons with and without sitting at them, repairing, a chapter for every
 * weapon with its ammo and the recipes. The sizes of the models are those of their geometry; all numbers come from the settings of the server.
 */
final class SiegeGuide {
    private static final int ACCENT = 0x8A2A22;
    private static final int LAST_AMMO_KEY = 3;
    private static final float FULL_PERCENT = 100.0F;

    /**
     * Prevents instantiation; the class only creates the guide.
     */
    private SiegeGuide() {
    }

    /**
     * Creates the guide.
     *
     * @param config settings of the server
     * @return the guide
     */
    static Guide create(SiegeConfig config) {
        Guide guide = new Guide(ObsidiaSiege.REGISTRAR, ACCENT);

        guide.setup().point("jade");
        addBasics(guide, config);
        guide.beginGroup();
        addArmedWeapons(guide, config);
        addOtherWeapons(guide, config);
        guide.recipes()
                .recipes("weapons", ModItems.BALLISTA, ModItems.CANNON, ModItems.MULTI_BARREL_CANNON, ModItems.CATAPULT, ModItems.BATTERING_RAM,
                        ModItems.MANTLET, ModItems.CLOUD_LADDER)
                .recipes(getAmmoHeading(), ModItems.BALLISTA_ARROW, ModItems.BALLISTA_BOLA, ModItems.CANNON_BALL, ModItems.CANNON_SMOKE_SHELL,
                        ModItems.CANNON_GRAPESHOT, ModItems.MULTI_BARREL_CANNON_BALL, ModItems.CATAPULT_BOULDER, ModItems.CATAPULT_STONE_BUNDLE,
                        ModItems.CATAPULT_FIRE_POT, ModItems.CATAPULT_BEEHIVE)
                .recipes("tools", ModItems.REPAIR_HAMMER)
                .materials();
        return guide;
    }

    /**
     * Adds the chapters about what all weapons have in common.
     *
     * @param guide  the guide
     * @param config settings of the server
     */
    private static void addBasics(Guide guide, SiegeConfig config) {
        Options options = Minecraft.getInstance().options;

        guide.chapter("firing", Items.SADDLE)
                .section("steps")
                .step("mount", options.keyUse)
                .step("ammo", options.keyHotbarSlots[0], options.keyHotbarSlots[LAST_AMMO_KEY])
                .step("reload", ModKeyMappings.RELOAD)
                .step("fire", ModKeyMappings.FIRE)
                .point("far")
                .section("moving")
                .key("forward", options.keyUp)
                .key("back", options.keyDown)
                .key("dismount", options.keyShift)
                .section("screen")
                .point("ring")
                .point("health");
        guide.chapter("outside", Items.SPYGLASS)
                .section("steps")
                .step("aim")
                .step("reload", ModKeyMappings.RELOAD)
                .step("load", options.keyUse)
                .step("fire", ModKeyMappings.FIRE)
                .section("unloading")
                .key("unload", options.keyShift, options.keyUse)
                .features()
                .point("pause")
                .point("turn");
        guide.chapter("repair", ModItems.REPAIR_HAMMER)
                .section("repairing")
                .item(ModItems.REPAIR_HAMMER, "hammer", config.repairHammer.healthPerUse, RepairHammerItem.USES)
                .point("damage")
                .section("breaking")
                .key("break", options.keyAttack)
                .point("drop")
                .point("axe")
                .point("crew")
                .point("destroyed");
    }

    /**
     * Adds a chapter for every weapon that fires ammo.
     *
     * @param guide  the guide
     * @param config settings of the server
     */
    private static void addArmedWeapons(Guide guide, SiegeConfig config) {
        Options options = Minecraft.getInstance().options;

        addWeapon(guide, ModItems.BALLISTA, ModEntities.BALLISTA, config.ballista, 1.48F, 1.31F)
                .section(getAmmoHeading())
                .item(ModItems.BALLISTA_ARROW, "ballista_arrow", config.ballista.ballistaArrowDamage)
                .item(ModItems.BALLISTA_BOLA, "ballista_bola", config.ballista.bolaDamage, config.ballista.entangleSeconds)
                .item(Items.ARROW, "arrow", config.ballista.arrowDamage);
        addWeapon(guide, ModItems.CANNON, ModEntities.CANNON, config.cannon, 1.49F, 1.39F)
                .section(getAmmoHeading())
                .item(ModItems.CANNON_BALL, "cannon_ball", config.cannon.ballDamage)
                .item(ModItems.CANNON_SMOKE_SHELL, "cannon_smoke_shell", config.cannon.smokeShellDamage, config.cannon.smokeSeconds)
                .item(ModItems.CANNON_GRAPESHOT, "cannon_grapeshot", CannonEntity.GRAPESHOT_PELLETS, config.cannon.grapeshotDamage);
        addWeapon(guide, ModItems.MULTI_BARREL_CANNON, ModEntities.MULTI_BARREL_CANNON, config.multiBarrelCannon, 1.87F, 1.13F)
                .features()
                .point("powder")
                .point("shots", ModKeyMappings.FIRE)
                .section(getAmmoHeading())
                .item(ModItems.MULTI_BARREL_CANNON_BALL, "multi_barrel_cannon_ball", config.multiBarrelCannon.ballDamage);
        GuideChapter catapult = addWeapon(guide, ModItems.CATAPULT, ModEntities.CATAPULT, config.catapult, 3.09F, 4.14F);

        if (config.catapult.cupSeat)
            catapult.section("passenger")
                    .step("gunner", ModKeyMappings.RELOAD)
                    .step("sit", options.keyUse)
                    .step("throw", ModKeyMappings.FIRE)
                    .point("landing", FULL_PERCENT - config.catapult.landingHealthKept)
                    .section("seats")
                    .key("seat_left", ModKeyMappings.SEAT_LEFT)
                    .key("seat_right", ModKeyMappings.SEAT_RIGHT);

        catapult.section(getAmmoHeading())
                .item(ModItems.CATAPULT_BOULDER, "catapult_boulder", config.catapult.boulderDamage)
                .item(ModItems.CATAPULT_STONE_BUNDLE, "catapult_stone_bundle", CatapultStoneBundleEntity.FRAGMENTS, config.catapult.fragmentDamage)
                .item(ModItems.CATAPULT_FIRE_POT, "catapult_fire_pot", config.catapult.firePotDamage, config.catapult.fireRadius)
                .item(ModItems.CATAPULT_BEEHIVE, "catapult_beehive", config.catapult.beehiveDamage, config.catapult.beeCount);
    }

    /**
     * Adds a chapter for every weapon without ammo.
     *
     * @param guide  the guide
     * @param config settings of the server
     */
    private static void addOtherWeapons(Guide guide, SiegeConfig config) {
        addWeapon(guide, ModItems.BATTERING_RAM, ModEntities.BATTERING_RAM, config.batteringRam, 2.86F, 4.57F)
                .section("steps")
                .step("roll")
                .step("draw", ModKeyMappings.RELOAD)
                .step("strike", ModKeyMappings.FIRE)
                .features()
                .point("blocks", config.batteringRam.hitsToBreak)
                .point("creatures", config.batteringRam.strikeDamage);
        addWeapon(guide, ModItems.MANTLET, ModEntities.MANTLET, config.mantlet, 1.87F, 2.25F)
                .features()
                .point("cover")
                .point("crew")
                .point("slit");
        addWeapon(guide, ModItems.CLOUD_LADDER, ModEntities.CLOUD_LADDER, config.cloudLadder, 2.71F, 5.01F)
                .section("steps")
                .step("roll")
                .step("extend", ModKeyMappings.INCREASE)
                .step("climb")
                .features()
                .point("retract", ModKeyMappings.DECREASE)
                .point("outside");
    }

    /**
     * Adds the chapter of a weapon and its first page: the model, health, reload time and what it does.
     *
     * @param guide  the guide
     * @param item   item of the weapon
     * @param type   entity type of the weapon
     * @param config settings of the weapon
     * @param radius how far the model reaches from its middle, in blocks
     * @param height height of the model, in blocks
     * @return the chapter
     */
    private static GuideChapter addWeapon(Guide guide, ItemLike item, EntityType<?> type, SiegeWeaponConfig config, float radius, float height) {
        GuideChapter chapter = guide.chapter(item)
                .model(GuideModel.entity(type, radius, height))
                .stat(Component.translatable("guide.obsidia_siege.health"), Component.literal(Guide.format(config.maxHealth)));

        if (config instanceof ArmedWeaponConfig armed)
            chapter.stat(Component.translatable("guide.obsidia_siege.reload"),
                    Component.translatable("guide.obsidia_siege.seconds", Guide.format(armed.reloadSeconds)));

        return chapter.text("about");
    }

    /**
     * Returns the heading above the ammo of a weapon.
     *
     * @return the heading
     */
    private static Component getAmmoHeading() {
        return Component.translatable("guide.obsidia_siege.ammo");
    }
}
