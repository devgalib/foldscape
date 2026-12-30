package app.foldscape.engine.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FramePolicyTest {
    @Test
    fun `a held picture lasts exactly as long as it should`() {
        for (ticks in 2..6) {
            val seconds = ticks / 30f
            val refreshes = kotlin.math.ceil(60f / FramePolicy.fpsForWait(seconds) - 0.1f)
            assertEquals("$ticks ticks", seconds, refreshes / 60f, 0.001f)
        }
        assertEquals(1, FramePolicy.fpsForWait(Float.POSITIVE_INFINITY))
    }

    @Test
    fun `a nap ends just after the clock turns`() {
        for (now in listOf(0L, 1L, 59_999L, 1_798_675_200_123L)) {
            val wake = now + FramePolicy.untilNextMinute(now)
            assertEquals(now / 60_000 + 1, wake / 60_000)
            assertTrue(wake % 60_000 < 100)
        }
    }

    private fun fps(
        activity: Activity,
        budget: FrameBudget = FrameBudget.BALANCED,
        saver: Boolean = false,
        hot: Boolean = false,
    ) = FramePolicy.targetFps(budget, activity, saver, hot)

    @Test
    fun `a still scene asks for no frames`() = assertEquals(FramePolicy.ON_DEMAND, fps(Activity.STILL))

    @Test
    fun `battery saver and heat cap every profile`() {
        for (budget in listOf(FrameBudget.SAVER, FrameBudget.BALANCED, FrameBudget.SMOOTH)) {
            assertEquals(15, fps(Activity.AMBIENT, budget, saver = true))
            assertEquals(15, fps(Activity.AMBIENT, budget, hot = true))
            assertEquals(15, fps(Activity.SETTLED, budget, saver = true))
            assertEquals(30, fps(Activity.INTERACTIVE, budget, saver = true))
        }
    }

    @Test
    fun `the calmer the screen, the fewer the frames`() {
        val rates = listOf(Activity.STILL, Activity.SETTLED, Activity.AMBIENT, Activity.INTERACTIVE).map { fps(it) }
        assertEquals(rates.sorted(), rates)
        assertEquals(rates.size, rates.toSet().size)
    }

    /** Replays the loop against a simulated display and counts the frames that reach it. */
    @Test
    fun `pacing holds an even rhythm at or below the target`() {
        for (refresh in listOf(59.94f, 60.2f, 90f, 120f, 144f)) {
            for (target in listOf(15, 20, 30, 60)) {
                val vsync = 1000.0 / refresh
                var now = 0.0
                var frames = 0
                while (now < 10_000.0) {
                    frames++
                    val drawn = 4L
                    val wake = now + drawn + FramePolicy.delayMillis(target, refresh, drawn)
                    now = (Math.floor(wake / vsync) + 1) * vsync
                }
                val fps = frames / 10.0
                assertTrue("$target fps on $refresh Hz gave $fps", fps in target * 0.74..target * 1.01)
            }
        }
    }

    @Test
    fun `a late frame is followed at once`() = assertEquals(0L, FramePolicy.delayMillis(30, 60f, 500L))
}
