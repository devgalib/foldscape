# Foldscape

[![CI](https://github.com/devgalib/foldscape/actions/workflows/ci.yml/badge.svg)](https://github.com/devgalib/foldscape/actions/workflows/ci.yml)
[![Licence: Apache 2.0](https://img.shields.io/badge/licence-Apache%202.0-blue)](LICENSE)

A living landscape cut from paper, for your Android home screen.

![Lauterbrunnen in summer, Chureito in snow, Oia at night, the Taj Mahal at dawn, Willow Valley in the monsoon and The Invitation](docs/images/scenes.webp)

Hills, water, trees and people are layered sheets of paper with real shadows between them. The sky follows
the sun and the moon where you are, the weather can follow the forecast, and everything that moves can be
adjusted on its own.

- **Landscapes**: Willow Valley, Lantern Bay and Ember Canyon.
- **Places**: Lauterbrunnen in Switzerland, the Chureito pagoda in Japan, Oia on Santorini and the Taj Mahal in India. Each
  is drawn after the real place, in its own colours, and can show the weather there right now.
- **Stories**: The Invitation, a hand-drawn dance for two on a terrace above an old Gulf town, traced drawing by drawing and
  played at the rhythm it was animated in. It goes on for as long as you look. Clothes and scenery take any colour.
- **Special days**: lanterns and crescents hang from the top of the screen for both Eids, and fireworks light up New Year's
  night. They come and go by the calendar, stay up all year if you like, or never appear. A tap sends up a firework.
- **Rare moments**: a rainbow after rain, northern lights on some winter nights, fireflies on some warm evenings. They need the
  same conditions as outdoors, so you never know when. Or keep one for as long as you like.
- **Small surprises**: shooting stars on clear nights, depth when you tilt the phone, and a new scene every day if you want one.
- **Control over each thing that moves.** Cars, walkers, joggers, boats, birds, a train: each has its own switch, speed,
  number and size.
- **Live sky**: sunrise, sunset and moon phase are calculated on the phone, without a connection.
- **Weather that changes the scene**: snow settles on roofs and trees, heavy rain swells waterfalls, opens umbrellas and
  brings lightning. Live from Open-Meteo, one of nine ready-made skies, or set by hand.
- **Eight colour stories**, including one that follows season and weather and one that follows your system theme.
- **Buttons that show what they do**: each choice is a picture of your scene, painted by the engine itself.
- **A paper clock** that stands inside the landscape, and only on the main page of the home screen.
- **My looks**: keep a scene with its colours, sky and life under a name, and bring it back with one tap.
- **Pictures**: stop the scene at a moment you like, then save it, share it or put it on the lock screen.
- No ads, no account, no analytics.

![The gallery with The Invitation, the editor with northern lights over Lantern Bay, and the colours of the dance](docs/images/app.webp)

![Eid lanterns over the Taj Mahal and Willow Valley, New Year fireworks over Lantern Bay and Oia](docs/images/festive.webp)

## Made to be left running

Measured on an itel S665L (Mali-G57, 720 x 1612, 60 Hz) with an optimised build. Process CPU time was read from `/proc`.

| State | Frame rate | CPU, share of one core |
| --- | --- | --- |
| Hidden behind an app | 0 | 0.0 % |
| Settled, nobody touching the screen | 20 fps | 10 to 15 %, depending on the scene |
| Just arrived on the home screen | 30 fps | 15.6 % |
| The Invitation, dancing | as drawn, 8 to 10 a second | 8.3 % |
| Any other scene with "Rest when you do nothing" on, after about 15 seconds | 0 | 0.0 % |

The wallpaper on its own takes 29 to 40 MB of memory, and the app is a 2 MB download.

More than half of the CPU time is the system's own cost of presenting a frame. See
[docs/PERFORMANCE.md](docs/PERFORMANCE.md) for the method and for how to repeat it.

## Building

You need JDK 21 and the Android SDK. Any recent Android Studio has both.

```bash
./gradlew :app:installDebug
```

| Task | Command |
| --- | --- |
| Unit tests | `./gradlew test` |
| Check formatting | `./gradlew spotlessCheck` |
| Fix formatting | `./gradlew spotlessApply` |
| Release code signed with the debug key | `./gradlew :app:assembleBenchmark` |
| Picture of a scene from a connected phone | `tools/snapshot.sh out valley --es sky dusk` |

Foldscape runs on Android 8.0 (API 26) and later with OpenGL ES 2.0.

## How it is organised

```
app                 Application, activity and build types
feature/studio      The app: gallery, editor and camera (Compose)
wallpaper           The wallpaper service, and the stage it shares with the in-app preview
themes              Scenes as JSON, their artwork and palettes
engine/paper        Paper: baking artwork, compiling scenes, actors, rendering
engine/gl           EGL, shaders and a render loop that sleeps
engine/theme        The scene format, its parser and its controls
engine/core         Maths, frame policy, atmosphere. Plain Kotlin
data/settings       Stored settings and saved looks
data/weather        Open-Meteo client and approximate location
core/model          Settings and weather, shared by everyone
core/astro          Sun, moon and feast days
core/designsystem   Colours, type, icons and controls
build-logic         Gradle convention plugins
```

- [Architecture](docs/ARCHITECTURE.md): how a JSON file becomes a moving picture.
- [Making a scene](docs/THEMES.md): the format, with an example.
- [Making a release](docs/RELEASING.md)
- [Contributing](CONTRIBUTING.md) and [how we treat each other](CODE_OF_CONDUCT.md)
- [Reporting a security problem](SECURITY.md)

## Privacy

Live weather is off until you turn it on. It then sends coordinates rounded to about 11 km to
[Open-Meteo](https://open-meteo.com) and nothing else. Location permission is optional: you can search for a town.

## Licence

[Apache 2.0](LICENSE). The clock uses [Comfortaa](docs/licenses/Comfortaa-OFL.txt) and the titles use a
subset of [Noto Serif](docs/licenses/NotoSerif-OFL.txt), both under the SIL Open Font License.

The drawings of The Invitation (`themes/src/main/assets/themes/duet.flip`, and pictures of them) were traced from a video. They
are not covered by the Apache licence, so please do not reuse them elsewhere.

Weather data by [Open-Meteo.com](https://open-meteo.com) (CC BY 4.0).
