package com.project.speakmate.ui.placement.state

import androidx.compose.runtime.Immutable

@Immutable
data class PromotionStepUiState(
    val id: String = "",
    val number: Int = 1,
    val text: String = "",
    val description: String = ""
)
