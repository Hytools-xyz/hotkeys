package xyz.hytools.hotkeys.i18n;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import xyz.hytools.hotkeys.HotkeysPlugin;
import xyz.hytools.hotkeys.util.DefaultFiles;

import javax.annotation.Nonnull;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.logging.Level;

/**
 * English strings from {@code languages/en-US.json}. Missing keys stay visible as the key name.
 */
public final class Messages {

    private final HotkeysPlugin plugin;
    private Map<String, String> english = Map.of();

    public Messages(@Nonnull final HotkeysPlugin plugin) {
        this.plugin = plugin;
    }

    public void reload() {
        DefaultFiles.ensureDefaults(plugin);
        final Path path = plugin.getDataDirectory().resolve("languages").resolve("en-US.json");
        if (!Files.isRegularFile(path)) {
            plugin.getLogger().at(Level.WARNING).log("Missing languages/en-US.json");
            english = Map.of();
            return;
        }
        try {
            english = load(DefaultFiles.readString(path));
        } catch (IOException | RuntimeException e) {
            plugin.getLogger().at(Level.WARNING).withCause(e).log("Failed to read languages/en-US.json");
            english = Map.of();
        }
    }

    @Nonnull
    public String text(@Nonnull final String key) {
        final String value = english.get(key);
        if (value != null) {
            return value;
        }
        final String missing = english.get("error.missing_key");
        if (missing != null) {
            return missing.replace("{key}", key);
        }
        return "[" + key + "]";
    }

    @Nonnull
    public String text(@Nonnull final String key, @Nonnull final String name, @Nonnull final String value) {
        return text(key).replace("{" + name + "}", value);
    }

    @Nonnull
    private static Map<String, String> load(@Nonnull final String json) throws IOException {
        final JsonElement root = JsonParser.parseString(json);
        if (!root.isJsonObject()) {
            throw new IOException("Language file must be a JSON object");
        }
        final JsonObject object = root.getAsJsonObject();
        final Map<String, String> map = new LinkedHashMap<>();
        for (Map.Entry<String, JsonElement> entry : object.entrySet()) {
            if (entry.getValue().isJsonPrimitive()) {
                map.put(entry.getKey(), entry.getValue().getAsString());
            }
        }
        return map;
    }
}
