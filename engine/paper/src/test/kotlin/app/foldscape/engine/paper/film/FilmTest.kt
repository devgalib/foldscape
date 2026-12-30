package app.foldscape.engine.paper.film

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

class FilmTest {
    private fun file(
        magic: String = "FLIP",
        shown: Int = 1,
    ) = ByteArrayOutputStream()
        .also { bytes ->
            DataOutputStream(bytes).run {
                writeBytes(magic)
                write(byteArrayOf(1, 30, 2, 0x72, 0x74, 0x74, 14, 14, 14))
                for (value in intArrayOf(1280, 708, 400, 390, 850)) writeShort(value)
                writeShort(2)
                writeShort(0)
                writeByte(3)
                writeShort(shown)
                writeByte(6)
                writeShort(2)
                repeat(2) {
                    writeShort(1)
                    writeByte(1)
                    writeShort(3)
                    writeShort(1600)
                    writeShort(-4)
                    write(byteArrayOf(40, 0, 0, 120))
                }
            }
        }.toByteArray()
        .inputStream()

    @Test
    fun `reads what the tracer writes`() {
        val film = Film.read(file())
        assertEquals(listOf(0x727474, 0x0E0E0E), film.colors.toList())
        assertEquals(listOf(3, 6), film.holds.toList())
        assertEquals(listOf(400f, -1f, 410f, -1f, 410f, 29f), film.drawings[1][0].outline.toList())
        assertThrows(IllegalArgumentException::class.java) { Film.read(file(magic = "JUNK")) }
        assertThrows(IllegalArgumentException::class.java) { Film.read(file(shown = 2)) }
    }

    private fun strip(vararg holds: Int) = Film(30, intArrayOf(0, 1), 10, 10, 0, 0, 10, IntArray(holds.size) { it }, holds, List(holds.size) { emptyList() })

    @Test
    fun `the film runs back and forth without a gap`() {
        val clock = FilmClock(strip(3, 6, 3, 9), until = 0.35f)
        clock.seek(0f)
        val seen = mutableListOf<Int>()
        var length = 0f
        repeat(8) {
            seen += clock.drawing
            length += clock.wait
            clock.advance(clock.wait)
        }
        assertEquals("the fourth drawing starts too late to be used", listOf(0, 1, 2, 1, 0, 1, 2, 1), seen)
        assertEquals("both ends rest", 2 * (0.1f + 0.2f + 0.1f + 0.2f + 0.6f), length, 0.01f)
    }

    @Test
    fun `drawings keep the time they were given`() {
        val clock = FilmClock(strip(3, 6, 3))
        clock.seek(0.45f)
        assertEquals(1, clock.drawing)
        assertEquals(0.15f, clock.wait, 0.001f)
        FilmClock(strip(4)).run {
            seek(9f)
            assertEquals(0, drawing)
        }
    }

    @Test
    fun `triangles cover the outline once`() {
        val star =
            FloatArray(80) {
                val angle = it / 2 * Math.PI.toFloat() / 20f
                val radius = if (it / 2 % 2 == 0) 100f else 35f
                200f + radius * if (it % 2 == 0) cos(angle) else sin(angle)
            }
        assertTrue(Tessellator.area(star) > 0f)
        assertTrue(Tessellator.area(Tessellator.reversed(star)) < 0f)
        val corners = Tessellator.triangles(star)
        assertEquals((40 - 2) * 3, corners.size)
        var covered = 0f
        for (i in corners.indices step 3) {
            val triangle = FloatArray(6) { star[corners[i + it / 2] * 2 + it % 2] }
            assertTrue(Tessellator.area(triangle) >= 0f)
            covered += abs(Tessellator.area(triangle))
        }
        assertEquals(Tessellator.area(star), covered, 1f)
    }

    @Test
    fun `normals point outwards`() {
        val square = floatArrayOf(0f, 0f, 10f, 0f, 10f, 10f, 0f, 10f)
        val normals = Tessellator.normals(square)
        assertEquals(listOf(-1f, -1f, 1f, -1f, 1f, 1f, -1f, 1f), normals.toList())
    }
}
