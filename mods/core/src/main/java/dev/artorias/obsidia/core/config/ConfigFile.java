package dev.artorias.obsidia.core.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import dev.artorias.obsidia.core.ObsidiaCore;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Supplier;

/**
 * Settings of one mod stored as JSON in {@code config/<mod id>.json}. Each mod keeps one instance in a constant.
 * <p>
 * The values are read by the logical server, so on a dedicated server its own file decides, and in single player
 * (or a LAN world) the host's file does. The current settings are an immutable snapshot behind a volatile reference:
 * the config screen edits a {@link #copy()} and swaps it in with {@link #apply}, so the server thread never sees a
 * half-edited state.
 *
 * @param <T> settings class
 */
public final class ConfigFile<T extends ModConfig> {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private final Path path;
    private final Class<T> type;
    private final Supplier<T> defaults;
    private volatile T current;

    /**
     * Creates the file with default settings in effect; {@link #load()} reads it.
     *
     * @param modId    id of the mod, the name of the file
     * @param type     settings class, read and written by Gson
     * @param defaults creates settings with default values
     */
    public ConfigFile(String modId, Class<T> type, Supplier<T> defaults) {
        this.path = FabricLoader.getInstance().getConfigDir().resolve(modId + ".json");
        this.type = type;
        this.defaults = defaults;
        this.current = defaults.get();
    }

    /**
     * Returns the current settings. The returned object must not be modified; edit a {@link #copy()} instead.
     *
     * @return the current settings
     */
    public T get() {
        return this.current;
    }

    /**
     * Creates settings with default values, e.g. for a reset on the config screen.
     *
     * @return new settings with default values
     */
    public T createDefaults() {
        return this.defaults.get();
    }

    /**
     * Reads the file, bringing invalid values into range, and writes it back so that new settings appear in it with
     * their defaults. A missing or empty file is created with the defaults. A file that cannot be read or parsed leaves
     * the defaults in effect but is not overwritten, so the player can fix the mistake without losing the other
     * settings; it is replaced only when settings are saved from the config screen.
     */
    public void load() {
        if (!Files.exists(this.path)) {
            apply(this.defaults.get());
            return;
        }

        T config;

        try (Reader reader = Files.newBufferedReader(this.path)) {
            config = GSON.fromJson(reader, this.type);
        } catch (IOException | JsonParseException e) {
            ObsidiaCore.LOGGER.error("Failed to read {}, using default settings until it is fixed", this.path, e);

            T defaults = this.defaults.get();

            defaults.validate();
            this.current = defaults;
            return;
        }

        apply(config != null ? config : this.defaults.get());
    }

    /**
     * Validates the settings, makes them current and saves them to the file.
     *
     * @param config new settings; must not be modified afterwards
     */
    public void apply(T config) {
        config.validate();
        this.current = config;
        save(config);
    }

    /**
     * Creates an independent copy of the current settings that can be edited.
     *
     * @return a deep copy of the current settings
     */
    public T copy() {
        return GSON.fromJson(GSON.toJsonTree(this.current), this.type);
    }

    /**
     * Writes the settings to the file; failures are logged, the settings stay in effect.
     *
     * @param config settings to write
     */
    private void save(T config) {
        try {
            Files.createDirectories(this.path.getParent());

            try (Writer writer = Files.newBufferedWriter(this.path)) {
                GSON.toJson(config, writer);
            }
        } catch (IOException e) {
            ObsidiaCore.LOGGER.error("Failed to write {}", this.path, e);
        }
    }
}
