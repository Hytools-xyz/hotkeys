package xyz.hytools.hotkeys.shortcut;

import javax.annotation.Nonnull;

/**
 * A shortcut after player overrides are applied.
 */
public record ResolvedShortcut(
    @Nonnull String id,
    @Nonnull String label,
    @Nonnull String command,
    boolean enabled,
    @Nonnull ShortcutSource source,
    boolean overridden
) {
}
