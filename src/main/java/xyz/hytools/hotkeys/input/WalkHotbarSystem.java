package xyz.hytools.hotkeys.input;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.EntityEventSystem;
import com.hypixel.hytale.protocol.InteractionType;
import com.hypixel.hytale.protocol.MovementStates;
import com.hypixel.hytale.protocol.Packet;
import com.hypixel.hytale.protocol.packets.inventory.SetActiveSlot;
import com.hypixel.hytale.protocol.packets.player.ClientMovement;
import com.hypixel.hytale.server.core.entity.movement.MovementStatesComponent;
import com.hypixel.hytale.server.core.event.events.ecs.InventorySetActiveSlotEvent;
import com.hypixel.hytale.server.core.inventory.InventoryComponent;
import com.hypixel.hytale.server.core.inventory.InventoryUtils;
import com.hypixel.hytale.server.core.io.adapter.PacketAdapters;
import com.hypixel.hytale.server.core.io.adapter.PacketFilter;
import com.hypixel.hytale.server.core.io.adapter.PlayerPacketFilter;
import com.hypixel.hytale.server.core.modules.interaction.event.InteractionChainStartEvent;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import xyz.hytools.hotkeys.HotkeysPlugin;
import xyz.hytools.hotkeys.command.ShortcutRunner;
import xyz.hytools.hotkeys.shortcut.ResolvedShortcut;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * Walk (default Alt) plus hotbar 1–8 runs the shortcut bound to that number.
 * The number only counts for a short time after Walk is pressed. If that slot is already
 * selected, the selection moves to slot 9 for that same short time so the press can register,
 * then moves back. After the window the hotbar is left alone until Walk is pressed again.
 * Ground only.
 */
public final class WalkHotbarSystem extends EntityEventSystem<EntityStore, InteractionChainStartEvent> {

    /** Highest bindable hotbar number. Slot 9 is the parking slot. */
    static final int MAX_BIND = 8;

    private static final int PARK_INDEX = 8;
    private static final long REPEAT_NANOS = 400_000_000L;

    private final HotkeysPlugin plugin;
    private final ConcurrentHashMap<UUID, Boolean> walking = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<UUID, Long> armedUntil = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<UUID, Integer> chordId = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<UUID, Integer> parkedOrigin = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Press, Long> lastRun = new ConcurrentHashMap<>();
    private final Set<String> seenChains = ConcurrentHashMap.newKeySet();
    @Nullable
    private PacketFilter movementFilter;

    public WalkHotbarSystem(@Nonnull final HotkeysPlugin plugin) {
        super(InteractionChainStartEvent.class);
        this.plugin = plugin;
    }

    /**
     * Watches movement packets for the moment Walk turns on. Returning false keeps the packet.
     */
    public void register() {
        movementFilter = PacketAdapters.registerInbound((PlayerPacketFilter) (playerRef, packet) -> {
            noteWalk(playerRef, packet);
            return false;
        });
    }

    public void unregister() {
        if (movementFilter == null) {
            return;
        }
        PacketAdapters.deregisterInbound(movementFilter);
        movementFilter = null;
    }

    @Nullable
    @Override
    public Query<EntityStore> getQuery() {
        return PlayerRef.getComponentType();
    }

    @Override
    public void handle(
        final int index,
        @Nonnull final ArchetypeChunk<EntityStore> archetypeChunk,
        @Nonnull final Store<EntityStore> store,
        @Nonnull final CommandBuffer<EntityStore> commandBuffer,
        @Nonnull final InteractionChainStartEvent event
    ) {
        final int chainId = event.getChain().getChainId();
        final int targetSlot = event.getChain().getChainData().targetSlot;
        final boolean hotbarPress = event.getType() == InteractionType.SwapFrom || (targetSlot >= 0 && targetSlot <= 8);
        if (!hotbarPress && !plugin.config().isDebug()) {
            return;
        }
        if (!hotbarPress && !seenChains.add(event.getType().name())) {
            return;
        }
        final MovementStates states = movement(archetypeChunk, index);
        final PlayerRef playerRef = archetypeChunk.getComponent(index, PlayerRef.getComponentType());
        if (plugin.config().isDebug()) {
            trace(plugin, "chain type=%s chainId=%d rawSlot=%d root=%s %s bindings=%s",
                event.getType(),
                Integer.valueOf(chainId),
                Integer.valueOf(targetSlot),
                event.getRootInteractionId(),
                flags(states),
                bindings(plugin, playerRef));
        }
        if (event.getType() != InteractionType.SwapFrom || chainId < 0) {
            return;
        }
        if (targetSlot < 0 || targetSlot > 8) {
            trace(plugin, "skip reason=slot-out-of-range rawSlot=%d", Integer.valueOf(targetSlot));
            return;
        }
        if (playerRef == null) {
            trace(plugin, "skip reason=no-player");
            return;
        }
        final int displaySlot = targetSlot + 1;
        final ResolvedShortcut shortcut = plugin.shortcuts().enabledForSlot(playerRef.getUuid(), displaySlot);
        if (shortcut == null) {
            trace(plugin, "skip reason=no-shortcut displaySlot=%d", Integer.valueOf(displaySlot));
            return;
        }
        if (!onGround(states)) {
            trace(plugin, "skip reason=movement %s", flags(states));
            return;
        }
        final long now = System.nanoTime();
        final Press press = new Press(playerRef.getUuid(), displaySlot);
        final Long previous = lastRun.get(press);
        final boolean recentRun = previous != null && now - previous.longValue() < REPEAT_NANOS;
        if (!isArmed(playerRef.getUuid(), now) && !recentRun) {
            trace(plugin, "skip reason=window displaySlot=%d", Integer.valueOf(displaySlot));
            return;
        }
        event.setCancelled(true);
        if (recentRun) {
            trace(plugin, "skip reason=repeat id=%s displaySlot=%d", shortcut.id(), Integer.valueOf(displaySlot));
            return;
        }
        lastRun.put(press, Long.valueOf(now));
        endChord(playerRef);
        trace(plugin, "run id=%s displaySlot=%d", shortcut.id(), Integer.valueOf(displaySlot));
        ShortcutRunner.run(plugin, playerRef, shortcut.id());
    }

    private void noteWalk(@Nullable final PlayerRef playerRef, @Nonnull final Packet packet) {
        if (playerRef == null || !(packet instanceof ClientMovement movement) || movement.movementStates == null) {
            return;
        }
        final UUID playerId = playerRef.getUuid();
        final boolean walkingNow = movement.movementStates.walking;
        final Boolean was = walking.put(playerId, Boolean.valueOf(walkingNow));
        final boolean wasWalking = was != null && was.booleanValue();
        if (!walkingNow) {
            return;
        }
        if (!wasWalking) {
            final int millis = plugin.chordMillis(playerId);
            armedUntil.put(playerId, Long.valueOf(System.nanoTime() + millis * 1_000_000L));
            final int id = chordId.merge(playerId, Integer.valueOf(1), Integer::sum).intValue();
            trace(plugin, "walk armed ms=%d", Integer.valueOf(millis));
            schedulePark(playerRef, id);
            scheduleEnd(playerRef, id, millis);
        }
    }

    private void endChord(@Nonnull final PlayerRef playerRef) {
        final UUID playerId = playerRef.getUuid();
        armedUntil.remove(playerId);
        chordId.remove(playerId);
        final Integer origin = parkedOrigin.remove(playerId);
        if (origin == null) {
            return;
        }
        runOnWorld(playerRef, () -> restoreOrigin(playerRef, origin.intValue()));
    }

    private void scheduleEnd(@Nonnull final PlayerRef playerRef, final int id, final int millis) {
        runOnWorld(playerRef, () -> {
            final Ref<EntityStore> ref = playerRef.getReference();
            if (ref == null || !ref.isValid()) {
                return;
            }
            ref.getStore().getExternalData().getWorld().scheduleAfter(() -> {
                final Integer current = chordId.get(playerRef.getUuid());
                if (current == null || current.intValue() != id) {
                    return;
                }
                endChord(playerRef);
                trace(plugin, "walk expired");
            }, millis, TimeUnit.MILLISECONDS);
        });
    }

    private void schedulePark(@Nonnull final PlayerRef playerRef, final int id) {
        final UUID playerId = playerRef.getUuid();
        runOnWorld(playerRef, () -> {
            final Integer current = chordId.get(playerId);
            if (current == null || current.intValue() != id || parkedOrigin.containsKey(playerId)) {
                return;
            }
            final Ref<EntityStore> ref = playerRef.getReference();
            if (ref == null || !ref.isValid()) {
                return;
            }
            final Store<EntityStore> store = ref.getStore();
            final MovementStatesComponent movement = store.getComponent(ref, MovementStatesComponent.getComponentType());
            if (!onGround(movement == null ? null : movement.getMovementStates())) {
                trace(plugin, "park skip reason=movement");
                return;
            }
            final InventoryComponent.Hotbar hotbar = store.getComponent(ref, InventoryComponent.Hotbar.getComponentType());
            if (hotbar == null) {
                return;
            }
            final int display = hotbar.getActiveSlot() + 1;
            if (display < 1 || display > MAX_BIND) {
                return;
            }
            if (plugin.shortcuts().enabledForSlot(playerId, display) == null) {
                return;
            }
            parkedOrigin.put(playerId, Integer.valueOf(display));
            final Integer still = chordId.get(playerId);
            if (still == null || still.intValue() != id) {
                parkedOrigin.remove(playerId, Integer.valueOf(display));
                return;
            }
            if (!moveHotbar(playerRef, ref, store, (byte) PARK_INDEX)) {
                parkedOrigin.remove(playerId, Integer.valueOf(display));
                return;
            }
            final Integer after = chordId.get(playerId);
            if (after == null || after.intValue() != id) {
                parkedOrigin.remove(playerId, Integer.valueOf(display));
                restoreOrigin(playerRef, display);
                return;
            }
            trace(plugin, "park %d -> 9", Integer.valueOf(display));
        });
    }

    private void restoreOrigin(@Nonnull final PlayerRef playerRef, final int origin) {
        final Ref<EntityStore> ref = playerRef.getReference();
        if (ref == null || !ref.isValid() || origin < 1 || origin > MAX_BIND) {
            return;
        }
        final Store<EntityStore> store = ref.getStore();
        final InventoryComponent.Hotbar hotbar = store.getComponent(ref, InventoryComponent.Hotbar.getComponentType());
        final int current = hotbar == null ? -1 : hotbar.getActiveSlot() + 1;
        if (moveHotbar(playerRef, ref, store, (byte) (origin - 1))) {
            trace(plugin, "restore %d -> %d", Integer.valueOf(current), Integer.valueOf(origin));
        }
    }

    private static void runOnWorld(@Nonnull final PlayerRef playerRef, @Nonnull final Runnable task) {
        final Ref<EntityStore> ref = playerRef.getReference();
        if (ref == null || !ref.isValid()) {
            return;
        }
        final Store<EntityStore> store = ref.getStore();
        if (store == null) {
            return;
        }
        store.getExternalData().getWorld().execute(task);
    }

    private boolean moveHotbar(
        @Nonnull final PlayerRef playerRef,
        @Nonnull final Ref<EntityStore> ref,
        @Nonnull final Store<EntityStore> store,
        final byte zeroIndex
    ) {
        try {
            InventoryUtils.setActiveSlot(ref, InventoryComponent.HOTBAR_SECTION_ID, zeroIndex, store);
            playerRef.getPacketHandler().writeNoCache(new SetActiveSlot(InventoryComponent.HOTBAR_SECTION_ID, zeroIndex));
            return true;
        } catch (RuntimeException exception) {
            trace(plugin, "hotbar move failed: %s", exception.getClass().getSimpleName());
            return false;
        }
    }

    private boolean isArmed(@Nonnull final UUID playerId, final long now) {
        final Long until = armedUntil.get(playerId);
        return until != null && now <= until.longValue();
    }

    /**
     * Logs hotbar changes that never passed through a cancellable swap chain.
     */
    public static final class SlotProbe extends EntityEventSystem<EntityStore, InventorySetActiveSlotEvent> {

        private final HotkeysPlugin plugin;

        public SlotProbe(@Nonnull final HotkeysPlugin plugin) {
            super(InventorySetActiveSlotEvent.class);
            this.plugin = plugin;
        }

        @Nullable
        @Override
        public Query<EntityStore> getQuery() {
            return PlayerRef.getComponentType();
        }

        @Override
        public void handle(
            final int index,
            @Nonnull final ArchetypeChunk<EntityStore> archetypeChunk,
            @Nonnull final Store<EntityStore> store,
            @Nonnull final CommandBuffer<EntityStore> commandBuffer,
            @Nonnull final InventorySetActiveSlotEvent event
        ) {
            final boolean hotbar = event.getInventorySectionId() == InventoryComponent.HOTBAR_SECTION_ID;
            if (!hotbar || !plugin.config().isDebug()) {
                return;
            }
            trace(plugin, "hotbar-changed %d -> %d %s",
                Integer.valueOf(event.getPreviousSlot()),
                Integer.valueOf(event.getNewSlot()),
                flags(movement(archetypeChunk, index)));
        }
    }

    private static boolean onGround(@Nullable final MovementStates states) {
        return states != null
            && states.onGround
            && !states.flying
            && !states.jumping
            && !states.falling;
    }

    @Nullable
    private static MovementStates movement(@Nonnull final ArchetypeChunk<EntityStore> archetypeChunk, final int index) {
        final MovementStatesComponent component = archetypeChunk.getComponent(index, MovementStatesComponent.getComponentType());
        return component == null ? null : component.getMovementStates();
    }

    @Nonnull
    private static String flags(@Nullable final MovementStates states) {
        if (states == null) {
            return "movement=missing";
        }
        return "walk=" + states.walking
            + " run=" + states.running
            + " sprint=" + states.sprinting
            + " crouch=" + states.crouching
            + " ground=" + states.onGround
            + " fly=" + states.flying
            + " jump=" + states.jumping
            + " fall=" + states.falling
            + " idle=" + states.idle;
    }

    @Nonnull
    private static String bindings(@Nonnull final HotkeysPlugin plugin, @Nullable final PlayerRef playerRef) {
        if (playerRef == null) {
            return "none";
        }
        final List<ResolvedShortcut> resolved = plugin.shortcuts().resolve(playerRef.getUuid());
        final StringBuilder builder = new StringBuilder();
        for (ResolvedShortcut shortcut : resolved) {
            if (shortcut.slot() == 0) {
                continue;
            }
            if (!builder.isEmpty()) {
                builder.append(',');
            }
            builder.append(shortcut.id()).append('=').append(shortcut.slot());
            if (!shortcut.enabled()) {
                builder.append("(off)");
            }
        }
        return builder.isEmpty() ? "none" : builder.toString();
    }

    private static void trace(@Nonnull final HotkeysPlugin plugin, @Nonnull final String message, @Nonnull final Object... args) {
        plugin.debug(message, args);
    }

    private record Press(@Nonnull UUID playerId, int slot) {
    }
}
