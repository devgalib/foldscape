# Contributing

Bug reports, scenes and code are all welcome.

## Before you open a pull request

```bash
./gradlew spotlessApply test :app:assembleDebug
```

- Keep one topic per pull request and say why the change is needed.
- For anything visible, attach a picture from `tools/snapshot.sh`, by day and at night.
- For the engine, include a `FrameMeter` reading from before and after. A frame must not allocate.
- Comments explain why. The code says what.

## Artwork

Contribute only work you made yourself and can license under Apache 2.0. Do not trace other apps or stock images.
[docs/THEMES.md](docs/THEMES.md) describes the style.

## Reporting a problem

Tell us the phone, the Android version, the scene and what you expected. For a drawing fault, add a screenshot and the
output of `adb logcat -s RenderLoop AndroidRuntime`.
