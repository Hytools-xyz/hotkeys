package xyz.hytools.hotkeys.shortcut;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Per-player overrides of server shortcuts, plus shortcuts that exist only for that player.
 */
public record PlayerShortcuts(
    @Nonnull Map<String, OverrideSetting> overrides,
    @Nonnull List<Shortcut> personal
) {
    @Nonnull
    public static PlayerShortcuts empty() {
        return new PlayerShortcuts(new LinkedHashMap<>(), new ArrayList<>());
    }
}
