package dev.artorias.obsidia.core.api;

import com.mojang.serialization.Codec;
import dev.artorias.obsidia.core.platform.ObsidiaPlatform;
import java.util.function.BiFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Registration helper bound to the namespace of one Obsidia mod. Each mod keeps one instance in a constant of its
 * initializer and registers everything through it, so every id ends up in the mod's own namespace.
 *
 * @param namespace mod id used as the namespace of every id built by this helper
 */
public record ModRegistrar(String namespace) {
    /**
     * Builds an id in the mod namespace.
     *
     * @param path lower snake case path of the id
     * @return a resource location in the mod namespace
     */
    public ResourceLocation id(String path) {
        return new ResourceLocation(this.namespace, path);
    }

    /**
     * Registers a value in a registry under the mod namespace.
     *
     * @param <V>      type of the registry entries
     * @param <T>      type of the value
     * @param registry registry to add the value to
     * @param path     id path of the value
     * @param value    value to register
     * @return the same value, now registered
     */
    public <V, T extends V> T register(Registry<V> registry, String path, T value) {
        return ObsidiaPlatform.INSTANCE.register(registry, id(path), value);
    }

    /**
     * Registers an item under the mod namespace.
     *
     * @param <T>  item class
     * @param path id path of the item
     * @param item item to register
     * @return the same item, now registered
     */
    public <T extends Item> T item(String path, T item) {
        return register(BuiltInRegistries.ITEM, path, item);
    }

    /**
     * Builds and registers an entity type under the mod namespace. It is built without a name, so vanilla does not look for a
     * data fixer it has only for its own entities ({@code EntityTypeBuilderMixin}).
     *
     * @param <T>     entity class
     * @param path    id path of the entity type
     * @param builder builder of the entity type
     * @return the registered entity type
     */
    public <T extends Entity> EntityType<T> entityType(String path, EntityType.Builder<T> builder) {
        return register(BuiltInRegistries.ENTITY_TYPE, path, builder.build(null));
    }

    /**
     * Creates and registers a block entity type under the mod namespace.
     *
     * @param <T>     block entity class
     * @param path    id path of the block entity type
     * @param factory creates the block entity of a block at a position in a state
     * @param blocks  blocks that have this block entity
     * @return the registered block entity type
     */
    public <T extends BlockEntity> BlockEntityType<T> blockEntityType(String path, BiFunction<BlockPos, BlockState, T> factory,
                                                                     Block... blocks) {
        return register(BuiltInRegistries.BLOCK_ENTITY_TYPE, path, ObsidiaPlatform.INSTANCE.blockEntityType(factory, blocks));
    }

    /**
     * Creates and registers a menu type under the mod namespace. A client screen is given to it with vanilla's
     * {@code MenuScreens.register}.
     *
     * @param <T>     menu class
     * @param path    id path of the menu type
     * @param factory creates the client copy of the menu from its id and the player's inventory
     * @return the registered menu type
     */
    public <T extends AbstractContainerMenu> MenuType<T> menuType(String path, BiFunction<Integer, Inventory, T> factory) {
        return register(BuiltInRegistries.MENU, path, ObsidiaPlatform.INSTANCE.menuType(factory));
    }

    /**
     * Registers a mob effect under the mod namespace.
     *
     * @param path   id path of the effect
     * @param effect effect to register
     * @param <T>    effect class
     * @return the same effect, now registered
     */
    public <T extends MobEffect> T mobEffect(String path, T effect) {
        return register(BuiltInRegistries.MOB_EFFECT, path, effect);
    }

    /**
     * Registers a kind of value attached to entities under the mod namespace, see {@link EntityAttachment}.
     *
     * @param <T>   type of the attached value, immutable
     * @param path  id path of the attachment, also its key in the saved data
     * @param codec codec writing and reading the value in the saved data
     * @return the attachment
     */
    public <T> EntityAttachment<T> entityAttachment(String path, Codec<T> codec) {
        return ObsidiaPlatform.INSTANCE.entityAttachment(id(path), codec);
    }

    /**
     * Creates an entity type tag key under the mod namespace; contents live in
     * {@code data/<namespace>/tags/entity_types/<path>.json}.
     *
     * @param path id path of the tag
     * @return the entity type tag key
     */
    public TagKey<EntityType<?>> entityTypeTag(String path) {
        return TagKey.create(Registries.ENTITY_TYPE, id(path));
    }

    /**
     * Creates an item tag key under the mod namespace; contents live in
     * {@code data/<namespace>/tags/items/<path>.json}.
     *
     * @param path id path of the tag
     * @return the item tag key
     */
    public TagKey<Item> itemTag(String path) {
        return TagKey.create(Registries.ITEM, id(path));
    }

    /**
     * Creates a block tag key under the mod namespace; contents live in
     * {@code data/<namespace>/tags/blocks/<path>.json}.
     *
     * @param path id path of the tag
     * @return the block tag key
     */
    public TagKey<Block> blockTag(String path) {
        return TagKey.create(Registries.BLOCK, id(path));
    }

    /**
     * Creates a mob effect tag key under the mod namespace; contents live in
     * {@code data/<namespace>/tags/mob_effect/<path>.json}.
     *
     * @param path id path of the tag
     * @return the mob effect tag key
     */
    public TagKey<MobEffect> mobEffectTag(String path) {
        return TagKey.create(Registries.MOB_EFFECT, id(path));
    }
}
