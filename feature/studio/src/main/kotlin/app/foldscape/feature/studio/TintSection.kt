package app.foldscape.feature.studio

import android.graphics.Color
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.foldscape.core.designsystem.Hairline
import app.foldscape.core.designsystem.Heading
import app.foldscape.core.designsystem.PaperCard
import app.foldscape.core.designsystem.SliderRow
import app.foldscape.core.designsystem.Swatch
import app.foldscape.core.model.WallpaperSettings
import app.foldscape.engine.theme.ThemeManifest

/** Muted colours that go together in any combination. */
private enum class Dye(
    @param:StringRes val title: Int,
    val rgb: Int,
) {
    WHITE(R.string.color_white, 0xFDFDFB),
    IVORY(R.string.color_ivory, 0xEFE6D5),
    SAND(R.string.color_sand, 0xD3BE9C),
    ROSE(R.string.color_rose, 0xC99A9A),
    TERRACOTTA(R.string.color_terracotta, 0xA9573F),
    BURGUNDY(R.string.color_burgundy, 0x6B2233),
    PLUM(R.string.color_plum, 0x4E3350),
    NAVY(R.string.color_navy, 0x1F2D4A),
    SLATE(R.string.color_slate, 0x5B7490),
    TEAL(R.string.color_teal, 0x1F4E52),
    FOREST(R.string.color_forest, 0x2F4A36),
    OLIVE(R.string.color_olive, 0x6F7148),
    COFFEE(R.string.color_coffee, 0x4A3428),
    BLACK(R.string.color_black, 0x17181A),
}

/** Colours of the films in this scene. The rows come from the manifest, like every other control. */
internal fun LazyListScope.tintSection(
    model: StudioViewModel,
    settings: WallpaperSettings,
    theme: ThemeManifest,
) {
    for (actor in theme.actors) {
        val film = actor.film ?: continue
        item("tints/${theme.id}/${actor.id}") {
            val drawn by produceState<IntArray?>(null, film.file) { value = model.originalColors(film.file) }
            val originals = drawn
            Column {
                Heading(stringResource(R.string.tint_title), note = stringResource(R.string.tint_note))
                if (originals != null) {
                    PaperCard {
                        for ((index, tint) in film.tints.withIndex()) {
                            if (index > 0) Hairline()
                            TintRow(
                                name = tint.name,
                                original = tint.color?.let { originals[it] } ?: 0xCDBB9C,
                                chosen = settings.colors[WallpaperSettings.controlKey(theme.id, actor.id, tint.id)],
                                onChoose = { model.setColor(theme, actor, tint, it) },
                            )
                        }
                    }
                }
            }
        }
    }
}

/** @param chosen null while the original colour is in use */
@Composable
private fun TintRow(
    name: String,
    original: Int,
    chosen: Int?,
    onChoose: (Int?) -> Unit,
) = Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
    var mixing by rememberSaveable { mutableStateOf(chosen != null && Dye.entries.none { it.rgb == chosen }) }
    Text(name, Modifier.padding(top = 6.dp), style = MaterialTheme.typography.bodyMedium)
    Row(
        Modifier
            .bleed(18.dp)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 8.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        fun choose(color: Int?) {
            mixing = false
            onChoose(color)
        }
        Swatch(original, stringResource(R.string.tint_original), chosen == null && !mixing, { choose(null) })
        Swatch(null, stringResource(R.string.tint_mix), mixing, { mixing = true })
        for (dye in Dye.entries) Swatch(dye.rgb, stringResource(dye.title), chosen == dye.rgb && !mixing, { choose(dye.rgb) })
    }
    AnimatedVisibility(mixing) { Mixer(chosen ?: original, onChoose) }
}

@Composable
private fun Mixer(
    start: Int,
    onChange: (Int) -> Unit,
) = Column {
    // Kept apart from the result: grey has no hue, and the slider should not jump when it gets there.
    var mix by remember { mutableStateOf(FloatArray(3).also { Color.colorToHSV(start, it) }) }

    fun change(
        channel: Int,
        value: Float,
    ) {
        mix = mix.copyOf().also { it[channel] = value }
        onChange(Color.HSVToColor(mix) and 0xFFFFFF)
    }
    SliderRow(stringResource(R.string.tint_hue), mix[0], 0f..359f, { change(0, it) }, "${mix[0].toInt()}°")
    SliderRow(stringResource(R.string.tint_strength), mix[1], 0f..1f, { change(1, it) }, percent(mix[1]))
    SliderRow(stringResource(R.string.tint_brightness), mix[2], 0f..1f, { change(2, it) }, percent(mix[2]))
}
