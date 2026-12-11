package com.project.speakmate.ui.call.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.project.speakmate.R
import com.project.speakmate.ui.components.lottie.AnimatedMascot
import com.project.speakmate.ui.components.lottie.MascotAnimation
import com.project.speakmate.ui.components.state.SpeakMateLoadingIndicator
import com.project.speakmate.ui.components.text.DetailText
import com.project.speakmate.ui.theme.DesignColor

@Composable
fun CallFinalizingContent(hasInterimOnlySpeech: Boolean, modifier: Modifier = Modifier) {
    CallStatusLayout(
        screenTitle = stringResource(R.string.call_finalizing_header),
        title = stringResource(
            if (hasInterimOnlySpeech) R.string.call_finalizing_interim_title
            else R.string.call_finalizing_title
        ),
        description = stringResource(
            if (hasInterimOnlySpeech) R.string.call_finalizing_interim_description
            else R.string.call_finalizing_description
        ),
        modifier = modifier,
        background = DesignColor.Background,
        headerPadding = PaddingValues(start = 16.dp, top = 32.dp, end = 16.dp, bottom = 16.dp),
        contentSpacing = 12.dp,
        descriptionColor = DesignColor.Text,
        illustration = {
            AnimatedMascot(animation = MascotAnimation.ASSESSING, modifier = Modifier.size(184.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SpeakMateLoadingIndicator(size = 16.dp, strokeWidth = 1.dp)
                DetailText(text = stringResource(R.string.call_finalizing))
            }
        }
    )
}
