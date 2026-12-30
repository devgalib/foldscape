package app.foldscape.themes

import app.foldscape.engine.paper.Ink
import app.foldscape.engine.paper.film.Film
import app.foldscape.engine.paper.scene.SystemArt
import app.foldscape.engine.theme.ActorSpec
import app.foldscape.engine.theme.ControlId
import app.foldscape.engine.theme.PropSpec
import app.foldscape.engine.theme.RidgeSpec
import app.foldscape.engine.theme.ScatterSpec
import app.foldscape.engine.theme.ThemeCollection
import app.foldscape.engine.theme.ThemeManifest
import app.foldscape.engine.theme.ThemeParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Guards the JSON that ships with the app. A typo here would otherwise surface as a crash on a phone. */
class BundledThemesTest {
    private val themes: List<ThemeManifest> =
        requireNotNull(File(FOLDER).listFiles { file -> file.extension == "json" }).map { file ->
            ThemeParser.parse(file.readText()).also { assertEquals(file.nameWithoutExtension, it.id) }
        }

    @Test
    fun `all artwork exists`() {
        for (id in SystemArt.ALL) ThemeCatalog.art[id]
        for (theme in themes) for (id in ThemeCatalog.artOf(theme)) ThemeCatalog.art[id]
    }

    @Test
    fun `all inks exist`() {
        for (theme in themes) {
            val inks =
                theme.actors.flatMap(ActorSpec::inks) +
                    theme.layers.flatMap { it.items }.flatMap { item ->
                        when (item) {
                            is RidgeSpec -> listOf(item.ink, item.fill)
                            is ScatterSpec -> item.inks
                            is PropSpec -> listOfNotNull(item.ink, item.detail)
                        }
                    }
            for (name in inks) Ink.named(name)
        }
    }

    @Test
    fun `everything that moves can be switched off and slowed down`() {
        for (actor in themes.flatMap { it.actors }) {
            val ids = actor.controls.map { it.id }
            assertTrue(actor.id, ControlId.VISIBLE in ids && ControlId.SPEED in ids)
        }
    }

    @Test
    fun `every file is offered in the app`() = assertEquals(themes.map { it.id }.toSet(), ThemeCatalog.ORDER.toSet())

    @Test
    fun `real places know where they are`() {
        for (theme in themes) {
            assertEquals(theme.id, theme.collection == ThemeCollection.PLACES, theme.place != null)
            val place = theme.place ?: continue
            assertTrue(theme.id, place.latitude in -90.0..90.0 && place.longitude in -180.0..180.0 && place.country.isNotBlank())
        }
    }

    @Test
    fun `films can be read and keep their colours`() {
        for (spec in themes.flatMap { it.actors }.mapNotNull { it.film }) {
            val film = Film.read(File(FOLDER, spec.file).inputStream())
            assertTrue(spec.file, spec.poster < film.holds.sum() / film.rate.toFloat())
            assertTrue(spec.file, spec.tints.all { it.color == null || it.color in film.colors.indices })
            assertTrue(spec.file, film.drawings.all { drawing -> drawing.isNotEmpty() && drawing.all { it.color in film.colors.indices } })
        }
        val duet = Film.read(File(FOLDER, "duet.flip").inputStream())
        assertEquals(0x727474, duet.colors[0])
        assertEquals("as long as the original", 238, duet.holds.sum())
    }

    private companion object {
        const val FOLDER = "src/main/assets/themes"
    }
}
