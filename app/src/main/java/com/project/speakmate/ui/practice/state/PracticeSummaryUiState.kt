package com.project.speakmate.ui.practice.state

import com.project.speakmate.domain.model.HistoryReadFailure
import com.project.speakmate.domain.model.PracticeSaveFailure
import com.project.speakmate.domain.rules.PracticeSaveRetryRules
import com.project.speakmate.ui.components.transcript.TranscriptMessageUiState

data class PracticeSummaryUiState(
    val scenarioTitle: String = "",
    val sessionDescription: String = "",
    val presentation: PracticeSummaryPresentation = PracticeSummaryPresentation.FINALIZING,
    val saveFailure: PracticeSaveFailure? = null,
    val messages: List<TranscriptMessageUiState> = emptyList(),
    val isTranscriptVisible: Boolean = false,
    val loadFailure: HistoryReadFailure? = null
) {
    val canReload: Boolean
        get() = presentation == PracticeSummaryPresentation.UNAVAILABLE &&
            (loadFailure == HistoryReadFailure.NETWORK || loadFailure == HistoryReadFailure.UNKNOWN)

    val canRetrySave: Boolean
        get() = saveFailure?.let(PracticeSaveRetryRules::canRetry) != false
}
