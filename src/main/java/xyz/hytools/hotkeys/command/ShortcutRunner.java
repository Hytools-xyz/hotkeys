package xyz.hytools.hotkeys.command;

import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandManager;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import xyz.hytools.hotkeys.HotkeysPlugin;
import xyz.hytools.hotkeys.i18n.Messages;
import xyz.hytools.hotkeys.shortcut.ResolvedShortcut;
import xyz.hytools.hotkeys.shortcut.ShortcutRules;

import javax.annotation.Nonnull;
import java.util.List;

/**
 * Resolves a shortcut id for a player and runs the stored command as that player.
 */
public final class ShortcutRunner {

    private ShortcutRunner() {
    }

    public static void run(@Nonnull final HotkeysPlugin plugin, @Nonnull final PlayerRef playerRef, @Nonnull final String rawId) {
        final Messages messages = plugin.messages();
        final String id = ShortcutRules.normalizeId(rawId);
        if (id == null) {
            playerRef.sendMessage(Message.raw(messages.text("command.unknown", "id", rawId.trim())));
            return;
        }
        final List<ResolvedShortcut> resolved = plugin.shortcuts().resolve(playerRef.getUuid());
        ResolvedShortcut match = null;
        for (ResolvedShortcut shortcut : resolved) {
            if (shortcut.id().equals(id)) {
                match = shortcut;
                break;
            }
        }
        if (match == null) {
            playerRef.sendMessage(Message.raw(messages.text("command.unknown", "id", id)));
            return;
        }
        if (!match.enabled()) {
            playerRef.sendMessage(Message.raw(messages.text("command.disabled", "id", id)));
            return;
        }
        playerRef.sendMessage(Message.raw(messages.text("command.ran", "id", id)));
        CommandManager.get().handleCommand(playerRef, match.command());
    }
}
