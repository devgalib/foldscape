package app.foldscape.wallpaper

import app.foldscape.engine.core.smoothstep
import kotlin.math.abs

/**
 * Works out from the launcher's reports how much of its main page is in view.
 *
 * Launchers do not say which page is the main one. It is the first in reading order on practically
 * all of them, and the one that the home button leads to.
 */
internal class HomePages {
    private var first = Float.NaN
    private var turned = false

    /**
     * @param offset position within all pages, 0..1 from the left
     * @param step distance between two pages, or 0 when the launcher does not say
     * @return 1 on the main page, 0 from about half way to the next one
     */
    fun mainPageShare(
        offset: Float,
        step: Float,
        rightToLeft: Boolean,
    ): Float {
        if (first.isNaN()) first = offset
        if (offset != first) turned = true
        // Without a step there are no pages to tell apart. A lone page may sit in the middle of its range.
        if (step <= 0f || (!turned && offset > 0f && offset < 1f && step >= 1f)) return 1f
        val pagesAway = abs(offset - if (rightToLeft) 1f else 0f) / step
        return 1f - smoothstep(0.06f, 0.5f, pagesAway)
    }
}
