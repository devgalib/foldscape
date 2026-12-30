package app.foldscape.feature.studio

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.foldscape.core.designsystem.Heading
import app.foldscape.core.designsystem.PictureCard
import app.foldscape.core.model.Festivity
import app.foldscape.core.model.RareMoment
import app.foldscape.core.model.SkyMode
import app.foldscape.core.model.WallpaperSettings
import app.foldscape.core.model.WeatherSettings

/** Pictures that compare colours are all taken at the same hour, in fair weather. */
internal val PREVIEW_HOUR = SkyMode.DAY
internal val PREVIEW_WEATHER = WeatherSettings(clouds = 0.35f)

/** The same scene on a fair and ordinary day, as the common ground for pictures that differ in one thing. */
internal fun WallpaperSettings.fair() = copy(weather = PREVIEW_WEATHER, festivity = Festivity.NONE, rareMoment = RareMoment.NONE)

/**
 * Choices shown as pictures of the current scene.
 *
 * The engine paints each one with the settings that choosing it would give, so a card never
 * promises something else than what appears.
 */
@Composable
internal fun <T : Enum<T>> PictureRow(
    title: String,
    options: List<T>,
    selected: T?,
    label: @Composable (T) -> String,
    settingsFor: (T) -> WallpaperSettings,
    model: StudioViewModel,
    onSelect: (T) -> Unit,
    note: String? = null,
) = Column {
    Heading(title, note = note)
    LazyRow(
        modifier = Modifier.bleed(MARGIN),
        state = rememberLazyListState((options.indexOf(selected) - 1).coerceAtLeast(0)),
        contentPadding = PaddingValues(horizontal = MARGIN),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(options, key = { it.name }) { option ->
            val settings = settingsFor(option)
            PictureCard(
                picture = rememberPicture(model.lookOf(settings)) { model.variant(settings) },
                title = label(option),
                selected = option == selected,
                onClick = { onSelect(option) },
                width = 104.dp,
            )
        }
    }
}

/** Loads a picture whenever one of [keys] changes, and keeps the old one until the new one is ready. */
@Composable
internal fun rememberPicture(
    vararg keys: Any?,
    load: suspend () -> Bitmap,
): ImageBitmap? {
    val picture by produceState<ImageBitmap?>(null, *keys) { value = load().asImageBitmap() }
    return picture
}

/** Extends past the parent's side padding, so that a scrolling row runs to the edge of the screen. */
internal fun Modifier.bleed(side: Dp) =
    layout { measurable, constraints ->
        val extra = side.roundToPx()
        val width = constraints.maxWidth + 2 * extra
        val placeable = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
        layout(constraints.maxWidth, placeable.height) { placeable.place(-extra, 0) }
    }
