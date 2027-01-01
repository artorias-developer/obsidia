package dev.artorias.obsidia.torture.neoforge;

import dev.artorias.obsidia.core.neoforge.NeoforgeInit;
import dev.artorias.obsidia.core.neoforge.ServerEntityLoads;
import dev.artorias.obsidia.core.platform.ObsidiaPlatform;
import dev.artorias.obsidia.torture.ObsidiaTorture;
import dev.artorias.obsidia.torture.capture.Prisons;
import dev.artorias.obsidia.torture.capture.Shackles;
import dev.artorias.obsidia.torture.command.PrisonAutopilot;
import dev.artorias.obsidia.torture.command.TortureTestCommand;
import dev.artorias.obsidia.torture.item.WhipStrikes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * NeoForge entrypoint of the torture mod. Deaths and conversions of mobs are hooked by the mixins of this part, as the events
 * of NeoForge come at other moments than the common code expects.
 */
@Mod(ObsidiaTorture.MOD_ID)
public class ObsidiaTortureNeoforge {
    /**
     * Initializes the mod when the registries open and hooks it into the events of NeoForge. The interaction events come before
     * vanilla's entity interaction on both sides, so shackles and keys work on villagers too instead of opening their trades. Clicks
     * on blocks and items of a player held by a prison are refused on both sides, and so are items that would swap worn shackles or
     * a sack the player cannot take off. The test command and the autopilot exist only in a development environment.
     *
     * @param bus event bus of the mod
     */
    public ObsidiaTortureNeoforge(IEventBus bus) {
        NeoforgeInit.common(bus, ObsidiaTorture::init);
        NeoForge.EVENT_BUS.addListener(ObsidiaTortureNeoforge::onInteractAt);
        NeoForge.EVENT_BUS.addListener(ObsidiaTortureNeoforge::onInteract);
        NeoForge.EVENT_BUS.addListener(ObsidiaTortureNeoforge::onAttackEntity);
        NeoForge.EVENT_BUS.addListener(ObsidiaTortureNeoforge::onAttackBlock);
        NeoForge.EVENT_BUS.addListener(ObsidiaTortureNeoforge::onUseBlock);
        NeoForge.EVENT_BUS.addListener(ObsidiaTortureNeoforge::onUseItem);
        ServerEntityLoads.register(Shackles::onLoad);
        NeoForge.EVENT_BUS.addListener(ServerTickEvent.Post.class, event -> WhipStrikes.tick(event.getServer()));
        NeoForge.EVENT_BUS.addListener(ServerStoppedEvent.class, event -> WhipStrikes.clear());
        NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerLoggedInEvent.class, event -> Prisons.onJoin((ServerPlayer) event.getEntity()));

        if (ObsidiaPlatform.INSTANCE.isDevelopmentEnvironment()) {
            NeoForge.EVENT_BUS.addListener(RegisterCommandsEvent.class, event -> TortureTestCommand.register(event.getDispatcher()));
            NeoForge.EVENT_BUS.addListener(ServerTickEvent.Post.class, event -> PrisonAutopilot.tick(event.getServer()));
        }
    }

    /**
     * Handles a click on a point of an entity, which comes before the click on the entity itself.
     *
     * @param event the click
     */
    private static void onInteractAt(PlayerInteractEvent.EntityInteractSpecific event) {
        Entity target = event.getTarget();
        EntityHitResult hit = new EntityHitResult(target, target.position().add(event.getLocalPos()));
        InteractionResult result = Shackles.onUseEntity(event.getEntity(), event.getLevel(), event.getHand(), target, hit);

        if (result != InteractionResult.PASS) {
            event.setCancellationResult(result);
            event.setCanceled(true);
        }
    }

    /**
     * Handles a click on an entity.
     *
     * @param event the click
     */
    private static void onInteract(PlayerInteractEvent.EntityInteract event) {
        InteractionResult result = Shackles.onUseEntity(event.getEntity(), event.getLevel(), event.getHand(), event.getTarget(), null);

        if (result != InteractionResult.PASS) {
            event.setCancellationResult(result);
            event.setCanceled(true);
        }
    }

    /**
     * Refuses the hit of a player that may not attack.
     *
     * @param event the hit
     */
    private static void onAttackEntity(AttackEntityEvent event) {
        if (Shackles.onAttackEntity(event.getEntity(), event.getEntity().level()) != InteractionResult.PASS)
            event.setCanceled(true);
    }

    /**
     * Refuses to let a confined player break blocks. Giving up on a block is let through, so the server forgets it.
     *
     * @param event the click on the block
     */
    private static void onAttackBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (event.getAction() != PlayerInteractEvent.LeftClickBlock.Action.ABORT
                && Prisons.onBlockAttacked(event.getEntity()) != InteractionResult.PASS)
            event.setCanceled(true);
    }

    /**
     * Refuses clicks of a held player on blocks.
     *
     * @param event the click on the block
     */
    private static void onUseBlock(PlayerInteractEvent.RightClickBlock event) {
        InteractionResult result = Prisons.onHandsUsed(event.getEntity());

        if (result != InteractionResult.PASS) {
            event.setCancellationResult(result);
            event.setCanceled(true);
        }
    }

    /**
     * Refuses items a confined or shackled player may not use.
     *
     * @param event the use of the item
     */
    private static void onUseItem(PlayerInteractEvent.RightClickItem event) {
        Player player = event.getEntity();
        InteractionResult result = Prisons.onItemUsed(player, event.getHand());

        if (result == InteractionResult.PASS)
            result = Shackles.onUseItem(player, event.getHand());

        if (result != InteractionResult.PASS) {
            event.setCancellationResult(result);
            event.setCanceled(true);
        }
    }
}
