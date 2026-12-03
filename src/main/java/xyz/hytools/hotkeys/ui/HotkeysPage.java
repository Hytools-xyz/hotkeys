package xyz.hytools.hotkeys.ui;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.protocol.packets.interface_.CustomPageLifetime;
import com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType;
import com.hypixel.hytale.protocol.packets.interface_.Page;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.entity.entities.player.pages.InteractiveCustomUIPage;
import com.hypixel.hytale.server.core.ui.builder.EventData;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.ui.builder.UIEventBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import xyz.hytools.hotkeys.HotkeysPlugin;
import xyz.hytools.hotkeys.command.ShortcutRunner;
import xyz.hytools.hotkeys.i18n.Messages;
import xyz.hytools.hotkeys.shortcut.ResolvedShortcut;
import xyz.hytools.hotkeys.shortcut.Shortcut;
import xyz.hytools.hotkeys.shortcut.ShortcutRules;
import xyz.hytools.hotkeys.shortcut.ShortcutSource;
import xyz.hytools.hotkeys.shortcut.ShortcutStore;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Editor for server defaults or for the current player's shortcuts.
 */
public final class HotkeysPage extends InteractiveCustomUIPage<HotkeysPage.PageData> {

    private static final String PAGE = "Pages/HotkeysPage.ui";
    private static final String ROW = "Pages/HotkeysRow.ui";

    private final HotkeysPlugin plugin;
    private final boolean admin;
    @Nullable
    private String status;

    public HotkeysPage(@Nonnull final PlayerRef playerRef, @Nonnull final HotkeysPlugin plugin, final boolean admin) {
        super(playerRef, CustomPageLifetime.CanDismiss, PageData.CODEC);
        this.plugin = plugin;
        this.admin = admin;
    }

    @Override
    public void build(
        @Nonnull final Ref<EntityStore> ref,
        @Nonnull final UICommandBuilder commands,
        @Nonnull final UIEventBuilder events,
        @Nonnull final Store<EntityStore> store
    ) {
        final Messages messages = plugin.messages();
        commands.append(PAGE);
        commands.set("#CloseButton.Visible", true);
        commands.set("#Heading.Text", messages.text(admin ? "page.admin.title" : "page.player.title"));
        commands.set("#Hint.Text", messages.text(admin ? "page.admin.hint" : "page.player.hint"));
        commands.set("#Columns.Text", messages.text("page.columns"));
        commands.set("#Empty.Text", messages.text("page.empty"));
        commands.set("#Status.Text", status == null ? "" : status);
        commands.set("#NewId.PlaceholderText", messages.text("placeholder.id"));
        commands.set("#NewLabel.PlaceholderText", messages.text("placeholder.label"));
        commands.set("#NewCommand.PlaceholderText", messages.text("placeholder.command"));
        commands.set("#NewSlot.PlaceholderText", messages.text("placeholder.slot"));
        commands.set("#AddButton.Text", messages.text("button.add"));
        commands.set("#WindowLabel.Text", messages.text("window.label"));
        commands.set("#SaveWindow.Text", messages.text("button.save"));
        commands.set("#ChordMillis.PlaceholderText", messages.text(admin ? "window.range" : "window.placeholder"));
        commands.set("#ChordMillis.Value", Integer.toString(shownChordMillis()));

        final List<ResolvedShortcut> rows = rows();
        commands.set("#Empty.Visible", rows.isEmpty());
        commands.clear("#List");
        for (int i = 0; i < rows.size(); i++) {
            final ResolvedShortcut row = rows.get(i);
            final String selector = "#List[" + i + "]";
            commands.append("#List", ROW);
            commands.set(selector + " #Id.Text", row.id());
            commands.set(selector + " #Source.Text", messages.text(
                row.source() == ShortcutSource.SERVER ? "source.server" : "source.yours"));
            final boolean editLabel = admin || row.source() == ShortcutSource.PERSONAL;
            commands.set(selector + " #LabelText.Visible", !editLabel);
            commands.set(selector + " #Label.Visible", editLabel);
            commands.set(selector + " #LabelText.Text", row.label());
            commands.set(selector + " #Label.Value", row.label());
            commands.set(selector + " #Command.Value", row.command());
            commands.set(selector + " #Slot.Value", row.slot() == 0 ? "" : Integer.toString(row.slot()));
            commands.set(selector + " #Enabled.Value", row.enabled());
            commands.set(selector + " #Save.Text", messages.text("button.save"));
            commands.set(selector + " #Run.Text", messages.text("button.run"));
            commands.set(selector + " #Run.Visible", !admin);
            final boolean showRemove = admin || row.source() == ShortcutSource.PERSONAL || row.overridden();
            commands.set(selector + " #Remove.Visible", showRemove);
            commands.set(selector + " #Remove.Text", messages.text(
                admin || row.source() == ShortcutSource.PERSONAL ? "button.delete" : "button.reset"));

            events.addEventBinding(CustomUIEventBindingType.Activating, selector + " #Save",
                new EventData()
                    .append("Action", "Save")
                    .append("Id", row.id())
                    .append("Source", row.source().name())
                    .append("@Label", selector + " #Label.Value")
                    .append("@Command", selector + " #Command.Value")
                    .append("@Slot", selector + " #Slot.Value")
                    .append("@Enabled", selector + " #Enabled.Value"),
                false);
            events.addEventBinding(CustomUIEventBindingType.Activating, selector + " #Run",
                new EventData().append("Action", "Run").append("Id", row.id()), false);
            events.addEventBinding(CustomUIEventBindingType.Activating, selector + " #Remove",
                new EventData()
                    .append("Action", admin || row.source() == ShortcutSource.PERSONAL ? "Delete" : "Reset")
                    .append("Id", row.id())
                    .append("Source", row.source().name()),
                false);
        }

        events.addEventBinding(CustomUIEventBindingType.Activating, "#AddButton",
            new EventData()
                .append("Action", "Add")
                .append("@NewId", "#NewId.Value")
                .append("@NewLabel", "#NewLabel.Value")
                .append("@NewCommand", "#NewCommand.Value")
                .append("@NewSlot", "#NewSlot.Value"),
            false);
        events.addEventBinding(CustomUIEventBindingType.Activating, "#SaveWindow",
            new EventData().append("Action", "Window").append("@ChordMillis", "#ChordMillis.Value"),
            false);
        events.addEventBinding(CustomUIEventBindingType.Activating, "#CloseButton",
            new EventData().append("Action", "Close"), false);
    }

    @Override
    public void handleDataEvent(
        @Nonnull final Ref<EntityStore> ref,
        @Nonnull final Store<EntityStore> store,
        @Nonnull final PageData data
    ) {
        if (data.action == null) {
            return;
        }
        switch (data.action) {
            case "Close" -> close(ref, store);
            case "Run" -> run(ref, store, data.id);
            case "Save" -> save(data);
            case "Delete" -> delete(data);
            case "Reset" -> reset(data);
            case "Add" -> add(data);
            case "Window" -> saveWindow(data);
            default -> {
            }
        }
    }

    private void save(@Nonnull final PageData data) {
        if (!allowed()) {
            showStatus(plugin.messages().text("error.denied"));
            return;
        }
        final String id = ShortcutRules.normalizeId(data.id);
        if (id == null) {
            showStatus(plugin.messages().text("error.id"));
            return;
        }
        final ShortcutRules.CommandText command = ShortcutRules.normalizeCommand(data.command);
        if (!command.ok()) {
            showStatus(plugin.messages().text("error.command"));
            return;
        }
        if (data.enabled == null) {
            showStatus(plugin.messages().text("error.save"));
            return;
        }
        final ShortcutRules.SlotText slot = ShortcutRules.normalizeSlot(data.slot);
        if (!slot.ok()) {
            showStatus(plugin.messages().text("error.slot"));
            return;
        }
        final ShortcutSource source = source(data.source);
        final boolean editLabel = admin || source == ShortcutSource.PERSONAL;
        if (editLabel && ShortcutRules.checkLabel(data.label) != ShortcutRules.Problem.NONE) {
            showStatus(plugin.messages().text("error.label"));
            return;
        }
        final String label = ShortcutRules.labelOrId(data.label, id);
        final ShortcutStore.Result result;
        if (admin) {
            result = plugin.shortcuts().updateServer(id, label, command.value(), data.enabled, slot.value());
        } else if (source == ShortcutSource.PERSONAL) {
            result = plugin.shortcuts().updatePersonal(playerRef.getUuid(), id, label, command.value(), data.enabled, slot.value());
        } else {
            result = plugin.shortcuts().updateOverride(playerRef.getUuid(), id, command.value(), data.enabled, slot.value());
        }
        finish(result, "status.saved", id);
    }

    private void delete(@Nonnull final PageData data) {
        if (!allowed()) {
            showStatus(plugin.messages().text("error.denied"));
            return;
        }
        final String id = ShortcutRules.normalizeId(data.id);
        if (id == null) {
            showStatus(plugin.messages().text("error.id"));
            return;
        }
        final ShortcutStore.Result result = admin
            ? plugin.shortcuts().deleteServer(id)
            : plugin.shortcuts().deletePersonal(playerRef.getUuid(), id);
        finish(result, "status.deleted", id);
    }

    private void reset(@Nonnull final PageData data) {
        final String id = ShortcutRules.normalizeId(data.id);
        if (id == null) {
            showStatus(plugin.messages().text("error.id"));
            return;
        }
        finish(plugin.shortcuts().resetOverride(playerRef.getUuid(), id), "status.reset", id);
    }

    private void add(@Nonnull final PageData data) {
        if (!allowed()) {
            showStatus(plugin.messages().text("error.denied"));
            return;
        }
        final String id = ShortcutRules.normalizeId(data.newId);
        if (id == null) {
            showStatus(plugin.messages().text("error.id"));
            return;
        }
        if (ShortcutRules.checkLabel(data.newLabel) != ShortcutRules.Problem.NONE) {
            showStatus(plugin.messages().text("error.label"));
            return;
        }
        final ShortcutRules.CommandText command = ShortcutRules.normalizeCommand(data.newCommand);
        if (!command.ok()) {
            showStatus(plugin.messages().text("error.command"));
            return;
        }
        final ShortcutRules.SlotText slot = ShortcutRules.normalizeSlot(data.newSlot);
        if (!slot.ok()) {
            showStatus(plugin.messages().text("error.slot"));
            return;
        }
        final String label = ShortcutRules.labelOrId(data.newLabel, id);
        final ShortcutStore.Result result = admin
            ? plugin.shortcuts().addServer(id, label, command.value(), slot.value())
            : plugin.shortcuts().addPersonal(playerRef.getUuid(), id, label, command.value(), slot.value());
        finish(result, "status.added", id);
    }

    private void saveWindow(@Nonnull final PageData data) {
        if (!allowed()) {
            showStatus(plugin.messages().text("error.denied"));
            return;
        }
        final ShortcutRules.ChordText chord = ShortcutRules.normalizeChord(data.chordMillis, !admin);
        if (!chord.ok()) {
            showStatus(plugin.messages().text("error.window"));
            return;
        }
        if (admin) {
            plugin.saveChordMillis(chord.value().intValue());
            status = plugin.messages().text("window.saved", "ms", Integer.toString(chord.value().intValue()));
            rebuild();
            return;
        }
        final ShortcutStore.Result result = plugin.shortcuts().setChordOverride(playerRef.getUuid(), chord.value());
        if (result != ShortcutStore.Result.OK) {
            showStatus(plugin.messages().text(messageKey(result)));
            return;
        }
        if (chord.value() == null) {
            status = plugin.messages().text("window.reset");
        } else {
            status = plugin.messages().text("window.saved", "ms", Integer.toString(chord.value().intValue()));
        }
        rebuild();
    }

    private int shownChordMillis() {
        if (!admin) {
            final Integer override = plugin.shortcuts().chordOverride(playerRef.getUuid());
            if (override != null) {
                return override.intValue();
            }
        }
        return plugin.config().chordMillis();
    }

    private void finish(@Nonnull final ShortcutStore.Result result, @Nonnull final String okKey, @Nonnull final String id) {
        if (result == ShortcutStore.Result.OK) {
            status = plugin.messages().text(okKey, "id", id);
            rebuild();
            return;
        }
        showStatus(plugin.messages().text(messageKey(result), "id", id));
    }

    private void run(
        @Nonnull final Ref<EntityStore> ref,
        @Nonnull final Store<EntityStore> store,
        @Nullable final String id
    ) {
        if (id == null || admin) {
            return;
        }
        close(ref, store);
        ShortcutRunner.run(plugin, playerRef, id);
    }

    private void close(@Nonnull final Ref<EntityStore> ref, @Nonnull final Store<EntityStore> store) {
        final Player player = store.getComponent(ref, Player.getComponentType());
        if (player != null) {
            player.getPageManager().setPage(ref, store, Page.None);
        }
    }

    private void showStatus(@Nonnull final String text) {
        status = text;
        final UICommandBuilder commands = new UICommandBuilder();
        commands.set("#Status.Text", text);
        sendUpdate(commands, false);
    }

    private boolean allowed() {
        return !admin || playerRef.hasPermission(HotkeysPlugin.ADMIN_PERMISSION);
    }

    @Nonnull
    private List<ResolvedShortcut> rows() {
        if (!admin) {
            return plugin.shortcuts().resolve(playerRef.getUuid());
        }
        final List<ResolvedShortcut> rows = new ArrayList<>();
        for (Shortcut shortcut : plugin.shortcuts().serverShortcuts()) {
            rows.add(new ResolvedShortcut(
                shortcut.id(), shortcut.label(), shortcut.command(), shortcut.enabled(), shortcut.slot(),
                ShortcutSource.SERVER, false));
        }
        return rows;
    }

    @Nonnull
    private static ShortcutSource source(@Nullable final String raw) {
        if (ShortcutSource.PERSONAL.name().equals(raw)) {
            return ShortcutSource.PERSONAL;
        }
        return ShortcutSource.SERVER;
    }

    @Nonnull
    private static String messageKey(@Nonnull final ShortcutStore.Result result) {
        return switch (result) {
            case ID -> "error.id";
            case LABEL -> "error.label";
            case COMMAND -> "error.command";
            case DUPLICATE -> "error.duplicate";
            case SERVER_EXISTS -> "error.server_exists";
            case SLOT -> "error.slot";
            case SLOT_TAKEN -> "error.slot_taken";
            case CHORD -> "error.window";
            case FULL -> "error.full";
            case LOCKED -> "error.locked";
            case OK, IO -> "error.save";
        };
    }

    public static final class PageData {
        public static final BuilderCodec<PageData> CODEC = BuilderCodec.builder(PageData.class, PageData::new)
            .append(new KeyedCodec<>("Action", Codec.STRING, false),
                (data, value) -> data.action = value, data -> data.action).add()
            .append(new KeyedCodec<>("Id", Codec.STRING, false),
                (data, value) -> data.id = value, data -> data.id).add()
            .append(new KeyedCodec<>("Source", Codec.STRING, false),
                (data, value) -> data.source = value, data -> data.source).add()
            .append(new KeyedCodec<>("@Label", Codec.STRING, false),
                (data, value) -> data.label = value, data -> data.label).add()
            .append(new KeyedCodec<>("@Command", Codec.STRING, false),
                (data, value) -> data.command = value, data -> data.command).add()
            .append(new KeyedCodec<>("@Slot", Codec.STRING, false),
                (data, value) -> data.slot = value, data -> data.slot).add()
            .append(new KeyedCodec<>("@Enabled", Codec.BOOLEAN, false),
                (data, value) -> data.enabled = value, data -> data.enabled).add()
            .append(new KeyedCodec<>("@NewId", Codec.STRING, false),
                (data, value) -> data.newId = value, data -> data.newId).add()
            .append(new KeyedCodec<>("@NewLabel", Codec.STRING, false),
                (data, value) -> data.newLabel = value, data -> data.newLabel).add()
            .append(new KeyedCodec<>("@NewCommand", Codec.STRING, false),
                (data, value) -> data.newCommand = value, data -> data.newCommand).add()
            .append(new KeyedCodec<>("@NewSlot", Codec.STRING, false),
                (data, value) -> data.newSlot = value, data -> data.newSlot).add()
            .append(new KeyedCodec<>("@ChordMillis", Codec.STRING, false),
                (data, value) -> data.chordMillis = value, data -> data.chordMillis).add()
            .build();

        private String action;
        private String id;
        private String source;
        private String label;
        private String command;
        private String slot;
        private Boolean enabled;
        private String newId;
        private String newLabel;
        private String newCommand;
        private String newSlot;
        private String chordMillis;
    }
}
