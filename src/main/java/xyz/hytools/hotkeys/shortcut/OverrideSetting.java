package xyz.hytools.hotkeys.shortcut;

import javax.annotation.Nonnull;

/**
 * A player's replacement for one server shortcut. The label stays the server label.
 * {@code slot} is {@code 0} when the shortcut has no Walk+hotbar key, or {@code 1}–{@code 9}.
 */
public record OverrideSetting(@Nonnull String command, boolean enabled, int slot) {
}
