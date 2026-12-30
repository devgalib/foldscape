package app.foldscape.core.designsystem

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * A choice that shows what it does.
 *
 * The picture may arrive late. Until then the card keeps its size, so nothing jumps.
 */
@Composable
fun PictureCard(
    picture: ImageBitmap?,
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    width: Dp,
    modifier: Modifier = Modifier,
    detail: String? = null,
    ratio: Float = 0.8f,
) {
    val colors = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.medium
    val frame by animateDpAsState(if (selected) 3.dp else 1.dp, label = "frame")
    val rim by animateColorAsState(if (selected) colors.primary else colors.outlineVariant, label = "rim")
    Column(modifier.width(width).clip(shape).selectable(selected, role = Role.RadioButton, onClick = onClick)) {
        Box(Modifier.aspectRatio(ratio).clip(shape).background(colors.surfaceContainerHigh)) {
            Crossfade(picture, label = "picture") {
                if (it != null) Image(it, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            }
            Box(Modifier.fillMaxSize().border(frame, rim, shape))
            if (selected) Tick(Modifier.align(Alignment.TopEnd).padding(8.dp))
        }
        Text(
            title,
            Modifier.padding(start = 4.dp, end = 4.dp, top = 8.dp, bottom = if (detail == null) 4.dp else 0.dp),
            color = if (selected) colors.primary else colors.onSurface,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (detail != null) {
            Text(
                detail,
                Modifier.padding(start = 4.dp, end = 4.dp, bottom = 4.dp),
                color = colors.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
                minLines = 2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Says "chosen" without relying on colour. */
@Composable
private fun Tick(modifier: Modifier) {
    val ink = MaterialTheme.colorScheme.onPrimary
    Box(
        modifier.size(24.dp).background(MaterialTheme.colorScheme.primary, CircleShape).drawBehind {
            val stroke = 2.2.dp.toPx()
            val bend = Offset(size.width * 0.44f, size.height * 0.66f)
            drawLine(ink, Offset(size.width * 0.29f, size.height * 0.51f), bend, stroke, StrokeCap.Round)
            drawLine(ink, bend, Offset(size.width * 0.71f, size.height * 0.36f), stroke, StrokeCap.Round)
        },
    )
}
