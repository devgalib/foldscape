package app.foldscape.feature.studio

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.ui.res.stringResource
import app.foldscape.core.designsystem.ChoiceRow
import app.foldscape.core.designsystem.PaperCard
import app.foldscape.core.designsystem.SliderRow
import app.foldscape.core.designsystem.ToggleRow
import app.foldscape.core.model.MotionSettings
import app.foldscape.core.model.PaperSettings
import app.foldscape.core.model.PowerProfile
import app.foldscape.core.model.WallpaperSettings

/** Movement, material and battery: how the scene feels, whatever it shows. */
internal fun LazyListScope.feelSection(
    model: StudioViewModel,
    settings: WallpaperSettings,
) {
    fun motion(transform: (MotionSettings) -> MotionSettings) = model.edit { it.copy(motion = transform(it.motion)) }

    fun paper(transform: (PaperSettings) -> PaperSettings) = model.edit { it.copy(paper = transform(it.paper)) }
    item("power") {
        PaperCard(title = stringResource(R.string.power_title)) {
            ChoiceRow(PowerProfile.entries, settings.power, { v -> model.edit { it.copy(power = v) } }, { stringResource(it.title) })
            Note(stringResource(settings.power.detail))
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
            ToggleRow(
                label = stringResource(R.string.motion_unfold),
                detail = stringResource(R.string.motion_unfold_note),
                checked = motion.unfoldOnWake,
                onChange = { v -> motion { it.copy(unfoldOnWake = v) } },
            )
            ToggleRow(
                label = stringResource(R.string.motion_tap),
                detail = stringResource(R.string.motion_tap_note),
                checked = motion.tapToTurnTime,
                onChange = { v -> motion { it.copy(tapToTurnTime = v) } },
            )
        }
    }
    item("paper") {
        val paper = settings.paper
        PaperCard(title = stringResource(R.string.paper_title)) {
            SliderRow(
                stringResource(R.string.paper_grain),
                paper.grain,
                0f..1f,
                { v -> paper { it.copy(grain = v) } },
                percent(paper.grain),
            )
            SliderRow(
                stringResource(R.string.paper_shadow),
                paper.shadow,
                0f..1f,
                { v -> paper { it.copy(shadow = v) } },
                percent(paper.shadow),
            )
        }
    }
}
