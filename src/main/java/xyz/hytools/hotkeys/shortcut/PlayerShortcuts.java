package xyz.hytools.hotkeys.shortcut;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Per-player overrides of server shortcuts, plus shortcuts that exist only for that player.
 * {@code chordMillis} is that player's window, or null to use the server default.
 */
public record PlayerShortcuts(
    @Nonnull Map<String, OverrideSetting> overrides,
    @Nonnull List<Shortcut> personal,
    @Nullable Integer chordMillis
) {
    public PlayerShortcuts(@Nonnull final Map<String, OverrideSetting> overrides, @Nonnull final List<Shortcut> personal) {
        this(overrides, personal, null);
    }

    @Nonnull
    public static PlayerShortcuts empty() {
        return new PlayerShortcuts(new LinkedHashMap<>(), new ArrayList<>(), null);
    }
}
