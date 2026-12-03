package com.project.speakmate.ui.placement.state

sealed interface ReassessmentDialog {
    data object DiscardRecording : ReassessmentDialog
    data object DiscardResult : ReassessmentDialog
}
