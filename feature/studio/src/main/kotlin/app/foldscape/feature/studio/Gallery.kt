package app.foldscape.feature.studio

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.foldscape.core.designsystem.FoldIcons
import app.foldscape.core.designsystem.Heading
import app.foldscape.core.designsystem.IconDisc
import app.foldscape.core.designsystem.OnGlass
import app.foldscape.core.designsystem.PaperCard
import app.foldscape.core.designsystem.PosterCard
import app.foldscape.core.designsystem.QuietButton
import app.foldscape.core.designsystem.SolidButton
import app.foldscape.core.designsystem.ToggleRow
import app.foldscape.core.model.WallpaperSettings
import app.foldscape.engine.theme.ThemeCollection
import app.foldscape.engine.theme.ThemeManifest
import kotlinx.coroutines.launch

/** Space to both sides of everything in the app. */
internal val MARGIN = 20.dp

/** Share of the height that the current scene has for itself. The rest hints at what is below. */
private const val HERO_SHARE = 0.80f

/**
 * The current scene in full, then everything there is to choose from.
 *
 * @param onScrolled told whether the first item has left the screen
 */
@Composable
internal fun Gallery(
    model: StudioViewModel,
    settings: WallpaperSettings,
    active: Boolean,
    preview: PreviewState,
    messages: SnackbarHostState,
    wide: Boolean,
    onEdit: () -> Unit,
    onPicture: () -> Unit,
    onScrolled: (Boolean) -> Unit,
) = BoxWithConstraints(Modifier.fillMaxSize()) {
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val scrolled by remember { derivedStateOf { list.firstVisibleItemIndex > 0 } }
    LaunchedEffect(scrolled) { onScrolled(scrolled) }
    val wall = MaterialTheme.colorScheme.background
    val theme = remember(settings.themeId) { model.graph.themes.theme(settings.themeId) }
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val hero = maxHeight * HERO_SHARE

    fun show(change: () -> Unit) {
        change()
        scope.launch { list.animateScrollToItem(0) }
    }
    LazyColumn(Modifier.fillMaxSize(), list, PaddingValues(bottom = bottom)) {
        item("hero") {
            if (wide) {
                Column(Modifier.fillMaxWidth().statusBarsPadding().padding(MARGIN)) { Current(theme, active, onEdit, onPicture, light = false) }
            } else {
                Box(Modifier.fillMaxWidth().height(hero).stageGestures(preview)) {
                    TopShade()
                    Text(
                        stringResource(R.string.brand),
                        Modifier.statusBarsPadding().padding(horizontal = MARGIN, vertical = 14.dp),
                        color = OnGlass,
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Column(
                        Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .background(Brush.verticalGradient(0f to Color.Transparent, 0.34f to wall.copy(alpha = 0.62f), 0.72f to wall))
                            .padding(start = MARGIN, end = MARGIN, top = 84.dp, bottom = 26.dp),
                    ) { Current(theme, active, onEdit, onPicture, light = true) }
                }
            }
        }
        item("looks") {
            Column(Modifier.fillMaxWidth().background(wall).padding(bottom = 30.dp)) { Looks(model, settings, theme, messages, ::show) }
        }
        items(ThemeCollection.entries.filter { shelf -> model.themes.any { it.collection == shelf } }, key = { it.name }) { shelf ->
            Column(Modifier.fillMaxWidth().background(wall).padding(bottom = 30.dp)) { Shelf(model, settings, shelf, ::show) }
        }
        item("daily") {
            Column(Modifier.fillMaxWidth().background(wall).padding(horizontal = MARGIN)) {
                PaperCard {
                    ToggleRow(
                        label = stringResource(R.string.scene_daily),
                        detail = stringResource(R.string.scene_daily_note),
                        checked = settings.dailyScene,
                        onChange = { on -> model.edit { it.copy(dailyScene = on) } },
                    )
                }
                Text(
                    stringResource(R.string.gallery_foot),
                    Modifier.fillMaxWidth().padding(vertical = 26.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
    if (scrolled) Box(Modifier.fillMaxWidth().height(WindowInsets.statusBars.asPaddingValues().calculateTopPadding()).background(wall.copy(alpha = 0.94f)))
}

/** Name of the current scene and what can be done with it. */
@Composable
private fun Current(
    theme: ThemeManifest,
    active: Boolean,
    onEdit: () -> Unit,
    onPicture: () -> Unit,
    light: Boolean,
) {
    if (active) Status(Modifier.padding(bottom = 8.dp))
    Text(theme.name, Modifier.semantics { heading() }, style = if (light) MaterialTheme.typography.displayLarge else MaterialTheme.typography.displaySmall)
    Text(
        listOfNotNull(theme.place?.let { "${it.name}, ${it.country}" }, theme.tagline).joinToString("  ·  "),
        Modifier.padding(top = 6.dp),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.76f),
    )
    Row(Modifier.fillMaxWidth().padding(top = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        if (active) {
            SolidButton(stringResource(R.string.customise), onEdit, Modifier.weight(1f), FoldIcons.Customise)
        } else {
            SetButton(Modifier.weight(1f))
            QuietButton(stringResource(R.string.customise), onEdit, icon = FoldIcons.Customise)
        }
        IconDisc(FoldIcons.Camera, stringResource(R.string.picture_take), onPicture, size = 50.dp)
    }
}

@Composable
internal fun Status(modifier: Modifier = Modifier) =
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(7.dp).background(MaterialTheme.colorScheme.primary, CircleShape))
        Text(stringResource(R.string.wallpaper_active), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
    }

/** One collection of scenes. */
@Composable
private fun Shelf(
    model: StudioViewModel,
    settings: WallpaperSettings,
    collection: ThemeCollection,
    show: (() -> Unit) -> Unit,
) {
    val themes = remember(collection) { model.themes.filter { it.collection == collection } }
    Heading(stringResource(collection.title), Modifier.padding(horizontal = MARGIN), stringResource(collection.detail))
    LazyRow(contentPadding = PaddingValues(horizontal = MARGIN), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        items(themes, key = { it.id }) { theme ->
            PosterCard(
                picture = rememberPicture(theme.id, settings.palette) { model.thumbnail(theme, settings.palette) },
                title = theme.name,
                detail = theme.place?.country,
                selected = theme.id == settings.themeId,
                onClick = { show { model.edit { it.copy(themeId = theme.id, dailyScene = false) } } },
                width = 164.dp,
            )
        }
    }
}

/** What the user has kept, after a place to keep the current look. */
@Composable
private fun Looks(
    model: StudioViewModel,
    settings: WallpaperSettings,
    theme: ThemeManifest,
    messages: SnackbarHostState,
    show: (() -> Unit) -> Unit,
) {
    val looks by model.looks.collectAsLooks()
    var naming by rememberSaveable { mutableStateOf(false) }
    Heading(stringResource(R.string.looks_title), Modifier.padding(horizontal = MARGIN), stringResource(R.string.looks_note))
    LazyRow(contentPadding = PaddingValues(horizontal = MARGIN), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        item("new") { NewLook(Modifier.width(118.dp)) { naming = true } }
        items(looks, key = { it.id }) { look -> LookCard(model, look, settings, messages, Modifier.animateItem()) { show { model.applyLook(look) } } }
    }
    if (naming) {
        NameDialog(stringResource(R.string.looks_save), suggestName(theme, settings), onDismiss = { naming = false }) {
            naming = false
            model.saveLook(it, settings)
        }
    }
}

@Composable
private fun NewLook(
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.large
    Column(
        modifier
            .aspectRatio(LOOK_RATIO)
            .clip(shape)
            .background(colors.surfaceContainerLow)
            .border(1.dp, colors.outlineVariant, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Box(Modifier.size(38.dp).background(colors.surfaceContainerHigh, CircleShape), contentAlignment = Alignment.Center) {
            Icon(FoldIcons.Plus, contentDescription = null, modifier = Modifier.size(20.dp), tint = colors.primary)
        }
        Text(stringResource(R.string.looks_save), style = MaterialTheme.typography.titleSmall)
    }
}
