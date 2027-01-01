package dev.artorias.obsidia.core.model;

import dev.artorias.obsidia.core.platform.ObsidiaPlatform;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import net.minecraft.core.SectionPos;
import net.minecraft.util.AbortableIterationConsumer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.boss.EnderDragonPart;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.entity.EntitySection;
import net.minecraft.world.level.entity.EntitySectionStorage;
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
 * ({@link #withCollisions}) and the ray search of projectiles and the player's aim ({@link #findRayCandidates}).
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
    private static final double SECTION_PAD_SIDE = 2.0;
    private static final double SECTION_PAD_BELOW = 4.0;
    private static volatile double reach;

    /**
     * Prevents instantiation; the class only holds static helpers.
     */
    private ShapedEntities() {
    }

    /**
     * Marks the chunks an entity that joined a level reaches, if it is shaped, and widens the search margin to its
     * reach. Called by the loader part of the core for every entity loaded into a level, on the server and the client.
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
     * Removes the chunk marks of an entity that left a level, if it is shaped. Called by the loader part of the core
     * for every entity unloaded from a level, on the server and the client.
     *
     * @param entity entity unloaded from the level
     * @param level  level it left, unused: the entity removes its marks from the level it marked
     */
    public static void onUnload(Entity entity, Level level) {
        if (entity instanceof ShapedEntity shaped)
            shaped.unmarkChunks();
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
        return mayBeNear(level, area.minX, area.minZ, area.maxX, area.maxZ);
    }

    /**
     * Tells whether the hitboxes of a shaped entity may touch the horizontal extent of an area, like
     * {@link #mayBeNear(Level, AABB)}, for callers that would otherwise build a box only for this check.
     *
     * @param level    level of the search
     * @param areaMinX smallest x of the area
     * @param areaMinZ smallest z of the area
     * @param areaMaxX largest x of the area
     * @param areaMaxZ largest z of the area
     * @return false when no shaped entity can reach the area, so the search can be skipped
     */
    public static boolean mayBeNear(Level level, double areaMinX, double areaMinZ, double areaMaxX, double areaMaxZ) {
        Long2IntOpenHashMap chunks = ((ShapedEntityLevel) level).obsidia$getShapedChunks();

        if (chunks.isEmpty())
            return false;

        int minX = SectionPos.blockToSectionCoord(Mth.floor(areaMinX));
        int minZ = SectionPos.blockToSectionCoord(Mth.floor(areaMinZ));
        int maxX = SectionPos.blockToSectionCoord(Mth.floor(areaMaxX));
        int maxZ = SectionPos.blockToSectionCoord(Mth.floor(areaMaxZ));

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

        List<VoxelShape> result = shapes;

        for (int i = 0; i < found.size(); i++) {
            result = found.get(i).getShape().collectCollisions(area, result, shapes);
        }

        return result;
    }

    /**
     * Adds the step heights of the slanted hitboxes among the collision shapes to the step heights vanilla found from
     * the corners of the shapes: for each hitbox the lowest lift that lets the entity box end the horizontal movement
     * on it, so an entity walks up a gently slanted beam like up a staircase. Skipped by a chunk check of the box
     * grown by the movement ({@link #mayBeNear}) for entities far from every shaped entity, so walking into walls
     * elsewhere in the level costs no walk over the shapes.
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
        if (!mayBeNear(level, box.minX + Math.min(0.0, moveX), box.minZ + Math.min(0.0, moveZ), box.maxX + Math.max(0.0, moveX),
                box.maxZ + Math.max(0.0, moveZ)))
            return heights;

        float[] result = heights;

        for (int i = 0; i < shapes.size(); i++) {
            if (!(shapes.get(i) instanceof OrientedBoxShape oriented))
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
     * Finds the candidates of a ray search (projectiles, the player's aim) in one walk over the entity sections,
     * instead of vanilla's lookup followed by a second lookup of shaped entities: entities that are not shaped are found
     * like vanilla's {@code Level.getEntities(Entity, AABB, Predicate)} does (own box touching the area, the parts of an
     * ender dragon added with it), shaped entities by their hitboxes in the area grown by the largest reach, so
     * hitboxes reaching out of the entity's own box are found too and an own box touching the area while no hitbox
     * does is left out. Sections vanilla would visit are walked through all their entities, the others only through
     * their shaped ones (the section's class index). Each section is looked up directly by its position. Parts of large mobs
     * only the loader knows come from {@link ObsidiaPlatform#addEntityParts}.
     *
     * @param level  level of the search
     * @param except entity the search ignores, or null
     * @param area   area of the search
     * @param filter condition every found entity has to meet
     * @return the candidates, or null when no shaped entity can reach the area, so the caller runs vanilla's search
     */
    @Nullable
    public static List<Entity> findRayCandidates(Level level, @Nullable Entity except, AABB area, Predicate<? super Entity> filter) {
        if (!mayBeNear(level, area))
            return null;

        EntitySectionStorage<Entity> sections = ((ShapedEntityLevel) level).obsidia$getEntitySections();

        if (sections == null)
            return replaceShaped(level, except, area, filter, level.getEntities(except, area, filter));

        AABB wide = area.inflate(reach);
        RayCandidates candidates = new RayCandidates(except, area, filter);
        int nearMinX = SectionPos.posToSectionCoord(area.minX - SECTION_PAD_SIDE);
        int nearMinY = SectionPos.posToSectionCoord(area.minY - SECTION_PAD_BELOW);
        int nearMinZ = SectionPos.posToSectionCoord(area.minZ - SECTION_PAD_SIDE);
        int nearMaxX = SectionPos.posToSectionCoord(area.maxX + SECTION_PAD_SIDE);
        int nearMaxY = SectionPos.posToSectionCoord(area.maxY);
        int nearMaxZ = SectionPos.posToSectionCoord(area.maxZ + SECTION_PAD_SIDE);
        int maxX = SectionPos.posToSectionCoord(wide.maxX + SECTION_PAD_SIDE);
        int maxY = SectionPos.posToSectionCoord(wide.maxY);
        int maxZ = SectionPos.posToSectionCoord(wide.maxZ + SECTION_PAD_SIDE);

        for (int x = SectionPos.posToSectionCoord(wide.minX - SECTION_PAD_SIDE); x <= maxX; x++) {
            for (int z = SectionPos.posToSectionCoord(wide.minZ - SECTION_PAD_SIDE); z <= maxZ; z++) {
                for (int y = SectionPos.posToSectionCoord(wide.minY - SECTION_PAD_BELOW); y <= maxY; y++) {
                    EntitySection<Entity> section = sections.getSection(SectionPos.asLong(x, y, z));

                    if (section == null || section.isEmpty() || !section.getStatus().isAccessible())
                        continue;

                    if (x >= nearMinX && x <= nearMaxX && y >= nearMinY && y <= nearMaxY && z >= nearMinZ && z <= nearMaxZ)
                        section.getEntities(wide, candidates);
                    else
                        section.getEntities(SHAPED, wide, candidates);
                }
            }
        }

        ObsidiaPlatform.INSTANCE.addEntityParts(level, except, area, filter, candidates.found);
        return candidates.found;
    }

    /**
     * Replaces the shaped entities vanilla found for a ray search with the ones whose hitboxes may touch the area,
     * with a second lookup of the shaped entities; used only when the level's entity sections cannot be walked.
     *
     * @param level      level of the search
     * @param except     entity the search ignores, or null
     * @param area       area of the search
     * @param filter     condition every found entity has to meet
     * @param candidates entities vanilla found by their own boxes
     * @return the candidates with the shaped entities replaced
     */
    private static List<Entity> replaceShaped(Level level, @Nullable Entity except, AABB area, Predicate<? super Entity> filter,
                                              List<Entity> candidates) {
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

    /**
     * Collects the candidates of one ray search while {@link #findRayCandidates} walks the entity sections; one
     * instance per search serves every section.
     */
    private static final class RayCandidates implements AbortableIterationConsumer<Entity> {
        private final List<Entity> found = new ArrayList<>();
        @Nullable
        private final Entity except;
        private final AABB area;
        private final Predicate<? super Entity> filter;

        /**
         * Creates the collector of one search.
         *
         * @param except entity the search ignores, or null
         * @param area   area of the search
         * @param filter condition every found entity has to meet
         */
        private RayCandidates(@Nullable Entity except, AABB area, Predicate<? super Entity> filter) {
            this.except = except;
            this.area = area;
            this.filter = filter;
        }

        /**
         * Takes a shaped entity whose hitboxes may touch the area, or another entity whose own box touches it, like
         * vanilla together with the parts of an ender dragon.
         *
         * @param entity entity whose own box touches the grown area
         * @return always {@link AbortableIterationConsumer.Continuation#CONTINUE}
         */
        @Override
        public Continuation accept(Entity entity) {
            if (entity instanceof ShapedEntity shaped) {
                if (shaped != this.except && mayReach(shaped, this.area) && this.filter.test(entity)
                        && shaped.getShape().bounds().intersects(this.area))
                    this.found.add(entity);

                return Continuation.CONTINUE;
            }

            if (!entity.getBoundingBox().intersects(this.area))
                return Continuation.CONTINUE;

            if (entity != this.except && this.filter.test(entity))
                this.found.add(entity);

            if (entity instanceof EnderDragon dragon) {
                for (EnderDragonPart part : dragon.getSubEntities()) {
                    if (entity != this.except && this.filter.test(part))
                        this.found.add(part);
                }
            }

            return Continuation.CONTINUE;
        }
    }
}
