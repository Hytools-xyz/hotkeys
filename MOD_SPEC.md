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

- `/hotkeys` opens the player's page. Server shortcuts are listed with that player's command and on/off flag. Personal shortcuts are listed under them.
- The player can change a server shortcut's command, turn it off, reset it, and add or delete personal shortcuts.
- `/hk <id>` or `/hotkeys run <id>` runs the resolved command. A turned-off or unknown id is told to that player. The command line is not posted into public chat. The target command's own permission still applies, and its own messages are shown.
- `/hotkeys admin` opens the shared list for someone with `hotkeys.admin`. That page edits labels, commands, and the on/off flag, and it can add or delete server entries. It does not show the admin's personal overrides.

## 3. Features

### Required
- [x] Server defaults in `shortcuts.json`, edited in a GUI
- [x] Per-player overrides and personal shortcuts in `players/<uuid>.json`
- [x] Run a shortcut as the player through `CommandManager.handleCommand`
- [x] English strings in `languages/en-US.json`

### Optional / later
- [ ] Physical keys while playing
- [ ] More languages
- [ ] Reload JSON from disk without a plugin reload

## 4. Non-goals

- Binding a physical key during play. Client keybinds are local `InputActions`, and the release server has no packet to register one.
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

Shortcut lists are separate JSON files, not `config.json`.

## 8. Persistence and migrations

- Data to persist: server shortcuts, per-player overrides, personal shortcuts.
- Stable player/world identifiers: `PlayerRef.getUuid()`.
- Save behavior: write a temp file, then move it over the target. Saves are serialized on one lock.
- Migration/backup behavior: none in 0.1.0. A file that fails to parse is not overwritten, and saves for that file are refused.
- Reset/restart semantics: disk edits apply the next time the plugin starts. The GUI writes immediately.

## 9. Compatibility and technical research

- Release server/runtime evidence: `_test-server/Server/HytaleServer.jar` (30 Oct 2026). `CustomUIEventBindingType` has `KeyDown` and no gameplay keybind type.
- Shared-source revision: `hytale-shared-source` branch `release` at `e6285f3a4`.
- Relevant official docs/examples: `CommandManager.handleCommand`, `PlayerRef` implements `CommandSender`, `SelectOverrideRespawnPointPage` dynamic rows, `PrefabEditorSaveSettingsPage` checkbox events, First Steps data-directory seeding.
- Verified API types/methods: `JavaPlugin`, `withConfig`, `AbstractPlayerCommand`, `requireNoPermission`, `requirePermission`, `ArgTypes.STRING`, `InteractiveCustomUIPage`, `UIEventBuilder.addEventBinding`, `CommandManager.handleCommand`.
- Assumptions/unverified details: the page layout has not been opened in the game client yet. `KeyDown` was not used, because no shipped page treats it as a global hotkey.
- Dependencies and reasons: the release server jar is `provided`. Gson comes from that jar. JUnit is test-only.

## 10. Security and performance

- Permission boundaries: everyone can edit their own file and run their resolved shortcuts. Server defaults require `hotkeys.admin`. The page checks that permission again before an admin write.
- Input validation: ids match `[a-z0-9][a-z0-9_-]{0,31}`. Commands are at most 256 characters, one line, no leading slash stored, and the first word cannot be `hotkeys` or `hk`. Labels are at most 48 characters on one line. Each of the server list and a player's personal list stops at 32.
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
| Physical keys vs command shortcuts | Decided | Command shortcuts. Keys are deferred. |
| Players may add personal shortcuts | Decided | Yes, plus overrides of server entries. |
| Identity | Decided | `hotkeys`, `xyz.hytools.hotkeys`, `xyz.hytools:Hotkeys`, GPL-3.0-or-later, private remote only when asked. |
| Chat echo | Decided | The shortcut command is not posted to public chat. The player sees "Ran \<id\>." and the target command's own messages. |

## 14. Verification record

- Build: `./mvnw -q test package` succeeded (Java 25, server API 0.7.2).
- Automated tests: `ShortcutRulesTest` — 6 tests, 0 failures.
- Plugin load: not run
- In-game tests: not run
- Logs: none
- Known limitations: no physical hotkey. Disk edits need a plugin restart. The page has not been opened in the client.
