package xyz.hytools.hotkeys.shortcut;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import xyz.hytools.hotkeys.HotkeysPlugin;
import xyz.hytools.hotkeys.util.AtomicFiles;
import xyz.hytools.hotkeys.util.DefaultFiles;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;

/**
 * Server defaults in {@code shortcuts.json} and one {@code players/<uuid>.json} per player.
 * A file that cannot be parsed is left on disk and further saves for that file are refused.
 */
public final class ShortcutStore {

    public enum Result {
        OK,
        ID,
        LABEL,
        COMMAND,
        DUPLICATE,
        SERVER_EXISTS,
        SLOT,
        SLOT_TAKEN,
        FULL,
        LOCKED,
        CHORD,
        IO
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private final HotkeysPlugin plugin;
    private final Object lock = new Object();
    private List<Shortcut> server = List.of();
    private boolean serverWritable = true;
    private final Map<UUID, PlayerShortcuts> players = new LinkedHashMap<>();
    private final Map<UUID, Boolean> playerWritable = new LinkedHashMap<>();

    public ShortcutStore(@Nonnull final HotkeysPlugin plugin) {
        this.plugin = plugin;
    }

    public void load() {
        DefaultFiles.ensureDefaults(plugin);
        synchronized (lock) {
            players.clear();
            playerWritable.clear();
            final Path path = shortcutsPath();
            if (!Files.isRegularFile(path)) {
                server = List.of();
                serverWritable = true;
                plugin.getLogger().at(Level.WARNING).log("Missing shortcuts.json; starting from an empty list");
                return;
            }
            try {
                server = List.copyOf(readShortcuts(JsonParser.parseString(DefaultFiles.readString(path)).getAsJsonObject()));
                serverWritable = true;
                plugin.debug("Loaded %s server shortcuts", Integer.valueOf(server.size()));
            } catch (RuntimeException | IOException e) {
                server = List.of();
                serverWritable = false;
                plugin.getLogger().at(Level.SEVERE).withCause(e).log("Could not read shortcuts.json; saves are locked");
            }
        }
    }

    @Nonnull
    public List<Shortcut> serverShortcuts() {
        synchronized (lock) {
            return List.copyOf(server);
        }
    }

    @Nonnull
    public List<ResolvedShortcut> resolve(@Nonnull final UUID playerId) {
        synchronized (lock) {
            return ShortcutBook.resolve(server, player(playerId));
        }
    }

    @Nullable
    public ResolvedShortcut enabledForSlot(@Nonnull final UUID playerId, final int slot) {
        synchronized (lock) {
            return ShortcutBook.enabledForSlot(ShortcutBook.resolve(server, player(playerId)), slot);
        }
    }

    @Nonnull
    public Result addServer(
        @Nonnull final String id,
        @Nonnull final String label,
        @Nonnull final String command,
        final int slot
    ) {
        synchronized (lock) {
            if (!serverWritable) {
                return Result.LOCKED;
            }
            if (server.size() >= ShortcutRules.MAX_LIST) {
                return Result.FULL;
            }
            if (indexOf(server, id) >= 0) {
                return Result.DUPLICATE;
            }
            final List<Shortcut> next = new ArrayList<>(server);
            next.add(new Shortcut(id, label, command, true, slot));
            final Result slotResult = uniqueServerSlot(next, id, slot);
            if (slotResult != Result.OK) {
                return slotResult;
            }
            return writeServer(next);
        }
    }

    @Nonnull
    public Result updateServer(
        @Nonnull final String id,
        @Nonnull final String label,
        @Nonnull final String command,
        final boolean enabled,
        final int slot
    ) {
        synchronized (lock) {
            if (!serverWritable) {
                return Result.LOCKED;
            }
            final int index = indexOf(server, id);
            if (index < 0) {
                return Result.ID;
            }
            final List<Shortcut> next = new ArrayList<>(server);
            next.set(index, new Shortcut(id, label, command, enabled, slot));
            final Result slotResult = uniqueServerSlot(next, id, slot);
            if (slotResult != Result.OK) {
                return slotResult;
            }
            return writeServer(next);
        }
    }

    @Nonnull
    public Result deleteServer(@Nonnull final String id) {
        synchronized (lock) {
            if (!serverWritable) {
                return Result.LOCKED;
            }
            final List<Shortcut> next = new ArrayList<>();
            boolean found = false;
            for (Shortcut shortcut : server) {
                if (shortcut.id().equals(id)) {
                    found = true;
                    continue;
                }
                next.add(shortcut);
            }
            if (!found) {
                return Result.ID;
            }
            return writeServer(next);
        }
    }

    @Nonnull
    public Result addPersonal(
        @Nonnull final UUID playerId,
        @Nonnull final String id,
        @Nonnull final String label,
        @Nonnull final String command,
        final int slot
    ) {
        synchronized (lock) {
            if (!isPlayerWritable(playerId)) {
                return Result.LOCKED;
            }
            if (indexOf(server, id) >= 0) {
                return Result.SERVER_EXISTS;
            }
            final PlayerShortcuts current = player(playerId);
            if (indexOf(current.personal(), id) >= 0) {
                return Result.DUPLICATE;
            }
            if (current.personal().size() >= ShortcutRules.MAX_LIST) {
                return Result.FULL;
            }
            final List<Shortcut> personal = new ArrayList<>(current.personal());
            personal.add(new Shortcut(id, label, command, true, slot));
            final PlayerShortcuts next = keepingChord(current, current.overrides(), personal);
            final Result slotResult = uniquePlayerSlot(next, id, slot);
            if (slotResult != Result.OK) {
                return slotResult;
            }
            return writePlayer(playerId, next);
        }
    }

    @Nonnull
    public Result updatePersonal(
        @Nonnull final UUID playerId,
        @Nonnull final String id,
        @Nonnull final String label,
        @Nonnull final String command,
        final boolean enabled,
        final int slot
    ) {
        synchronized (lock) {
            if (!isPlayerWritable(playerId)) {
                return Result.LOCKED;
            }
            final PlayerShortcuts current = player(playerId);
            final int index = indexOf(current.personal(), id);
            if (index < 0) {
                return Result.ID;
            }
            final List<Shortcut> personal = new ArrayList<>(current.personal());
            personal.set(index, new Shortcut(id, label, command, enabled, slot));
            final PlayerShortcuts next = keepingChord(current, current.overrides(), personal);
            final Result slotResult = uniquePlayerSlot(next, id, slot);
            if (slotResult != Result.OK) {
                return slotResult;
            }
            return writePlayer(playerId, next);
        }
    }

    @Nonnull
    public Result deletePersonal(@Nonnull final UUID playerId, @Nonnull final String id) {
        synchronized (lock) {
            if (!isPlayerWritable(playerId)) {
                return Result.LOCKED;
            }
            final PlayerShortcuts current = player(playerId);
            final List<Shortcut> personal = new ArrayList<>();
            boolean found = false;
            for (Shortcut shortcut : current.personal()) {
                if (shortcut.id().equals(id)) {
                    found = true;
                    continue;
                }
                personal.add(shortcut);
            }
            if (!found) {
                return Result.ID;
            }
            return writePlayer(playerId, keepingChord(current, current.overrides(), personal));
        }
    }

    /**
     * Stores a player override. An override that matches the server shortcut is removed.
     */
    @Nonnull
    public Result updateOverride(
        @Nonnull final UUID playerId,
        @Nonnull final String id,
        @Nonnull final String command,
        final boolean enabled,
        final int slot
    ) {
        synchronized (lock) {
            if (!isPlayerWritable(playerId)) {
                return Result.LOCKED;
            }
            final Shortcut serverShortcut = find(server, id);
            if (serverShortcut == null) {
                return Result.ID;
            }
            final PlayerShortcuts current = player(playerId);
            final Map<String, OverrideSetting> overrides = new LinkedHashMap<>(current.overrides());
            if (serverShortcut.command().equals(command)
                && serverShortcut.enabled() == enabled
                && serverShortcut.slot() == slot) {
                overrides.remove(id);
            } else {
                overrides.put(id, new OverrideSetting(command, enabled, slot));
            }
            final PlayerShortcuts next = keepingChord(current, overrides, current.personal());
            final Result slotResult = uniquePlayerSlot(next, id, slot);
            if (slotResult != Result.OK) {
                return slotResult;
            }
            return writePlayer(playerId, next);
        }
    }

    @Nonnull
    public Result resetOverride(@Nonnull final UUID playerId, @Nonnull final String id) {
        synchronized (lock) {
            if (!isPlayerWritable(playerId)) {
                return Result.LOCKED;
            }
            if (find(server, id) == null) {
                return Result.ID;
            }
            final PlayerShortcuts current = player(playerId);
            if (!current.overrides().containsKey(id)) {
                return Result.OK;
            }
            final Map<String, OverrideSetting> overrides = new LinkedHashMap<>(current.overrides());
            overrides.remove(id);
            return writePlayer(playerId, keepingChord(current, overrides, current.personal()));
        }
    }

    @Nonnull
    private Result writeServer(@Nonnull final List<Shortcut> next) {
        try {
            AtomicFiles.writeString(shortcutsPath(), GSON.toJson(serverJson(next)));
            server = List.copyOf(next);
            return Result.OK;
        } catch (IOException e) {
            plugin.getLogger().at(Level.WARNING).withCause(e).log("Failed to save shortcuts.json");
            return Result.IO;
        }
    }

    @Nonnull
    private Result writePlayer(@Nonnull final UUID playerId, @Nonnull final PlayerShortcuts next) {
        try {
            AtomicFiles.writeString(playerPath(playerId), GSON.toJson(playerJson(next)));
            players.put(playerId, copy(next));
            playerWritable.put(playerId, Boolean.TRUE);
            return Result.OK;
        } catch (IOException e) {
            plugin.getLogger().at(Level.WARNING).withCause(e).log("Failed to save shortcuts for %s", playerId);
            return Result.IO;
        }
    }

    private boolean isPlayerWritable(@Nonnull final UUID playerId) {
        player(playerId);
        return playerWritable.getOrDefault(playerId, Boolean.TRUE);
    }

    @Nonnull
    private PlayerShortcuts player(@Nonnull final UUID playerId) {
        final PlayerShortcuts cached = players.get(playerId);
        if (cached != null || playerWritable.containsKey(playerId)) {
            return cached == null ? PlayerShortcuts.empty() : cached;
        }
        final Path path = playerPath(playerId);
        if (!Files.isRegularFile(path)) {
            final PlayerShortcuts empty = PlayerShortcuts.empty();
            players.put(playerId, empty);
            playerWritable.put(playerId, Boolean.TRUE);
            return empty;
        }
        try {
            final PlayerShortcuts loaded = readPlayer(JsonParser.parseString(DefaultFiles.readString(path)).getAsJsonObject());
            players.put(playerId, loaded);
            playerWritable.put(playerId, Boolean.TRUE);
            return loaded;
        } catch (RuntimeException | IOException e) {
            plugin.getLogger().at(Level.SEVERE).withCause(e).log("Could not read shortcuts for %s; saves are locked", playerId);
            final PlayerShortcuts empty = PlayerShortcuts.empty();
            players.put(playerId, empty);
            playerWritable.put(playerId, Boolean.FALSE);
            return empty;
        }
    }

    @Nonnull
    private Path shortcutsPath() {
        return plugin.getDataDirectory().resolve("shortcuts.json");
    }

    @Nonnull
    private Path playerPath(@Nonnull final UUID playerId) {
        return plugin.getDataDirectory().resolve("players").resolve(playerId + ".json");
    }

    @Nonnull
    private static JsonObject serverJson(@Nonnull final List<Shortcut> shortcuts) {
        final JsonObject root = new JsonObject();
        final JsonArray array = new JsonArray();
        for (Shortcut shortcut : shortcuts) {
            array.add(shortcutJson(shortcut));
        }
        root.add("Shortcuts", array);
        return root;
    }

    @Nonnull
    private static JsonObject playerJson(@Nonnull final PlayerShortcuts shortcuts) {
        final JsonObject root = new JsonObject();
        final JsonObject overrides = new JsonObject();
        for (Map.Entry<String, OverrideSetting> entry : shortcuts.overrides().entrySet()) {
            final JsonObject override = new JsonObject();
            override.addProperty("Command", entry.getValue().command());
            override.addProperty("Enabled", entry.getValue().enabled());
            override.addProperty("Slot", entry.getValue().slot());
            overrides.add(entry.getKey(), override);
        }
        root.add("Overrides", overrides);
        final JsonArray personal = new JsonArray();
        for (Shortcut shortcut : shortcuts.personal()) {
            personal.add(shortcutJson(shortcut));
        }
        root.add("Personal", personal);
        if (shortcuts.chordMillis() != null) {
            root.addProperty("ChordMillis", shortcuts.chordMillis());
        }
        return root;
    }

    @Nonnull
    private static JsonObject shortcutJson(@Nonnull final Shortcut shortcut) {
        final JsonObject object = new JsonObject();
        object.addProperty("Id", shortcut.id());
        object.addProperty("Label", shortcut.label());
        object.addProperty("Command", shortcut.command());
        object.addProperty("Enabled", shortcut.enabled());
        object.addProperty("Slot", shortcut.slot());
        return object;
    }

    @Nonnull
    private static List<Shortcut> readShortcuts(@Nonnull final JsonObject root) {
        final JsonArray array = root.getAsJsonArray("Shortcuts");
        if (array == null) {
            throw new IllegalArgumentException("shortcuts.json missing Shortcuts");
        }
        final List<Shortcut> shortcuts = new ArrayList<>();
        for (JsonElement element : array) {
            shortcuts.add(readShortcut(element.getAsJsonObject()));
        }
        return shortcuts;
    }

    @Nonnull
    private static PlayerShortcuts readPlayer(@Nonnull final JsonObject root) {
        final Map<String, OverrideSetting> overrides = new LinkedHashMap<>();
        final JsonObject overrideObject = root.getAsJsonObject("Overrides");
        if (overrideObject != null) {
            for (Map.Entry<String, JsonElement> entry : overrideObject.entrySet()) {
                final String id = ShortcutRules.normalizeId(entry.getKey());
                if (id == null) {
                    continue;
                }
                final JsonObject value = entry.getValue().getAsJsonObject();
                final ShortcutRules.CommandText command = ShortcutRules.normalizeCommand(string(value, "Command"));
                if (!command.ok()) {
                    continue;
                }
                final int slot = readSlot(value);
                if (slot < 0) {
                    continue;
                }
                overrides.put(id, new OverrideSetting(command.value(), bool(value, "Enabled", true), slot));
            }
        }
        final List<Shortcut> personal = new ArrayList<>();
        final JsonArray array = root.getAsJsonArray("Personal");
        if (array != null) {
            for (JsonElement element : array) {
                personal.add(readShortcut(element.getAsJsonObject()));
            }
        }
        return new PlayerShortcuts(overrides, personal, readChord(root));
    }

    @Nullable
    public Integer chordOverride(@Nonnull final UUID playerId) {
        synchronized (lock) {
            return player(playerId).chordMillis();
        }
    }

    @Nonnull
    public Result setChordOverride(@Nonnull final UUID playerId, @Nullable final Integer millis) {
        synchronized (lock) {
            if (!isPlayerWritable(playerId)) {
                return Result.LOCKED;
            }
            final PlayerShortcuts current = player(playerId);
            return writePlayer(playerId, new PlayerShortcuts(current.overrides(), current.personal(), millis));
        }
    }

    @Nullable
    private static Integer readChord(@Nonnull final JsonObject root) {
        final JsonElement element = root.get("ChordMillis");
        if (element == null || element.isJsonNull() || !element.isJsonPrimitive() || !element.getAsJsonPrimitive().isNumber()) {
            return null;
        }
        final int value = element.getAsInt();
        if (value < ShortcutRules.CHORD_MIN_MILLIS || value > ShortcutRules.CHORD_MAX_MILLIS) {
            return null;
        }
        return Integer.valueOf(value);
    }

    @Nonnull
    private static PlayerShortcuts keepingChord(
        @Nonnull final PlayerShortcuts current,
        @Nonnull final Map<String, OverrideSetting> overrides,
        @Nonnull final List<Shortcut> personal
    ) {
        return new PlayerShortcuts(overrides, personal, current.chordMillis());
    }

    @Nonnull
    private static Shortcut readShortcut(@Nonnull final JsonObject object) {
        final String id = ShortcutRules.normalizeId(string(object, "Id"));
        final ShortcutRules.CommandText command = ShortcutRules.normalizeCommand(string(object, "Command"));
        if (id == null || !command.ok()) {
            throw new IllegalArgumentException("Shortcut entry is missing a valid id or command");
        }
        final String rawLabel = string(object, "Label");
        if (ShortcutRules.checkLabel(rawLabel) != ShortcutRules.Problem.NONE) {
            throw new IllegalArgumentException("Shortcut label is invalid: " + id);
        }
        final int slot = readSlot(object);
        if (slot < 0) {
            throw new IllegalArgumentException("Shortcut slot is invalid: " + id);
        }
        return new Shortcut(id, ShortcutRules.labelOrId(rawLabel, id), command.value(), bool(object, "Enabled", true), slot);
    }

    /**
     * @return {@code -1} when the stored slot is outside {@code 0}–{@code 9}
     */
    private static int readSlot(@Nonnull final JsonObject object) {
        final JsonElement element = object.get("Slot");
        if (element == null || element.isJsonNull()) {
            return 0;
        }
        if (!element.isJsonPrimitive() || !element.getAsJsonPrimitive().isNumber()) {
            return -1;
        }
        final int slot = element.getAsInt();
        if (slot < 0 || slot > 9) {
            return -1;
        }
        return slot;
    }

    @Nonnull
    private static Result uniqueServerSlot(@Nonnull final List<Shortcut> shortcuts, @Nonnull final String id, final int slot) {
        if (slot < 0 || slot > 8) {
            return Result.SLOT;
        }
        if (slot == 0) {
            return Result.OK;
        }
        for (Shortcut shortcut : shortcuts) {
            if (shortcut.slot() == slot && !shortcut.id().equals(id)) {
                return Result.SLOT_TAKEN;
            }
        }
        return Result.OK;
    }

    @Nonnull
    private Result uniquePlayerSlot(
        @Nonnull final PlayerShortcuts next,
        @Nonnull final String id,
        final int slot
    ) {
        if (slot < 0 || slot > 8) {
            return Result.SLOT;
        }
        if (ShortcutBook.slotTaken(ShortcutBook.resolve(server, next), id, slot)) {
            return Result.SLOT_TAKEN;
        }
        return Result.OK;
    }

    @Nullable
    private static String string(@Nonnull final JsonObject object, @Nonnull final String key) {
        final JsonElement element = object.get(key);
        if (element == null || element.isJsonNull()) {
            return null;
        }
        return element.getAsString();
    }

    private static boolean bool(@Nonnull final JsonObject object, @Nonnull final String key, final boolean fallback) {
        final JsonElement element = object.get(key);
        if (element == null || element.isJsonNull()) {
            return fallback;
        }
        return element.getAsBoolean();
    }

    @Nonnull
    private static PlayerShortcuts copy(@Nonnull final PlayerShortcuts shortcuts) {
        return new PlayerShortcuts(
            new LinkedHashMap<>(shortcuts.overrides()),
            new ArrayList<>(shortcuts.personal()),
            shortcuts.chordMillis());
    }

    private static int indexOf(@Nonnull final List<Shortcut> shortcuts, @Nonnull final String id) {
        for (int i = 0; i < shortcuts.size(); i++) {
            if (shortcuts.get(i).id().equals(id)) {
                return i;
            }
        }
        return -1;
    }

    @Nullable
    private static Shortcut find(@Nonnull final List<Shortcut> shortcuts, @Nonnull final String id) {
        final int index = indexOf(shortcuts, id);
        return index < 0 ? null : shortcuts.get(index);
    }
}
