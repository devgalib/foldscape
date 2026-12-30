# Architecture

## From a file to a frame

```
themes/*.json ──ThemeParser──▶ ThemeManifest ──┬─SceneCompiler─▶ PaperScene ──┐
                                               │                              ├─PaperRenderer─▶ screen
Cutout art ──CutoutBaker──▶ PaperAtlas ────────┘   SkyDirector ▶ Atmosphere ──┘
                                               │
                                               └─lifeSection──▶ settings controls
```

1. **Parse.** `ThemeParser` reads a manifest and rejects anything the engine could trip over: unknown keys, unknown layers,
   defaults outside their range. Everything after it can trust the data.
2. **Bake.** Artwork is vector paths. `CutoutBaker` draws each piece once, for the exact screen height, into one texture.
   The channels are not colours: red mixes two inks, green is light, blue is cast shadow and alpha is coverage.
3. **Compile.** `SceneCompiler` turns names into indices and scenery into one static vertex buffer. Paper that nearer
   layers hide is trimmed away, so the GPU does not shade it.
4. **Render.** `PaperRenderer` uploads a small table of ink colours, draws the static buffer layer by layer, and streams
   the actors. A frame is about twenty draw calls and is written to allocate no objects.

Because colour is applied last, night, seasons, fog and snow only change the ink table. No artwork is repainted.

Rain, snow and stars are one static buffer whose positions the vertex shader works out from the time. A downpour therefore
costs the CPU a few uniforms.

## Threads

| Thread | Owns |
| --- | --- |
| Main | Service callbacks, Compose, collecting settings and weather |
| `foldscape-render` | EGL, all GL objects, the scene and the animation clock |
| Coroutine IO | Settings file, HTTP |

The main thread writes a few `@Volatile` fields on `StageRenderer`. The render thread picks them up on its next frame.
Neither waits for the other, except in `clearSurface`, which the platform requires to block.

## One stage, two hosts

`Stage` runs a scene on a surface. The wallpaper service and the preview in the app both host one, so the preview is not a
simulation.

In the app the preview always has the size of the screen. The editor shows it as a small phone by scaling its surface, which the
system's compositor does for free. Another size would mean baking all artwork anew. While the gallery covers it, it stops.

A picture is a copy of the frame on that surface (`Pictures`), so what is saved is what was seen.

Android may end the process at any time to get its memory back, and shows black until the wallpaper draws again. Preparing a
scene takes more than a second, so `LastPicture` keeps one picture of the home screen, taken when it goes out of sight and at
most every twenty minutes. A new context shows it first (`onFirstLight`), prepares the scene, and then blends into it. The
picture is stored without the clock, which would be wrong, and is dimmed if it was taken at quite another hour. `Stage` also
holds back the surface until the settings have been read, so the wrong scene is never prepared.

`Look` in `core/model` is a copy of the settings under a name. Applying one leaves alone what belongs to the phone: battery
settings, and changes made in other scenes.

## Controls come from the scene

An actor lists its own controls in the manifest. `ControlTable` gives each a slot in a float array, which is what actors
read while drawing. The settings screen walks the same list to build its cards. A new actor needs no UI code.

Only values that differ from the default are stored, under `theme/actor/control`. A scene can change its defaults later
without a migration.

## Pictures on buttons

`ThemeSnapshots` runs a `StageRenderer` off screen and photographs it. One thread keeps one GL context, so variants of a
scene share its baked artwork and each costs a single frame. The studio only says which settings a button stands for, so
a picture cannot promise something that the wallpaper does not do.

## Films

Most things move as jointed paper. A dance does not: cloth and hands are redrawn for each pose. `engine/paper/film` holds such
drawings as outlines. `Film` reads them, `Tessellator` cuts them into triangles once, `FilmReel` keeps all of them on the GPU
and draws one with a single call, and `FilmClock` says when the next is due. Colours are a uniform, so changing one
touches no geometry. The render thread sleeps until then.

## Special days and other surprises

`SpecialDays` in `core/astro` knows the dates. Eid comes from the calendar of Umm al-Qura that ships with Java, so it needs no
connection and no yearly update. Where the moon is sighted by eye the feast may start a day later, so each window stays open
for a day more. `StageRenderer` turns the day into what the engine understands:

- **Lanterns** (`Festoon`) are ordinary cutouts in `FestivalArt`. They are baked into the atlas only while they hang.
- **Fireworks** are split in two. `Fireworks` decides when a shell goes up. Where its sparks are follows from its age, in a
  vertex shader that reuses the particle field of rain and stars. A shell costs a few uniforms and two or three draw calls.
- **Shooting stars** (`Meteors`) are a sunbeam squeezed to a hair: two quads, twice a minute.

- **Rare moments** (`RareMoments`) follow from date, season, sun and weather, without a stored state. `WonderPass` paints the
  rainbow and the northern lights as one quad each and compiles its shaders on first use. Fireflies reuse the particle field.

`DailyScene` picks the scene of the day from the date alone. `ThemeCatalog.today` swaps it into the settings on their way to
the stage, so nothing is written to disk at midnight and the scene chosen by hand comes back when the option is turned off.

## Decisions

- **OpenGL ES 2.0, not Vulkan or a game engine.** The scene is textured quads. ES 2.0 runs everywhere and the whole engine
  is small enough to read.
- **No dependency-injection framework.** `StageGraph` has five objects.
- **Platform `HttpURLConnection`.** Two GET requests do not justify a networking library.
- **The engine does not know the themes.** `themes` depends on `engine`, never the reverse.
