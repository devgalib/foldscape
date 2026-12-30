package app.foldscape.wallpaper

import app.foldscape.wallpaper.LastPicture.Stamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class LastPictureTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val evening = Stamp(look = -123, width = 720, height = 1612, minute = 23 * 60 + 50)

    @Test
    fun `a stamp survives as a file name`() = assertEquals(evening, Stamp.of(evening.toName()))

    @Test
    fun `other files are ignored`() {
        for (name in listOf("draft", "1,2,3.jpg", "a,b,c,d.jpg", "1,2,3,4", "1,2,3,4,5.jpg")) assertNull(name, Stamp.of(name))
    }

    @Test
    fun `light is compared around midnight`() {
        assertTrue(evening.hasLightOf(evening.copy(minute = 10)))
        assertFalse(evening.hasLightOf(evening.copy(minute = 12 * 60)))
    }

    @Test
    fun `another look or size does not fit, another hour does`() {
        assertTrue(evening.fits(evening.copy(minute = 0)))
        assertFalse(evening.fits(evening.copy(look = 1)))
        assertFalse(evening.fits(evening.copy(width = 1612, height = 720)))
    }

    @Test
    fun `a picture is renewed when the light or the look has changed`() {
        folder.newFile(evening.toName())
        val last = LastPicture(folder.root)
        assertFalse(last.isOutdated(evening.copy(minute = evening.minute - 15)))
        assertTrue(last.isOutdated(evening.copy(minute = evening.minute - 45)))
        assertTrue(last.isOutdated(evening.copy(look = 5)))
        assertTrue(LastPicture(folder.newFolder()).isOutdated(evening))
    }
}
