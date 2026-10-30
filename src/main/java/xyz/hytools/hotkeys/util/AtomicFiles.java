package xyz.hytools.hotkeys.util;

import javax.annotation.Nonnull;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Writes a file by replacing it, so a crash mid-write does not leave a half file.
 */
public final class AtomicFiles {

    private AtomicFiles() {
    }

    public static void writeString(@Nonnull final Path path, @Nonnull final String contents) throws IOException {
        final Path parent = path.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        final Path temporary = path.resolveSibling(path.getFileName().toString() + ".tmp");
        Files.writeString(temporary, contents);
        try {
            Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException unsupported) {
            Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING);
        }
    }
}
