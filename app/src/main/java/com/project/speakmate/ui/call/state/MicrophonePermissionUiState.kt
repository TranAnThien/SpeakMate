package com.project.speakmate.ui.call.state

import androidx.compose.runtime.Immutable

@Immutable
data class MicrophonePermissionUiState(
    val presentation: MicrophonePermissionPresentation = MicrophonePermissionPresentation.RATIONALE,
    val hasRecheckFailed: Boolean = false,
    val hasSettingsLaunchFailed: Boolean = false
)
