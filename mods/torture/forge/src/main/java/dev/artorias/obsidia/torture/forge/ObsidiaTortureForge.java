package dev.artorias.obsidia.torture.forge;

import dev.artorias.obsidia.core.forge.ForgeInit;
import dev.artorias.obsidia.core.forge.ServerEntityLoads;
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
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Forge entrypoint of the torture mod. Deaths and conversions of mobs are hooked by the mixins of this part, as the events
 * of Forge come at other moments than the common code expects.
 */
@Mod(ObsidiaTorture.MOD_ID)
public class ObsidiaTortureForge {
    /**
     * Initializes the mod when the registries open and hooks it into the events of Forge. The interaction events come before
     * vanilla's entity interaction on both sides, so shackles and keys work on villagers too instead of opening their trades. Clicks
     * on blocks and items of a player held by a prison are refused on both sides, and so are items that would swap worn shackles or
     * a sack the player cannot take off. The test command and the autopilot exist only in a development environment.
     */
    public ObsidiaTortureForge() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();

        ForgeInit.common(bus, ObsidiaTorture::init);
        MinecraftForge.EVENT_BUS.addListener(ObsidiaTortureForge::onInteractAt);
        MinecraftForge.EVENT_BUS.addListener(ObsidiaTortureForge::onInteract);
        MinecraftForge.EVENT_BUS.addListener(ObsidiaTortureForge::onAttackEntity);
        MinecraftForge.EVENT_BUS.addListener(ObsidiaTortureForge::onAttackBlock);
        MinecraftForge.EVENT_BUS.addListener(ObsidiaTortureForge::onUseBlock);
        MinecraftForge.EVENT_BUS.addListener(ObsidiaTortureForge::onUseItem);
        ServerEntityLoads.register(Shackles::onLoad);
        ForgeInit.listen(MinecraftForge.EVENT_BUS, TickEvent.ServerTickEvent.class, event -> {
            if (event.phase == TickEvent.Phase.END)
                WhipStrikes.tick(event.getServer());
        });
        ForgeInit.listen(MinecraftForge.EVENT_BUS, ServerStoppedEvent.class, event -> WhipStrikes.clear());
        ForgeInit.listen(MinecraftForge.EVENT_BUS, PlayerEvent.PlayerLoggedInEvent.class, event -> Prisons.onJoin((ServerPlayer) event.getEntity()));

        if (ObsidiaPlatform.INSTANCE.isDevelopmentEnvironment()) {
            ForgeInit.listen(MinecraftForge.EVENT_BUS, RegisterCommandsEvent.class, event -> TortureTestCommand.register(event.getDispatcher()));
            ForgeInit.listen(MinecraftForge.EVENT_BUS, TickEvent.ServerTickEvent.class, event -> {
                if (event.phase == TickEvent.Phase.END)
                    PrisonAutopilot.tick(event.getServer());
            });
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
     * Refuses to let a confined player break blocks, on the client only: this event does not tell the start from giving up on a block, which
     * the server has to hear of, so {@code ServerPlayerGameModeMixin} refuses the start there.
     *
     * @param event the click on the block
     */
    private static void onAttackBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (event.getLevel().isClientSide()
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
