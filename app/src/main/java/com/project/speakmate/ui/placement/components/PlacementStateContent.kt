package com.project.speakmate.ui.placement.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.project.speakmate.R
import com.project.speakmate.ui.components.header.BackAppBar
import com.project.speakmate.ui.components.state.SpeakMateLoadingIndicator
import com.project.speakmate.ui.components.state.StatusContent
import com.project.speakmate.ui.components.text.DetailText
import com.project.speakmate.ui.theme.DesignColor
import com.project.speakmate.utils.AppConstant

@Composable
fun PlacementStateContent(
    title: String,
    description: String,
    onBack: () -> Unit,
    illustration: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    headerTitle: String? = null,
    statusLabel: String? = null,
    isProcessing: Boolean = false,
    isTimeLimitReached: Boolean = false,
    actions: @Composable () -> Unit = {}
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DesignColor.Background)
    ) {
        if (headerTitle != null) BackAppBar(title = headerTitle, onBack = onBack)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            StatusContent(
                title = title,
                description = description,
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
                titleTextAlign = TextAlign.Center,
                descriptionTextAlign = TextAlign.Center,
                illustration = {
                    illustration()
                    if (statusLabel != null) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isProcessing) SpeakMateLoadingIndicator()
                            DetailText(text = statusLabel, textAlign = TextAlign.Center)
                        }
                    }
                },
                actions = {
                    if (isTimeLimitReached) {
                        val maxAudioMinutes =
                            AppConstant.MAX_ASSESSMENT_AUDIO_MILLIS /
                                (AppConstant.MILLIS_PER_SECOND * AppConstant.SECONDS_PER_MINUTE)
                        DetailText(text = stringResource(R.string.placement_time_limit_notice, maxAudioMinutes))
                    }
                    actions()
                }
            )
        }
    }
}
