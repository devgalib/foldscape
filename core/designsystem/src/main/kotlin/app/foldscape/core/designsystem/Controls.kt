package app.foldscape.core.designsystem

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** A title with an optional sentence under it. */
@Composable
fun Heading(
    text: String,
    modifier: Modifier = Modifier,
    note: String? = null,
) = Column(modifier.padding(bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
    Text(text, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall)
    if (note != null) Text(note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** A group of related settings on one sheet. */
@Composable
fun PaperCard(
    modifier: Modifier = Modifier,
    title: String? = null,
    note: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) = Column(modifier.fillMaxWidth()) {
    if (title != null) Heading(title, note = note)
    Surface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainer) {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 8.dp), content = content)
    }
}

/** A hairline between two rows of a [PaperCard]. */
@Composable
fun Hairline() = HorizontalDivider(thickness = 0.7.dp, color = MaterialTheme.colorScheme.outlineVariant)

/** A labelled switch. The whole row is the touch target. */
@Composable
fun ToggleRow(
    label: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    detail: String? = null,
) = Row(
    modifier
        .fillMaxWidth()
        .heightIn(min = 58.dp)
        .toggleable(checked, role = Role.Switch, onValueChange = onChange)
        .padding(vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(16.dp),
) {
    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        if (detail != null) Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    FoldSwitch(checked, null)
}

@Composable
fun FoldSwitch(
    checked: Boolean,
    onChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Switch(
        checked,
        onCheckedChange = onChange,
        modifier = modifier,
        // One size of thumb for both states.
        thumbContent = { Box(Modifier.size(16.dp)) },
        colors =
            SwitchDefaults.colors(
                checkedThumbColor = colors.onPrimary,
                checkedTrackColor = colors.primary,
                uncheckedThumbColor = colors.onSurfaceVariant,
                uncheckedTrackColor = colors.surfaceContainerHighest,
                uncheckedBorderColor = Color.Transparent,
            ),
    )
}

/**
 * A labelled slider with its value written out.
 *
 * @param whole snaps to whole numbers when true, for counting things.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
    text: String,
    modifier: Modifier = Modifier,
    whole: Boolean = false,
) = Column(modifier.fillMaxWidth().padding(top = 12.dp)) {
    val colors = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Text(text, style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
    }
    val at = value.coerceIn(range)
    val share = (at - range.start) / (range.endInclusive - range.start)
    Slider(
        value = at,
        onValueChange = { onChange(if (whole) it.roundToInt().toFloat() else it) },
        modifier =
            Modifier.height(40.dp).semantics {
                contentDescription = label
                stateDescription = text
            },
        valueRange = range,
        thumb = {
            Box(
                Modifier
                    .size(
                        22.dp,
                    ).shadow(3.dp, CircleShape)
                    .background(colors.onBackground, CircleShape)
                    .padding(7.dp)
                    .background(colors.primary, CircleShape),
            )
        },
        track = {
            Box(
                Modifier.fillMaxWidth().height(4.dp).drawBehind {
                    val round = CornerRadius(size.height / 2f)
                    val filled = size.width * share
                    drawRoundRect(colors.surfaceContainerHighest, cornerRadius = round)
                    val start = if (layoutDirection == LayoutDirection.Ltr) 0f else size.width - filled
                    drawRoundRect(colors.primary, Offset(start, 0f), Size(filled, size.height), round)
                },
            )
        },
    )
}

/** Two to four exclusive choices side by side. A lighter piece slides under the chosen one. */
@Composable
fun <T> Segments(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    label: @Composable (T) -> String,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp)
            .height(46.dp)
            .background(colors.surfaceContainerHighest, CircleShape)
            .padding(4.dp),
    ) {
        val width = maxWidth / options.size
        val x by animateDpAsState(width * options.indexOf(selected).coerceAtLeast(0), spring(stiffness = Spring.StiffnessMediumLow), label = "segment")
        Box(
            Modifier
                .offset(x = x)
                .width(width)
                .fillMaxHeight()
                .shadow(2.dp, CircleShape)
                .background(colors.onBackground, CircleShape),
        )
        Row(Modifier.fillMaxWidth().fillMaxHeight().selectableGroup()) {
            for (option in options) {
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .selectable(option == selected, role = Role.RadioButton, onClick = { onSelect(option) })
                        .padding(horizontal = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        label(option),
                        color = if (option == selected) colors.background else colors.onSurfaceVariant,
                        style = MaterialTheme.typography.labelMedium,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
