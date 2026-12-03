# Mod Specification: Hotkeys

- **Repository:** `hotkeys`
- **Status:** Approved
- **Version:** `0.1.0`
- **Target:** Hytale release channel
- **Default language:** English
- **Additional languages:** none
- **Template version:** workspace template README only (no Java skeleton)
- **Owner/organization:** Hytools-xyz

## 1. Purpose

Server operators often want a short way to run a command that players use all the time, and players want to change that command for themselves. Hotkeys stores those shortcuts, edits them in a GUI, and runs the chosen command as the player.

## 2. Player experience

- `/hotkeys` opens the player's page. Server shortcuts are listed with that player's command, key, and on/off flag. Personal shortcuts are listed under them.
- The player can change a server shortcut's command and key, turn it off, reset it, and add or delete personal shortcuts.
- Press Walk, then hotbar 1–8 during the window, to run the shortcut bound to that number. The window defaults to 700 ms. An operator sets it in `config.json` (`ChordMillis`) or on the admin page. A player can override it; blank uses the server default. Values are 200–2000 ms. If that slot is already selected, the selection moves to slot 9 for the window so the press can register, then returns when the window ends. After that it changes slots normally until the next Walk press. Walk is Alt unless the player remapped it in Controls. This only works while standing on the ground. Slot 9 is reserved. An empty key means the shortcut stays command-only.
- `/hk <id>` or `/hotkeys run <id>` runs the resolved command. A turned-off or unknown id is told to that player. The command line is not posted into public chat. The target command's own permission still applies, and its own messages are shown.
- `/hotkeys admin` opens the shared list for someone with `hotkeys.admin`. That page edits labels, commands, and the on/off flag, and it can add or delete server entries. It does not show the admin's personal overrides.

## 3. Features

### Required
- [x] Server defaults in `shortcuts.json`, edited in a GUI
- [x] Per-player overrides and personal shortcuts in `players/<uuid>.json`
- [x] Run a shortcut as the player through `CommandManager.handleCommand`
- [x] English strings in `languages/en-US.json`

### Optional / later
- [x] Walk + hotbar 1–8, cancelling the slot swap. Slot 9 is a brief park when the bound slot is already selected.
- [ ] Arbitrary keys other than Walk + hotbar
- [ ] More languages
- [ ] Reload JSON from disk without a plugin reload

## 4. Non-goals

- Registering an arbitrary client key. The release server has no packet for that. Walk + hotbar is the supported combo because both already arrive as movement state and a hotbar-swap interaction.
- Running a shortcut as the console, or bypassing the target command's permission.
- Letting a shortcut call `hotkeys` or `hk`.

## 5. Commands and permissions

| Command/operation | Intended users | Permission/API evidence | Notes |
|---|---|---|---|
| `/hotkeys` | Player | `requireNoPermission()` on `AbstractPlayerCommand` | Opens the player page. Alias `/shortcuts`. |
| `/hotkeys run <id>` | Player | `requireNoPermission()` | Runs one shortcut. |
| `/hk <id>` | Player | `requireNoPermission()` | Same as run. |
| `/hotkeys admin` | Operator | `requirePermission("hotkeys.admin")` | Edits server defaults. The Admin group has `*`. |

## 6. GUI and localization

- Native UI approach: custom page `Pages/HotkeysPage.ui` plus row document `Pages/HotkeysRow.ui`, opened with `PageManager.openCustomPage`.
- English text/resources: `languages/en-US.json`, copied into the plugin data directory if missing.
- Additional locales: none.
- Language detection and manual override: English only.
- Fallback behavior: a missing key renders as `[key]`.

## 7. Configuration

| Setting | Default | Validation | Notes |
|---|---|---|---|
| `Debug` | `false` | Boolean via `BuilderCodec` | Debug lines must not include shortcut command text |
| `ChordMillis` | `700` | Integer 200–2000 | How long after Walk a hotbar number still counts. Players may override it. |

Shortcut lists are separate JSON files, not `config.json`.

## 8. Persistence and migrations

- Data to persist: server shortcuts, per-player overrides, personal shortcuts.
- Stable player/world identifiers: `PlayerRef.getUuid()`.
- Save behavior: write a temp file, then move it over the target. Saves are serialized on one lock.
- Migration/backup behavior: none in 0.1.0. A file that fails to parse is not overwritten, and saves for that file are refused.
- Reset/restart semantics: disk edits apply the next time the plugin starts. The GUI writes immediately.

## 9. Compatibility and technical research

- Release server/runtime evidence: `_test-server/Server/HytaleServer.jar` (30 Oct 2026). `CustomUIEventBindingType` has `KeyDown` and no gameplay keybind type. `MovementStates.walking` is the Walk input copied from the client movement packet. Hotbar numbers start `InteractionType.SwapFrom` with `InteractionChainData.targetSlot` `0`–`8`. `InteractionChainStartEvent` is cancellable and runs before the slot changes. `SetActiveSlot` on the hotbar section disconnects the player, so it is not the hook.
- Shared-source revision: `hytale-shared-source` branch `release` at `e6285f3a4`.
- Relevant official docs/examples: `CommandManager.handleCommand`, `PlayerRef` implements `CommandSender`, `SelectOverrideRespawnPointPage` dynamic rows, `PrefabEditorSaveSettingsPage` checkbox events, First Steps data-directory seeding. RPG Leveling documents the same Walk + hotbar pattern.
- Verified API types/methods: `JavaPlugin`, `withConfig`, `AbstractPlayerCommand`, `requireNoPermission`, `requirePermission`, `ArgTypes.STRING`, `InteractiveCustomUIPage`, `UIEventBuilder.addEventBinding`, `CommandManager.handleCommand`, `EntityEventSystem`, `InteractionChainStartEvent.setCancelled`, `MovementStatesComponent`.
- Assumptions/unverified details: the combo has not been pressed in game yet. The server cannot read the player's remapped Walk key, so the page says Walk and mentions the Alt default. Other mods that also cancel Walk + a hotbar number will conflict on that number.
- Dependencies and reasons: the release server jar is `provided`. Gson comes from that jar. JUnit is test-only.

## 10. Security and performance

- Permission boundaries: everyone can edit their own file and run their resolved shortcuts. Server defaults require `hotkeys.admin`. The page checks that permission again before an admin write.
- Input validation: ids match `[a-z0-9][a-z0-9_-]{0,31}`. Commands are at most 256 characters, one line, no leading slash stored, and the first word cannot be `hotkeys` or `hk`. Labels are at most 48 characters on one line. A key is empty or 1–8, and two shortcuts in the same list cannot share a key. Slot 9 is reserved. Each of the server list and a player's personal list stops at 32.
- Secret handling: command text is not written at info level.
- Performance considerations: lists are capped. JSON writes are small and locked.
- Failure/recovery behavior: a failed save leaves the previous file and shows a status line. An unreadable file stays on disk.

## 11. Acceptance criteria

- [ ] `/hotkeys` opens a page, and an admin can add a shortcut that is still there after a restart.
- [ ] A player can change that shortcut's command, turn it off, reset it, and add a personal shortcut that the next player does not see.
- [ ] `/hk <id>` runs the resolved command as that player. A disabled id does not run. A shortcut cannot call `/hotkeys` or `/hk`.
- [ ] A player without `hotkeys.admin` cannot open the admin page.
- [ ] Invalid ids and commands show a status or chat line and do not write the file.
- [ ] Missing English keys fall back to the key name.
- [ ] `./mvnw test package` passes.
- [ ] Server load and in-game behavior are recorded only after they are actually tried.

## 12. Implementation plan

1. Spec and scaffold under `mods/hotkeys`.
2. Rules, JSON store, commands, and the editor page.
3. Unit tests for rules and override resolution.
4. Maven test and package.
5. In-game check when the server is restarted on purpose.

## 13. Open questions and decisions

| Question/decision | Status | Resolution |
|---|---|---|
| Physical keys vs command shortcuts | Decided | Walk + hotbar 1–8 runs a shortcut and cancels the swap, only within about a third of a second after Walk is pressed. If that slot is already selected, the selection parks on slot 9 for that moment and then returns. Later presses while Walk is still held change slots normally. Slot 9 is not bindable. Other keys stay command-only. |
| Players may add personal shortcuts | Decided | Yes, plus overrides of server entries. |
| Identity | Decided | `hotkeys`, `xyz.hytools.hotkeys`, `xyz.hytools:Hotkeys`, GPL-3.0-or-later, private remote only when asked. |
| Chat echo | Decided | The shortcut command is not posted to public chat. The player sees "Ran \<id\>." and the target command's own messages. |

## 14. Verification record

- Build: `./mvnw -q test package` succeeded (Java 25, server API 0.7.2).
- Automated tests: `ShortcutRulesTest` — 8 tests, 0 failures.
- Plugin load: run `20261030T155041Z-42494` logged `Hotkeys setup complete` and `Enabled plugin xyz.hytools:Hotkeys`. Session restored. Server booted in about 9.2s. No Hotkeys error.
- In-game tests: the editor page was confirmed earlier. Walk + hotbar has not been pressed in game yet.
- Logs: `_test-server/.hytools/run-logs/run-20261030T155041Z-42494.log`
- Known limitations: only Walk + hotbar 1–8, and only on the ground. Slot 9 is the brief park and cannot be a shortcut. The page cannot show the player's remapped Walk key. Disk edits need a plugin restart.
