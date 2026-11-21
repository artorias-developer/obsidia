package dev.artorias.obsidia.core.model;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Predicate;

/**
 * Brings the hitboxes of {@link ShapedEntity shaped entities} into vanilla's entity searches: movement collisions
 * ({@link #withCollisions}) and the ray search of projectiles and the player's aim ({@link #withShapedCandidates}).
 * Hitboxes may reach out of the entity's own box, so shaped entities are looked up in the searched area grown by the
 * largest {@link ModelShape#reach() reach} of any loaded one, through the entity section index by class, which only
 * visits sections holding shaped entities. Every shaped entity marks the chunks its reach touches
 * ({@link ShapedEntityLevel}); a search whose area lies in no marked chunk ({@link #mayBeNear}) is left as vanilla
 * does it, so entities away from shaped entities pay one map lookup per movement.
 */
public final class ShapedEntities {
    private static final EntityTypeTest<Entity, ShapedEntity> SHAPED = EntityTypeTest.forClass(ShapedEntity.class);
    private static final double STEP_MARGIN = 1.0E-5;
    private static final long MAX_CHECKED_CHUNKS = 16;
    private static volatile double reach;

    /**
     * Prevents instantiation; the class only holds static helpers.
     */
    private ShapedEntities() {
    }

    /**
     * Marks the chunks of the shaped entities loaded into every server level and removes the marks of unloaded ones.
     * Clients mark theirs from the core's client initializer.
     */
    public static void init() {
        ServerEntityEvents.ENTITY_LOAD.register(ShapedEntities::onLoad);
        ServerEntityEvents.ENTITY_UNLOAD.register(ShapedEntities::onUnload);
    }

    /**
     * Marks the chunks an entity that joined a level reaches, if it is shaped, and widens the search margin to its
     * reach.
     *
     * @param entity entity loaded into the level
     * @param level  level it joined
     */
    public static void onLoad(Entity entity, Level level) {
        if (!(entity instanceof ShapedEntity shaped))
            return;

        reach = Math.max(reach, shaped.getModelShape().reach());
        shaped.markChunks(((ShapedEntityLevel) level).obsidia$getShapedChunks());
    }

    /**
     * Removes the chunk marks of an entity that left a level, if it is shaped.
     *
     * @param entity entity unloaded from the level
     * @param level  level it left, unused: the entity removes its marks from the level it marked
     */
    public static void onUnload(Entity entity, Level level) {
        if (entity instanceof ShapedEntity shaped)
            shaped.unmarkChunks();
    }

    /**
     * Tells whether any shaped entity is loaded in a level.
     *
     * @param level level to check
     * @return whether some chunk of the level is marked
     */
    public static boolean isPresent(Level level) {
        return !((ShapedEntityLevel) level).obsidia$getShapedChunks().isEmpty();
    }

    /**
     * Tells whether the hitboxes of a shaped entity may touch an area: whether a chunk the area lies in is marked. An
     * area across more than {@value #MAX_CHECKED_CHUNKS} chunks (a long ray) is not checked chunk by chunk and counts
     * as near while the level has any shaped entity. Usually one map lookup.
     *
     * @param level level of the search
     * @param area  area of the search
     * @return false when no shaped entity can reach the area, so the search can be skipped
     */
    public static boolean mayBeNear(Level level, AABB area) {
        Long2IntOpenHashMap chunks = ((ShapedEntityLevel) level).obsidia$getShapedChunks();

        if (chunks.isEmpty())
            return false;

        int minX = SectionPos.blockToSectionCoord(Mth.floor(area.minX));
        int minZ = SectionPos.blockToSectionCoord(Mth.floor(area.minZ));
        int maxX = SectionPos.blockToSectionCoord(Mth.floor(area.maxX));
        int maxZ = SectionPos.blockToSectionCoord(Mth.floor(area.maxZ));

        if ((maxX - minX + 1L) * (maxZ - minZ + 1L) > MAX_CHECKED_CHUNKS)
            return true;

        for (int chunkX = minX; chunkX <= maxX; chunkX++) {
            for (int chunkZ = minZ; chunkZ <= maxZ; chunkZ++) {
                if (chunks.containsKey(ChunkPos.asLong(chunkX, chunkZ)))
                    return true;
            }
        }

        return false;
    }

    /**
     * Tells whether the hitboxes of a shaped entity can reach an area at all, from its position and the reach of its
     * own model, before its hitboxes are posed: the lookup grows the area by the largest reach of any loaded shaped
     * entity, so most of the entities it finds around a small one can be left out without posing them.
     *
     * @param shaped shaped entity found near the area
     * @param area   area of the search
     * @return whether the area lies within the entity's reach
     */
    private static boolean mayReach(ShapedEntity shaped, AABB area) {
        double ownReach = shaped.getModelShape().reach();
        double dx = Math.max(0.0, Math.max(area.minX - shaped.getX(), shaped.getX() - area.maxX));
        double dy = Math.max(0.0, Math.max(area.minY - shaped.getY(), shaped.getY() - area.maxY));
        double dz = Math.max(0.0, Math.max(area.minZ - shaped.getZ(), shaped.getZ() - area.maxZ));

        return dx * dx + dy * dy + dz * dz <= ownReach * ownReach;
    }

    /**
     * Returns the box a ray is tested against to find where it hits an entity: the pick box of a shaped entity (its
     * {@code clip} and {@code contains} use the hitboxes, also after {@code inflate}), otherwise the entity's own box.
     *
     * @param entity entity that is hit
     * @return the box to clip the ray with
     */
    public static AABB hitBox(Entity entity) {
        return entity instanceof ShapedEntity shaped ? shaped.getShape().pickBox() : entity.getBoundingBox();
    }

    /**
     * Adds the solid hitboxes of the shaped entities around a movement to the entity collisions vanilla found.
     *
     * @param level  level of the movement
     * @param mover  entity that moves, or null; neither it nor anything riding the same vehicle collides
     * @param area   area of the movement
     * @param shapes collision shapes vanilla found, possibly immutable
     * @return the shapes with the hitboxes added, or the given list unchanged when nothing touches the area
     */
    public static List<VoxelShape> withCollisions(Level level, @Nullable Entity mover, AABB area, List<VoxelShape> shapes) {
        if (!mayBeNear(level, area))
            return shapes;

        List<ShapedEntity> found = findSolid(level, mover, area);

        if (found.isEmpty())
            return shapes;

        List<VoxelShape> result = new ArrayList<>(shapes);

        for (int i = 0; i < found.size(); i++) {
            found.get(i).getShape().collectCollisions(area, result);
        }

        return result;
    }

    /**
     * Adds the step heights of the slanted hitboxes among the collision shapes to the step heights vanilla found from
     * the corners of the shapes: for each hitbox the lowest lift that lets the entity box end the horizontal movement
     * on it, so an entity walks up a gently slanted beam like up a staircase.
     *
     * @param level   level of the movement
     * @param heights step heights vanilla found, sorted
     * @param box     the entity box before the step
     * @param shapes  collision shapes of the step
     * @param moveX   horizontal movement along X
     * @param moveZ   horizontal movement along Z
     * @param maxStep highest step the entity takes
     * @param skip    height vanilla skips, the one the movement already reached
     * @return the heights with the hitboxes' ones added and sorted, or the given array unchanged when none is added
     */
    public static float[] withStepHeights(Level level, float[] heights, AABB box, List<VoxelShape> shapes, double moveX, double moveZ,
                                          float maxStep, float skip) {
        if (!isPresent(level))
            return heights;

        float[] result = heights;

        for (VoxelShape shape : shapes) {
            if (!(shape instanceof OrientedBoxShape oriented))
                continue;

            float height = (float) (oriented.stepHeight(box, moveX, moveZ, maxStep) + STEP_MARGIN);

            if (height <= STEP_MARGIN || height > maxStep || height == skip || contains(result, height))
                continue;

            result = Arrays.copyOf(result, result.length + 1);
            result[result.length - 1] = height;
        }

        if (result != heights)
            Arrays.sort(result);

        return result;
    }

    /**
     * Returns whether an array holds a value.
     *
     * @param values the array
     * @param value  the value
     * @return whether some element equals the value
     */
    private static boolean contains(float[] values, float value) {
        for (float element : values) {
            if (element == value)
                return true;
        }

        return false;
    }

    /**
     * Finds the shaped entities whose solid hitboxes may touch an area for a moving entity.
     *
     * @param level level of the search
     * @param mover entity that moves, or null; neither it nor anything riding the same vehicle is found
     * @param area  area of the search
     * @return the shaped entities whose reach gets to the area
     */
    static List<ShapedEntity> findSolid(Level level, @Nullable Entity mover, AABB area) {
        List<ShapedEntity> found = level.getEntities(SHAPED, area.inflate(reach), EntitySelector.NO_SPECTATORS);

        for (int i = found.size() - 1; i >= 0; i--) {
            ShapedEntity shaped = found.get(i);

            if (shaped == mover || !mayReach(shaped, area) || mover != null && mover.isPassengerOfSameVehicle(shaped))
                found.remove(i);
        }

        return found;
    }

    /**
     * Replaces the shaped entities vanilla found for a ray search with the ones whose hitboxes may touch the area:
     * hitboxes reaching out of the entity's own box are found too, an own box touching the area while no hitbox
     * does is left out.
     *
     * @param level      level of the search
     * @param except     entity the search ignores, or null
     * @param area       area of the search
     * @param filter     condition every found entity has to meet
     * @param candidates entities vanilla found by their own boxes
     * @return the candidates with the shaped entities replaced, or the given list when no shaped entity is near
     */
    public static List<Entity> withShapedCandidates(Level level, @Nullable Entity except, AABB area, Predicate<? super Entity> filter,
                                                    List<Entity> candidates) {
        if (!mayBeNear(level, area))
            return candidates;

        List<ShapedEntity> found = level.getEntities(SHAPED, area.inflate(reach), filter);
        List<Entity> result = new ArrayList<>(candidates.size() + found.size());

        for (int i = 0; i < candidates.size(); i++) {
            Entity candidate = candidates.get(i);

            if (!(candidate instanceof ShapedEntity))
                result.add(candidate);
        }

        for (int i = 0; i < found.size(); i++) {
            ShapedEntity shaped = found.get(i);

            if (shaped != except && mayReach(shaped, area) && shaped.getShape().bounds().intersects(area))
                result.add(shaped);
        }

        return result;
    }
}
