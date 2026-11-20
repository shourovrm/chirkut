package app.chirkut

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.Surface
import app.chirkut.ui.WelcomeScreen
import app.chirkut.ui.theme.ChirkutTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ChirkutTheme {
                Surface {
                    WelcomeScreen()
                }
            }
        }
    }
}
