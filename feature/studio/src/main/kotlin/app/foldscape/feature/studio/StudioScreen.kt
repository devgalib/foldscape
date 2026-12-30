package app.foldscape.feature.studio

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import java.time.LocalDate

/** The three places in the app. */
internal enum class Page {
    /** Choosing a scene. The current one fills the screen above all others. */
    GALLERY,

    /** Changing it. The whole wallpaper stays in view as a small phone. */
    EDITOR,

    /** Taking a picture of it. */
    PICTURE,
}

/** Share of the height that the open panel of the editor takes. */
private const val PANEL_SHARE = 0.52f

/** Share of the height by which scenes with figures move up in the gallery. */
private const val FIGURE_LIFT = 0.1f

/**
 * The whole app: one living wallpaper, and what lies on top of it.
 *
 * On wide windows the two stand side by side instead.
 */
@Composable
fun StudioScreen(model: StudioViewModel = viewModel()) {
    val chosen by model.settings.collectAsStateWithLifecycle()
    // What is on stage today. Edits still go to what the user has chosen.
    val today = LocalDate.now()
    val settings = remember(chosen, today) { chosen?.let { model.graph.themes.today(it, today) } }
    val preview = rememberPreview(model.graph)
    val messages = remember { SnackbarHostState() }
    val context = LocalContext.current
    var page by rememberSaveable { mutableStateOf(Page.GALLERY) }
    var before by rememberSaveable { mutableStateOf(Page.GALLERY) }
    var scrolled by remember { mutableStateOf(false) }
    var active by remember { mutableStateOf(false) }
    LifecycleStartEffect(model) {
        model.setVisible(true)
        onStopOrDispose { model.setVisible(false) }
    }
    LifecycleResumeEffect(Unit) {
        active = WallpaperPicker.isActive(context)
        onPauseOrDispose { }
    }
    BackHandler(page != Page.GALLERY) { page = if (page == Page.PICTURE) before else Page.GALLERY }

    fun takePicture() {
        before = page
        page = Page.PICTURE
    }
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val wide = maxWidth >= 680.dp && maxWidth > maxHeight * 0.9f
            StatusBarIcons(onPicture = page == Page.PICTURE || (!wide && page == Page.GALLERY && !scrolled))
            if (settings == null) {
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
            } else if (wide) {
                LaunchedEffect(page) { if (page != Page.PICTURE) preview.stage.showClock(true) }
                Row(Modifier.fillMaxSize()) {
                    Box(Modifier.weight(1f).fillMaxHeight()) {
                        LivePreview(preview, covered = false, { 1f }, { 0f }, Modifier.fillMaxSize().stageGestures(preview))
                        TopShade()
                        if (page == Page.PICTURE) PictureMode(model, settings, preview, messages, onClose = { page = before })
                    }
                    Box(
                        Modifier
                            .background(MaterialTheme.colorScheme.background)
                            // The navigation bar and the camera stand at the side here.
                            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.End))
                            .width(400.dp)
                            .fillMaxHeight(),
                    ) {
                        if (page == Page.EDITOR) {
                            WideEditor(model, settings, messages, onBack = { page = Page.GALLERY }, onPicture = ::takePicture)
                        } else {
                            Gallery(model, settings, active, preview, messages, wide = true, { page = Page.EDITOR }, ::takePicture, { scrolled = it })
                        }
                    }
                }
            } else {
                val density = LocalDensity.current
                val inset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
                var open by rememberSaveable { mutableStateOf(true) }
                val zoomed by animateFloatAsState(if (page == Page.EDITOR) 1f else 0f, tween(460, easing = FastOutSlowInEasing), label = "zoom")
                val raised by animateFloatAsState(if (open) 1f else 0f, tween(320, easing = FastOutSlowInEasing), label = "panel")
                val panel = maxHeight * PANEL_SHARE
                val dock = DOCK_HEIGHT + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                // The small phone fills what the panel leaves free.
                val room = with(density) { (maxHeight - dock - (panel - dock) * raised - inset - 30.dp).toPx() }
                val full = with(density) { Size(maxWidth.toPx(), maxHeight.toPx()) }
                val small = minOf(room / full.height, 0.86f)
                // Figures stand at the bottom, where the buttons of the gallery are. The sky can spare what they need.
                val figures =
                    remember(settings.themeId) {
                        model.graph.themes
                            .theme(settings.themeId)
                            .actors
                            .any { it.film != null }
                    }
                val lift by animateFloatAsState(
                    if (page == Page.GALLERY &&
                        figures
                    ) {
                        FIGURE_LIFT
                    } else {
                        0f
                    },
                    tween(460, easing = FastOutSlowInEasing),
                    label = "lift",
                )
                val top = with(density) { (inset + 12.dp).toPx() } * zoomed - lift * full.height
                // The name of the scene takes the place of the clock.
                LaunchedEffect(page) { if (page != Page.PICTURE) preview.stage.showClock(page == Page.EDITOR) }
                val scale = 1f + (small - 1f) * zoomed
                LivePreview(preview, covered = page == Page.GALLERY && scrolled, { scale }, { top }, Modifier.fillMaxSize())
                Wall(zoomed, scale, top, Modifier.fillMaxSize())
                AnimatedContent(
                    page,
                    transitionSpec = {
                        (fadeIn(tween(300, delayMillis = 120)) + slideInVertically(tween(420)) { if (targetState == Page.EDITOR) it / 5 else 0 })
                            .togetherWith(fadeOut(tween(160)))
                    },
                    label = "page",
                ) { shown ->
                    when (shown) {
                        Page.GALLERY -> {
                            Gallery(model, settings, active, preview, messages, wide = false, { page = Page.EDITOR }, ::takePicture, { scrolled = it })
                        }

                        Page.EDITOR -> {
                            Editor(
                                model = model,
                                settings = settings,
                                active = active,
                                messages = messages,
                                preview = preview,
                                previewSize = with(density) { (full * small).toDpSize() },
                                panel = panel,
                                raised = { raised },
                                open = open,
                                onOpen = { open = it },
                                onBack = { page = Page.GALLERY },
                                onPicture = ::takePicture,
                            )
                        }

                        Page.PICTURE -> {
                            PictureMode(model, settings, preview, messages, onClose = { page = before })
                        }
                    }
                }
            }
            SnackbarHost(
                messages,
                Modifier.align(Alignment.BottomCenter).navigationBarsPadding().imePadding().padding(
                    bottom =
                        if (page ==
                            Page.EDITOR
                        ) {
                            DOCK_HEIGHT
                        } else {
                            0.dp
                        },
                ),
            )
        }
    }
}

/** Everything around the small phone. At [amount] 0 there is no wall and the wallpaper fills the screen. */
@Composable
private fun Wall(
    amount: Float,
    scale: Float,
    top: Float,
    modifier: Modifier,
) {
    if (amount <= 0f) return
    val wall = MaterialTheme.colorScheme.background
    val rim = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.16f)
    val path = remember { Path() }
    Canvas(modifier) {
        val width = size.width * scale
        val phone = Rect(Offset((size.width - width) / 2f, top), Size(width, size.height * scale))
        val round = CornerRadius(20.dp.toPx() * amount)
        path.reset()
        path.fillType = PathFillType.EvenOdd
        path.addRect(Rect(Offset.Zero, size))
        path.addRoundRect(RoundRect(phone.deflate(0.5f), round))
        drawPath(path, wall)
        drawRoundRect(rim.copy(alpha = rim.alpha * amount), phone.topLeft, phone.size, round, Stroke(1.5.dp.toPx()))
    }
}

/** Keeps the status bar readable above a bright sky. */
@Composable
internal fun TopShade(
    extra: Dp = 76.dp,
    strength: Float = 0.42f,
) {
    val inset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    Box(
        Modifier
            .fillMaxWidth()
            .height(inset + extra)
            .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = strength), Color.Transparent))),
    )
}

/** Light icons on the wallpaper, and whatever suits the theme everywhere else. */
@Composable
private fun StatusBarIcons(onPicture: Boolean) {
    val view = LocalView.current
    val activity = LocalContext.current as? Activity ?: return
    val dark = !onPicture && !isSystemInDarkTheme()
    SideEffect { WindowCompat.getInsetsController(activity.window, view).isAppearanceLightStatusBars = dark }
}
