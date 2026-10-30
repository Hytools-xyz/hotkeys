package xyz.hytools.hotkeys.command;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.arguments.system.RequiredArg;
import com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractPlayerCommand;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import xyz.hytools.hotkeys.HotkeysPlugin;

import javax.annotation.Nonnull;

/**
 * Runs one shortcut: {@code /hotkeys run <id>}.
 */
public final class HotkeysRunCommand extends AbstractPlayerCommand {

    private final HotkeysPlugin plugin;
    private final RequiredArg<String> idArg = withRequiredArg("id", "Shortcut id", ArgTypes.STRING);

    public HotkeysRunCommand(@Nonnull final HotkeysPlugin plugin) {
        super("run", "Run one of your shortcuts");
        this.plugin = plugin;
        requireNoPermission();
    }

    @Override
    protected void execute(
        @Nonnull final CommandContext context,
        @Nonnull final Store<EntityStore> store,
        @Nonnull final Ref<EntityStore> ref,
        @Nonnull final PlayerRef playerRef,
        @Nonnull final World world
    ) {
        ShortcutRunner.run(plugin, playerRef, context.get(idArg));
    }
}
