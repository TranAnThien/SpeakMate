package com.project.speakmate.ui.placement

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.project.speakmate.R
import com.project.speakmate.ui.components.button.PrimaryButton
import com.project.speakmate.ui.components.button.SecondaryButton
import com.project.speakmate.ui.components.card.SpeakMateCard
import com.project.speakmate.ui.components.state.SpeakMateLoadingIndicator
import com.project.speakmate.ui.components.text.BodyText
import com.project.speakmate.ui.components.text.DetailText
import com.project.speakmate.ui.components.text.TitleText
import com.project.speakmate.ui.placement.components.AssessmentIntroductionContent
import com.project.speakmate.ui.theme.DesignColor

@Composable
fun PlacementIntroductionScreen(
    onBack: () -> Unit,
    onStartAssessment: () -> Unit,
    onSkipAssessment: () -> Unit,
    modifier: Modifier = Modifier,
    hasSaveFailed: Boolean = false,
    isSaving: Boolean = false,
    isStarting: Boolean = false
) {
    AssessmentIntroductionContent(
        appBarTitle = stringResource(R.string.placement_title),
        eyebrow = stringResource(R.string.assessment_introduction_eyebrow),
        title = stringResource(R.string.placement_introduction_title),
        overviewTitle = stringResource(R.string.assessment_conversation_heading),
        overviewDescription = stringResource(R.string.placement_introduction_description),
        onBack = onBack,
        modifier = modifier,
        detailCardContent = {
            TitleText(text = stringResource(R.string.assessment_estimate_heading))
            DetailText(text = stringResource(R.string.placement_introduction_disclaimer))
            DetailText(text = stringResource(R.string.placement_no_history))
        },
        extraContent = {
            TitleText(text = stringResource(R.string.promotion_before_start))
            PlacementRequirementRow(
                iconRes = R.drawable.ic_placement_quiet,
                text = stringResource(R.string.placement_quiet_space),
                description = stringResource(R.string.assessment_quiet_detail)
            )
            PlacementRequirementRow(
                iconRes = R.drawable.ic_placement_microphone,
                text = stringResource(R.string.placement_microphone),
                description = stringResource(R.string.assessment_microphone_detail)
            )
            PlacementRequirementRow(
                iconRes = R.drawable.ic_navigation_practice,
                text = stringResource(R.string.assessment_natural_speech),
                description = stringResource(R.string.assessment_natural_speech_detail)
            )
            if (hasSaveFailed)
                DetailText(text = stringResource(R.string.placement_save_failed), color = DesignColor.Error)
        },
        footerContent = {
            PrimaryButton(
                text = stringResource(R.string.placement_start),
                onClick = onStartAssessment,
                enabled = !isSaving && !isStarting,
                isLoading = isStarting
            )
            if (isSaving) SpeakMateLoadingIndicator()
            SecondaryButton(
                text = stringResource(if (isSaving) R.string.placement_saving else R.string.placement_later),
                onClick = onSkipAssessment,
                enabled = !isSaving && !isStarting
            )
        }
    )
}

@Composable
private fun PlacementRequirementRow(@DrawableRes iconRes: Int, text: String, description: String) {
    SpeakMateCard(modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp), contentPadding = 16.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(painter = painterResource(iconRes), contentDescription = null, modifier = Modifier.size(24.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                BodyText(text = text)
                DetailText(text = description)
            }
        }
    }
}
