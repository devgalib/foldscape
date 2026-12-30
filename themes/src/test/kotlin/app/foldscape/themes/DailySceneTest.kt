package app.foldscape.themes

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class DailySceneTest {
    @Test
    fun `every scene has its turn and none comes twice in a row`() {
        for (count in 2..12) {
            val ids = List(count) { "scene$it" }
            val days = List(3 * count) { DailyScene.of(ids, 20_800L + it) }
            assertEquals("all of $count", ids.toSet(), days.take(count).toSet())
            days.zipWithNext { today, tomorrow -> assertNotEquals(today, tomorrow) }
        }
    }

    @Test
    fun `a day always has the same scene, even before 1970`() {
        assertEquals(DailyScene.of(ThemeCatalog.ORDER, 20_818), DailyScene.of(ThemeCatalog.ORDER, 20_818))
        assertEquals("only", DailyScene.of(listOf("only"), -5))
    }
}
