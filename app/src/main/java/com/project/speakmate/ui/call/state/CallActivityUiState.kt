package com.project.speakmate.ui.call.state

import androidx.compose.runtime.Immutable
import com.project.speakmate.domain.model.CallActivityType
import com.project.speakmate.domain.model.PlacementRole
import com.project.speakmate.domain.model.SpeakingLevel

@Immutable
data class CallActivityUiState(
    val type: CallActivityType = CallActivityType.FREE_PRACTICE,
    val title: String = "",
    val index: Int? = null,
    val goalNumber: Int? = null,
    val goalTitle: String = "",
    val isReplay: Boolean = false,
    val level: SpeakingLevel? = null,
    val role: PlacementRole? = null,
    val shouldSavePractice: Boolean = true
)
