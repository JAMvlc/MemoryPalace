# Development log

How AI tools were used to build Memory Palace, newest entry last.

## 2026-12-22: emulator check app

- Goal: find out whether the PICO Spatial SDK (Kotlin) can do what Memory Palace needs.
- Tools: Claude Code (Claude Opus 5.6) with PICO CLI 1.0.1.
- PICO CLI: `project create --sdk-type spatial --template stage` made the starting project (Spatial SDK 6.3.4),
  and `knowledge pull 6.3` gave Claude the SDK docs and API reference to work from.
- Claude replaced the template's empty stage with a hub window and checks for gestures, microphone,
  speech, web view, PDF and network. See `emulator-check/`.
- Status: compiles. Not yet run on the emulator.
