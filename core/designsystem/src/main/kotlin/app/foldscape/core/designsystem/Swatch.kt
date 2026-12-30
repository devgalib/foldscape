package app.foldscape.core.designsystem

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

private val WHEEL = List(7) { Color.hsv(it * 60f % 360f, 0.55f, 0.85f) }

/**
 * A round patch of colour to choose.
 *
 * @param rgb the colour, or null for a colour wheel that stands for "any"
 * @param name read aloud, since a colour alone says nothing to a screen reader
 */
@Composable
fun Swatch(
    rgb: Int?,
    name: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val ring = if (selected) Modifier.border(3.dp, colors.primary, CircleShape) else Modifier
    Canvas(
        modifier
            .size(48.dp)
            .clip(CircleShape)
            .then(ring)
            .selectable(selected, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = name }
            .padding(6.dp),
    ) {
        if (rgb == null) {
            drawCircle(Brush.sweepGradient(WHEEL))
        } else {
            drawCircle(Color(0xFF000000L or rgb.toLong()))
        }
        // Keeps dark patches visible on a dark sheet, and light ones on a light sheet.
        drawCircle(colors.outline.copy(alpha = 0.6f), style = Stroke(1.dp.toPx()))
    }
}
