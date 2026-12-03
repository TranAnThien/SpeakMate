package com.project.speakmate.ui.placement.state

import com.project.speakmate.domain.model.PlacementStep

sealed interface PlacementDialog {
    data class Resume(val step: PlacementStep) : PlacementDialog

    data class RemoveCheckpointFailed(val shouldRestart: Boolean) : PlacementDialog

    data object DiscardRecording : PlacementDialog
}
