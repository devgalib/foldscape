package app.foldscape.feature.studio

import android.content.Context
import android.view.SurfaceHolder
import android.view.SurfaceView
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LifecycleStartEffect
import app.foldscape.wallpaper.Stage
import app.foldscape.wallpaper.StageGraph
import app.foldscape.wallpaper.SystemConditions

/** The wallpaper itself, running inside the app. It obeys the same frame budget as the real one. */
@Stable
internal class PreviewState(
    context: Context,
    graph: StageGraph,
) {
    val stage = Stage(context, graph, SystemConditions(context))

    /** What the wallpaper is drawn on, for taking pictures of it. */
    var surface: SurfaceView? by mutableStateOf(null)
    private var scroll = 0.5f

    fun drag(share: Float) {
        // One full swipe travels a little less than one home screen.
        scroll = (scroll - share * 0.3f).coerceIn(0f, 1f)
        stage.setScroll(scroll)
    }
}

@Composable
internal fun rememberPreview(graph: StageGraph): PreviewState {
    val context = LocalContext.current
    val preview = remember { PreviewState(context, graph) }
    DisposableEffect(preview) { onDispose { preview.stage.release() } }
    return preview
}

/**
 * Shows the running wallpaper.
 *
 * It always has the size of its place and is only scaled by the system's compositor, because
 * another size would mean cutting all paper anew.
 *
 * @param covered nothing of it can be seen, so it need not run
 * @param scale size on the screen, and [top] where its upper edge then is, in pixels
 */
@Composable
internal fun LivePreview(
    preview: PreviewState,
    covered: Boolean,
    scale: () -> Float,
    top: () -> Float,
    modifier: Modifier = Modifier,
) {
    var started by remember { mutableStateOf(false) }
    LifecycleStartEffect(preview) {
        started = true
        onStopOrDispose {
            started = false
            // Effects wait for the next frame, and none comes while the app is hidden.
            preview.stage.setVisible(false)
        }
    }
    LaunchedEffect(started, covered) { preview.stage.setVisible(started && !covered) }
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
                        ) = preview.stage.setSurface(holder.surface, width, height)

                        override fun surfaceDestroyed(holder: SurfaceHolder) = preview.stage.clearSurface()
                    },
                )
                preview.surface = this
            }
        },
        update = { view ->
            val size = scale()
            view.pivotX = view.width / 2f
            view.pivotY = 0f
            view.scaleX = size
            view.scaleY = size
            view.translationY = top()
        },
        onRelease = { preview.surface = null },
        modifier = modifier,
    )
}

/** Dragging sideways stands in for swiping between home screens, and a tap for tapping empty wallpaper. */
internal fun Modifier.stageGestures(preview: PreviewState): Modifier =
    pointerInput(preview) { detectTapGestures { preview.stage.onTap(it.x / size.width, 1f - it.y / size.height) } }
        .pointerInput(preview) {
            detectHorizontalDragGestures { change, amount ->
                change.consume()
                preview.drag(amount / size.width)
            }
        }
