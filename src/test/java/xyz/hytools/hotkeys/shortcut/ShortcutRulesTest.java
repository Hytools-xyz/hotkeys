package xyz.hytools.hotkeys.shortcut;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShortcutRulesTest {

    @Test
    void acceptsANormalCommandAndStripsTheSlash() {
        final ShortcutRules.CommandText command = ShortcutRules.normalizeCommand("  /home  ");
        assertTrue(command.ok());
        assertEquals("home", command.value());
    }

    @Test
    void rejectsBlankCommandsAndThisModsOwnCommands() {
        assertFalse(ShortcutRules.normalizeCommand("  ").ok());
        assertFalse(ShortcutRules.normalizeCommand("/hotkeys admin").ok());
        assertFalse(ShortcutRules.normalizeCommand("hk home").ok());
        assertFalse(ShortcutRules.normalizeCommand("home\nspawn").ok());
        assertEquals(ShortcutRules.Problem.COMMAND, ShortcutRules.normalizeCommand("x".repeat(257)).problem());
    }

    @Test
    void idsAreLowercaseTokens() {
        assertEquals("home", ShortcutRules.normalizeId(" Home "));
        assertNull(ShortcutRules.normalizeId(""));
        assertNull(ShortcutRules.normalizeId("has space"));
        assertNull(ShortcutRules.normalizeId("-bad"));
    }

    @Test
    void labelsStayOnOneShortLine() {
        assertEquals(ShortcutRules.Problem.NONE, ShortcutRules.checkLabel("Home"));
        assertEquals(ShortcutRules.Problem.NONE, ShortcutRules.checkLabel("  "));
        assertEquals(ShortcutRules.Problem.LABEL, ShortcutRules.checkLabel("a\nb"));
        assertEquals(ShortcutRules.Problem.LABEL, ShortcutRules.checkLabel("x".repeat(49)));
        assertEquals("home", ShortcutRules.labelOrId(" ", "home"));
        assertEquals("Home", ShortcutRules.labelOrId(" Home ", "home"));
    }

    @Test
    void playerOverrideReplacesTheServerCommandAndPersonalEntriesAreAdded() {
        final List<Shortcut> server = List.of(new Shortcut("home", "Home", "home", true));
        final PlayerShortcuts player = new PlayerShortcuts(
            Map.of("home", new OverrideSetting("spawn", false)),
            List.of(new Shortcut("shop", "Shop", "shop", true))
        );

        final List<ResolvedShortcut> resolved = ShortcutBook.resolve(server, player);

        assertEquals(2, resolved.size());
        assertEquals("spawn", resolved.get(0).command());
        assertFalse(resolved.get(0).enabled());
        assertTrue(resolved.get(0).overridden());
        assertEquals(ShortcutSource.SERVER, resolved.get(0).source());
        assertEquals(ShortcutSource.PERSONAL, resolved.get(1).source());
        assertEquals("shop", ShortcutBook.find(resolved, "shop").id());
    }

    @Test
    void aPersonalIdThatCollidesWithTheServerIsHidden() {
        final List<Shortcut> server = List.of(new Shortcut("home", "Home", "home", true));
        final PlayerShortcuts player = new PlayerShortcuts(
            Map.of(),
            List.of(new Shortcut("home", "Mine", "spawn", true))
        );

        final List<ResolvedShortcut> resolved = ShortcutBook.resolve(server, player);

        assertEquals(1, resolved.size());
        assertEquals("home", resolved.get(0).command());
        assertEquals(ShortcutSource.SERVER, resolved.get(0).source());
    }
}
