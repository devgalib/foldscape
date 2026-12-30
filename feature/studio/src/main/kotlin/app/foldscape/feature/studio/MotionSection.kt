package app.foldscape.feature.studio

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.ui.res.stringResource
import app.foldscape.core.designsystem.Hairline
import app.foldscape.core.designsystem.PaperCard
import app.foldscape.core.designsystem.Segments
import app.foldscape.core.designsystem.SliderRow
import app.foldscape.core.designsystem.ToggleRow
import app.foldscape.core.model.MotionSettings
import app.foldscape.core.model.PowerProfile
import app.foldscape.core.model.WallpaperSettings

/** How lively the scene is, and what that may cost. */
internal fun LazyListScope.motionSection(
    model: StudioViewModel,
    settings: WallpaperSettings,
) {
    fun motion(transform: (MotionSettings) -> MotionSettings) = model.edit { it.copy(motion = transform(it.motion)) }

    item("power") {
        PaperCard(title = stringResource(R.string.power_title), note = stringResource(settings.power.detail)) {
            Segments(PowerProfile.entries, settings.power, { v -> model.edit { it.copy(power = v) } }, { stringResource(it.title) })
            Hairline()
            ToggleRow(
                label = stringResource(R.string.power_rest),
                detail = stringResource(R.string.power_rest_note),
                checked = settings.motion.rest,
                onChange = { v -> motion { it.copy(rest = v) } },
            )
        }
    }
    item("motion") {
        val motion = settings.motion
        PaperCard(title = stringResource(R.string.motion_title)) {
            SliderRow(
                stringResource(R.string.motion_speed),
                motion.speed,
                0f..2f,
                { v -> motion { it.copy(speed = snap(v)) } },
                times(motion.speed),
            )
            SliderRow(
                stringResource(R.string.motion_drift),
                motion.drift,
                0f..2f,
                { v -> motion { it.copy(drift = snap(v)) } },
                times(motion.drift),
            )
            SliderRow(stringResource(R.string.motion_parallax), motion.parallax, 0f..2f, { v ->
                motion {
                    it.copy(parallax = snap(v))
                }
            }, times(motion.parallax))
            SliderRow(
                stringResource(R.string.motion_tilt),
                motion.tilt,
                0f..2f,
                { v -> motion { it.copy(tilt = snap(v)) } },
                times(motion.tilt),
            )
            Hairline()
            ToggleRow(
                label = stringResource(R.string.motion_unfold),
                detail = stringResource(R.string.motion_unfold_note),
                checked = motion.unfoldOnWake,
                onChange = { v -> motion { it.copy(unfoldOnWake = v) } },
            )
            Hairline()
            ToggleRow(
                label = stringResource(R.string.motion_tap),
                detail = stringResource(R.string.motion_tap_note),
                checked = motion.tapToTurnTime,
                onChange = { v -> motion { it.copy(tapToTurnTime = v) } },
            )
        }
    }
}
