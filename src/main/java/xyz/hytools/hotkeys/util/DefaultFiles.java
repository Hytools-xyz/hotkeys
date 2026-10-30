package xyz.hytools.hotkeys.util;

import xyz.hytools.hotkeys.HotkeysPlugin;

import javax.annotation.Nonnull;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.logging.Level;
import java.util.stream.Stream;

/**
 * Copies shipped default JSON into the plugin data directory without overwriting edits.
 */
public final class DefaultFiles {

    private DefaultFiles() {
    }

    public static void ensureDefaults(@Nonnull final HotkeysPlugin plugin) {
        final Path dataDir = plugin.getDataDirectory();
        try {
            Files.createDirectories(dataDir);
            copyResourceTree(plugin, "defaults", dataDir);
        } catch (IOException | URISyntaxException e) {
            plugin.getLogger().at(Level.WARNING).withCause(e).log("Failed to seed default data files");
        }
    }

    private static void copyResourceTree(
        @Nonnull final HotkeysPlugin plugin,
        @Nonnull final String resourceRoot,
        @Nonnull final Path targetRoot
    ) throws IOException, URISyntaxException {
        final var url = HotkeysPlugin.class.getClassLoader().getResource(resourceRoot);
        if (url == null) {
            plugin.getLogger().at(Level.WARNING).log("Missing resource root: %s", resourceRoot);
            return;
        }

        final URI uri = url.toURI();
        if ("jar".equals(uri.getScheme())) {
            try (FileSystem fs = FileSystems.newFileSystem(uri, Collections.emptyMap())) {
                copyTree(plugin, fs.getPath("/" + resourceRoot), targetRoot);
            } catch (java.nio.file.FileSystemAlreadyExistsException exists) {
                final FileSystem fs = FileSystems.getFileSystem(uri);
                copyTree(plugin, fs.getPath("/" + resourceRoot), targetRoot);
            }
        } else {
            copyTree(plugin, Path.of(uri), targetRoot);
        }
    }

    private static void copyTree(
        @Nonnull final HotkeysPlugin plugin,
        @Nonnull final Path sourceRoot,
        @Nonnull final Path targetRoot
    ) throws IOException {
        if (!Files.exists(sourceRoot)) {
            return;
        }
        try (Stream<Path> walk = Files.walk(sourceRoot)) {
            walk.filter(Files::isRegularFile).forEach(source -> {
                try {
                    final Path relative = sourceRoot.relativize(source);
                    final Path target = targetRoot.resolve(relative.toString());
                    Files.createDirectories(target.getParent());
                    if (!Files.exists(target)) {
                        Files.copy(source, target);
                        plugin.debug("Seeded default file %s", target);
                    }
                } catch (IOException e) {
                    plugin.getLogger().at(Level.WARNING).withCause(e).log("Failed copying default %s", source);
                }
            });
        }
    }

    @Nonnull
    public static String readString(@Nonnull final Path path) throws IOException {
        return Files.readString(path);
    }

    public static boolean resourceExists(@Nonnull final String absoluteResourcePath) {
        try (InputStream in = HotkeysPlugin.class.getClassLoader().getResourceAsStream(absoluteResourcePath)) {
            return in != null;
        } catch (IOException e) {
            return false;
        }
    }
}
