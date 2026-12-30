package app.foldscape.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Colours of the studio: dusk ink and warm paper.
 *
 * Surfaces stay close to neutral so that the landscape above them is the most colourful thing on
 * screen. Amber is reserved for the one thing that is selected or that should be pressed next.
 */
private val Dusk =
    darkColorScheme(
        primary = Color(0xFFF0B876),
        onPrimary = Color(0xFF3B2408),
        primaryContainer = Color(0xFF4A3520),
        onPrimaryContainer = Color(0xFFFFDDB8),
        secondary = Color(0xFF9DB9C9),
        onSecondary = Color(0xFF11262F),
        secondaryContainer = Color(0xFF303B48),
        onSecondaryContainer = Color(0xFFDDE4EA),
        background = Color(0xFF11171F),
        onBackground = Color(0xFFECE6DB),
        surface = Color(0xFF11171F),
        onSurface = Color(0xFFECE6DB),
        surfaceVariant = Color(0xFF2B3542),
        onSurfaceVariant = Color(0xFFA9B1BB),
        surfaceContainer = Color(0xFF1A222D),
        surfaceContainerHigh = Color(0xFF232D3A),
        outline = Color(0xFF6F7985),
        outlineVariant = Color(0xFF303B48),
    )

private val Paper =
    lightColorScheme(
        primary = Color(0xFF8F5414),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFF7DDBE),
        onPrimaryContainer = Color(0xFF3B2204),
        secondary = Color(0xFF45616F),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFE3DDD0),
        onSecondaryContainer = Color(0xFF2B3036),
        background = Color(0xFFF6F2EA),
        onBackground = Color(0xFF22262B),
        surface = Color(0xFFF6F2EA),
        onSurface = Color(0xFF22262B),
        surfaceVariant = Color(0xFFE3DDD0),
        onSurfaceVariant = Color(0xFF5B6068),
        surfaceContainer = Color(0xFFFFFDF8),
        surfaceContainerHigh = Color(0xFFEDE7DB),
        outline = Color(0xFF868A90),
        outlineVariant = Color(0xFFDCD5C7),
    )

private val Type =
    Typography(
        headlineSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 28.sp, letterSpacing = (-0.2).sp),
        titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
        titleSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
        bodyLarge = TextStyle(fontSize = 15.sp, lineHeight = 21.sp),
        bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
        bodySmall = TextStyle(fontSize = 13.sp, lineHeight = 18.sp),
        labelLarge = TextStyle(fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp),
        labelMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 13.sp, lineHeight = 18.sp),
    )

private val Corners =
    Shapes(
        small = RoundedCornerShape(10.dp),
        medium = RoundedCornerShape(16.dp),
        large = RoundedCornerShape(22.dp),
        extraLarge = RoundedCornerShape(28.dp),
    )

@Composable
fun FoldscapeTheme(
    dark: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) = MaterialTheme(colorScheme = if (dark) Dusk else Paper, typography = Type, shapes = Corners, content = content)
