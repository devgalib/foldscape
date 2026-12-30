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
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Colours of a gallery at night, and of one with daylight.
 *
 * Walls stay quiet so that the pictures are the most colourful thing in the room. Brass marks what
 * is chosen and nothing else. The one button that matters is filled with the colour of the text.
 */
private val Evening =
    darkColorScheme(
        primary = Color(0xFFDDBE8F),
        onPrimary = Color(0xFF2B1F0B),
        primaryContainer = Color(0xFF35301F),
        onPrimaryContainer = Color(0xFFF1DDBC),
        secondary = Color(0xFFB9C3C7),
        onSecondary = Color(0xFF1B2326),
        secondaryContainer = Color(0xFF282D31),
        onSecondaryContainer = Color(0xFFE6E4DE),
        background = Color(0xFF0E1113),
        onBackground = Color(0xFFF2EDE3),
        surface = Color(0xFF0E1113),
        onSurface = Color(0xFFF2EDE3),
        surfaceVariant = Color(0xFF2A2F33),
        onSurfaceVariant = Color(0xFFA6A9A8),
        surfaceContainerLow = Color(0xFF15191C),
        surfaceContainer = Color(0xFF191D21),
        surfaceContainerHigh = Color(0xFF23282C),
        surfaceContainerHighest = Color(0xFF2D3337),
        inverseSurface = Color(0xFFF2EDE3),
        inverseOnSurface = Color(0xFF15181A),
        inversePrimary = Color(0xFF7D5A28),
        outline = Color(0xFF6C7173),
        outlineVariant = Color(0xFF2E3438),
    )

private val Daylight =
    lightColorScheme(
        primary = Color(0xFF80592A),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFF0E3CE),
        onPrimaryContainer = Color(0xFF3A2609),
        secondary = Color(0xFF4F5A5E),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFE9E3D8),
        onSecondaryContainer = Color(0xFF24282A),
        background = Color(0xFFF8F5EF),
        onBackground = Color(0xFF1B1E20),
        surface = Color(0xFFF8F5EF),
        onSurface = Color(0xFF1B1E20),
        surfaceVariant = Color(0xFFE6E0D4),
        onSurfaceVariant = Color(0xFF61646A),
        surfaceContainerLow = Color(0xFFFCFAF6),
        surfaceContainer = Color(0xFFFFFEFB),
        surfaceContainerHigh = Color(0xFFEFEAE0),
        surfaceContainerHighest = Color(0xFFE6E0D4),
        inverseSurface = Color(0xFF1B1E20),
        inverseOnSurface = Color(0xFFF8F5EF),
        inversePrimary = Color(0xFFDDBE8F),
        outline = Color(0xFF8B8C88),
        outlineVariant = Color(0xFFE0D9CB),
    )

/** For names and titles. Everything that is read or pressed uses the font of the system. */
private val Serif =
    FontFamily(
        Font(R.font.title_light, FontWeight.Light),
        Font(R.font.title_regular, FontWeight.Normal),
    )

private val Type =
    Typography(
        displayLarge = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Light, fontSize = 44.sp, lineHeight = 48.sp, letterSpacing = (-0.8).sp),
        displaySmall = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Light, fontSize = 30.sp, lineHeight = 36.sp, letterSpacing = (-0.4).sp),
        headlineSmall = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Light, fontSize = 25.sp, lineHeight = 31.sp, letterSpacing = (-0.3).sp),
        titleLarge = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Normal, fontSize = 19.sp, lineHeight = 24.sp, letterSpacing = (-0.1).sp),
        titleMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 16.sp, lineHeight = 22.sp),
        titleSmall = TextStyle(fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 19.sp),
        bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 23.sp),
        bodyMedium = TextStyle(fontSize = 15.sp, lineHeight = 21.sp),
        bodySmall = TextStyle(fontSize = 13.sp, lineHeight = 18.sp),
        labelLarge = TextStyle(fontWeight = FontWeight.Medium, fontSize = 15.sp, lineHeight = 20.sp),
        labelMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 13.sp, lineHeight = 18.sp),
        labelSmall = TextStyle(fontWeight = FontWeight.Medium, fontSize = 11.5.sp, lineHeight = 15.sp),
    )

private val Corners =
    Shapes(
        extraSmall = RoundedCornerShape(14.dp),
        small = RoundedCornerShape(10.dp),
        medium = RoundedCornerShape(16.dp),
        large = RoundedCornerShape(22.dp),
        extraLarge = RoundedCornerShape(30.dp),
    )

@Composable
fun FoldscapeTheme(
    dark: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) = MaterialTheme(colorScheme = if (dark) Evening else Daylight, typography = Type, shapes = Corners, content = content)
