# UI research

Checked against `hytale-shared-source` branch `release` at `e6285f3a4` and the installed release server jar.

- Custom pages open with `PageManager.openCustomPage` and `InteractiveCustomUIPage`. Event values that start with `@` are filled by the client from a selector such as `#Command.Value`. Same pattern as `WorldEventPanelPage` and `PrefabEditorSaveSettingsPage`.
- Checkbox values use `Codec.BOOLEAN` and `#Enabled.Value`, as in `PrefabEditorSaveSettingsPage`.
- Dynamic rows use `commandBuilder.append("#List", "Pages/HotkeysRow.ui")` and `#List[i]`, as in `SelectOverrideRespawnPointPage`.
- `CustomUIEventBindingType` includes `KeyDown`, and that event is for a focused custom page. It is not a gameplay hotkey. Client keybinds live in `UserData/Settings.json` under `InputActions`. The server packet handler has no packet that registers an input action.
- `CommandManager.handleCommand` runs a command string as a `CommandSender`. `PlayerRef` implements `CommandSender`.
- Serverside Noesis HUD widgets are marked not ready for production in `HudManager`. This page uses a custom `.ui` document.
