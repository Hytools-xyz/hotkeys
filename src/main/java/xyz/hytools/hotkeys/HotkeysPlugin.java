package xyz.hytools.hotkeys;

import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.plugin.JavaPluginInit;
import com.hypixel.hytale.server.core.util.Config;
import xyz.hytools.hotkeys.command.HkCommand;
import xyz.hytools.hotkeys.command.HotkeysCommand;
import xyz.hytools.hotkeys.config.HotkeysConfig;
import xyz.hytools.hotkeys.i18n.Messages;
import xyz.hytools.hotkeys.input.WalkHotbarSystem;
import xyz.hytools.hotkeys.shortcut.ShortcutStore;

import javax.annotation.Nonnull;
import java.util.UUID;
import java.util.logging.Level;

/**
 * Command shortcuts with server defaults and per-player overrides.
 */
public final class HotkeysPlugin extends JavaPlugin {

    public static final String ADMIN_PERMISSION = "hotkeys.admin";

    private static HotkeysPlugin instance;

    private final Config<HotkeysConfig> config = withConfig(HotkeysConfig.CODEC);
    private Messages messages;
    private ShortcutStore shortcuts;
    private WalkHotbarSystem walkHotbar;

    public HotkeysPlugin(@Nonnull final JavaPluginInit init) {
        super(init);
        instance = this;
    }

    @Nonnull
    public static HotkeysPlugin get() {
        if (instance == null) {
            throw new IllegalStateException("HotkeysPlugin is not loaded");
        }
        return instance;
    }

    @Override
    protected void setup() {
        messages = new Messages(this);
        shortcuts = new ShortcutStore(this);
        getCommandRegistry().registerCommand(new HotkeysCommand(this));
        getCommandRegistry().registerCommand(new HkCommand(this));
        walkHotbar = new WalkHotbarSystem(this);
        walkHotbar.register();
        getEntityStoreRegistry().registerSystem(walkHotbar);
        getEntityStoreRegistry().registerSystem(new WalkHotbarSystem.SlotProbe(this));
        getLogger().at(Level.INFO).log("Hotkeys setup complete (debug=%s)", Boolean.valueOf(config().isDebug()));
    }

    @Override
    protected void shutdown() {
        if (walkHotbar != null) {
            walkHotbar.unregister();
        }
    }

    @Override
    protected void start() {
        messages.reload();
        shortcuts.load();
    }

    @Nonnull
    public HotkeysConfig config() {
        return config.get();
    }

    @Nonnull
    public Messages messages() {
        return messages;
    }

    @Nonnull
    public ShortcutStore shortcuts() {
        return shortcuts;
    }

    public int chordMillis(@Nonnull final UUID playerId) {
        final Integer override = shortcuts.chordOverride(playerId);
        return override == null ? config().chordMillis() : override.intValue();
    }

    public void saveChordMillis(final int millis) {
        config().setChordMillis(millis);
        config.save().join();
    }

    public void debug(@Nonnull final String message, @Nonnull final Object... args) {
        if (!config().isDebug()) {
            return;
        }
        final String text = "[debug] " + message;
        switch (args.length) {
            case 0 -> getLogger().at(Level.INFO).log(text);
            case 1 -> getLogger().at(Level.INFO).log(text, args[0]);
            case 2 -> getLogger().at(Level.INFO).log(text, args[0], args[1]);
            default -> getLogger().at(Level.INFO).log(String.format(text, args));
        }
    }
}
