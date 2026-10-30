# Contributing

Thank you for helping improve Hotkeys.

## License

This project is licensed under **GPL-3.0-or-later**. By contributing, you agree that your contributions are licensed under the same terms.

## Prefer upstream PRs

If you modify and distribute Hotkeys (or a derived version), please open a pull request against the original Hytools-xyz repository so improvements can be shared. The GPL also requires that recipients of binaries get corresponding source.

## Development

1. Use Java 25.
2. Install the release `HytaleServer.jar` API with `./scripts/install-server-api.sh`.
3. Run `./mvnw -q test package`.
4. Test on a release-channel dedicated server. Do not commit worlds, credentials, or server jars.

## Scope

Keep shortcut lists in JSON. Prefer native Hytale UI. Physical keybinds are out of scope until the release client exposes them to a server plugin.
