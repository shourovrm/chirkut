package app.chirkut.ui.call

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import app.chirkut.ui.theme.EndCallColor
import app.chirkut.ui.theme.Spacing
import app.chirkut.ui.theme.StartCallsSizes
import app.chirkut.ui.theme.callColors

// How much of the text colour tints a control that is off.
private const val RESTING_ALPHA = 0.16f

internal data class ControlLook(@DrawableRes val icon: Int, @StringRes val label: Int)

/** The colours of a button on a call screen that is neither End nor Answer. */
@Composable
internal fun quietCallColors() = ButtonDefaults.buttonColors(
    containerColor = callColors().content.copy(alpha = RESTING_ALPHA),
    contentColor = callColors().content
)

@Composable
internal fun endCallColors() = ButtonDefaults.buttonColors(EndCallColor, Color.White)

/** A button as wide as its place, with its word inside: End call, Decline and Answer. */
@Composable
internal fun WideCallButton(look: ControlLook, colors: ButtonColors, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(StartCallsSizes.callButtonHeight),
        shape = MaterialTheme.shapes.large,
        colors = colors
    ) {
        Icon(painter = painterResource(look.icon), contentDescription = null)
        Spacer(Modifier.size(ButtonDefaults.IconSpacing))
        Text(stringResource(look.label), style = MaterialTheme.typography.titleMedium)
    }
}

/** A switch of a running call. Switched on, it is solid in the text colour. */
@Composable
internal fun RowScope.ToggleControl(
    look: ControlLook,
    checked: Boolean,
    onChange: (Boolean) -> Unit
) {
    val colors = IconButtonDefaults.filledIconToggleButtonColors(
        containerColor = callColors().content.copy(alpha = RESTING_ALPHA),
        contentColor = callColors().content,
        checkedContainerColor = callColors().content,
        checkedContentColor = callColors().ground
    )
    LabelledControl(look.label, onClick = { onChange(!checked) }) {
        FilledIconToggleButton(
            checked = checked,
            onCheckedChange = onChange,
            modifier = Modifier.size(
                StartCallsSizes.callButtonWidth,
                StartCallsSizes.callButtonHeight
            ),
            shape = MaterialTheme.shapes.large,
            colors = colors
        ) {
            Icon(painter = painterResource(look.icon), contentDescription = null)
        }
    }
}

/** A control of a running call that opens something. */
@Composable
internal fun RowScope.ActionControl(look: ControlLook, onClick: () -> Unit) {
    val colors = IconButtonDefaults.filledIconButtonColors(
        containerColor = callColors().content.copy(alpha = RESTING_ALPHA),
        contentColor = callColors().content
    )
    LabelledControl(look.label, onClick) {
        FilledIconButton(
            onClick = onClick,
            modifier = Modifier.size(
                StartCallsSizes.callButtonWidth,
                StartCallsSizes.callButtonHeight
            ),
            shape = MaterialTheme.shapes.large,
            colors = colors
        ) {
            Icon(painter = painterResource(look.icon), contentDescription = null)
        }
    }
}

// People tap the word as well as the button above it, so both do the same.
@Composable
private fun RowScope.LabelledControl(
    @StringRes label: Int,
    onClick: () -> Unit,
    button: @Composable () -> Unit
) {
    Column(
        modifier = Modifier.weight(1f),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.dp4)
    ) {
        button()
        Text(
            text = stringResource(label),
            modifier = Modifier.clickable(onClick = onClick),
            style = MaterialTheme.typography.labelMedium,
            color = callColors().content,
            maxLines = 1
        )
    }
}
