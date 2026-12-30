package app.foldscape.core.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * The icons of the app, drawn with one pen on a 24-unit grid.
 *
 * There are about twenty, so they are cheaper as path strings than as a library.
 */
object FoldIcons {
    val Colours = icon("M12 3.5C12 3.5 5.5 10.2 5.5 14.4a6.5 6.5 0 0 0 13 0C18.5 10.2 12 3.5 12 3.5Z M8.8 14.8a3.3 3.3 0 0 0 2.8 2.9")
    val Life = icon("M5.2 18.6C4.2 9.4 10 4.6 19.5 4.5C19.9 14 15 19.6 7.4 18.4 M4.5 20.8C6.6 15.6 9.8 12.4 14.3 10")
    val Sky = icon("M3 18.5h18 M6.5 18.5a5.5 5.5 0 0 1 11 0 M12 5.2v3.2 M4.7 9.8l2.2 1.9 M19.3 9.8l-2.2 1.9")
    val Moments =
        icon("M11 4.5C11.6 9.8 13.7 11.9 19 12.5C13.7 13.1 11.6 15.2 11 20.5C10.4 15.2 8.3 13.1 3 12.5C8.3 11.9 10.4 9.8 11 4.5Z M18.8 3.2v4 M16.8 5.2h4")
    val Clock = icon("M12 3.5a8.5 8.5 0 1 0 0 17a8.5 8.5 0 1 0 0-17Z M12 7.4V12l3.1 2")
    val Motion = icon("M3 8.6h10.6a2.6 2.6 0 1 0-2.5-3.4 M3 12.6h15a2.7 2.7 0 1 1-2.6 3.5 M3 16.6h7a2.3 2.3 0 1 1-2.2 3")
    val Customise =
        icon(
            "M4 8h8.4 M17.6 8H20 M15 5.4a2.6 2.6 0 1 0 0 5.2a2.6 2.6 0 1 0 0-5.2Z M4 16h2.4 M11.6 16H20 M9 13.4a2.6 2.6 0 1 0 0 5.2a2.6 2.6 0 1 0 0-5.2Z",
        )
    val Back = icon("M14.5 5.5L8 12l6.5 6.5", mirrored = true)
    val Close = icon("M6.2 6.2l11.6 11.6 M17.8 6.2L6.2 17.8")
    val Camera =
        icon(
            "M4.4 8.4h3L9 6h6l1.6 2.4h3A1.4 1.4 0 0 1 21 9.8v7.8a1.4 1.4 0 0 1-1.4 1.4H4.4A1.4 1.4 0 0 1 3 17.6V9.800a1.4 1.4 0 0 1 1.4-1.4Z " +
                "M12 10.2a3.3 3.3 0 1 0 0 6.6a3.3 3.3 0 1 0 0-6.6Z",
        )
    val Bookmark = icon("M7.4 4h9.2A1.4 1.4 0 0 1 18 5.4V20l-6-4.2L6 20V5.400A1.4 1.4 0 0 1 7.4 4Z")
    val Share = icon("M12 14.500V4.2 M8.2 7.600L12 4l3.8 3.6 M7 11H5.500v9h13v-9H17")
    val Download = icon("M12 4v10.6 M8 11l4 3.800l4-3.8 M5 19.500h14")
    val Lock =
        icon(
            "M7.4 11h9.200A1.4 1.4 0 0 1 18 12.400v6.200A1.4 1.4 0 0 1 16.6 20H7.400A1.4 1.4 0 0 1 6 18.600v-6.200A1.4 1.4 0 0 1 7.4 11Z M8.5 11V8a3.5 3.5 0 0 1 7 0v3",
        )
    val More = icon("M12 5.500h.01 M12 12h.01 M12 18.500h.01", pen = 2.6f)
    val Check = icon("M5.5 12.600l4.2 4.200L18.5 7.6", pen = 2f)
    val Plus = icon("M12 5v14 M5 12h14")
    val Expand = icon("M6 9.500l6 6l6-6")
    val Place =
        icon("M12 20.800C12 20.8 5.5 14.7 5.5 9.900a6.5 6.5 0 0 1 13 0C18.5 14.7 12 20.8 12 20.800Z M12 7.700a2.2 2.2 0 1 0 0 4.400a2.2 2.2 0 1 0 0-4.400Z")
    val Reset = icon("M5 12a7 7 0 1 0 2.3-5.2 M7.2 3.400v3.700h3.7")

    private fun icon(
        path: String,
        pen: Float = 1.5f,
        mirrored: Boolean = false,
    ): ImageVector =
        ImageVector
            .Builder(defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f, autoMirror = mirrored)
            .addPath(
                pathData = addPathNodes(path),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = pen,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ).build()
}
