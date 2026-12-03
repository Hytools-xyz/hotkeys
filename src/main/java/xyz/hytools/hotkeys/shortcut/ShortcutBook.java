package xyz.hytools.hotkeys.shortcut;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Applies player overrides to the server list. Pure data, no file access.
 */
public final class ShortcutBook {

    private ShortcutBook() {
    }

    @Nonnull
    public static List<ResolvedShortcut> resolve(
        @Nonnull final List<Shortcut> server,
        @Nonnull final PlayerShortcuts player
    ) {
        final List<ResolvedShortcut> resolved = new ArrayList<>();
        final Set<String> serverIds = new HashSet<>();
        for (Shortcut shortcut : server) {
            serverIds.add(shortcut.id());
            final OverrideSetting override = player.overrides().get(shortcut.id());
            if (override == null) {
                resolved.add(new ResolvedShortcut(
                    shortcut.id(), shortcut.label(), shortcut.command(), shortcut.enabled(), shortcut.slot(),
                    ShortcutSource.SERVER, false));
            } else {
                resolved.add(new ResolvedShortcut(
                    shortcut.id(), shortcut.label(), override.command(), override.enabled(), override.slot(),
                    ShortcutSource.SERVER, true));
            }
        }
        for (Shortcut personal : player.personal()) {
            if (serverIds.contains(personal.id())) {
                continue;
            }
            resolved.add(new ResolvedShortcut(
                personal.id(), personal.label(), personal.command(), personal.enabled(), personal.slot(),
                ShortcutSource.PERSONAL, false));
        }
        return List.copyOf(resolved);
    }

    @Nullable
    public static ResolvedShortcut find(@Nonnull final List<ResolvedShortcut> resolved, @Nonnull final String id) {
        for (ResolvedShortcut shortcut : resolved) {
            if (shortcut.id().equals(id)) {
                return shortcut;
            }
        }
        return null;
    }

    /**
     * The first enabled shortcut bound to {@code slot} ({@code 1}–{@code 8}).
     */
    @Nullable
    public static ResolvedShortcut enabledForSlot(@Nonnull final List<ResolvedShortcut> resolved, final int slot) {
        if (slot < 1 || slot > 8) {
            return null;
        }
        for (ResolvedShortcut shortcut : resolved) {
            if (shortcut.enabled() && shortcut.slot() == slot) {
                return shortcut;
            }
        }
        return null;
    }

    public static boolean slotTaken(@Nonnull final List<ResolvedShortcut> resolved, @Nonnull final String id, final int slot) {
        if (slot == 0) {
            return false;
        }
        for (ResolvedShortcut shortcut : resolved) {
            if (shortcut.slot() == slot && !shortcut.id().equals(id)) {
                return true;
            }
        }
        return false;
    }
}
