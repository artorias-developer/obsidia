package dev.artorias.obsidia.siege.entity.siege;

import dev.artorias.obsidia.siege.entity.projectile.base.ExplosiveProjectileEntity;
import dev.artorias.obsidia.core.api.ModelUnits;
import dev.artorias.obsidia.core.model.ShapedEntities;
import dev.artorias.obsidia.siege.config.MantletConfig;
import dev.artorias.obsidia.siege.config.SiegeConfig;
import dev.artorias.obsidia.siege.entity.projectile.base.SiegeProjectileEntity;
import dev.artorias.obsidia.siege.entity.siege.base.ReloadSounds;
import dev.artorias.obsidia.siege.entity.siege.base.SiegeWeaponEntity;
import dev.artorias.obsidia.siege.entity.siege.base.SiegeWeaponProperties;
import dev.artorias.obsidia.siege.registry.ModItems;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Mantlet: a wheeled wooden shield two players hide behind, 200 health by default. It is unarmed
 * ({@link SiegeWeaponProperties#armed()} false): it takes no ammo, never reloads or fires, and its gunner only turns it
 * after the view at a limited speed and rolls it with the movement keys. The wall and the wheels stop arrows, cannon
 * balls and walking entities like the parts of every siege weapon, the pole dragged behind it does not. Like a held
 * shield it also stops explosions: an entity is not hurt by an explosion, though still pushed, when the wall or a
 * wheel stands between the explosion and the middle of the entity ({@link #shieldsFrom}), so it covers only the
 * players behind the wall, not those beside it or in front of it. Health, break hardness and rolling speed come from
 * {@link MantletConfig}.
 */
public class MantletEntity extends SiegeWeaponEntity {
    /**
     * Tuning of the mantlet. Positions match {@code geo/entity/mantlet.geo.json} in its rest pose: the
     * {@code mantlet} bone turns around the origin, the back of the wall lies 1.5 pixels behind it and the viewing slit
     * in its middle 25 to 27 pixels high; the wheels turn around their pins 3.5 pixels high, 3.5 pixels from the
     * ground. The gunner stands on the ground behind the wall, 9 pixels behind the origin (just clear of the back of
     * the wall and its cleats) and 6 pixels left of the middle, clear of the pole in the middle of the back, so a second
     * player fits on the right. The eyes (1.62 blocks, 25.9 pixels) are at the height of the slit; the first-person
     * camera is moved 6 pixels right and 5 pixels forward from them, into the middle of the slit, 4 pixels behind the
     * origin. The weapon is unarmed, so the reload and fire timings stay at their unused defaults.
     */
    public static final SiegeWeaponProperties PROPERTIES = SiegeWeaponProperties.builder("mantlet")
            .aimBones("mantlet", null)
            .unarmed()
            .pitch(0, 0)
            .turnSpeed(45, 0)
            .rolling(1.5F, 3.5)
            .seat(9.0 / ModelUnits.PIXELS_PER_BLOCK, 0.6, -6.0 / ModelUnits.PIXELS_PER_BLOCK)
            .cameraOffset(6.0 / ModelUnits.PIXELS_PER_BLOCK, 0, 5.0 / ModelUnits.PIXELS_PER_BLOCK)
            .maxHealth(200)
            .breakHardness(3)
            .build();

    /**
     * How far, in blocks, the wall and the wheels may reach out of the mantlet's own box when it is turned; the search
     * for mantlets between an explosion and an entity grows the segment's box by it.
     */
    private static final double SOLID_REACH = 0.25;

    /**
     * Creates a mantlet with {@link #PROPERTIES}.
     *
     * @param type  entity type of the mantlet
     * @param level level the mantlet exists in
     */
    public MantletEntity(EntityType<? extends MantletEntity> type, Level level) {
        super(type, level, PROPERTIES);
    }

    /**
     * Tells whether a mantlet shields an entity from an explosion: whether the segment from the centre of the
     * explosion to the middle of the entity's box passes through the wall or a wheel of a mantlet other than the
     * entity itself. Explosions are rare and the mantlets are searched only when a shaped entity is near the segment,
     * so entities away from mantlets pay one map lookup.
     *
     * @param explosion the explosion
     * @param entity    entity the explosion hits
     * @return whether the entity is covered and takes no damage
     */
    public static boolean shieldsFrom(Explosion explosion, Entity entity) {
        Level level = entity.level();
        Vec3 from = ExplosiveProjectileEntity.explosionCenter(explosion);
        Vec3 to = entity.getBoundingBox().getCenter();
        AABB area = new AABB(from, to).inflate(SOLID_REACH);

        if (!ShapedEntities.mayBeNear(level, area))
            return false;

        for (MantletEntity mantlet : level.getEntitiesOfClass(MantletEntity.class, area)) {
            if (mantlet != entity && mantlet.getShape().crossesSolid(from, to))
                return true;
        }

        return false;
    }

    /**
     * Returns the mantlet section of the settings.
     *
     * @return {@code SiegeConfig.get().mantlet}
     */
    @Override
    protected MantletConfig getConfig() {
        return SiegeConfig.get().mantlet;
    }

    /**
     * Returns the item that places a mantlet.
     *
     * @return the mantlet item
     */
    @Override
    protected Item getItem() {
        return ModItems.MANTLET;
    }

    /**
     * Never called: the mantlet accepts no ammo ({@link #isAmmo} is always {@code false}), so no ammo ever lies on it.
     *
     * @param ammo ammo item the projectile would be made from
     * @return never returns
     * @throws UnsupportedOperationException always
     */
    @Override
    public SiegeProjectileEntity createProjectile(ItemStack ammo) {
        throw new UnsupportedOperationException("The mantlet takes no ammo");
    }

    /**
     * Never called: the mantlet never fires.
     *
     * @param gunner    the player who fired, unused
     * @param ammo      the loaded ammo item, unused
     * @param tail      world position of the ammo slot, unused
     * @param direction normalized aim direction, unused
     */
    @Override
    protected void launch(@Nullable Player gunner, ItemStack ammo, Vec3 tail, Vec3 direction) {
    }

    /**
     * The mantlet aims at nothing.
     *
     * @return 0
     */
    @Override
    protected double getAimDistance() {
        return 0.0;
    }

    /**
     * The mantlet never takes ammo, so it never searches the gunner's inventory.
     *
     * @return always {@code false}
     */
    @Override
    protected boolean loadsAmmoWhenDrawn() {
        return false;
    }

    /**
     * The mantlet has no ammo to show.
     *
     * @return always {@code false}
     */
    @Override
    public boolean showsLoadedAmmo() {
        return false;
    }

    /**
     * The mantlet is never drawn, so it has no reload sounds.
     *
     * @return always null
     */
    @Nullable
    @Override
    protected ReloadSounds getReloadSounds() {
        return null;
    }

    /**
     * The mantlet has no animations, so no fire event is ever sent for it.
     *
     * @return always {@code false}
     */
    @Override
    protected boolean playsFireAnimation() {
        return false;
    }
}
