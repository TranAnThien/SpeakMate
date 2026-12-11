package com.project.speakmate.ui.placement.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.project.speakmate.R
import com.project.speakmate.domain.model.InsufficientEvidenceReason
import com.project.speakmate.domain.model.PlacementRole
import com.project.speakmate.domain.model.PlacementStopReason
import com.project.speakmate.domain.rules.PlacementRules
import com.project.speakmate.ui.placement.state.PlacementNextTask
import com.project.speakmate.ui.placement.state.PlacementStatus
import com.project.speakmate.ui.placement.state.PlacementStatusUiState

@Composable
fun rememberPlacementStatusTitle(state: PlacementStatusUiState): String {
    if (state.status == PlacementStatus.CONFIRMATION) {
        return stringResource(
            R.string.placement_task_label,
            state.assessmentLevel.name,
            rememberPlacementRoleLabel(state.taskRole)
        )
    }
    return stringResource(
        when {
            state.status == PlacementStatus.LOADING -> R.string.placement_restoring_title
            state.status == PlacementStatus.PROCESSING -> R.string.placement_grading_title
            state.stopReason == PlacementStopReason.TECHNICAL_RETRY_LIMIT -> R.string.assessment_retry_limit_title
            state.stopReason == PlacementStopReason.NO_TASK_AVAILABLE -> R.string.assessment_content_missing_title
            state.stopReason == PlacementStopReason.TASK_LIMIT_REACHED -> R.string.placement_task_limit_title
            state.canRetryLoad -> R.string.promotion_runtime_load_error
            state.status == PlacementStatus.INSUFFICIENT_EVIDENCE -> when (state.insufficientReason) {
                InsufficientEvidenceReason.AUDIO_UNAVAILABLE -> R.string.placement_missing_audio_title
                InsufficientEvidenceReason.TRANSCRIPT_UNAVAILABLE -> R.string.placement_missing_transcript_title
                InsufficientEvidenceReason.NOT_ENOUGH_SPEECH -> R.string.placement_insufficient_speech_title
                else -> R.string.placement_retry_title
            }
            else -> R.string.placement_undetermined_result_title
        }
    )
}

@Composable
fun rememberPlacementStatusDescription(state: PlacementStatusUiState): String {
    if (state.status == PlacementStatus.INSUFFICIENT_EVIDENCE) {
        val descriptionRes = when (state.insufficientReason) {
            InsufficientEvidenceReason.AUDIO_UNAVAILABLE -> R.string.placement_missing_audio_description
            InsufficientEvidenceReason.TRANSCRIPT_UNAVAILABLE -> R.string.placement_missing_transcript_description
            InsufficientEvidenceReason.NOT_ENOUGH_SPEECH -> R.string.placement_insufficient_speech_description
            else -> R.string.placement_retry_task_description
        }
        return stringResource(
            descriptionRes,
            state.assessmentLevel.name,
            rememberPlacementRoleLabel(state.taskRole)
        )
    }
    return when {
        state.status == PlacementStatus.LOADING -> stringResource(R.string.placement_restoring_description)
        state.status == PlacementStatus.PROCESSING -> stringResource(R.string.placement_grading_description)
        state.status == PlacementStatus.CONFIRMATION ->
            stringResource(
                when (state.nextTask) {
                    PlacementNextTask.HIGHER_LEVEL -> R.string.placement_next_higher_description
                    PlacementNextTask.LOWER_LEVEL -> R.string.assessment_next_lower
                    else -> R.string.placement_confirmation_description
                }
            )
        state.stopReason == PlacementStopReason.TECHNICAL_RETRY_LIMIT ->
            stringResource(R.string.assessment_retry_limit, PlacementRules.MAX_TECHNICAL_RETRIES)
        state.stopReason == PlacementStopReason.NO_TASK_AVAILABLE ->
            stringResource(R.string.assessment_content_missing)
        state.stopReason == PlacementStopReason.TASK_LIMIT_REACHED ->
            stringResource(R.string.placement_task_limit_description)
        state.canRetryLoad -> stringResource(R.string.assessment_load_error)
        else -> stringResource(R.string.placement_undetermined_result_description)
    }
}

@Composable
private fun rememberPlacementRoleLabel(role: PlacementRole?): String = stringResource(
    when (role) {
        PlacementRole.INITIAL, null -> R.string.placement_role_initial
        PlacementRole.PROBE -> R.string.placement_role_probe
        PlacementRole.CONFIRMATION -> R.string.placement_role_confirmation
    }
)
