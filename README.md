# Hotkeys

Configurable command shortcuts for a Hytale server (release channel).

**License:** GPL-3.0-or-later  
**Plugin id:** `xyz.hytools:Hotkeys`  
**Version:** `0.1.0`

An operator sets default shortcuts in a GUI. Each player can change the command, turn a shortcut off, or add personal shortcuts. Running one executes that command as the player, so the command's own permission still applies.

Set Key to a hotbar number from 1 to 8. Press Walk, then that number right away, to run it. Walk is Alt unless the player remapped it in Controls. The number only counts during the window after Walk is pressed. The server default is 700 ms (`ChordMillis` in `config.json`, also edited on the admin page). A player can override it on their page; a blank value uses the server default. Allowed values are 200–2000 ms. If that slot is already selected, the selection moves to slot 9 for that window so the press can register, then moves back when the window ends. After that the number changes slots normally until Walk is pressed again. Slot 9 cannot be a shortcut. Ground only. Leave Key empty to keep the shortcut as a command only. The server cannot register any other key.

## Commands

| Command | Who | What |
|---|---|---|
| `/hotkeys` | Everyone | Open your shortcuts |
| `/hotkeys run <id>` | Everyone | Run one shortcut |
| `/hk <id>` | Everyone | Same as run |
| `/hotkeys admin` | `hotkeys.admin` | Edit the server defaults |

`/shortcuts` is an alias of `/hotkeys`.

## Build

Requires Java 25 and the release `HytaleServer.jar` installed into the local Maven repo:

```bash
./scripts/install-server-api.sh /path/to/HytaleServer.jar
./mvnw -q test package
```

Output: `target/hotkeys-0.1.0.jar`. Copy it to the server `mods/` folder.

## Data directory

After first start, files land in the plugin data folder (existing files are not overwritten):

```text
mods/xyz.hytools_Hotkeys/
  config.json
  shortcuts.json
  languages/en-US.json
  players/<uuid>.json
```

`shortcuts.json` is the shared list. A player file stores overrides and personal shortcuts. Commands are stored without a leading slash. A shortcut cannot call `hotkeys` or `hk`. `Slot` is `0` for no key, or `1`–`8`. Slot 9 is reserved. Two shortcuts in the same list cannot share a slot. Each list holds at most 32 entries. Missing `Slot` on an older file means no key.

A file that cannot be parsed is left on disk, and saves for that file are refused until it is fixed and the plugin is reloaded.

## Docs

- `MOD_SPEC.md` — scope and acceptance criteria
- `CONTRIBUTING.md` — how to contribute under GPL
- `CHANGELOG.md` — release notes
