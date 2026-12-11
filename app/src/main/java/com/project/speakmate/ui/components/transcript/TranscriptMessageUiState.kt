package com.project.speakmate.ui.components.transcript

import androidx.compose.runtime.Immutable
import com.project.speakmate.domain.model.SenderType

@Immutable
data class TranscriptMessageUiState(
    val id: String = "",
    val text: String = "",
    val isUser: Boolean = false,
    val sender: SenderType? = null,
    val isInterrupted: Boolean = false,
    val isPartial: Boolean = false
)
