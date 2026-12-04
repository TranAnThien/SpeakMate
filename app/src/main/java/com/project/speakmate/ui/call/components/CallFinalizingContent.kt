package com.project.speakmate.ui.call.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.project.speakmate.R
import com.project.speakmate.ui.components.header.ContentPageHeader
import com.project.speakmate.ui.components.lottie.AnimatedMascot
import com.project.speakmate.ui.components.lottie.MascotAnimation
import com.project.speakmate.ui.components.state.SpeakMateLoadingIndicator
import com.project.speakmate.ui.components.state.StatusContent
import com.project.speakmate.ui.components.text.DetailText
import com.project.speakmate.ui.theme.DesignColor
import com.project.speakmate.ui.theme.DesignTypography

@Composable
fun CallFinalizingContent(hasInterimOnlySpeech: Boolean, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DesignColor.Background)
            .padding(bottom = 24.dp)
    ) {
        ContentPageHeader(
            title = stringResource(R.string.call_finalizing_header),
            contentPadding = PaddingValues(start = 16.dp, top = 32.dp, end = 16.dp, bottom = 16.dp)
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            StatusContent(
                title = stringResource(
                    if (hasInterimOnlySpeech) R.string.call_finalizing_interim_title
                    else R.string.call_finalizing_title
                ),
                description = stringResource(
                    if (hasInterimOnlySpeech) R.string.call_finalizing_interim_description
                    else R.string.call_finalizing_description
                ),
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                titleStyle = DesignTypography.SectionTitle,
                titleTextAlign = TextAlign.Center,
                descriptionColor = DesignColor.Text,
                descriptionTextAlign = TextAlign.Center,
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
    }
}
