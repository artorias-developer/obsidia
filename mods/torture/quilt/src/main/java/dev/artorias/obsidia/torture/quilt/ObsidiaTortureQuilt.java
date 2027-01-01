package dev.artorias.obsidia.torture.quilt;

import dev.artorias.obsidia.core.platform.ObsidiaPlatform;
import dev.artorias.obsidia.torture.ObsidiaTorture;
import dev.artorias.obsidia.torture.capture.Gallows;
import dev.artorias.obsidia.torture.capture.Prisons;
import dev.artorias.obsidia.torture.capture.Sacks;
import dev.artorias.obsidia.torture.capture.Shackles;
import dev.artorias.obsidia.torture.command.PrisonAutopilot;
import dev.artorias.obsidia.torture.command.TortureTestCommand;
import dev.artorias.obsidia.torture.item.WhipStrikes;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.world.InteractionResultHolder;

/**
 * Quilt initializer of Obsidia Torture: runs the common initialization, then hooks the rules of the shackles
 * ({@link Shackles}) into the entity interaction, attack, death, mob conversion and entity load events, and sends the
 * break hardness of the prison blocks to every joining player ({@link Prisons#onJoin}), lands the delayed hits of whips ({@link WhipStrikes#tick}) and forgets them when the server stops; in the development environment it adds the
 * test command ({@link TortureTestCommand}) and moves its prisons on autopilot every server tick ({@link PrisonAutopilot#tick}). Quilt Loader runs the {@code main}
 * entrypoints with this interface, and Fabric API, which runs on Quilt, provides the events.
 */
@SuppressWarnings("deprecation")
public class ObsidiaTortureQuilt implements ModInitializer {
    /**
     * Creates the initializer. Quilt instantiates it through the {@code main} entrypoint in {@code quilt.mod.json}.
     */
    public ObsidiaTortureQuilt() {
    }

    /**
     * Initializes the mod and hooks it into the Fabric API events. The interaction event runs before vanilla's entity
     * interaction on both sides, so shackles and keys work on villagers too instead of opening their trades. Clicks on blocks and items of a player held
     * by a pillory or a guillotine are refused on both sides, and so are items that would swap worn shackles or a sack the player cannot take off.
     */
    @Override
    public void onInitialize() {
        ObsidiaTorture.init();
        UseEntityCallback.EVENT.register((player, level, hand, entity, hitResult) -> Shackles.onUseEntity(player, level, hand, entity, hitResult));
        AttackEntityCallback.EVENT.register((player, level, hand, entity, hitResult) -> Shackles.onAttackEntity(player, level));
        AttackBlockCallback.EVENT.register((player, level, hand, pos, direction) -> Prisons.onBlockAttacked(player));
        UseBlockCallback.EVENT.register((player, level, hand, hitResult) -> Prisons.onHandsUsed(player));
        UseItemCallback.EVENT.register((player, level, hand) ->
                new InteractionResultHolder<>(Prisons.onItemUsed(player, hand), player.getItemInHand(hand)));
        UseItemCallback.EVENT.register((player, level, hand) ->
                new InteractionResultHolder<>(Shackles.onUseItem(player, hand), player.getItemInHand(hand)));
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, damageSource) -> {
            Gallows.onDeath(entity);
            Shackles.onDeath(entity);
        });
        ServerLivingEntityEvents.MOB_CONVERSION.register((previous, converted, keepEquipment) -> {
            Shackles.onConversion(previous, converted);
            Sacks.onConversion(previous, converted);
        });
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> Shackles.onLoad(entity));
        ServerTickEvents.END_SERVER_TICK.register(WhipStrikes::tick);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> WhipStrikes.clear());
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> Prisons.onJoin(handler.player));

        if (ObsidiaPlatform.INSTANCE.isDevelopmentEnvironment()) {
            CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> TortureTestCommand.register(dispatcher));
            ServerTickEvents.END_SERVER_TICK.register(PrisonAutopilot::tick);
        }
    }
}
