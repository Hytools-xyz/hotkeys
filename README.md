# Hotkeys

Configurable command shortcuts for a Hytale server (release channel).

**License:** GPL-3.0-or-later  
**Plugin id:** `xyz.hytools:Hotkeys`  
**Version:** `0.1.0`

An operator sets default shortcuts in a GUI. Each player can change the command, turn a shortcut off, or add personal shortcuts. Running one executes that command as the player, so the command's own permission still applies.

This version does not bind physical keys. The release client keeps keybinds in local settings, and the server has no packet for an arbitrary key press during play.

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

`shortcuts.json` is the shared list. A player file stores overrides and personal shortcuts. Commands are stored without a leading slash. A shortcut cannot call `hotkeys` or `hk`. Each list holds at most 32 entries.

A file that cannot be parsed is left on disk, and saves for that file are refused until it is fixed and the plugin is reloaded.

## Docs

- `MOD_SPEC.md` — scope and acceptance criteria
- `CONTRIBUTING.md` — how to contribute under GPL
- `CHANGELOG.md` — release notes
