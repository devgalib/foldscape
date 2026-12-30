package app.foldscape.engine.paper.render

import app.foldscape.engine.core.Atmosphere

/** Everything that varies from frame to frame. Written by the stage, read by [PaperRenderer]. */
class SceneFrame {
    val air = Atmosphere()

    /** Seconds since the previous frame, scaled by the animation speed. */
    var dt = 0f

    /** Seconds since the previous frame for what keeps its natural pace, like a falling star. 0 while everything stands still. */
    var tick = 0f

    /** Horizontal camera position in world units. Double, because drift accumulates for weeks. */
    var camera = 0.0

    /** Pop-up progress: 0 is folded flat below the screen, 1 is fully open. */
    var unfold = 1f

    /** Opacity of the paper clock. Unknown before the first frame. */
    var clock = Float.NaN
    var grain = 0.6f
    var shadow = 0.8f
}
