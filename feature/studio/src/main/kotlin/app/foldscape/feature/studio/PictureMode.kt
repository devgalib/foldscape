package app.foldscape.feature.studio

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.foldscape.core.designsystem.FoldIcons
import app.foldscape.core.designsystem.GlassButton
import app.foldscape.core.designsystem.IconDisc
import app.foldscape.core.designsystem.OnGlass
import app.foldscape.core.model.WallpaperSettings
import kotlinx.coroutines.launch

/** A camera for the scene: first everything moves, then one moment stays. */
@Composable
internal fun PictureMode(
    model: StudioViewModel,
    settings: WallpaperSettings,
    preview: PreviewState,
    messages: SnackbarHostState,
    onClose: () -> Unit,
) = Box(Modifier.fillMaxSize()) {
    val scope = rememberCoroutineScope()
    val failed = stringResource(R.string.picture_failed)
    var picture by remember { mutableStateOf<Bitmap?>(null) }
    var withClock by rememberSaveable { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    // Lock screens and galleries add a clock of their own, so ours is left out unless asked for.
    LaunchedEffect(withClock) { preview.stage.showClock(withClock) }
    DisposableEffect(preview) { onDispose { preview.stage.showClock(true) } }
    BackHandler(picture != null) { picture = null }

    val taken = picture
    if (taken == null) {
        Box(Modifier.fillMaxSize().stageGestures(preview))
    } else {
        Image(taken.asImageBitmap(), stringResource(R.string.picture_view), Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
    }
    TopShade()
    IconDisc(FoldIcons.Close, stringResource(R.string.back), onClose, Modifier.statusBarsPadding().padding(16.dp), glass = true)
    Column(
        Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f))))
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 56.dp, bottom = 26.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        if (taken == null) {
            if (settings.clock.enabled) {
                GlassButton(
                    stringResource(R.string.picture_clock),
                    { withClock = !withClock },
                    icon = if (withClock) FoldIcons.Check else FoldIcons.Clock,
                )
            }
            Text(stringResource(R.string.picture_hint), color = OnGlass, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
            Shutter(stringResource(R.string.picture_take)) {
                if (!busy) {
                    busy = true
                    scope.launch {
                        picture = preview.surface?.let { Pictures.capture(it) }
                        busy = false
                        if (picture == null) messages.showSnackbar(failed)
                    }
                }
            }
        } else {
            Taken(
                taken,
                remember(taken) {
                    Pictures.fileName(
                        model.graph.themes
                            .theme(settings.themeId)
                            .name,
                    )
                },
                messages,
                onAgain = { picture = null },
            )
        }
    }
}

@Composable
private fun Shutter(
    label: String,
    onClick: () -> Unit,
) = Box(
    Modifier
        .size(78.dp)
        .border(3.dp, OnGlass, CircleShape)
        .padding(7.dp)
        .clip(CircleShape)
        .background(OnGlass)
        .clickable(role = Role.Button, onClick = onClick)
        .semantics { contentDescription = label },
)

/** What can be done with a finished picture. */
@Composable
private fun Taken(
    picture: Bitmap,
    name: String,
    messages: SnackbarHostState,
    onAgain: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val saved = stringResource(R.string.picture_saved)
    val savedFile = stringResource(R.string.picture_saved_file)
    val failed = stringResource(R.string.picture_failed)
    val locked = stringResource(R.string.picture_lock_done)
    var asking by rememberSaveable { mutableStateOf(false) }
    var working by remember { mutableStateOf(false) }

    /** One thing at a time: a second tap would save the same picture twice. */
    fun work(action: suspend () -> String?) {
        if (working) return
        working = true
        scope.launch {
            val answer =
                try {
                    action()
                } finally {
                    working = false
                }
            if (answer != null) messages.showSnackbar(answer)
        }
    }
    val chooser =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(Pictures.TYPE)) { place ->
            if (place != null) work { if (Pictures.saveTo(context, picture, place)) savedFile else failed }
        }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        GlassButton(
            stringResource(R.string.picture_save),
            { if (Pictures.hasGallery) work { if (Pictures.saveToGallery(context, picture, name)) saved else failed } else chooser.launch(name) },
            icon = FoldIcons.Download,
        )
        GlassButton(
            stringResource(R.string.picture_share),
            {
                work {
                    val offer = Pictures.share(context, picture, name)
                    if (offer != null) context.startActivity(offer)
                    if (offer == null) failed else null
                }
            },
            icon = FoldIcons.Share,
        )
    }
    GlassButton(stringResource(R.string.picture_lock), { asking = true }, icon = FoldIcons.Lock)
    Text(
        stringResource(R.string.picture_again),
        Modifier.clip(CircleShape).clickable(role = Role.Button, onClick = onAgain).padding(horizontal = 20.dp, vertical = 12.dp),
        color = OnGlass,
        style = MaterialTheme.typography.labelLarge,
    )
    if (asking) {
        AlertDialog(
            onDismissRequest = { asking = false },
            confirmButton = {
                TextButton({
                    asking = false
                    work { if (Pictures.useOnLockScreen(context, picture)) locked else failed }
                }) { Text(stringResource(R.string.picture_lock_yes)) }
            },
            dismissButton = { TextButton({ asking = false }) { Text(stringResource(R.string.cancel)) } },
            title = { Text(stringResource(R.string.picture_lock_ask), style = MaterialTheme.typography.headlineSmall) },
            text = { Text(stringResource(R.string.picture_lock_note)) },
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        )
    }
}
