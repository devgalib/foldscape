package app.foldscape.feature.studio

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.ui.res.stringResource
import app.foldscape.core.designsystem.Hairline
import app.foldscape.core.designsystem.PaperCard
import app.foldscape.core.designsystem.SliderRow
import app.foldscape.core.model.PaletteChoice
import app.foldscape.core.model.PaperSettings
import app.foldscape.core.model.WallpaperSettings
import app.foldscape.engine.theme.ThemeManifest

/** What the scene is made of: its colours and its paper. */
internal fun LazyListScope.colourSection(
    model: StudioViewModel,
    settings: WallpaperSettings,
    theme: ThemeManifest,
) {
    tintSection(model, settings, theme)
    item("palette") {
        PictureRow(
            title = stringResource(R.string.palette_title),
            options = PaletteChoice.entries,
            selected = settings.palette,
            label = { stringResource(it.title) },
            settingsFor = { settings.fair().copy(palette = it, sky = PREVIEW_HOUR) },
            model = model,
            onSelect = { choice -> model.edit { it.copy(palette = choice) } },
            note = stringResource(settings.palette.detail),
        )
    }
    item("paper") {
        val paper = settings.paper

        fun change(transform: (PaperSettings) -> PaperSettings) = model.edit { it.copy(paper = transform(it.paper)) }
        PaperCard(title = stringResource(R.string.paper_title)) {
            SliderRow(stringResource(R.string.paper_grain), paper.grain, 0f..1f, { v -> change { it.copy(grain = v) } }, percent(paper.grain))
            Hairline()
            SliderRow(stringResource(R.string.paper_shadow), paper.shadow, 0f..1f, { v -> change { it.copy(shadow = v) } }, percent(paper.shadow))
        }
    }
}
