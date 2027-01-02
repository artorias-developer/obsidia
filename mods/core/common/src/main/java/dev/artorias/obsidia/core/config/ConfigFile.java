package dev.artorias.obsidia.core.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import dev.artorias.obsidia.core.ObsidiaCore;
import dev.artorias.obsidia.core.platform.ObsidiaPlatform;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.function.Supplier;

/**
 * Settings of one mod stored as JSON in {@code config/<mod id>-server.json}, those of its client in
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
    private static final Gson NETWORK_GSON = new Gson();

    private final Path path;
    @Nullable
    private final Path oldPath;
    private final Class<T> type;
    private final Supplier<T> defaults;
    private volatile T current;
    private volatile int version;
    @Nullable
    private String json;
    private int jsonVersion;

    /**
     * Creates the file with default settings in effect; {@link #load()} reads it.
     *
     * @param modId    id of the mod
     * @param side     who the settings belong to, {@code server} or {@code client}, the end of the file's name
     * @param type     settings class, read and written by Gson
     * @param defaults creates settings with default values
     * @param renamed  whether earlier versions kept these settings in {@code config/<mod id>.json}
     */
    private ConfigFile(String modId, String side, Class<T> type, Supplier<T> defaults, boolean renamed) {
        Path directory = ObsidiaPlatform.INSTANCE.getConfigDir();

        this.path = directory.resolve(modId + "-" + side + ".json");
        this.oldPath = renamed ? directory.resolve(modId + ".json") : null;
        this.type = type;
        this.defaults = defaults;
        this.current = defaults.get();
    }

    /**
     * Creates the file {@code config/<mod id>-server.json} of the settings read by the logical server. Settings saved
     * by versions that named it {@code config/<mod id>.json} are taken over when it is loaded.
     *
     * @param modId    id of the mod
     * @param type     settings class, read and written by Gson
     * @param defaults creates settings with default values
     * @param <T>      settings class
     * @return the file with default settings in effect
     */
    public static <T extends ModConfig> ConfigFile<T> createServer(String modId, Class<T> type, Supplier<T> defaults) {
        return new ConfigFile<>(modId, "server", type, defaults, true);
    }

    /**
     * Creates the file {@code config/<mod id>-client.json} of the settings each player chooses for themselves.
     *
     * @param modId    id of the mod
     * @param type     settings class, read and written by Gson
     * @param defaults creates settings with default values
     * @param <T>      settings class
     * @return the file with default settings in effect
     */
    public static <T extends ModConfig> ConfigFile<T> createClient(String modId, Class<T> type, Supplier<T> defaults) {
        return new ConfigFile<>(modId, "client", type, defaults, false);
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
        takeOverOldFile();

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
     * Renames the file of earlier versions, unless one with the present name exists. When that fails it stays where it
     * is and the failure is logged.
     */
    private void takeOverOldFile() {
        if (this.oldPath == null || Files.exists(this.path) || !Files.exists(this.oldPath))
            return;

        try {
            Files.move(this.oldPath, this.path);
        } catch (IOException exception) {
            ObsidiaCore.LOGGER.error("Failed to rename {} to {}", this.oldPath, this.path, exception);
        }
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
     * Writes the current settings as text, to be sent to a client. The text is kept until the settings change. Called on
     * the server thread only.
     *
     * @return the settings as JSON
     */
    public String toJson() {
        int wanted = this.version;

        if (this.json == null || this.jsonVersion != wanted) {
            this.json = NETWORK_GSON.toJson(this.current);
            this.jsonVersion = wanted;
        }

        return this.json;
    }

    /**
     * Reads settings written by {@link #toJson()} without making them current.
     *
     * @param json the settings as JSON
     * @return the validated settings, those of this game if the text cannot be read
     */
    public T fromJson(String json) {
        try {
            T config = GSON.fromJson(json, this.type);

            if (config != null) {
                config.validate();
                return config;
            }
        } catch (JsonParseException exception) {
            ObsidiaCore.LOGGER.error("Failed to read received settings of {}", this.path.getFileName(), exception);
        }

        return this.current;
    }

    /**
     * Writes the settings to a new file beside the old one and then puts it in its place, so a game that stops while
     * writing leaves the old settings intact; failures are logged, the settings stay in effect.
     *
     * @param config settings to write
     */
    private void save(T config) {
        try {
            Files.createDirectories(this.path.getParent());

            Path written = this.path.resolveSibling(this.path.getFileName() + ".tmp");

            try (Writer writer = Files.newBufferedWriter(written)) {
                GSON.toJson(config, writer);
            }

            Files.move(written, this.path, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException exception) {
            ObsidiaCore.LOGGER.error("Failed to write {}", this.path, exception);
        }
    }
}
