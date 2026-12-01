package dev.artorias.obsidia.siege.item;

import dev.artorias.obsidia.siege.entity.siege.base.SiegeWeaponEntity;
import dev.artorias.obsidia.siege.entity.siege.base.SiegeWeaponProperties;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Item that places a {@link SiegeWeaponEntity} of the given type. One class serves every siege weapon.
 */
public class SiegeWeaponItem extends Item {
    private static final float PLACE_SOUND_VOLUME = 1.0F;
    private static final float PLACE_SOUND_PITCH = 0.8F;

    private final EntityType<? extends SiegeWeaponEntity> entityType;
    private final SiegeWeaponProperties weaponProperties;

    /**
     * Creates the item placing weapons of the given type.
     *
     * @param entityType       type of the weapon entity the item places
     * @param weaponProperties tuning of the placed weapon; its accepted ammo and ammo seat are listed in the item
     *                         tooltip
     * @param properties       item properties
     */
    public SiegeWeaponItem(EntityType<? extends SiegeWeaponEntity> entityType, SiegeWeaponProperties weaponProperties,
                           Properties properties) {
        super(properties);
        this.entityType = entityType;
        this.weaponProperties = weaponProperties;
    }

    /**
     * Returns the tuning of the placed weapon.
     *
     * @return the weapon's {@code PROPERTIES}
     */
    public SiegeWeaponProperties getWeaponProperties() {
        return this.weaponProperties;
    }

    /**
     * Places the weapon on top of the clicked block (or into it, if the block is replaceable like grass),
     * facing the direction the player looks. Fails on the bottom face or when the spot is obstructed.
     *
     * @param context context of the click: level, block, face, player and the item stack
     * @return {@code FAIL} when the weapon cannot be placed, otherwise success (one item is consumed)
     */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (context.getClickedFace() == Direction.DOWN)
            return InteractionResult.FAIL;

        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();

        if (!level.getBlockState(pos).canBeReplaced(new BlockPlaceContext(context)))
            pos = pos.relative(context.getClickedFace());

        Vec3 spawnPos = Vec3.atBottomCenterOf(pos);
        AABB box = this.entityType.getDimensions().makeBoundingBox(spawnPos);

        if (!level.noCollision(null, box) || !level.getEntities((Entity) null, box, SiegeWeaponItem::blocksPlacing).isEmpty())
            return InteractionResult.FAIL;

        if (level instanceof ServerLevel serverLevel) {
            SiegeWeaponEntity weapon = this.entityType.create(serverLevel);

            if (weapon == null)
                return InteractionResult.FAIL;

            Player player = context.getPlayer();
            float yaw = player != null ? player.getYRot() : context.getRotation();

            weapon.moveTo(spawnPos.x, spawnPos.y, spawnPos.z, yaw, 0);
            serverLevel.addFreshEntity(weapon);
            level.playSound(null, spawnPos.x, spawnPos.y, spawnPos.z, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, PLACE_SOUND_VOLUME,
                    PLACE_SOUND_PITCH);
            weapon.gameEvent(GameEvent.ENTITY_PLACE, player);
        }

        if (context.getPlayer() == null || !context.getPlayer().getAbilities().instabuild)
            context.getItemInHand().shrink(1);

        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /**
     * Checks whether an entity in the way keeps the weapon from being placed, as entities do for blocks: dropped items,
     * experience orbs, arrows and spectators do not.
     *
     * @param entity entity inside the weapon's box
     * @return whether the entity blocks the placement
     */
    private static boolean blocksPlacing(Entity entity) {
        return entity.blocksBuilding && !entity.isSpectator();
    }
}
