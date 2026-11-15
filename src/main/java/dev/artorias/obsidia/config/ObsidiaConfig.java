package dev.artorias.obsidia.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import dev.artorias.obsidia.Obsidia;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Mod settings stored in {@code config/obsidia.json}, grouped in sections (one per weapon or feature).
 * <p>
 * The values are read by the logical server, so on a dedicated server its own file decides, and in single player
 * (or a LAN world) the host's file does. The current settings are an immutable snapshot behind a volatile reference:
 * the config screen edits a {@link #copy()} and swaps it in with {@link #apply}, so the server thread never sees a
 * half-edited state.
 */
public final class ObsidiaConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve(Obsidia.MOD_ID + ".json");
    private static volatile ObsidiaConfig current = new ObsidiaConfig();

    /**
     * Ballista settings.
     */
    public BallistaConfig ballista = new BallistaConfig();
    /**
     * Cannon settings.
     */
    public CannonConfig cannon = new CannonConfig();

    /**
     * Creates settings with default values. Also used by Gson when reading the file.
     */
    public ObsidiaConfig() {
    }

    /**
     * Returns the current settings. The returned object must not be modified; edit a {@link #copy()} instead.
     *
     * @return the current settings
     */
    public static ObsidiaConfig get() {
        return current;
    }

    /**
     * Reads the file, bringing invalid values into range, and writes it back so that new settings appear in it with
     * their defaults. A missing or unreadable file leaves the defaults in place.
     */
    public static void load() {
        ObsidiaConfig config = null;

        if (Files.exists(PATH)) {
            try (Reader reader = Files.newBufferedReader(PATH)) {
                config = GSON.fromJson(reader, ObsidiaConfig.class);
            } catch (IOException | JsonParseException e) {
                Obsidia.LOGGER.error("Failed to read {}, using default settings", PATH, e);
            }
        }

        if (config == null)
            config = new ObsidiaConfig();

        config.validate();
        current = config;
        save(config);
    }

    /**
     * Validates the settings, makes them current and saves them to the file.
     *
     * @param config new settings; must not be modified afterwards
     */
    public static void apply(ObsidiaConfig config) {
        config.validate();
        current = config;
        save(config);
    }

    /**
     * Creates an independent copy that can be edited.
     *
     * @return a deep copy of these settings
     */
    public ObsidiaConfig copy() {
        return GSON.fromJson(GSON.toJsonTree(this), ObsidiaConfig.class);
    }

    /**
     * Replaces missing sections with defaults and brings every value into its allowed range.
     */
    private void validate() {
        if (this.ballista == null)
            this.ballista = new BallistaConfig();

        this.ballista.validate();

        if (this.cannon == null)
            this.cannon = new CannonConfig();

        this.cannon.validate();
    }

    /**
     * Writes the settings to the file; failures are logged, the settings stay in effect.
     *
     * @param config settings to write
     */
    private static void save(ObsidiaConfig config) {
        try {
            Files.createDirectories(PATH.getParent());

            try (Writer writer = Files.newBufferedWriter(PATH)) {
                GSON.toJson(config, writer);
            }
        } catch (IOException e) {
            Obsidia.LOGGER.error("Failed to write {}", PATH, e);
        }
    }
}
