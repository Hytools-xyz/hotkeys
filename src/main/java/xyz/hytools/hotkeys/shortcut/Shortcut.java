package xyz.hytools.hotkeys.shortcut;

import javax.annotation.Nonnull;

/**
 * One stored shortcut. {@code command} has no leading slash.
 * {@code slot} is {@code 0} when the shortcut has no Walk+hotbar key, or {@code 1}–{@code 9}.
 */
public record Shortcut(
    @Nonnull String id,
    @Nonnull String label,
    @Nonnull String command,
    boolean enabled,
    int slot
) {
}
