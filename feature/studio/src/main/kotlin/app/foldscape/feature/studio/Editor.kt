package app.foldscape.feature.studio

import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.foldscape.core.designsystem.FoldIcons
import app.foldscape.core.designsystem.IconDisc
import app.foldscape.core.designsystem.SolidButton
import app.foldscape.core.model.WallpaperSettings
import app.foldscape.engine.theme.ThemeManifest
import kotlinx.coroutines.launch
import kotlin.math.abs

/** What can be changed, in the order of the dock. */
internal enum class Section(
    val title: Int,
    val icon: ImageVector,
) {
    COLOURS(R.string.section_colours, FoldIcons.Colours),
    LIFE(R.string.section_life, FoldIcons.Life),
    SKY(R.string.section_sky, FoldIcons.Sky),
    MOMENTS(R.string.section_moments, FoldIcons.Moments),
    CLOCK(R.string.section_clock, FoldIcons.Clock),
    MOTION(R.string.section_motion, FoldIcons.Motion),
}

/** Height of the dock without the navigation bar below it. */
internal val DOCK_HEIGHT = 70.dp

/** Position of the weather card in the sky section. */
private const val WEATHER_ITEM = 2

/**
 * The whole wallpaper as a small phone, and below it everything that changes it.
 *
 * The phone itself is drawn by the screen that hosts this one; [previewSize] only says where it is.
 *
 * @param panel height of the open panel together with the dock
 * @param raised how far the panel is open, 0..1
 */
@Composable
internal fun Editor(
    model: StudioViewModel,
    settings: WallpaperSettings,
    active: Boolean,
    messages: SnackbarHostState,
    preview: PreviewState,
    previewSize: DpSize,
    panel: Dp,
    raised: () -> Float,
    open: Boolean,
    onOpen: (Boolean) -> Unit,
    onBack: () -> Unit,
    onPicture: () -> Unit,
) = BoxWithConstraints(Modifier.fillMaxSize()) {
    val theme = remember(settings.themeId) { model.graph.themes.theme(settings.themeId) }
    var section by rememberSaveable { mutableStateOf(Section.COLOURS) }
    val inset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val nav = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    // While typing, the panel covers the phone so that results fit between the field and the keyboard.
    val typing = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val dock = DOCK_HEIGHT + nav

    Box(
        Modifier
            .align(Alignment.TopCenter)
            .padding(top = inset + 12.dp)
            .size(previewSize)
            .stageGestures(preview),
    )
    IconDisc(FoldIcons.Back, stringResource(R.string.back), onBack, Modifier.statusBarsPadding().padding(start = 16.dp, top = 12.dp))
    Actions(model, settings, theme, active, messages, onPicture, Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(end = 16.dp, top = 12.dp))

    val shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    Column(
        Modifier
            .align(Alignment.BottomCenter)
            .offset { IntOffset(0, if (typing) 0 else ((panel - dock).toPx() * (1f - raised())).toInt()) }
            .fillMaxWidth()
            .height(if (typing) maxHeight - inset else panel)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .imePadding(),
    ) {
        Handle(open, onOpen)
        // The dock has its own place at the bottom of the screen, whatever the panel does.
        Settings(model, settings, theme, section, Modifier.weight(1f).padding(bottom = if (typing) 0.dp else dock))
    }
    if (!typing) {
        Dock(
            section = section.takeIf { open },
            onSelect = {
                onOpen(!(open && section == it))
                section = it
            },
            modifier = Modifier.align(Alignment.BottomCenter).background(MaterialTheme.colorScheme.surfaceContainerLow).padding(bottom = nav),
        )
    }
}

/** The same settings beside the wallpaper instead of on top of it. */
@Composable
internal fun WideEditor(
    model: StudioViewModel,
    settings: WallpaperSettings,
    active: Boolean,
    messages: SnackbarHostState,
    onBack: () -> Unit,
    onPicture: () -> Unit,
) = Column(Modifier.fillMaxSize().statusBarsPadding().imePadding()) {
    val theme = remember(settings.themeId) { model.graph.themes.theme(settings.themeId) }
    var section by rememberSaveable { mutableStateOf(Section.COLOURS) }
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconDisc(FoldIcons.Back, stringResource(R.string.back), onBack)
        Text(theme.name, Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        SaveActions(model, settings, theme, messages, onPicture)
    }
    if (!active) SetButton(Modifier.fillMaxWidth().padding(horizontal = 16.dp))
    Settings(model, settings, theme, section, Modifier.weight(1f))
    Dock(section, { section = it }, Modifier.padding(bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()))
}

@Composable
private fun Actions(
    model: StudioViewModel,
    settings: WallpaperSettings,
    theme: ThemeManifest,
    active: Boolean,
    messages: SnackbarHostState,
    onPicture: () -> Unit,
    modifier: Modifier,
) = Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.End) {
    if (!active) SetButton(short = true)
    SaveActions(model, settings, theme, messages, onPicture)
}

/** Keeping the look, and taking a picture of it. */
@Composable
private fun SaveActions(
    model: StudioViewModel,
    settings: WallpaperSettings,
    theme: ThemeManifest,
    messages: SnackbarHostState,
    onPicture: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val saved = stringResource(R.string.looks_saved)
    var naming by rememberSaveable { mutableStateOf(false) }
    IconDisc(FoldIcons.Bookmark, stringResource(R.string.looks_save), { naming = true })
    IconDisc(FoldIcons.Camera, stringResource(R.string.picture_take), onPicture)
    if (naming) {
        NameDialog(stringResource(R.string.looks_save), suggestName(theme, settings), onDismiss = { naming = false }) {
            naming = false
            model.saveLook(it, settings)
            scope.launch { messages.showSnackbar(saved) }
        }
    }
}

/** Opens the system's own screen for setting a live wallpaper. */
@Composable
internal fun SetButton(
    modifier: Modifier = Modifier,
    short: Boolean = false,
) {
    val context = LocalContext.current
    val unsupported = stringResource(R.string.wallpaper_unsupported)
    SolidButton(
        stringResource(if (short) R.string.wallpaper_set_short else R.string.wallpaper_set),
        { if (!WallpaperPicker.open(context)) Toast.makeText(context, unsupported, Toast.LENGTH_LONG).show() },
        modifier,
    )
}

/** Opens and closes the panel by hand. The dock does the same for those who cannot drag. */
@Composable
private fun Handle(
    open: Boolean,
    onOpen: (Boolean) -> Unit,
) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(26.dp)
            .pointerInput(open) {
                var way = 0f
                detectVerticalDragGestures(onDragStart = { way = 0f }, onDragEnd = {
                    if (abs(way) >
                        24.dp.toPx()
                    ) {
                        onOpen(way < 0f)
                    }
                }) { _, amount -> way += amount }
            },
        contentAlignment = Alignment.Center,
    ) { Box(Modifier.size(width = 36.dp, height = 4.dp).background(MaterialTheme.colorScheme.outlineVariant, CircleShape)) }
}

/** @param section null while the panel is closed */
@Composable
private fun Dock(
    section: Section?,
    onSelect: (Section) -> Unit,
    modifier: Modifier = Modifier,
) = Row(
    modifier
        .fillMaxWidth()
        .height(DOCK_HEIGHT)
        .padding(horizontal = 6.dp)
        .selectableGroup(),
) {
    val colors = MaterialTheme.colorScheme
    for (entry in Section.entries) {
        val chosen = entry == section
        val ink by animateColorAsState(if (chosen) colors.primary else colors.onSurfaceVariant, label = "dock")
        val fill by animateColorAsState(if (chosen) colors.primaryContainer else colors.primaryContainer.copy(alpha = 0f), label = "dockFill")
        Column(
            Modifier
                .weight(1f)
                .fillMaxHeight()
                .clip(MaterialTheme.shapes.medium)
                .selectable(chosen, role = Role.Tab, onClick = { onSelect(entry) }),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
        ) {
            Box(Modifier.background(fill, CircleShape).padding(horizontal = 13.dp, vertical = 4.dp)) {
                Icon(entry.icon, contentDescription = null, modifier = Modifier.size(22.dp), tint = ink)
            }
            Text(stringResource(entry.title), color = ink, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun Settings(
    model: StudioViewModel,
    settings: WallpaperSettings,
    theme: ThemeManifest,
    section: Section,
    modifier: Modifier,
) {
    AnimatedContent(
        section,
        modifier.fillMaxWidth(),
        transitionSpec = { fadeIn(tween(200, delayMillis = 60)) togetherWith fadeOut(tween(90)) },
        contentAlignment = Alignment.TopCenter,
        label = "section",
    ) { shown ->
        val list = rememberLazyListState()
        if (shown == Section.SKY) {
            val typing = WindowInsets.ime.getBottom(LocalDensity.current) > 0
            val search by model.search.collectAsStateWithLifecycle()
            LaunchedEffect(typing, search) {
                if (typing && search is PlaceSearch.Results) list.animateScrollToItem(WEATHER_ITEM)
            }
        }
        LazyColumn(
            state = list,
            modifier = Modifier.widthIn(max = 640.dp).fillMaxSize(),
            contentPadding = PaddingValues(start = MARGIN, end = MARGIN, top = 4.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(if (shown == Section.LIFE) 12.dp else 28.dp),
        ) {
            when (shown) {
                Section.COLOURS -> colourSection(model, settings, theme)
                Section.LIFE -> lifeSection(model, settings, theme)
                Section.SKY -> skySection(model, settings, theme)
                Section.MOMENTS -> momentSection(model, settings)
                Section.CLOCK -> clockSection(model, settings)
                Section.MOTION -> motionSection(model, settings)
            }
        }
    }
}
