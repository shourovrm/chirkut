package app.chirkut.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.appearance.ChatSkin

/** The name of a skin. */
@Composable
fun ChatSkin.label(): String {
    val name = when (this) {
        ChatSkin.Chirkut -> R.string.skin_chirkut
        ChatSkin.River -> R.string.skin_river
        ChatSkin.Mustard -> R.string.skin_mustard
        ChatSkin.FlameTree -> R.string.skin_flame_tree
        ChatSkin.TeaGarden -> R.string.skin_tea_garden
        ChatSkin.Dusk -> R.string.skin_dusk
    }
    return stringResource(name)
}
