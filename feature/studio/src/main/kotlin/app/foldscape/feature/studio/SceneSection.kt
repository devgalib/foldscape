package app.foldscape.feature.studio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.foldscape.core.designsystem.PaperCard
import app.foldscape.core.designsystem.PictureCard
import app.foldscape.core.designsystem.ToggleRow
import app.foldscape.core.model.PaletteChoice
import app.foldscape.core.model.WallpaperSettings
import app.foldscape.engine.theme.ThemeCollection
import app.foldscape.engine.theme.ThemeManifest

internal fun LazyListScope.sceneSection(
    model: StudioViewModel,
    settings: WallpaperSettings,
    theme: ThemeManifest,
) {
    item("daily") {
        PaperCard {
            ToggleRow(
                label = stringResource(R.string.scene_daily),
                detail = stringResource(R.string.scene_daily_note),
                checked = settings.dailyScene,
                onChange = { on -> model.edit { it.copy(dailyScene = on) } },
            )
        }
    }
    for (collection in ThemeCollection.entries) {
        val shelf = model.themes.filter { it.collection == collection }
        if (shelf.isNotEmpty()) item("shelf/$collection") { Shelf(model, settings, collection, shelf) }
    }
    if (theme.studio) {
        tintSection(model, settings, theme)
        return
    }
    item("palette") {
        PictureRow(
            title = stringResource(R.string.palette_title),
            options = PaletteChoice.entries,
            selected = settings.palette,
            label = { stringResource(it.title) },
            settingsFor = { settings.copy(palette = it, sky = PREVIEW_HOUR, weather = PREVIEW_WEATHER) },
            model = model,
            onSelect = { choice -> model.edit { it.copy(palette = choice) } },
            note = stringResource(settings.palette.detail),
        )
    }
}

/** One collection of scenes, scrolled so that the current one is in view. */
@Composable
private fun Shelf(
    model: StudioViewModel,
    settings: WallpaperSettings,
    collection: ThemeCollection,
    themes: List<ThemeManifest>,
) = Column {
    Heading(stringResource(collection.title), stringResource(collection.detail))
    LazyRow(
        modifier = Modifier.bleed(16.dp),
        state = rememberLazyListState(themes.indexOfFirst { it.id == settings.themeId }.coerceAtLeast(0)),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(themes, key = { it.id }) { theme ->
            PictureCard(
                picture = rememberPicture(theme.id, settings.palette) { model.thumbnail(theme, settings.palette) },
                title = theme.name,
                detail = theme.place?.let { "${it.country} · ${theme.tagline}" } ?: theme.tagline,
                selected = theme.id == settings.themeId,
                onClick = { model.edit { it.copy(themeId = theme.id, dailyScene = false) } },
                width = 148.dp,
            )
        }
    }
}

@Composable
internal fun Heading(
    title: String,
    detail: String? = null,
) = Column(Modifier.padding(top = 6.dp, bottom = 10.dp)) {
    Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
    if (detail != null) Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}
