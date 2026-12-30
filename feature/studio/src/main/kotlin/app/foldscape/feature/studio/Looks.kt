package app.foldscape.feature.studio

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.foldscape.core.designsystem.FoldIcons
import app.foldscape.core.designsystem.IconDisc
import app.foldscape.core.designsystem.PosterCard
import app.foldscape.core.model.Look
import app.foldscape.core.model.PaletteChoice
import app.foldscape.core.model.SkyMode
import app.foldscape.core.model.WallpaperSettings
import app.foldscape.engine.theme.ThemeManifest
import kotlinx.coroutines.flow.StateFlow

internal const val LOOK_RATIO = 0.7f
private const val LONGEST_NAME = 40

@Composable
internal fun StateFlow<List<Look>>.collectAsLooks(): State<List<Look>> = collectAsStateWithLifecycle()

/** "Willow Valley, dusk": what is on screen, in words. */
@Composable
internal fun suggestName(
    theme: ThemeManifest,
    settings: WallpaperSettings,
): String {
    val part =
        when {
            settings.sky != SkyMode.LIVE -> settings.sky.title
            settings.palette != PaletteChoice.SEASONAL -> settings.palette.title
            else -> return theme.name
        }
    return stringResource(R.string.looks_suggestion, theme.name, stringResource(part).lowercase())
}

/** One saved look. Tapping brings it back. */
@Composable
internal fun LookCard(
    model: StudioViewModel,
    look: Look,
    settings: WallpaperSettings,
    messages: SnackbarHostState,
    modifier: Modifier,
    onApply: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    var renaming by rememberSaveable { mutableStateOf(false) }
    val deleted = stringResource(R.string.looks_deleted, look.name)
    val undo = stringResource(R.string.undo)
    PosterCard(
        picture = rememberPicture(model.lookOf(look.settings)) { model.variant(look.settings) },
        title = look.name,
        selected = look.isShownBy(settings),
        onClick = onApply,
        width = 118.dp,
        modifier = modifier,
        ratio = LOOK_RATIO,
    ) {
        Box(Modifier.align(Alignment.TopEnd).padding(6.dp)) {
            IconDisc(FoldIcons.More, stringResource(R.string.looks_more, look.name), { menu = true }, glass = true, size = 36.dp)
            DropdownMenu(menu, { menu = false }, shape = MaterialTheme.shapes.medium) {
                DropdownMenuItem({ Text(stringResource(R.string.looks_rename)) }, {
                    menu = false
                    renaming = true
                })
                DropdownMenuItem({ Text(stringResource(R.string.looks_delete)) }, {
                    menu = false
                    model.removeLook(look) {
                        messages.showSnackbar(deleted, undo, duration = SnackbarDuration.Long) == SnackbarResult.ActionPerformed
                    }
                })
            }
        }
    }
    if (renaming) {
        NameDialog(stringResource(R.string.looks_rename), look.name, onDismiss = { renaming = false }) {
            renaming = false
            model.renameLook(look, it)
        }
    }
}

/** Asks for a name. The suggestion is selected, so typing replaces it. */
@Composable
internal fun NameDialog(
    title: String,
    suggestion: String,
    onDismiss: () -> Unit,
    onName: (String) -> Unit,
) {
    var name by rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue(suggestion, TextRange(0, suggestion.length))) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    val valid = name.text.isNotBlank()
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton({ onName(name.text) }, enabled = valid) { Text(stringResource(R.string.save)) } },
        dismissButton = { TextButton(onDismiss) { Text(stringResource(R.string.cancel)) } },
        title = { Text(title, style = MaterialTheme.typography.headlineSmall) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { if (it.text.length <= LONGEST_NAME) name = it },
                modifier = Modifier.fillMaxWidth().focusRequester(focus),
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions { if (valid) onName(name.text) },
            )
        },
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    )
}
