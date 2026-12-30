package app.foldscape.core.designsystem

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * A small picture of what a choice does, with its name below.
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
    ratio: Float = 0.78f,
) {
    val colors = MaterialTheme.colorScheme
    Column(modifier.width(width).clip(MaterialTheme.shapes.medium).selectable(selected, role = Role.RadioButton, onClick = onClick)) {
        Framed(picture, selected, MaterialTheme.shapes.medium, Modifier.aspectRatio(ratio))
        Text(
            title,
            Modifier.padding(top = 8.dp, bottom = 4.dp).align(Alignment.CenterHorizontally),
            color = if (selected) colors.onSurface else colors.onSurfaceVariant,
            style = MaterialTheme.typography.labelMedium,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** A tall picture that carries its own title, like a poster. */
@Composable
fun PosterCard(
    picture: ImageBitmap?,
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    width: Dp,
    modifier: Modifier = Modifier,
    detail: String? = null,
    ratio: Float = 0.667f,
    corner: @Composable BoxScope.() -> Unit = {},
) = Framed(
    picture,
    selected,
    MaterialTheme.shapes.large,
    modifier
        .width(width)
        .aspectRatio(ratio)
        .clip(MaterialTheme.shapes.large)
        .selectable(selected, role = Role.RadioButton, onClick = onClick),
) {
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.52f to Color.Transparent, 1f to Color(0xD9080B0D))))
    Column(Modifier.align(Alignment.BottomStart).padding(14.dp), verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(title, color = OnGlass, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (detail != null) {
            Text(detail, color = OnGlass.copy(alpha = 0.72f), style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
    corner()
}

@Composable
private fun Framed(
    picture: ImageBitmap?,
    selected: Boolean,
    shape: Shape,
    modifier: Modifier,
    content: @Composable BoxScope.() -> Unit = {},
) {
    val colors = MaterialTheme.colorScheme
    val rim by animateColorAsState(if (selected) colors.primary else colors.onSurface.copy(alpha = 0.08f), label = "rim")
    Box(modifier.clip(shape).background(colors.surfaceContainerHigh)) {
        Crossfade(picture, label = "picture") {
            if (it != null) Image(it, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }
        content()
        Box(Modifier.fillMaxSize().border(if (selected) 2.5.dp else 1.dp, rim, shape))
        // Says "chosen" without relying on colour.
        if (selected) {
            Box(
                Modifier
                    .align(Alignment.TopStart)
                    .padding(9.dp)
                    .size(24.dp)
                    .background(colors.primary, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(FoldIcons.Check, contentDescription = null, modifier = Modifier.size(15.dp), tint = colors.onPrimary)
            }
        }
    }
}
