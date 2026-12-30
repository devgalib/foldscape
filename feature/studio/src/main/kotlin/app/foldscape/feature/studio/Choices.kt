package app.foldscape.feature.studio

import app.foldscape.core.model.Festivity
import app.foldscape.core.model.RareMoment
import app.foldscape.core.model.SkyMode
import app.foldscape.core.model.WallpaperSettings
import app.foldscape.core.model.WeatherMood

// Fireworks need the night and a rainbow needs the sun. Whatever was chosen last wins, and what
// stands in its way goes back to happening by itself.

internal fun WallpaperSettings.choose(hour: SkyMode) = released().copy(sky = hour)

internal fun WallpaperSettings.choose(mood: WeatherMood) = withoutMoment().copy(weather = mood.applyTo(weather))

internal fun WallpaperSettings.choose(moment: RareMoment) = (if (moment.isForced) released() else this).copy(rareMoment = moment)

internal fun WallpaperSettings.choose(day: Festivity) = (if (day == Festivity.NEW_YEAR) withoutMoment() else this).copy(festivity = day)

private val RareMoment.isForced get() = this != RareMoment.NATURE && this != RareMoment.NONE

private fun WallpaperSettings.withoutMoment() = if (rareMoment.isForced) copy(rareMoment = RareMoment.NATURE) else this

private fun WallpaperSettings.released() = withoutMoment().let { if (it.festivity == Festivity.NEW_YEAR) it.copy(festivity = Festivity.CALENDAR) else it }
