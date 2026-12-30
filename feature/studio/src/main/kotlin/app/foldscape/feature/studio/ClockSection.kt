package app.foldscape.feature.studio

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.ui.res.stringResource
import app.foldscape.core.designsystem.ChoiceRow
import app.foldscape.core.designsystem.PaperCard
import app.foldscape.core.designsystem.SliderRow
import app.foldscape.core.designsystem.ToggleRow
import app.foldscape.core.model.ClockSettings
import app.foldscape.core.model.ClockStyle
import app.foldscape.core.model.WallpaperSettings

internal fun LazyListScope.clockSection(
    model: StudioViewModel,
    settings: WallpaperSettings,
) {
    val clock = settings.clock

    fun change(transform: (ClockSettings) -> ClockSettings) = model.edit { it.copy(clock = transform(it.clock)) }
    item("clock") {
        PaperCard {
            ToggleRow(
                label = stringResource(R.string.clock_show),
                detail = stringResource(R.string.clock_show_note),
                checked = clock.enabled,
                onChange = { on -> change { it.copy(enabled = on) } },
            )
        }
    }
    if (!clock.enabled) return
    item("clock_style") {
        PaperCard(title = stringResource(R.string.clock_style)) {
            ChoiceRow(ClockStyle.entries, clock.style, { v -> change { it.copy(style = v) } }, { stringResource(it.title) })
            SliderRow(stringResource(R.string.clock_height), clock.position, 0.45f..0.88f, { v ->
                change {
                    it.copy(position = v)
                }
            }, percent(clock.position))
            SliderRow(
                stringResource(R.string.clock_size),
                clock.scale,
                0.6f..1.4f,
                { v -> change { it.copy(scale = snap(v)) } },
                times(clock.scale),
            )
            ToggleRow(stringResource(R.string.clock_date), clock.showDate, { v -> change { it.copy(showDate = v) } })
            ToggleRow(
                label = stringResource(R.string.clock_lock),
                detail = stringResource(R.string.clock_lock_note),
                checked = clock.hideOnLockScreen,
                onChange = { v -> change { it.copy(hideOnLockScreen = v) } },
            )
        }
    }
}
