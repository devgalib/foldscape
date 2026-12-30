package app.foldscape.feature.studio

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import app.foldscape.core.astro.SpecialDay
import app.foldscape.core.astro.SpecialDays
import app.foldscape.core.designsystem.PaperCard
import app.foldscape.core.designsystem.ToggleRow
import app.foldscape.core.model.Festivity
import app.foldscape.core.model.RareMoment
import app.foldscape.core.model.SkyMode
import app.foldscape.core.model.WallpaperSettings
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** What does not happen every day. */
internal fun LazyListScope.momentSection(
    model: StudioViewModel,
    settings: WallpaperSettings,
) {
    item("rare") {
        PictureRow(
            title = stringResource(R.string.rare_title),
            options = RareMoment.entries,
            selected = settings.rareMoment,
            label = { stringResource(it.title) },
            settingsFor = { settings.fair().copy(sky = SkyMode.DUSK, rareMoment = if (it == RareMoment.NATURE) RareMoment.NONE else it) },
            model = model,
            onSelect = { choice -> model.edit { it.choose(choice) } },
            note = stringResource(settings.rareMoment.detail),
        )
    }
    item("festivity") {
        PictureRow(
            title = stringResource(R.string.festivity_title),
            options = Festivity.entries,
            selected = settings.festivity,
            label = { stringResource(it.title) },
            settingsFor = {
                val hour = if (it == Festivity.EID || it == Festivity.NEW_YEAR) SkyMode.NIGHT else SkyMode.DUSK
                settings.fair().copy(sky = hour, festivity = it)
            },
            model = model,
            onSelect = { choice -> model.edit { it.choose(choice) } },
            note = festivityNote(settings.festivity),
        )
    }
    item("stars") {
        PaperCard {
            ToggleRow(
                label = stringResource(R.string.stars_shooting),
                detail = stringResource(R.string.stars_shooting_note),
                checked = settings.shootingStars,
                onChange = { on -> model.edit { it.copy(shootingStars = on) } },
            )
        }
    }
}

@Composable
private fun festivityNote(choice: Festivity): String =
    when (choice) {
        Festivity.CALENDAR -> {
            val today = LocalDate.now()
            val eid = remember(today) { SpecialDays.next(SpecialDay.EID, today) }
            val format = DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(LocalConfiguration.current.locales[0])
            listOfNotNull(
                stringResource(R.string.festivity_calendar_note),
                eid?.let { stringResource(R.string.festivity_next_eid, format.format(it)) },
            ).joinToString(" ")
        }

        Festivity.EID -> {
            stringResource(R.string.festivity_eid_note)
        }

        Festivity.NEW_YEAR -> {
            stringResource(R.string.festivity_new_year_note)
        }

        Festivity.NONE -> {
            stringResource(R.string.festivity_none_note)
        }
    }
