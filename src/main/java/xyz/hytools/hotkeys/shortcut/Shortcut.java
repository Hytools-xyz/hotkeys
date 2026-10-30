package xyz.hytools.hotkeys.shortcut;

import javax.annotation.Nonnull;

/**
 * One stored shortcut. {@code command} has no leading slash.
 */
public record Shortcut(
    @Nonnull String id,
    @Nonnull String label,
    @Nonnull String command,
    boolean enabled
) {
}
