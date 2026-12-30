package app.foldscape.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Dark glass that stays readable on any picture, whatever its colours. */
val Glass = Color(0x80101416)
val OnGlass = Color(0xFFF7F3EA)

/** The one thing to do next. */
@Composable
fun SolidButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) = Capsule(
    text,
    onClick,
    modifier.background(MaterialTheme.colorScheme.onBackground.copy(alpha = if (enabled) 1f else 0.4f), CircleShape),
    MaterialTheme.colorScheme.background,
    icon,
    enabled,
)

/** Anything else that can be done. */
@Composable
fun QuietButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
) = Capsule(
    text,
    onClick,
    modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh, CircleShape),
    MaterialTheme.colorScheme.onSurface,
    icon,
)

/** A button on top of a picture. */
@Composable
fun GlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
) = Capsule(text, onClick, modifier.background(Glass, CircleShape).border(1.dp, OnGlass.copy(alpha = 0.18f), CircleShape), OnGlass, icon)

@Composable
private fun Capsule(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier,
    ink: Color,
    icon: ImageVector?,
    enabled: Boolean = true,
) = Row(
    modifier
        .clip(CircleShape)
        .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
        .heightIn(min = 50.dp)
        .padding(horizontal = 22.dp),
    horizontalArrangement = Arrangement.spacedBy(9.dp, Alignment.CenterHorizontally),
    verticalAlignment = Alignment.CenterVertically,
) {
    if (icon != null) Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp), tint = ink)
    Text(text, color = ink, style = MaterialTheme.typography.labelLarge, maxLines = 1)
}

/**
 * A round button with one icon.
 *
 * @param glass for use on top of a picture
 */
@Composable
fun IconDisc(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    glass: Boolean = false,
    size: Dp = 46.dp,
) = Box(
    modifier
        .size(size)
        .clip(CircleShape)
        .background(if (glass) Glass else MaterialTheme.colorScheme.surfaceContainerHigh)
        .clickable(role = Role.Button, onClickLabel = label, onClick = onClick),
    contentAlignment = Alignment.Center,
) { Icon(icon, contentDescription = label, modifier = Modifier.size(22.dp), tint = if (glass) OnGlass else MaterialTheme.colorScheme.onSurface) }
