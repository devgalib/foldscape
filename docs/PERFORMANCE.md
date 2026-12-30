# Performance

A wallpaper is on screen for hours, so frames are the budget. Everything else follows from drawing few of them and making
each one cheap.

## Frame policy

| | Saver | Balanced (default) | Smooth |
| --- | --- | --- | --- |
| Hidden or screen off | 0 | 0 | 0 |
| Untouched for 6 seconds | 15 | 20 | 60 |
| Visible | 20 | 30 | 60 |
| Swiping or unfolding | 30 | 60 | 60 |
| Battery saver or a hot phone | 15, or 30 while swiping | 15, or 30 while swiping | 15, or 30 while swiping |

A film ignores this table. It draws once per drawing, whenever that is due.

With "Rest when you do nothing" on, a scene slows down after ten seconds without a touch, stops, and then needs no
frames either (`Pace`). Fireworks and shooting stars are allowed to finish first. The tilt sensor sleeps with it.

Whatever stands still, for either reason or because the overall speed is zero, wakes up once a minute for one frame. That
is enough for the paper clock, the sun and the scene of the day.

Two things raise the rate for as long as they last, and no longer: fireworks in the air (the "Visible" row) and a shooting
star, which gets the "Swiping" row for its one second.

The tilt sensor reads gravity 15 times a second, only while the wallpaper is visible. It stays off in Saver, under the
system's battery saver, and when movement or tilt depth is set to zero.

These are ceilings. Every frame is held for the same whole number of screen refreshes, because an even rhythm looks
smoother than a faster uneven one. The render thread asks for one delayed vsync per frame, so it does not wake in between.

## Measurements

itel S665L, Android 12, Mali-G57, 720 x 1612 at 60 Hz, `benchmark` build, Willow Valley at night, shown full screen by the
system's wallpaper preview. CPU is utime + stime from `/proc/PID/stat` over 10 to 20 seconds. Runs vary by a point or two.

| State | fps | CPU, one core |
| --- | --- | --- |
| Visible | 30 | 15.6 % |
| Settled, all three scenes | 20 | 9.7 to 10.6 % |
| The Invitation, on the home screen | 8.5 to 9.8 | 8.3 % |
| Lauterbrunnen at rest, over 25 seconds | 0 | 0.0 % |
| Hidden | 0 | 0.0 % |

The places cost more than the first three scenes. Oia at night took 18.1 % on Balanced, measured with the overall speed at 1.9x.

Extras, measured over Lauterbrunnen at night on Balanced with the overall speed at 2x, 9 seconds each:

| Extra | fps | CPU, one core |
| --- | --- | --- |
| None, tilt sensor on, phone lying still | 20 | 14.3 % |
| Eid lanterns | 20 | 13.1 % |
| New Year fireworks | 22 to 30 | 17.9 % |

Lanterns and the sensor disappear in the noise. A phone that is being turned in the hand draws at the "Visible" rate, and
that has not been measured.

### What a frame costs before anything is drawn

Lauterbrunnen at night on Smooth took 34 to 40 % in six runs, the higher figures before Android had compiled the app. The same
build made to clear the screen and nothing else took 24.7 %. So about two thirds of the cost of Smooth belongs to the system and the graphics
driver, and only fewer frames can lower it. Balanced took 14.1 and 14.7 % on the same scene, and Saver 13.3 %.

A profile at 30 fps puts about 33 % of the render thread in `eglSwapBuffers` and 20 % in the driver starting the frame.
Neither depends on what is drawn, which is why the policy above matters more than the scene.

GPU load and battery drain have not been measured.

## Memory

PSS from `dumpsys meminfo`, same phone and scene. This phone does not report graphics memory.

| State | Before | Now |
| --- | --- | --- |
| Wallpaper alone, settled | 50 to 55 MB | 29 to 40 MB |
| 75 seconds after leaving the settings screen | not measured | 59 MB |

- Texels and static geometry are dropped as soon as the GPU has them (`PaperAtlas.upload`, `QuadBuffer.drop`).
- Baking reuses its scratch memory, and what it leaves behind is collected once, when the scene has settled.
- After a restart by Android the first picture used to take 2.2 s on the test phone. The stored one is there in about half a
  second or less, the live scene about 1.3 s after it. Artwork is cut by up to four threads, and the film and the paper grain
  are prepared beside it.
- The settings screen shares a process with the wallpaper. A minute after it is left, its preview, pictures and OpenGL
  contexts are freed. Opening it again builds them anew.

## Size

The release APK is 1.8 MB. The largest parts are code (1.3 MB) and the film of The Invitation (240 kB). Scenery is drawn at run time
from shapes and takes a few kilobytes per scene. Thumbnails in the cache are WebP files, replaced with every update.

## Checking that a change is invisible

Snapshots are deterministic: the same build draws the same pixels each time, apart from the paper clock. Render scenes with
`tools/snapshot.sh` before and after an optimisation and compare them. The changes above left nine scenes identical in every pixel,
and a tenth identical outside its clock.

## Measuring it yourself

```bash
./gradlew :app:assembleBenchmark
```

```bash
adb shell setprop log.tag.FrameMeter DEBUG
```

```bash
adb logcat -s FrameMeter
```

The benchmark build can be profiled with `simpleperf record --app app.foldscape.benchmark`.
