package com.project.speakmate.ui.call.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.project.speakmate.R
import com.project.speakmate.ui.components.text.CaptionText
import com.project.speakmate.ui.theme.DesignColor
import com.project.speakmate.ui.theme.DesignTypography

@Composable
fun CallControls(
    isMuted: Boolean,
    isConnecting: Boolean,
    onToggleMute: () -> Unit,
    onEndCall: () -> Unit,
    onToggleTranscript: () -> Unit,
    modifier: Modifier = Modifier,
    isTranscriptAvailable: Boolean = true,
    isEnabled: Boolean = true,
    isReady: Boolean = false,
    isMicrophoneAvailable: Boolean = true,
    isTranscriptVisible: Boolean = false
) {
    val isSingleEndButton = isReady || isConnecting
    Row(
        modifier = modifier.fillMaxWidth().padding(start = 32.dp, top = 8.dp, end = 32.dp, bottom = 16.dp),
        horizontalArrangement =
            if (isSingleEndButton || !isTranscriptAvailable) {
                Arrangement.spacedBy(72.dp, Alignment.CenterHorizontally)
            } else {
                Arrangement.SpaceBetween
            },
        verticalAlignment = Alignment.Bottom
    ) {
        if (!isSingleEndButton && isMicrophoneAvailable) {
            CallControlItem(
                label = stringResource(if (isMuted) R.string.call_unmute else R.string.call_mute),
                iconRes =
                    if (isMuted) R.drawable.ic_placement_microphone_off else R.drawable.ic_placement_microphone,
                background = if (isMuted) DesignColor.Primary else DesignColor.Surface,
                borderColor = if (isMuted) null else DesignColor.Border,
                iconColor = if (isMuted) DesignColor.OnPrimary else DesignColor.Text,
                buttonSize = 56.dp,
                iconSize = 24.dp,
                onClick = onToggleMute,
                modifier = Modifier.width(88.dp),
                isToggled = isMuted,
                toggleDescription = stringResource(R.string.call_mute),
                isEnabled = isEnabled
            )
        }
        CallControlItem(
            label =
                stringResource(
                    when {
                        isReady -> R.string.call_back
                        isConnecting -> R.string.call_cancel_connection
                        else -> R.string.call_end
                    }
                ),
            iconRes = R.drawable.ic_call_end,
            background = DesignColor.CallDanger,
            borderColor = null,
            iconColor = DesignColor.OnPrimary,
            buttonSize = 72.dp,
            iconSize = 24.dp,
            onClick = onEndCall,
            modifier = Modifier.width(88.dp),
            isEnabled = isEnabled
        )
        if (!isSingleEndButton && isTranscriptAvailable) {
            CallControlItem(
                label = stringResource(R.string.call_transcript),
                iconRes = R.drawable.ic_call_transcript,
                background = if (isTranscriptVisible) DesignColor.SecondaryContainer else DesignColor.Surface,
                borderColor = if (isTranscriptVisible) null else DesignColor.Border,
                iconColor = if (isTranscriptVisible) DesignColor.OnSecondaryContainer else DesignColor.Text,
                buttonSize = 56.dp,
                iconSize = 24.dp,
                onClick = onToggleTranscript,
                modifier = Modifier.width(88.dp),
                isToggled = isTranscriptVisible,
                isEnabled = isEnabled
            )
        }
    }
}

@Composable
private fun CallControlItem(
    label: String,
    @DrawableRes iconRes: Int,
    background: Color,
    borderColor: Color?,
    iconColor: Color,
    buttonSize: Dp,
    iconSize: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isToggled: Boolean? = null,
    toggleDescription: String? = null,
    isEnabled: Boolean = true
) {
    val interactionSource = remember { MutableInteractionSource() }
    val actionModifier =
        if (isToggled == null) {
            modifier.clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = isEnabled,
                role = Role.Button,
                onClick = onClick
            )
        } else {
            modifier.toggleable(
                value = isToggled,
                interactionSource = interactionSource,
                indication = null,
                enabled = isEnabled,
                role = Role.Switch,
                onValueChange = { onClick() }
            )
        }
    val labeledModifier =
        if (toggleDescription == null) actionModifier
        else actionModifier.semantics { contentDescription = toggleDescription }
    val circleModifier =
        if (borderColor == null) {
            Modifier
                .size(buttonSize)
                .clip(CircleShape)
                .background(background, CircleShape)
                .indication(interactionSource, ripple())
        } else {
            Modifier
                .size(buttonSize)
                .clip(CircleShape)
                .background(background, CircleShape)
                .border(width = 1.dp, color = borderColor, shape = CircleShape)
                .indication(interactionSource, ripple())
        }
    Column(labeledModifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(modifier = circleModifier, contentAlignment = Alignment.Center) {
            Image(
                painter = painterResource(iconRes),
                contentDescription = null,
                modifier = Modifier.size(iconSize),
                colorFilter = ColorFilter.tint(iconColor)
            )
        }
        Spacer(Modifier.height(8.dp))
        CaptionText(
            text = label,
            modifier = if (toggleDescription == null) Modifier else Modifier.clearAndSetSemantics {},
            style = DesignTypography.Navigation,
            color = DesignColor.Muted,
            textAlign = TextAlign.Center
        )
    }
}
