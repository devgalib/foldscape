package app.foldscape

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import app.foldscape.core.designsystem.FoldscapeTheme
import app.foldscape.feature.studio.StudioScreen

/** The only screen of the app. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { FoldscapeTheme { StudioScreen() } }
    }
}
