package app.foldscape.feature.studio

import android.widget.Toast
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.foldscape.core.designsystem.ChoiceRow
import app.foldscape.core.model.WallpaperSettings
import java.time.LocalDate

/** Sections of the studio, in tab order. */
internal enum class Section(
    val title: Int,
) {
    SCENE(R.string.section_scene),
    LIFE(R.string.section_life),
    SKY(R.string.section_sky),
    CLOCK(R.string.section_clock),
    FEEL(R.string.section_feel),
}

/** Position of the weather card in the sky section. */
private const val WEATHER_ITEM = 2

/**
 * The whole app: the living wallpaper on top, everything that shapes it below.
 *
 * On wide windows the two stand side by side instead.
 */
@Composable
fun StudioScreen(model: StudioViewModel = viewModel()) {
    val chosen by model.settings.collectAsStateWithLifecycle()
    // What is on stage today. Edits still go to what the user has chosen.
    val today = LocalDate.now()
    val settings = remember(chosen, today) { chosen?.let { model.graph.themes.today(it, today) } }
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val stageHeight = maxHeight * 0.44f
            val wide = maxWidth >= 680.dp && maxWidth > maxHeight * 0.9f
            if (wide) {
                Row(Modifier.fillMaxSize()) {
                    Stagefront(model, Modifier.weight(1f).fillMaxHeight())
                    settings?.let {
                        Panel(model, it, Modifier.width(400.dp).fillMaxHeight().windowInsetsPadding(WindowInsets.statusBars))
                    }
                }
            } else {
                // The panel covers the preview while typing. Resizing the preview would repaint its artwork.
                val typing = WindowInsets.ime.getBottom(LocalDensity.current) > 0
                val top = if (typing) WindowInsets.statusBars.asPaddingValues().calculateTopPadding() else stageHeight
                Stagefront(model, Modifier.fillMaxWidth().height(stageHeight))
                settings?.let {
                    Panel(
                        model,
                        it,
                        Modifier.fillMaxSize().padding(top = top).background(MaterialTheme.colorScheme.background),
                    )
                }
            }
        }
    }
}

/** The preview with the button that puts it on the home screen. */
@Composable
private fun Stagefront(
    model: StudioViewModel,
    modifier: Modifier,
) = Box(modifier) {
    val context = LocalContext.current
    val unsupported = stringResource(R.string.wallpaper_unsupported)
    var active by remember { mutableStateOf(false) }
    LifecycleStartEffect(model) {
        model.setVisible(true)
        onStopOrDispose { model.setVisible(false) }
    }
    LifecycleResumeEffect(Unit) {
        active = WallpaperPicker.isActive(context)
        onPauseOrDispose { }
    }
    LivePreview(model.graph, Modifier.fillMaxSize())
    // Keeps the status bar readable above a bright sky.
    val inset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    Box(
        Modifier
            .fillMaxWidth()
            .height(inset + 24.dp)
            .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.38f), Color.Transparent))),
    )
    val place = Modifier.align(Alignment.BottomEnd).padding(horizontal = 16.dp, vertical = 6.dp)
    if (active) {
        Surface(place, shape = CircleShape, color = MaterialTheme.colorScheme.background.copy(alpha = 0.82f)) {
            Text(
                stringResource(R.string.wallpaper_active),
                Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                style = MaterialTheme.typography.labelLarge,
            )
        }
    } else {
        Button(
            onClick = {
                if (!WallpaperPicker.open(context)) Toast.makeText(context, unsupported, Toast.LENGTH_LONG).show()
            },
            modifier = place,
        ) { Text(stringResource(R.string.wallpaper_set)) }
    }
}

@Composable
private fun Panel(
    model: StudioViewModel,
    settings: WallpaperSettings,
    modifier: Modifier,
) = Column(modifier.imePadding()) {
    var section by rememberSaveable { mutableStateOf(Section.SCENE) }
    val list = rememberLazyListState()
    LaunchedEffect(section) { list.scrollToItem(0) }
    // Leaves room for search results between the field and the keyboard.
    val typing = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val search by model.search.collectAsStateWithLifecycle()
    LaunchedEffect(typing, search) {
        if (typing && section == Section.SKY && search is PlaceSearch.Results) list.animateScrollToItem(WEATHER_ITEM)
    }
    val theme = remember(settings.themeId) { model.graph.themes.theme(settings.themeId) }
    ChoiceRow(
        // A studio backdrop has no sky, and a film keeps its own movement and frame rate.
        options = Section.entries.filter { !theme.studio || (it != Section.SKY && it != Section.FEEL) },
        selected = section,
        onSelect = { section = it },
        label = { stringResource(it.title) },
        modifier = Modifier.padding(top = 8.dp),
        contentPadding = PaddingValues(horizontal = 16.dp),
    )
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    LazyColumn(
        state = list,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = bottom + 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        when (section) {
            Section.SCENE -> sceneSection(model, settings, theme)
            Section.LIFE -> lifeSection(model, settings, theme)
            Section.SKY -> skySection(model, settings, theme)
            Section.CLOCK -> clockSection(model, settings)
            Section.FEEL -> feelSection(model, settings)
        }
    }
}
