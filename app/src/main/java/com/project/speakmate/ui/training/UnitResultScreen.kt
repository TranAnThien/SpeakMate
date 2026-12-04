package com.project.speakmate.ui.training

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.project.speakmate.R
import com.project.speakmate.ui.components.assessment.AssessmentCriterionType
import com.project.speakmate.ui.components.button.PrimaryButton
import com.project.speakmate.ui.components.button.SecondaryButton
import com.project.speakmate.ui.components.lottie.AnimatedMascot
import com.project.speakmate.ui.components.lottie.MascotAnimation
import com.project.speakmate.ui.components.state.StatusContent
import com.project.speakmate.ui.components.text.TitleText
import com.project.speakmate.ui.theme.DesignColor
import com.project.speakmate.ui.theme.DesignTypography
import com.project.speakmate.ui.training.components.UnitResultCriterionCard
import com.project.speakmate.ui.training.components.UnitResultCommunicationSection
import com.project.speakmate.ui.training.components.UnitResultFooter
import com.project.speakmate.ui.training.components.UnitResultHeader
import com.project.speakmate.ui.training.components.UnitResultOutcome
import com.project.speakmate.ui.training.components.UnitResultSaveStatusCard
import com.project.speakmate.ui.training.state.UnitResultPresentation
import com.project.speakmate.ui.training.state.UnitResultUiState

@Composable
fun UnitResultScreen(
    state: UnitResultUiState,
    onBack: () -> Unit,
    onContinuePath: () -> Unit,
    onReplayUnit: () -> Unit,
    onRetryUnit: () -> Unit,
    onReviewLesson: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    scrollState: ScrollState = rememberScrollState(),
    onRetrySave: () -> Unit = {},
    explanation: String = "",
    criteriaHeading: String = "",
    feedback: String = state.feedback
) {
    val isSavedReplay = state.isReplay && state.isSaved && state.presentation == UnitResultPresentation.PASS
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DesignColor.Background)
    ) {
        UnitResultHeader(
            title = state.title,
            unitNumber = state.unitNumber,
            isReplay = state.isReplay &&
                (state.presentation == UnitResultPresentation.PASS ||
                    state.presentation == UnitResultPresentation.PROCESSING),
            isProcessing = state.presentation == UnitResultPresentation.PROCESSING,
            isUnavailable = state.isUnavailable,
            onBack = onBack
        )
        if (state.isUnavailable) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                StatusContent(
                    title = "",
                    description = stringResource(R.string.unit_result_unavailable),
                    descriptionStyle = DesignTypography.Body,
                    descriptionColor = DesignColor.Muted,
                    descriptionTextAlign = TextAlign.Center,
                    modifier = Modifier.verticalScroll(scrollState).padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    illustration = {
                        AnimatedMascot(animation = MascotAnimation.NETWORK_ERROR, modifier = Modifier.size(140.dp))
                    }
                )
            }
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(DesignColor.Surface)
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PrimaryButton(text = stringResource(R.string.content_retry), onClick = onRetry)
                SecondaryButton(stringResource(R.string.goal_assessment_return_to_path), onContinuePath)
            }
        } else if (state.presentation == UnitResultPresentation.PROCESSING) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                UnitResultOutcome(
                    presentation = state.presentation,
                    explanation = explanation,
                    gradingTitle = if (state.title.isNotBlank()) {
                        stringResource(R.string.unit_result_named_grading_title, state.title)
                    } else stringResource(R.string.unit_result_grading_title),
                    modifier = Modifier.verticalScroll(scrollState).padding(24.dp)
                )
            }
            UnitResultFooter(
                isPassed = false,
                onContinuePath = onContinuePath,
                onReplayUnit = onReplayUnit,
                onRetryUnit = onRetryUnit,
                onReviewLesson = onReviewLesson,
                isProcessing = true
            )
        } else {
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 16.dp)
                    .padding(top = 8.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                UnitResultOutcome(
                    presentation = state.presentation,
                    explanation = explanation,
                    passedCriteriaCount = state.passedCriteriaCount,
                    criteriaCount = state.criteria.size
                )
                UnitResultSaveStatusCard(
                    isSaved = state.isSaved,
                    isSaving = state.isSaving,
                    hasSaveFailed = state.saveFailed,
                    description = feedback,
                    isSavedReplay = isSavedReplay
                )
                UnitResultCommunicationSection(actions = state.requiredActions)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TitleText(text = criteriaHeading)
                    state.criteria.forEach { criterion ->
                        key(criterion.id) {
                            UnitResultCriterionCard(
                                criterion = criterion,
                                title = stringResource(
                                    when (criterion.criterion) {
                                        AssessmentCriterionType.RANGE -> R.string.unit_result_criterion_range_title
                                        AssessmentCriterionType.ACCURACY ->
                                            R.string.unit_result_criterion_accuracy_title
                                        AssessmentCriterionType.FLUENCY -> R.string.unit_result_criterion_fluency_title
                                        AssessmentCriterionType.INTERACTION ->
                                            R.string.unit_result_criterion_interaction_title
                                        AssessmentCriterionType.COHERENCE ->
                                            R.string.unit_result_criterion_coherence_title
                                    }
                                )
                            )
                        }
                    }
                }
            }
            UnitResultFooter(
                isPassed = state.presentation == UnitResultPresentation.PASS,
                onContinuePath = onContinuePath,
                onReplayUnit = onReplayUnit,
                onRetryUnit = onRetryUnit,
                onReviewLesson = onReviewLesson,
                hasSaveFailed = state.saveFailed,
                onRetrySave = onRetrySave,
                isSaving = state.isSaving,
                isSaved = state.isSaved,
                canRetrySave = state.canRetrySave,
                isLastUnit = state.isLastUnit,
                isReplay = state.isReplay
            )
        }
    }
}
