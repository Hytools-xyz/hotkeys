package xyz.hytools.hotkeys.command;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractPlayerCommand;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import xyz.hytools.hotkeys.HotkeysPlugin;
import xyz.hytools.hotkeys.ui.HotkeysPage;

import javax.annotation.Nonnull;

/**
 * Opens the player shortcut page. {@code /hotkeys run} and {@code /hotkeys admin} are subcommands.
 */
public final class HotkeysCommand extends AbstractPlayerCommand {

    private final HotkeysPlugin plugin;

    public HotkeysCommand(@Nonnull final HotkeysPlugin plugin) {
        super("hotkeys", "Open your command shortcuts");
        this.plugin = plugin;
        requireNoPermission();
        addAliases("shortcuts");
        addSubCommand(new HotkeysRunCommand(plugin));
        addSubCommand(new HotkeysAdminCommand(plugin));
    }

    @Override
    protected void execute(
        @Nonnull final CommandContext context,
        @Nonnull final Store<EntityStore> store,
        @Nonnull final Ref<EntityStore> ref,
        @Nonnull final PlayerRef playerRef,
        @Nonnull final World world
    ) {
        final Player player = store.getComponent(ref, Player.getComponentType());
        if (player == null) {
            return;
        }
        player.getPageManager().openCustomPage(ref, store, new HotkeysPage(playerRef, plugin, false));
    }
}
