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
 * Opens the server-default editor. Requires {@code hotkeys.admin}.
 */
public final class HotkeysAdminCommand extends AbstractPlayerCommand {

    private final HotkeysPlugin plugin;

    public HotkeysAdminCommand(@Nonnull final HotkeysPlugin plugin) {
        super("admin", "Edit the default command shortcuts");
        this.plugin = plugin;
        requirePermission(HotkeysPlugin.ADMIN_PERMISSION);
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
        player.getPageManager().openCustomPage(ref, store, new HotkeysPage(playerRef, plugin, true));
    }
}
