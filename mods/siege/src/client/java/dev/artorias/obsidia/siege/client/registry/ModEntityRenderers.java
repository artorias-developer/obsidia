package dev.artorias.obsidia.siege.client.registry;

import dev.artorias.obsidia.siege.client.render.entity.projectile.BallistaArrowRenderer;
import dev.artorias.obsidia.siege.client.render.entity.projectile.BallistaBolaAnimator;
import dev.artorias.obsidia.siege.client.render.entity.projectile.BallistaBoltRenderer;
import dev.artorias.obsidia.siege.client.render.entity.projectile.base.ExplosiveProjectileRenderer;
import dev.artorias.obsidia.siege.client.render.entity.projectile.base.GeoProjectileRenderer;
import dev.artorias.obsidia.siege.client.render.entity.siege.CloudLadderAnimator;
import dev.artorias.obsidia.siege.client.render.entity.siege.MultiBarrelCannonAnimator;
import dev.artorias.obsidia.siege.client.render.entity.siege.base.SiegeWeaponAnimator;
import dev.artorias.obsidia.siege.client.render.entity.siege.base.SiegeWeaponRenderer;
import dev.artorias.obsidia.core.api.ModelUnits;
import dev.artorias.obsidia.siege.entity.siege.BallistaEntity;
import dev.artorias.obsidia.siege.entity.siege.CannonEntity;
import dev.artorias.obsidia.siege.entity.siege.CatapultEntity;
import dev.artorias.obsidia.siege.entity.siege.CloudLadderEntity;
import dev.artorias.obsidia.siege.entity.siege.MantletEntity;
import dev.artorias.obsidia.siege.entity.siege.MultiBarrelCannonEntity;
import dev.artorias.obsidia.siege.entity.siege.BatteringRamEntity;
import dev.artorias.obsidia.siege.registry.ModEntities;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.renderer.entity.NoopRenderer;

import java.util.List;

/**
 * Client registry of the renderers of the mod's entities.
 */
public final class ModEntityRenderers {
    private static final float NO_SHADOW = 0.0F;
    private static final float BALLISTA_BOLA_LIFT_PIXELS = 0.5F;
    private static final float CANNON_BALL_CENTER_PIXELS = 2.0F;
    private static final float CANNON_SMOKE_SHELL_CENTER_PIXELS = 2.0F;
    private static final float CANNON_GRAPESHOT_CENTER_PIXELS = 1.0F;
    private static final float MULTI_BARREL_CANNON_BALL_CENTER_PIXELS = 1.0F;
    private static final float CATAPULT_BOULDER_CENTER_PIXELS = 4.5F;
    private static final float CATAPULT_STONE_BUNDLE_CENTER_PIXELS = 4.75F;
    private static final float CATAPULT_STONE_FRAGMENT_CENTER_PIXELS = 2.0F;
    private static final float CATAPULT_FIRE_POT_CENTER_PIXELS = 5.0F;
    private static final float CATAPULT_BEEHIVE_CENTER_PIXELS = 5.0F;
    private static final float CLOUD_LADDER_DRUM_RADIUS_PIXELS = 1.75F;
    private static final float CLOUD_LADDER_ROPE_PERIOD_PIXELS = 2.0F;

    /**
     * Prevents instantiation; the class only holds the static registration.
     */
    private ModEntityRenderers() {
    }

    /**
     * Registers a renderer for every mod entity type. The catapult turns its {@code catapult} bone, has no pitch bone,
     * two wheel bones and ropes one pixel thick, its texture held at the arm while the ropes are shortened; the
     * ballista's string keeps its texture density too, held at the arm tips on the side ropes and at the slider on
     * the centre rope; the bola is lowered by half a pixel, so its weights lie on the
     * ballista's trough; the boulder's centre lies 4.5 pixels
     * high in its model, the cannon ball's and the smoke shell's 2 pixels, the grapeshot pellet's and the small cannon ball's 1 pixel, the stone bundle's 4.75 pixels, its fragment's 2 pixels, the fire pot's and the beehive's 5 pixels. The ram turns its {@code ram} bone like the catapult, without a
     * pitch bone, with two wheel bones; the mantlet turns its {@code mantlet} bone the same way, with one wheel bone; the cloud ladder its
     * {@code cloud_ladder} bone, with two wheel bones, slides its ladder out by {@link CloudLadderAnimator} and keeps the texture density of its shortened {@code rope}, held at the eye; the texture of its {@code drum_rope} runs towards the turning {@code winch}. The carrier of a thrown player is invisible, only the player is
     * drawn; the smoke cloud has no model, its smoke is particles. The multi-barrel cannon turns its root bone
     * {@code turret} and tilts {@code multi_barrel_cannon}, everything but the wheels, with one wheel bone, and turns its disc of barrels by {@link MultiBarrelCannonAnimator}.
     */
    public static void init() {
        EntityRendererRegistry.register(ModEntities.BALLISTA, context -> new SiegeWeaponRenderer<>(context, BallistaEntity.PROPERTIES, NO_SHADOW, true,
                () -> new SiegeWeaponAnimator<>(BallistaEntity.PROPERTIES, SiegeWeaponAnimator.WHEELS_BONE),
                List.of(new SiegeWeaponRenderer.ScaledRope("rope_left", true), new SiegeWeaponRenderer.ScaledRope("rope_right", true),
                        new SiegeWeaponRenderer.ScaledRope("rope_center", false)), List.of()));
        EntityRendererRegistry.register(ModEntities.BALLISTA_BOLT, BallistaBoltRenderer::new);
        EntityRendererRegistry.register(ModEntities.BALLISTA_ARROW, BallistaArrowRenderer::new);
        EntityRendererRegistry.register(ModEntities.BALLISTA_BOLA, context -> new GeoProjectileRenderer<>(context, "ballista_bola",
                (float) (-BALLISTA_BOLA_LIFT_PIXELS / ModelUnits.PIXELS_PER_BLOCK), 0.0F, BallistaBolaAnimator::new, false));
        EntityRendererRegistry.register(ModEntities.CANNON, context -> new SiegeWeaponRenderer<>(context, CannonEntity.PROPERTIES, NO_SHADOW, true,
                SiegeWeaponAnimator.WHEELS_BONE));
        EntityRendererRegistry.register(ModEntities.CANNON_BALL, context -> new ExplosiveProjectileRenderer<>(context, "cannon_ball", CANNON_BALL_CENTER_PIXELS));
        EntityRendererRegistry.register(ModEntities.CANNON_SMOKE_SHELL, context -> new GeoProjectileRenderer<>(context, "cannon_smoke_shell",
                (float) (-CANNON_SMOKE_SHELL_CENTER_PIXELS / ModelUnits.PIXELS_PER_BLOCK), 0.0F));
        EntityRendererRegistry.register(ModEntities.CANNON_GRAPESHOT, context -> new GeoProjectileRenderer<>(context, "cannon_grapeshot",
                (float) (-CANNON_GRAPESHOT_CENTER_PIXELS / ModelUnits.PIXELS_PER_BLOCK), 0.0F));
        EntityRendererRegistry.register(ModEntities.CANNON_SMOKE_CLOUD, NoopRenderer::new);
        EntityRendererRegistry.register(ModEntities.MULTI_BARREL_CANNON, context -> new SiegeWeaponRenderer<>(context, MultiBarrelCannonEntity.PROPERTIES,
                NO_SHADOW, true, () -> new MultiBarrelCannonAnimator(SiegeWeaponAnimator.WHEELS_BONE)));
        EntityRendererRegistry.register(ModEntities.MULTI_BARREL_CANNON_BALL, context -> new GeoProjectileRenderer<>(context, "multi_barrel_cannon_ball",
                (float) (-MULTI_BARREL_CANNON_BALL_CENTER_PIXELS / ModelUnits.PIXELS_PER_BLOCK), 0.0F));
        EntityRendererRegistry.register(ModEntities.CATAPULT, context -> new SiegeWeaponRenderer<>(context, CatapultEntity.PROPERTIES, NO_SHADOW, true,
                () -> new SiegeWeaponAnimator<>(CatapultEntity.PROPERTIES, "wheels_front", "wheels_back"),
                List.of(new SiegeWeaponRenderer.ScaledRope("left_rope", true), new SiegeWeaponRenderer.ScaledRope("right_rope", true)), List.of()));
        EntityRendererRegistry.register(ModEntities.CATAPULT_BOULDER, context -> new ExplosiveProjectileRenderer<>(context, "catapult_boulder",
                CATAPULT_BOULDER_CENTER_PIXELS));
        EntityRendererRegistry.register(ModEntities.CATAPULT_STONE_BUNDLE, context -> new GeoProjectileRenderer<>(context, "catapult_stone_bundle",
                (float) (-CATAPULT_STONE_BUNDLE_CENTER_PIXELS / ModelUnits.PIXELS_PER_BLOCK), 0.0F));
        EntityRendererRegistry.register(ModEntities.CATAPULT_STONE_FRAGMENT, context -> new GeoProjectileRenderer<>(context, "catapult_stone_fragment",
                (float) (-CATAPULT_STONE_FRAGMENT_CENTER_PIXELS / ModelUnits.PIXELS_PER_BLOCK), 0.0F));
        EntityRendererRegistry.register(ModEntities.CATAPULT_FIRE_POT, context -> new GeoProjectileRenderer<>(context, "catapult_fire_pot",
                (float) (-CATAPULT_FIRE_POT_CENTER_PIXELS / ModelUnits.PIXELS_PER_BLOCK), 0.0F));
        EntityRendererRegistry.register(ModEntities.CATAPULT_BEEHIVE, context -> new GeoProjectileRenderer<>(context, "catapult_beehive",
                (float) (-CATAPULT_BEEHIVE_CENTER_PIXELS / ModelUnits.PIXELS_PER_BLOCK), 0.0F));
        EntityRendererRegistry.register(ModEntities.BATTERING_RAM, context -> new SiegeWeaponRenderer<>(context, BatteringRamEntity.PROPERTIES, NO_SHADOW, true,
                "wheels_front", "wheels_back"));
        EntityRendererRegistry.register(ModEntities.MANTLET, context -> new SiegeWeaponRenderer<>(context, MantletEntity.PROPERTIES, NO_SHADOW, true,
                SiegeWeaponAnimator.WHEELS_BONE));
        EntityRendererRegistry.register(ModEntities.CLOUD_LADDER, context -> new SiegeWeaponRenderer<>(context, CloudLadderEntity.PROPERTIES, NO_SHADOW, true,
                () -> new CloudLadderAnimator("wheels_front", "wheels_back"), List.of(new SiegeWeaponRenderer.ScaledRope("rope", false)),
                List.of(new SiegeWeaponRenderer.RunningRope("drum_rope", "winch", CLOUD_LADDER_DRUM_RADIUS_PIXELS, CLOUD_LADDER_ROPE_PERIOD_PIXELS))));
        EntityRendererRegistry.register(ModEntities.THROWN_PASSENGER, NoopRenderer::new);
    }
}
