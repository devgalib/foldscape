package app.foldscape.feature.studio

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.foldscape.core.astro.SpecialDay
import app.foldscape.core.astro.SpecialDays
import app.foldscape.core.designsystem.PaperCard
import app.foldscape.core.designsystem.SliderRow
import app.foldscape.core.designsystem.ToggleRow
import app.foldscape.core.model.Festivity
import app.foldscape.core.model.Place
import app.foldscape.core.model.SkyMode
import app.foldscape.core.model.WallpaperSettings
import app.foldscape.core.model.WeatherMood
import app.foldscape.core.model.WeatherSettings
import app.foldscape.engine.theme.ThemeManifest
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

internal fun LazyListScope.skySection(
    model: StudioViewModel,
    settings: WallpaperSettings,
    theme: ThemeManifest,
) {
    item("time") {
        PictureRow(
            title = stringResource(R.string.sky_title),
            options = SkyMode.entries,
            selected = settings.sky,
            label = { stringResource(it.title) },
            settingsFor = { settings.copy(sky = it, weather = PREVIEW_WEATHER.copy(place = if (it == SkyMode.LIVE) settings.weather.place else null)) },
            model = model,
            onSelect = { mode -> model.edit { it.copy(sky = mode) } },
            note = stringResource(if (settings.sky == SkyMode.LIVE) R.string.sky_live_note else R.string.sky_fixed_note),
        )
    }
    item("mood") {
        PictureRow(
            title = stringResource(R.string.weather_title),
            options = WeatherMood.entries,
            selected = WeatherMood.of(settings.weather),
            label = { stringResource(it.title) },
            settingsFor = { settings.copy(sky = PREVIEW_HOUR, weather = it.applyTo(WeatherSettings())) },
            model = model,
            onSelect = { mood -> model.edit { it.copy(weather = mood.applyTo(it.weather)) } },
        )
    }
    item("weather") { WeatherCard(model, settings.weather, theme) }
    item("festivity") {
        PictureRow(
            title = stringResource(R.string.festivity_title),
            options = Festivity.entries,
            selected = settings.festivity,
            label = { stringResource(it.title) },
            settingsFor = {
                val hour = if (it == Festivity.EID || it == Festivity.NEW_YEAR) SkyMode.NIGHT else SkyMode.DUSK
                settings.copy(sky = hour, weather = PREVIEW_WEATHER, festivity = it)
            },
            model = model,
            onSelect = { choice -> model.edit { it.copy(festivity = choice) } },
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

@Composable
private fun WeatherCard(
    model: StudioViewModel,
    weather: WeatherSettings,
    theme: ThemeManifest,
) = PaperCard {
    fun change(transform: (WeatherSettings) -> WeatherSettings) = model.edit { it.copy(weather = transform(it.weather)) }
    ToggleRow(
        label = stringResource(R.string.weather_live),
        detail = stringResource(R.string.weather_live_note),
        checked = weather.live,
        onChange = { live -> change { it.copy(live = live) } },
    )
    val spot = theme.place
    if (spot != null && !(weather.live && weather.place?.name == spot.name)) {
        FilledTonalButton(onClick = { model.choosePlace(Place(spot.name, spot.latitude, spot.longitude), live = true) }) {
            Text(stringResource(R.string.weather_there, spot.name))
        }
    }
    if (weather.live) {
        PlacePicker(model, weather)
    } else {
        var open by rememberSaveable { mutableStateOf(false) }
        TextButton(onClick = { open = !open }) { Text(stringResource(if (open) R.string.weather_adjust_less else R.string.weather_adjust)) }
        AnimatedVisibility(open) {
            Column {
                SliderRow(stringResource(R.string.weather_clouds), weather.clouds, 0f..1f, { v -> change { it.copy(clouds = v) } }, percent(weather.clouds))
                SliderRow(stringResource(R.string.weather_rain), weather.rain, 0f..1f, { v -> change { it.copy(rain = v) } }, percent(weather.rain))
                SliderRow(stringResource(R.string.weather_snow), weather.snow, 0f..1f, { v -> change { it.copy(snow = v) } }, percent(weather.snow))
                SliderRow(stringResource(R.string.weather_fog), weather.fog, 0f..1f, { v -> change { it.copy(fog = v) } }, percent(weather.fog))
                ToggleRow(stringResource(R.string.weather_storm), weather.storm, { v -> change { it.copy(storm = v) } })
            }
        }
    }
}

/** Finds a town by name, or asks for the approximate location if the user prefers. */
@Composable
private fun PlacePicker(
    model: StudioViewModel,
    weather: WeatherSettings,
) {
    val search by model.search.collectAsStateWithLifecycle()
    val report by model.report.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    val here = stringResource(R.string.place_here)
    val permission =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { model.useDeviceLocation(here) }

    val place = weather.place
    if (place == null) {
        Note(stringResource(R.string.place_missing))
    } else {
        val temperature = report?.let { stringResource(R.string.place_temperature, Math.round(it.temperatureCelsius)) }
        Text(listOfNotNull(place.name, temperature).joinToString("  ·  "), style = MaterialTheme.typography.titleSmall)
    }
    OutlinedTextField(
        value = query,
        onValueChange = {
            query = it
            model.searchPlaces(it)
        },
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        label = { Text(stringResource(R.string.place_search)) },
        singleLine = true,
        shape = MaterialTheme.shapes.medium,
    )
    when (val state = search) {
        PlaceSearch.Idle -> {
            Unit
        }

        PlaceSearch.Busy -> {
            Note(stringResource(R.string.place_busy))
        }

        PlaceSearch.Offline -> {
            Note(stringResource(R.string.place_offline))
        }

        PlaceSearch.NoLocation -> {
            Note(stringResource(R.string.place_no_location))
        }

        is PlaceSearch.Results -> {
            if (state.places.isEmpty()) Note(stringResource(R.string.place_none))
            for (found in state.places) {
                Text(
                    found.name,
                    Modifier
                        .fillMaxWidth()
                        .clickable {
                            query = ""
                            model.choosePlace(found)
                        }.padding(vertical = 12.dp),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
    }
    TextButton(
        onClick = {
            if (model.graph.location.isPermitted()) model.useDeviceLocation(here) else permission.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
        },
    ) { Text(stringResource(R.string.place_use_location)) }
    Note(stringResource(R.string.weather_credit))
}

@Composable
internal fun Note(
    text: String,
    modifier: Modifier = Modifier,
) = Text(
    text,
    modifier.padding(vertical = 4.dp),
    style = MaterialTheme.typography.bodySmall,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
)
