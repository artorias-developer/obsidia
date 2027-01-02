package dev.artorias.obsidia.torture.client;

import dev.artorias.obsidia.core.client.api.ActionHints;
import dev.artorias.obsidia.core.client.api.GuideBooks;
import dev.artorias.obsidia.core.client.config.ClientConfig;
import dev.artorias.obsidia.core.client.platform.ObsidiaClientPlatform;
import dev.artorias.obsidia.core.config.ConfigFile;
import dev.artorias.obsidia.torture.ObsidiaTorture;
import dev.artorias.obsidia.torture.block.entity.PrisonBlockEntity;
import dev.artorias.obsidia.torture.capture.Lockpicking;
import dev.artorias.obsidia.torture.capture.Prisons;
import dev.artorias.obsidia.torture.client.registry.ModKeyMappings;
import dev.artorias.obsidia.torture.client.render.item.WhipRenderer;
import dev.artorias.obsidia.torture.client.screen.LockNameScreen;
import dev.artorias.obsidia.torture.client.screen.LockpickScreen;
import dev.artorias.obsidia.torture.client.screen.SearchScreen;
import dev.artorias.obsidia.torture.config.TortureConfig;
import dev.artorias.obsidia.torture.item.KeyItem;
import dev.artorias.obsidia.torture.network.s2c.LockpickResultPayload;
import dev.artorias.obsidia.torture.network.s2c.PrisonHardnessPayload;
import dev.artorias.obsidia.torture.registry.ModItems;
import dev.artorias.obsidia.torture.registry.ModMenus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

/**
 * Common client initializer of Obsidia Torture: lets the key open the screen for the name of a lock. The loader part
 * of the mod calls it and registers the block entity renderers through the loader.
 */
public final class ObsidiaTortureClient {
    /**
     * Client settings of the mod, {@code config/obsidia_torture-client.json}.
     */
    public static final ConfigFile<ClientConfig> CONFIG = ClientConfig.createFile(ObsidiaTorture.MOD_ID);

    /**
     * Prevents instantiation; the class only holds the client initialization of the mod.
     */
    private ObsidiaTortureClient() {
    }

    /**
     * Loads the client settings, gives the key what opens {@link LockNameScreen}, the prison blocks what releases the use key and lockpicking
     * what opens {@link LockpickScreen} and passes it the server's answers, receives the break hardness of the prison blocks from a remote server, gives them what plays their sounds later and
     * gives the search menus their screen ({@link SearchScreen}), registers the key mappings and the hints on the screen ({@link CaptureHints}), the guide book and loads the motion of the whip.
     * Called once by the loader part of the mod.
     */
    public static void init() {
        CONFIG.load();
        KeyItem.setLockNameScreen(payload -> Minecraft.getInstance().setScreen(new LockNameScreen(payload)));
        Prisons.setClickEnder(() -> Minecraft.getInstance().options.keyUse.setDown(false));
        Lockpicking.setScreen(() -> Minecraft.getInstance().setScreen(new LockpickScreen()));
        ObsidiaClientPlatform.INSTANCE.registerClientReceiver(LockpickResultPayload.TYPE, ObsidiaTortureClient::receiveLockpickResult);
        ObsidiaClientPlatform.INSTANCE.registerClientReceiver(PrisonHardnessPayload.TYPE, ObsidiaTortureClient::receiveHardness);
        ObsidiaClientPlatform.INSTANCE.registerMenuScreen(ModMenus.SEARCH_PLAYER, SearchScreen::new);
        ObsidiaClientPlatform.INSTANCE.registerMenuScreen(ModMenus.SEARCH_MOB, SearchScreen::new);
        ObsidiaClientPlatform.INSTANCE.registerMenuScreen(ModMenus.SEARCH_VILLAGER, SearchScreen::new);
        PrisonBlockEntity.setDelayedSound(ObsidiaTortureClient::playDelayed);
        ModKeyMappings.init();
        ActionHints.register(CONFIG, CaptureHints::collect);
        GuideBooks.register(ModItems.GUIDE, TortureConfig.FILE, TortureGuide::create);
        WhipRenderer.init();
    }

    /**
     * Keeps the break hardness of the prison blocks a remote server uses, so that breaking them looks the same here as there. In
     * single player the client and the server share one config, which the screen may change while playing, so the
     * packet of the own server only forgets the hardnesses of a remote server played on before.
     *
     * @param payload the received hardnesses
     */
    private static void receiveHardness(PrisonHardnessPayload payload) {
        if (Minecraft.getInstance().isLocalServer())
            Prisons.clearServerHardness();
        else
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
        Minecraft minecraft = Minecraft.getInstance();

        if (payload.getResult() == LockpickResultPayload.Result.STARTED)
            minecraft.setScreen(new LockpickScreen());
        else if (minecraft.screen instanceof LockpickScreen screen)
            screen.onResult(payload);
    }
}
