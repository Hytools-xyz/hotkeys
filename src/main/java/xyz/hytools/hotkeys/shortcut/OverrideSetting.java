package xyz.hytools.hotkeys.shortcut;

import javax.annotation.Nonnull;

/**
 * A player's replacement for one server shortcut. The label stays the server label.
 */
public record OverrideSetting(@Nonnull String command, boolean enabled) {
}
