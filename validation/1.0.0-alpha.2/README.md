# Separate Stations addon validation — Fabric 1.21.1

Repeaters and Stations 1.0.0-alpha.2; Foci and Directional remain 0.9.0-rc.1, Foci API 1.

- `build prototypeJar :stations:compileGametestJava` passed for all four modules.
- `python3 tools/verify_prototypes.py` passed, checking Java class versions, byte-identical prototype copies, exclusion of test fixtures, content ownership and dependencies.
- Dedicated-server runs: core only (Stations absent), core with Stations, and all four addons together. See XML reports and `test-summary.json`.
- Content-ownership fixture verifies that legacy station/player/scanner registry entries exist exactly when Stations is installed.
- Alpha.1 compatibility fixture retains registry IDs, SavedData filename, NBT programme/clock/catalyst/card/mast fields, and current playback offset.
- All 31 moved standalone resource files are byte-identical to bundled alpha.1. Shared language files and block tags are split between their owning modules.
- Existing station/scanner tests retain unloaded programme advertisements, first-listener scanner wake-up, mounted hardware, microphone identity, per-speaker directional selection and native router cleanup coverage.

These automated tests do not establish live microphone quality or visual/client playback quality. Both versions remain alpha builds for in-game evaluation. Upgrade an alpha.1 world by replacing the Repeaters JAR and installing Stations before opening the world.
