package app.foldscape.data.weather

import app.foldscape.core.model.Place
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WeatherMapperTest {
    private fun report(
        code: Int,
        millimetres: Float = 0f,
        cloud: Float = 50f,
        wind: Float = 10f,
    ) = WeatherMapper.report(Place("Test", 1.0, 2.0), 20f, millimetres, cloud, code, wind, now = 5L)

    @Test
    fun `clear sky brings nothing down`() {
        val clear = report(0)
        assertEquals(0f, clear.rain + clear.snow + clear.fog, 0f)
        assertFalse(clear.storm)
    }

    @Test
    fun `each kind of weather lands in its own channel`() {
        assertTrue(report(61).rain > 0f && report(61).snow == 0f)
        assertTrue(report(73).snow > 0f && report(73).rain == 0f)
        assertTrue(report(45).fog > 0f)
        assertTrue(report(95).storm && report(95).rain > 0f)
    }

    @Test
    fun `every intensity stays in range for extreme input`() {
        for (code in 0..99) {
            val extreme = report(code, millimetres = 400f, cloud = 900f, wind = 400f)
            for (value in listOf(extreme.rain, extreme.snow, extreme.fog, extreme.clouds, extreme.wind)) {
                assertTrue("code $code gave $value", value in 0f..1f)
            }
        }
    }

    @Test
    fun `heavier rain looks heavier`() = assertTrue(report(61).rain < report(63).rain && report(63).rain < report(65).rain)
}
