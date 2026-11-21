package dev.artorias.obsidia.core.model;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.resources.ResourceLocation;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Reads model files (Blockbench exports and hitboxes) straight from the jar of the mod that owns them, so the server
 * reads the same files the client renders, without resource packs or the client resource manager.
 */
public final class ModelResources {
    /**
     * Prevents instantiation; the class only holds static helpers.
     */
    private ModelResources() {
    }

    /**
     * Reads a JSON object from the assets of a mod.
     *
     * @param location namespace (the mod id) and path below {@code assets/<namespace>/}, e.g.
     *                 {@code obsidia_siege:geo/entity/ballista.geo.json}
     * @return the parsed JSON object
     * @throws IllegalStateException when the mod is not loaded, the file is missing or is not a JSON object
     */
    public static JsonObject readAsset(ResourceLocation location) {
        ModContainer mod = FabricLoader.getInstance().getModContainer(location.getNamespace())
                .orElseThrow(() -> new IllegalStateException("Mod " + location.getNamespace() + " of model file " + location + " is not loaded"));
        String path = "assets/" + location.getNamespace() + "/" + location.getPath();
        Path file = mod.findPath(path).orElseThrow(() -> new IllegalStateException("Missing model file " + path));

        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            JsonElement json = JsonParser.parseReader(reader);

            if (!json.isJsonObject())
                throw new IllegalStateException("Model file " + path + " is not a JSON object");

            return json.getAsJsonObject();
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot read model file " + path, exception);
        }
    }
}
