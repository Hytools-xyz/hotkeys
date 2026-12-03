# Changelog

## 0.1.0

- Command shortcuts with an in-game editor for server defaults and per-player overrides
- Server list in `shortcuts.json`, player overrides in `players/<uuid>.json`
- `/hotkeys`, `/hotkeys run <id>`, `/hk <id>`, and `/hotkeys admin`
- English strings in `languages/en-US.json`
- The page close button is shown from code. `@CloseButton` in a document is the button template, so `= true` does not parse.
- Walk (default Alt) plus hotbar 1–8 runs the shortcut bound to that number and cancels the hotbar swap during a configurable window after Walk is pressed. The default is 700 ms. Operators set `ChordMillis` in `config.json` or on the admin page. Players can override it; blank uses the server default. If that slot is already selected, the selection moves to slot 9 for the window and returns when the window ends. After the window the number changes slots normally until the next Walk press. Slot 9 is reserved. Empty key means command-only. Ground only.
