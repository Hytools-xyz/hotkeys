package xyz.hytools.hotkeys.shortcut;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Validation for shortcut ids, labels, and the command string that will be executed.
 */
public final class ShortcutRules {

    public static final int MAX_LIST = 32;
    public static final int MAX_LABEL = 48;
    public static final int MAX_COMMAND = 256;

    private static final Pattern ID = Pattern.compile("[a-z0-9][a-z0-9_-]{0,31}");
    private static final Set<String> BLOCKED = Set.of("hotkeys", "hk");

    private ShortcutRules() {
    }

    public enum Problem {
        NONE,
        ID,
        LABEL,
        COMMAND
    }

    /**
     * @param value the stored command when {@link #problem} is {@link Problem#NONE}
     */
    public record CommandText(@Nullable String value, @Nonnull Problem problem) {
        public boolean ok() {
            return problem == Problem.NONE && value != null;
        }
    }

    @Nullable
    public static String normalizeId(@Nullable final String raw) {
        if (raw == null) {
            return null;
        }
        final String id = raw.trim().toLowerCase(Locale.ROOT);
        if (!ID.matcher(id).matches()) {
            return null;
        }
        return id;
    }

    @Nonnull
    public static Problem checkLabel(@Nullable final String raw) {
        if (raw == null) {
            return Problem.NONE;
        }
        final String label = raw.trim();
        if (label.indexOf('\n') >= 0 || label.indexOf('\r') >= 0 || label.length() > MAX_LABEL) {
            return Problem.LABEL;
        }
        return Problem.NONE;
    }

    /**
     * Blank labels fall back to the id. A non-blank label is trimmed.
     */
    @Nonnull
    public static String labelOrId(@Nullable final String raw, @Nonnull final String id) {
        if (raw == null || raw.isBlank()) {
            return id;
        }
        return raw.trim();
    }

    @Nonnull
    public static CommandText normalizeCommand(@Nullable final String raw) {
        if (raw == null) {
            return new CommandText(null, Problem.COMMAND);
        }
        String command = raw.trim();
        while (command.startsWith("/")) {
            command = command.substring(1).trim();
        }
        if (command.isEmpty()
            || command.length() > MAX_COMMAND
            || command.indexOf('\n') >= 0
            || command.indexOf('\r') >= 0
            || command.indexOf('\0') >= 0) {
            return new CommandText(null, Problem.COMMAND);
        }
        final String first = command.split("\\s+", 2)[0].toLowerCase(Locale.ROOT);
        if (BLOCKED.contains(first)) {
            return new CommandText(null, Problem.COMMAND);
        }
        return new CommandText(command, Problem.NONE);
    }
}
