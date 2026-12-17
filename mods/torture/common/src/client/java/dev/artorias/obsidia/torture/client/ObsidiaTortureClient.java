package dev.artorias.obsidia.torture.client;

import dev.artorias.obsidia.core.client.platform.ObsidiaClientPlatform;
import dev.artorias.obsidia.torture.block.entity.PrisonBlockEntity;
import dev.artorias.obsidia.torture.capture.Lockpicking;
import dev.artorias.obsidia.torture.capture.Prisons;
import dev.artorias.obsidia.torture.capture.Seats;
import dev.artorias.obsidia.torture.client.registry.ModKeyMappings;
import dev.artorias.obsidia.torture.client.render.item.WhipRenderer;
import dev.artorias.obsidia.torture.client.screen.LockNameScreen;
import dev.artorias.obsidia.torture.client.screen.LockpickScreen;
import dev.artorias.obsidia.torture.client.screen.QuestionScreen;
import dev.artorias.obsidia.torture.client.screen.SearchScreen;
import dev.artorias.obsidia.torture.item.KeyItem;
import dev.artorias.obsidia.torture.network.c2s.ImprisonPayload;
import dev.artorias.obsidia.torture.network.c2s.SeatPrisonerPayload;
import dev.artorias.obsidia.torture.network.s2c.PrisonHardnessPayload;
import dev.artorias.obsidia.torture.network.s2c.LockpickResultPayload;
import dev.artorias.obsidia.torture.registry.ModMenus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

/**
 * Common client initializer of Obsidia Torture: lets the key open the screen for the name of a lock. The loader part
 * of the mod calls it and registers the block entity renderers through the loader.
 */
public final class ObsidiaTortureClient {
    /**
     * Prevents instantiation; the class only holds the client initialization of the mod.
     */
    private ObsidiaTortureClient() {
    }

    /**
     * Gives the key what opens {@link LockNameScreen}, the prison blocks and the vehicles what opens {@link QuestionScreen} and lockpicking
     * what opens {@link LockpickScreen} and passes it the server's answers, receives the break hardness of the prison blocks from a remote server, gives them what plays their sounds later and
     * gives the search menus their screen ({@link SearchScreen}), registers the key mappings and loads the motion of the whip.
     * Called once by the loader part of the mod.
     */
    public static void init() {
        KeyItem.setLockNameScreen(payload -> Minecraft.getInstance().setScreen(new LockNameScreen(payload)));
        Prisons.setShacklesQuestion(ObsidiaTortureClient::askShackles);
        Seats.setSeatQuestion(ObsidiaTortureClient::askSeat);
        Lockpicking.setScreen(() -> Minecraft.getInstance().setScreen(new LockpickScreen()));
        ObsidiaClientPlatform.INSTANCE.registerClientReceiver(LockpickResultPayload.TYPE, ObsidiaTortureClient::receiveLockpickResult);
        ObsidiaClientPlatform.INSTANCE.registerClientReceiver(PrisonHardnessPayload.TYPE, ObsidiaTortureClient::receiveHardness);
        ObsidiaClientPlatform.INSTANCE.registerMenuScreen(ModMenus.SEARCH_PLAYER, SearchScreen::new);
        ObsidiaClientPlatform.INSTANCE.registerMenuScreen(ModMenus.SEARCH_MOB, SearchScreen::new);
        ObsidiaClientPlatform.INSTANCE.registerMenuScreen(ModMenus.SEARCH_VILLAGER, SearchScreen::new);
        PrisonBlockEntity.setDelayedSound(ObsidiaTortureClient::playDelayed);
        ModKeyMappings.init();
        WhipRenderer.init();
    }

    /**
     * Asks whether to take the shackles off before the prisoner goes into a prison block; either answer goes to the server, which checks everything
     * again.
     *
     * @param pos position of the clicked block
     */
    private static void askShackles(BlockPos pos) {
        Minecraft.getInstance().setScreen(new QuestionScreen(Component.translatable("screen.obsidia_torture.remove_shackles"),
                removeShackles -> ObsidiaClientPlatform.INSTANCE.sendToServer(new ImprisonPayload(pos, removeShackles))));
    }

    /**
     * Asks whether to seat the prisoner in a vehicle; only a yes goes to the server, which checks everything again.
     *
     * @param vehicleId entity id of the clicked vehicle
     */
    private static void askSeat(int vehicleId) {
        Minecraft.getInstance().setScreen(new QuestionScreen(Component.translatable("screen.obsidia_torture.seat_prisoner"), yes -> {
            if (yes)
                ObsidiaClientPlatform.INSTANCE.sendToServer(new SeatPrisonerPayload(vehicleId));
        }));
    }

    /**
     * Keeps the break hardness of the prison blocks a remote server uses, so that breaking them looks the same here as there. In
     * single player the client and the server share one config, which the screen may change while playing, so the
     * packet of the own server is ignored.
     *
     * @param payload the received hardnesses
     */
    private static void receiveHardness(PrisonHardnessPayload payload) {
        if (!Minecraft.getInstance().isLocalServer())
            Prisons.setServerHardness(payload);
    }

    /**
     * Plays a sound of a block now or some ticks later.
     *
     * @param pos    position of the block
     * @param sound  the sound
     * @param volume its volume
     * @param pitch  its pitch
     * @param ticks  ticks to wait, 0 for now
     */
    private static void playDelayed(BlockPos pos, SoundEvent sound, float volume, float pitch, int ticks) {
        SoundInstance instance = new SimpleSoundInstance(sound, SoundSource.BLOCKS, volume, pitch, RandomSource.create(), pos);

        if (ticks > 0)
            Minecraft.getInstance().getSoundManager().playDelayed(instance, ticks);
        else
            Minecraft.getInstance().getSoundManager().play(instance);
    }

    /**
     * Passes the server's answer to the open lockpicking screen; an answer arriving after it closed is dropped.
     *
     * @param payload the answer
     */
    private static void receiveLockpickResult(LockpickResultPayload payload) {
        if (Minecraft.getInstance().screen instanceof LockpickScreen screen)
            screen.onResult(payload);
    }
}
