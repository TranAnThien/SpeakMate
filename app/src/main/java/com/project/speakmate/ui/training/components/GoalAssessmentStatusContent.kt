package com.project.speakmate.ui.training.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.project.speakmate.ui.components.button.PrimaryButton
import com.project.speakmate.ui.components.lottie.AnimatedMascot
import com.project.speakmate.ui.components.lottie.MascotAnimation
import com.project.speakmate.ui.components.state.SpeakMateLoadingIndicator
import com.project.speakmate.ui.components.state.StatusContent

@Composable
fun GoalAssessmentStatusContent(
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    actionLabel: String = "",
    onAction: (() -> Unit)? = null
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        StatusContent(
            title = title,
            description = description,
            titleTextAlign = TextAlign.Center,
            descriptionTextAlign = TextAlign.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            illustration = {
                if (isLoading) SpeakMateLoadingIndicator(size = 48.dp)
                else AnimatedMascot(animation = MascotAnimation.NETWORK_ERROR, modifier = Modifier.size(160.dp))
            },
            actions = {
                if (onAction != null) PrimaryButton(text = actionLabel, onClick = onAction)
            }
        )
    }
}
