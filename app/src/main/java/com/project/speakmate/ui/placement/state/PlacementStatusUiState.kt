package com.project.speakmate.ui.placement.state

import androidx.compose.runtime.Immutable
import com.project.speakmate.domain.model.SpeakingLevel

@Immutable
data class PlacementStatusUiState(
    val status: PlacementStatus = PlacementStatus.PROCESSING,
    val isTimeLimitReached: Boolean = false,
    val assessmentLevel: SpeakingLevel = SpeakingLevel.NOT_ASSESSED,
    val nextTask: PlacementNextTask? = null,
    val taskNumber: Int = 0,
    val taskRole: com.project.speakmate.domain.model.PlacementRole? = null,
    val insufficientReason: com.project.speakmate.domain.model.InsufficientEvidenceReason? = null,
    val stopReason: com.project.speakmate.domain.model.PlacementStopReason? = null,
    val canRetryLoad: Boolean = false
)
