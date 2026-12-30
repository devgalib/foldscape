package app.foldscape.feature.studio

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.foldscape.core.designsystem.FoldIcons
import app.foldscape.core.designsystem.FoldSwitch
import app.foldscape.core.designsystem.Heading
import app.foldscape.core.designsystem.QuietButton
import app.foldscape.core.designsystem.SliderRow
import app.foldscape.core.designsystem.ToggleRow
import app.foldscape.core.model.WallpaperSettings
import app.foldscape.engine.theme.ActorSpec
import app.foldscape.engine.theme.ControlId
import app.foldscape.engine.theme.ControlKind
import app.foldscape.engine.theme.ControlSpec
import app.foldscape.engine.theme.ThemeManifest

/**
 * One card per actor of the current theme.
 *
 * Nothing here knows about cars or lighthouses. The cards are generated from the manifest that
 * drives the engine, so a new theme brings its own controls.
 */
internal fun LazyListScope.lifeSection(
    model: StudioViewModel,
    settings: WallpaperSettings,
    theme: ThemeManifest,
) {
    item("intro") { Heading(stringResource(R.string.life_title), note = stringResource(R.string.life_note, theme.name)) }
    itemsIndexed(theme.actors, key = { _, actor -> "${theme.id}/${actor.id}" }) { index, actor ->
        ActorCard(
            actor = actor,
            startOpen = index == 0,
            valueOf = {
                settings.controls[WallpaperSettings.controlKey(theme.id, actor.id, it.id.key)] ?: it.default
            },
            onChange = { control, value -> model.setControl(theme, actor, control, value) },
        )
    }
    if (settings.controls.keys.any { it.startsWith("${theme.id}/") }) {
        item("reset") {
            QuietButton(stringResource(R.string.life_reset, theme.name), { model.resetControls(theme) }, Modifier.fillMaxWidth(), FoldIcons.Reset)
        }
    }
}

@Composable
private fun ActorCard(
    actor: ActorSpec,
    startOpen: Boolean,
    valueOf: (ControlSpec) -> Float,
    onChange: (ControlSpec, Float) -> Unit,
) {
    var open by rememberSaveable { mutableStateOf(startOpen) }
    val switch = actor.controls.firstOrNull { it.id == ControlId.VISIBLE }
    val details = actor.controls.filter { it !== switch }
    val shown = switch == null || valueOf(switch) >= 0.5f
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainer) {
        Column {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable(enabled = details.isNotEmpty()) { open = !open }
                    .heightIn(min = 64.dp)
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(actor.name, style = MaterialTheme.typography.titleLarge)
                    Text(
                        if (shown) {
                            details
                                .filter {
                                    it.kind != ControlKind.TOGGLE || valueOf(it) >= 0.5f
                                }.map { describe(it, valueOf(it)) }
                                .joinToString("  ·  ")
                        } else {
                            stringResource(R.string.life_hidden)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (details.isNotEmpty() && shown) {
                    val turn by animateFloatAsState(if (open) 180f else 0f, label = "expand")
                    Icon(
                        FoldIcons.Expand,
                        contentDescription = stringResource(if (open) R.string.less else R.string.more),
                        modifier = Modifier.padding(horizontal = 12.dp).size(20.dp).rotate(turn),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (switch != null) {
                    FoldSwitch(shown, { onChange(switch, if (it) 1f else 0f) }, Modifier.semantics { contentDescription = actor.name })
                }
            }
            AnimatedVisibility(open && shown) {
                Column(Modifier.padding(start = 18.dp, end = 18.dp, bottom = 12.dp)) {
                    for (control in details) Control(control, valueOf(control)) { onChange(control, it) }
                }
            }
        }
    }
}

@Composable
private fun Control(
    control: ControlSpec,
    value: Float,
    onChange: (Float) -> Unit,
) = when (control.kind) {
    ControlKind.TOGGLE -> {
        ToggleRow(control.label, value >= 0.5f, { onChange(if (it) 1f else 0f) })
    }

    ControlKind.SLIDER -> {
        SliderRow(control.label, value, control.min..control.max, { onChange(snap(it)) }, times(value))
    }

    ControlKind.COUNT -> {
        SliderRow(control.label, value, control.min..control.max, onChange, value.toInt().toString(), whole = true)
    }
}

/** "3" for a count, "speed 1.5×" for a multiplier. */
@Composable
private fun describe(
    control: ControlSpec,
    value: Float,
): String =
    when (control.kind) {
        ControlKind.COUNT -> value.toInt().toString()
        ControlKind.SLIDER -> "${control.label} ${times(value)}"
        ControlKind.TOGGLE -> control.label
    }

/** Snaps to twentieths, so that the default can be found again by hand. */
internal fun snap(value: Float): Float = Math.round(value * 20f) / 20f

@Composable
internal fun times(value: Float): String {
    val locale = LocalConfiguration.current.locales[0]
    return String.format(locale, "%.2f", value).trimEnd('0').trimEnd('.', ',') + "×"
}

internal fun percent(value: Float): String = "${Math.round(value * 100f)}%"
