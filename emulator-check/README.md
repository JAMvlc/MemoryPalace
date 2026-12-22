# Emulator check

A small PICO Spatial SDK (Kotlin) app that tests the features Memory Palace depends on.
It exists to decide between the Spatial SDK and Unity, and is not the Memory Palace app itself.

| Check | How it runs | Passes when |
| --- | --- | --- |
| `network` | on launch | an HTTPS request to the Claude API gets any answer (401 is expected, no key is sent) |
| `pdf` | on launch | `PdfRenderer` draws a generated page |
| `webview` | on launch | a page loads and runs JavaScript |
| `render-window`, `render-stage` | on launch, or when the stage opens | the 3D cube is created |
| `tap-*`, `drag-*` | pinch or drag the cube | the gesture reaches the cube |
| `mic` | button | the recording is not silent |
| `speech` | button, after `mic` | Android's speech recogniser returns text |

## Requirements

The emulator needs macOS 14 or later on an M1 Pro or newer, or Windows 10/11, with 16 GB of RAM
and about 40 GB of free disk. Intel Macs and Linux are not supported. Building needs JDK 21 and Android SDK 35.

## Run

```bash
npm install -g @picoxr/pico-cli
pico-cli emulator doctor
pico-cli emulator install
pico-cli emulator create
pico-cli emulator start
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb logcat -s MPCHECK
```

Open Palace Check in the emulator. For hand gestures through the webcam, switch the emulator to
eye-hand mode and turn on Settings > Labs > Hand Tracking.
