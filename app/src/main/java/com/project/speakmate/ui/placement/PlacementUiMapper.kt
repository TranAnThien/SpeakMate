package com.project.speakmate.ui.placement

import com.project.speakmate.domain.model.AssessmentTask
import com.project.speakmate.domain.model.PlacementStep
import com.project.speakmate.domain.model.PlacementTransition
import com.project.speakmate.domain.model.PlacementResult
import com.project.speakmate.domain.model.SpeakingLevel
import com.project.speakmate.ui.placement.state.PlacementNextTask
import com.project.speakmate.ui.placement.state.PlacementPhase
import com.project.speakmate.ui.placement.state.PlacementStatus
import com.project.speakmate.ui.placement.state.PlacementStatusUiState
import com.project.speakmate.ui.placement.state.PlacementUiState
import com.project.speakmate.ui.placement.state.PlacementResultUiState
import com.project.speakmate.ui.placement.state.PlacementSkillUiState
import com.project.speakmate.utils.extension.default

object PlacementUiMapper {
    fun classify(current: PlacementStep, next: PlacementStep): PlacementNextTask =
        when {
            next.level > current.level -> PlacementNextTask.HIGHER_LEVEL
            next.level < current.level -> PlacementNextTask.LOWER_LEVEL
            else -> PlacementNextTask.SAME_LEVEL
        }

    fun toNextTask(
        state: PlacementUiState,
        previousStep: PlacementStep,
        transition: PlacementTransition.NextTask,
        tasks: List<AssessmentTask>
    ): PlacementUiState =
        state.copy(
            phase = PlacementPhase.NEXT_TASK,
            nextTask = classify(previousStep, transition.checkpoint.step),
            currentTask =
                tasks.singleOrNull { task ->
                    task.taskId == transition.checkpoint.currentTaskId
                },
            currentTaskNumber = transition.checkpoint.records.size + 1,
            taskRole = transition.checkpoint.step.role,
            scenario = null,
            activeDialog = null
        )

    fun toResult(
        result: PlacementResult,
        isSavingResult: Boolean,
        saveFailed: Boolean,
        isResultSaved: Boolean
    ): PlacementResultUiState =
        PlacementResultUiState(
            level = result.level,
            range = PlacementSkillUiState(result.feedback.range, result.speakingProfile.rangeMet),
            accuracy = PlacementSkillUiState(result.feedback.accuracy, result.speakingProfile.accuracyMet),
            fluency = PlacementSkillUiState(result.feedback.fluency, result.speakingProfile.fluencyMet),
            interaction = PlacementSkillUiState(result.feedback.interaction, result.speakingProfile.interactionMet),
            coherence = PlacementSkillUiState(result.feedback.coherence, result.speakingProfile.coherenceMet),
            isSavingResult = isSavingResult,
            saveFailed = saveFailed,
            isResultSaved = isResultSaved,
            taskResult = result.taskResult
        )

    fun toStatus(state: PlacementUiState, isLoading: Boolean): PlacementStatusUiState {
        if (isLoading) return PlacementStatusUiState(status = PlacementStatus.LOADING)
        val status =
            when (state.phase) {
                PlacementPhase.NEXT_TASK -> PlacementStatus.CONFIRMATION
                PlacementPhase.GRADING -> PlacementStatus.PROCESSING
                PlacementPhase.INSUFFICIENT_EVIDENCE -> PlacementStatus.INSUFFICIENT_EVIDENCE
                else -> PlacementStatus.UNDETERMINED
            }
        val isConfirmation = state.phase == PlacementPhase.NEXT_TASK
        return PlacementStatusUiState(
            status = status,
            isTimeLimitReached = state.hasReachedAudioLimit,
            assessmentLevel = state.currentTask?.targetLevel.default(SpeakingLevel.NOT_ASSESSED),
            nextTask = if (isConfirmation) state.nextTask else null,
            taskNumber = state.currentTaskNumber,
            taskRole = state.taskRole,
            insufficientReason = if (isConfirmation) null else state.insufficientReason,
            stopReason = if (isConfirmation) null else state.stopReason,
            canRetryLoad = !isConfirmation && state.canRetryLoad
        )
    }
}
