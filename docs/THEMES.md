# Making a scene

A scene is one JSON file in `themes/src/main/assets/themes`. The file name is its id. Add the id to `ORDER` in
`ThemeCatalog.kt` and it appears in the app with all of its controls.

## Space

`y` runs from 0 at the bottom of the screen to 1 at the top. `x` uses the same unit, so shapes keep their proportions on
any screen. A layer repeats after `period`, which should be at least 1.5 for phones and tablets alike.

Artwork is drawn in thousandths of the screen height, with y pointing down and the origin where the piece touches the
ground.

## Layers

Layers are listed from back to front.

```json
{
  "id": "village",
  "depth": 0.4,
  "period": 1.8,
  "haze": 0.04,
  "items": [
    {"type": "scatter", "art": ["oak", "birch"], "count": 40, "seed": 8, "to": 1.8, "behind": true, "sink": 0.014, "sway": 0.09},
    {"type": "ridge", "shape": "hills", "base": 0.446, "height": 0.018, "ink": "HILL_2", "fill": "HILL_3", "waves": 2, "seed": 22},
    {"type": "prop", "art": "cottage", "x": 0.095, "sink": 0.016, "scale": 0.74}
  ]
}
```

| Item | What it is |
| --- | --- |
| `ridge` | A sheet of paper with a shaped crest: `hills`, `jagged`, `mesa`, `scallop` or `flat`. `swell` makes it move like water |
| `prop` | One piece of artwork, standing on the ridge before it, or at a fixed `y` |
| `scatter` | Many pieces placed by a seed. The same on every device |

`behind` plants something behind the crest of the next ridge, which then hides its roots. Use it for woods and grass.

`depth` sets how far a layer moves when you swipe: 0 is the sky and 1 is right behind the glass.

## Actors

```json
{
  "id": "walkers", "name": "People walking", "behavior": "walker", "layer": "path",
  "art": ["walker_a", "walker_b"], "inks": ["ACCENT_1", "ACCENT_3"], "y": 0.253, "pace": 0.02,
  "controls": [
    {"id": "visible", "kind": "toggle", "label": "Show", "default": 1},
    {"id": "speed", "kind": "slider", "label": "Speed", "default": 1, "min": 0, "max": 3},
    {"id": "amount", "kind": "count", "label": "How many", "default": 5, "min": 1, "max": 14}
  ]
}
```

Behaviours: `traffic`, `walker`, `flock`, `boat`, `floater`, `leaper`, `rotor`, `beacon`, `train`, `cascade`, `film`.
Controls: `visible`, `speed`, `amount`, `size`. Leave one out and the setting is not offered.

### Falling water

`cascade` reads a few fields differently: `y` is the lip, `spread` the drop and `scale` the width. `flow` is how much runs
in dry weather. At 0 the stream exists only while it rains and for a while after.

### Films

Some movement cannot be built from jointed pieces: cloth and hands that an animator drew anew for every pose. `film` plays
such drawings exactly as they were made.

```json
"behavior": "film", "art": [], "film": {
  "file": "duet.flip", "poster": 1.95, "until": 6.93,
  "tints": [{"id": "cloth", "name": "Black clothes", "color": 2}, {"id": "backdrop", "name": "Scenery"}]
}
```

`poster` is the moment shown in still pictures. The film runs to `until`, then back to its beginning, so that the figures
stay in view and the loop has no jump. It never stops. Each of the `tints` gets a row of colours in the app. `color` is a
position in the table that the tracer prints. A tint without it stands for the scenery around the figures: one chosen colour
is turned into a whole palette of paper tones.

The figures stand in front of ordinary layers. Gaps between their arms must be real holes, or the backdrop of the video
shows through them. The tracer cuts them.

A `.flip` file holds outlines, not pixels. It stays sharp on any screen, needs no video decoder, and the engine sleeps until
the next drawing is due. Make one from flat line animation:

```bash
python3 tools/trace_animation.py dance.mp4 themes/src/main/assets/themes/dance.flip --check out
```

It needs `ffmpeg`, `numpy` and `opencv-python`, and reports how far the result is from the video. Only trace animation you
made or have permission to use.

## Places

`collection` puts a scene on a shelf in the app: `landscapes`, `places` or `stories`. A place also says where it is, and the
app then offers its live weather:

```json
"collection": "places",
"place": {"name": "Agra", "country": "India", "latitude": 27.175, "longitude": 78.042}
```

Look up real proportions before drawing a building, and note them in the artwork file. `MughalArt.kt` is drawn at a fixed
scale of units to the metre.

## Framing and rare moments

A layer with `"centered": true` puts x = 0 in the middle of the screen, so that an arch frames the scene on every width.

`"aurora": true` says that the land lies far enough north, or high enough, for northern lights on winter nights.
`"fireflies": true` says that there is grass for them to rise from. `RareMoments` decides when. Rainbows need no permission.

## Artwork

```kotlin
cutout("boulder", Ink.ROAD, Ink.WALL, lift = 0.5f) {
    sheet(tone = 0.2f, light = 0.44f, foot = 0.38f, dissolve = 0.2f) { polygon(/* outline */) }
    print(tone = 0.3f, light = 0.52f) { polygon(/* the lit face */) }
}
```

`sheet` adds paper that casts a shadow. `print` adds flat detail. `tone` mixes the two inks and `light` is brightness, with
0.5 neutral. Never use a fixed colour: inks are what make night and winter work.

What keeps a scene from looking like a cartoon:

- Use related, muted inks. Keep strong colour for one or two small things.
- Draw true proportions. People are about 45 units tall and a car about 105 long.
- Grow plants from a seed, in large numbers. Do not repeat one tidy shape.
- Hide or dissolve every base. Nothing should look stuck on.
- Give distant layers more `haze` and less detail.

## Checking

```bash
./gradlew :themes:testDebugUnitTest
```

```bash
tools/snapshot.sh out night --es theme valley --es sky night
```

The test catches misspelt art and inks. Look at the scene by day, at night and in winter.
