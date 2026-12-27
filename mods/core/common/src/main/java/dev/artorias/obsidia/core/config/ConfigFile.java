package dev.artorias.obsidia.core.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import dev.artorias.obsidia.core.ObsidiaCore;
import dev.artorias.obsidia.core.platform.ObsidiaPlatform;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Supplier;

/**
 * Settings of one mod stored as JSON in {@code config/<mod id>.json}, those of its client in
 * {@code config/<mod id>-client.json}. Each mod keeps one instance of each in a constant.
 * <p>
 * The values of the first are read by the logical server, so on a dedicated server its own file decides, and in single player
 * (or a LAN world) the host's file does. The current settings are an immutable snapshot behind a volatile reference:
 * the config screen edits a {@link #copy()} and swaps it in with {@link #apply}, so the server thread never sees a
 * half-edited state. Every change of the current settings raises the {@link #getVersion() version}, so code that applies
 * them to existing objects compares one number instead of reading the settings every tick.
 *
 * @param <T> settings class
 */
public final class ConfigFile<T extends ModConfig> {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private final Path path;
    private final Class<T> type;
    private final Supplier<T> defaults;
    private volatile T current;
    private volatile int version;

    /**
     * Creates the file with default settings in effect; {@link #load()} reads it.
     *
     * @param name     name of the file without its extension, the id of the mod or {@code <mod id>-client}
     * @param type     settings class, read and written by Gson
     * @param defaults creates settings with default values
     */
    public ConfigFile(String name, Class<T> type, Supplier<T> defaults) {
        this.path = ObsidiaPlatform.INSTANCE.getConfigDir().resolve(name + ".json");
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
     * Returns the version of the current settings, raised every time other settings become current. It is written
     * after the settings, so a thread that sees a new version also sees the settings of that version.
     *
     * @return a number that changes whenever the current settings change
     */
    public int getVersion() {
        return this.version;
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
        } catch (IOException | JsonParseException exception) {
            ObsidiaCore.LOGGER.error("Failed to read {}, using default settings until it is fixed", this.path, exception);

            T defaults = this.defaults.get();

            defaults.validate();
            makeCurrent(defaults);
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
        makeCurrent(config);
        save(config);
    }

    /**
     * Makes validated settings current and raises the version after them. Settings are only made current from one
     * thread at a time (the game initializer or the config screen), so the increment needs no lock.
     *
     * @param config validated settings
     */
    private void makeCurrent(T config) {
        this.current = config;
        this.version++;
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
        } catch (IOException exception) {
            ObsidiaCore.LOGGER.error("Failed to write {}", this.path, exception);
        }
    }
}
