package com.project.speakmate.ui.training.state

import androidx.compose.runtime.Immutable
import com.project.speakmate.domain.model.TrainingActivityScenario

@Immutable
data class GoalAssessmentUiState(
    val title: String = "",
    val description: String = "",
    val requiredActions: List<GoalAssessmentActionUiState> = emptyList(),
    val status: TrainingContentStatus = TrainingContentStatus.LOADING,
    val activity: TrainingActivityScenario? = null,
    val isReplay: Boolean = false,
    val isLocked: Boolean = false,
    val isRemoved: Boolean = false,
    val goalNumber: Int = 0,
    val goalCount: Int = 0,
    val completedUnitCount: Int = 0,
    val isStarting: Boolean = false,
    val isStartReady: Boolean = false,
    val activeCallActivity: TrainingActivityScenario? = null,
    val activeCallIsReplay: Boolean = false,
    val goalTitle: String = ""
)
