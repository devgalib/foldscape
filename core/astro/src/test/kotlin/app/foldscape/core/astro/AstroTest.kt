package app.foldscape.core.astro

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class AstroTest {
    private fun millis(time: String) = Instant.parse(time).toEpochMilli()

    @Test
    fun `the sun stands overhead on the equator at the equinox`() = assertEquals(90.0, SolarCalculator.elevation(millis("2025-03-20T12:07:00Z"), 0.0, 0.0), 1.0)

    @Test
    fun `solstice noon matches geometry in London`() {
        // 90 - latitude + obliquity.
        assertEquals(61.9, SolarCalculator.elevation(millis("2025-06-21T12:02:00Z"), 51.5, 0.0), 0.3)
        assertEquals(15.1, SolarCalculator.elevation(millis("2025-12-21T11:58:00Z"), 51.5, 0.0), 0.3)
    }

    @Test
    fun `the sun never sets on an arctic midsummer`() {
        val start = millis("2025-06-21T00:00:00Z")
        assertTrue((0 until 24).all { SolarCalculator.elevation(start + it * 3_600_000L, 78.2, 15.6) > 0 })
    }

    @Test
    fun `the day runs from midnight through noon`() {
        assertEquals(0.5, SolarCalculator.dayProgress(millis("2025-03-20T12:07:00Z"), 0.0), 0.01)
        assertEquals(0.75, SolarCalculator.dayProgress(millis("2025-03-20T12:07:00Z"), 90.0), 0.01)
    }

    @Test
    fun `known full and new moons`() {
        assertEquals(0.5, MoonPhase.at(millis("2025-03-14T06:55:00Z")), 0.03)
        assertEquals(0.5, MoonPhase.at(millis("2024-10-17T11:26:00Z")), 0.03)
        val new = MoonPhase.at(millis("2024-04-08T18:21:00Z"))
        assertTrue("$new", new < 0.03 || new > 0.97)
    }
}
