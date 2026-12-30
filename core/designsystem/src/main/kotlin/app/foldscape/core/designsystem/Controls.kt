package app.foldscape.core.designsystem

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** A group of related settings on one sheet. */
@Composable
fun PaperCard(
    modifier: Modifier = Modifier,
    title: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) = Surface(modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainer) {
    Column(Modifier.padding(horizontal = 18.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (title != null) {
            Text(title, Modifier.padding(bottom = 4.dp), style = MaterialTheme.typography.titleMedium)
        }
        content()
    }
}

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
        .heightIn(min = 52.dp)
        .toggleable(checked, role = Role.Switch, onValueChange = onChange),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(16.dp),
) {
    Column(Modifier.weight(1f)) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        if (detail != null) {
            Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    Switch(checked, onCheckedChange = null)
}

/**
 * A labelled slider with its value written out.
 *
 * @param whole snaps to whole numbers when true, for counting things.
 */
@Composable
fun SliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
    text: String,
    modifier: Modifier = Modifier,
    whole: Boolean = false,
    enabled: Boolean = true,
) = Column(modifier.fillMaxWidth().padding(top = 6.dp)) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Text(text, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    Slider(
        value = value.coerceIn(range),
        onValueChange = { onChange(if (whole) it.roundToInt().toFloat() else it) },
        modifier =
            Modifier.semantics {
                contentDescription = label
                stateDescription = text
            },
        enabled = enabled,
        valueRange = range,
    )
}

/** A row of mutually exclusive choices that scrolls when it does not fit. */
@Composable
fun <T> ChoiceRow(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    label: @Composable (T) -> String,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) = Row(
    modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState())
        .padding(contentPadding)
        .padding(vertical = 6.dp)
        .selectableGroup(),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
) {
    for (option in options) Pill(label(option), option == selected, { onSelect(option) })
}

/** One choice of a [ChoiceRow], also used for the studio's tabs. */
@Composable
fun Pill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    role: Role = Role.RadioButton,
) {
    val colors = MaterialTheme.colorScheme
    val fill = animateColorAsState(if (selected) colors.primary else colors.surfaceContainerHigh, label = "pill")
    val ink = animateColorAsState(if (selected) colors.onPrimary else colors.onSurface, label = "pillText")
    Box(
        modifier
            .heightIn(min = 46.dp)
            .widthIn(min = 56.dp)
            .clip(CircleShape)
            .background(fill.value)
            .selectable(selected, role = role, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, color = ink.value, style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center, maxLines = 1) }
}

/** A round button for a single short symbol. */
@Composable
fun RoundMark(
    symbol: String,
    modifier: Modifier = Modifier,
) = Box(
    modifier.size(28.dp).background(MaterialTheme.colorScheme.surfaceContainerHigh, CircleShape),
    contentAlignment = Alignment.Center,
) { Text(symbol, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant) }
