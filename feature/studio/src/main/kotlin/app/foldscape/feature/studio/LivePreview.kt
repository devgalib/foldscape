package app.foldscape.feature.studio

import android.view.SurfaceHolder
import android.view.SurfaceView
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LifecycleStartEffect
import app.foldscape.wallpaper.Stage
import app.foldscape.wallpaper.StageGraph
import app.foldscape.wallpaper.SystemConditions

/**
 * The wallpaper itself, running inside the app.
 *
 * Dragging sideways stands in for swiping between home screens and a tap for tapping empty
 * wallpaper. It obeys the same frame budget as the real one and stops when the app is hidden.
 */
@Composable
internal fun LivePreview(
    graph: StageGraph,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val stage = remember { Stage(context, graph, SystemConditions(context)) }
    val scroll = remember { mutableFloatStateOf(0.5f) }
    DisposableEffect(stage) { onDispose { stage.release() } }
    LifecycleStartEffect(stage) {
        stage.setVisible(true)
        onStopOrDispose { stage.setVisible(false) }
    }
    AndroidView(
        factory = {
            SurfaceView(it).apply {
                holder.addCallback(
                    object : SurfaceHolder.Callback {
                        override fun surfaceCreated(holder: SurfaceHolder) = Unit

                        override fun surfaceChanged(
                            holder: SurfaceHolder,
                            format: Int,
                            width: Int,
                            height: Int,
                        ) = stage.setSurface(holder.surface, width, height)

                        override fun surfaceDestroyed(holder: SurfaceHolder) = stage.clearSurface()
                    },
                )
            }
        },
        modifier =
            modifier
                .pointerInput(stage) { detectTapGestures { stage.onTap(it.x / size.width, 1f - it.y / size.height) } }
                .pointerInput(stage) {
                    detectHorizontalDragGestures { change, amount ->
                        change.consume()
                        // One full swipe travels a little less than one home screen.
                        scroll.floatValue = (scroll.floatValue - amount / size.width * 0.3f).coerceIn(0f, 1f)
                        stage.setScroll(scroll.floatValue)
                    }
                },
    )
}
