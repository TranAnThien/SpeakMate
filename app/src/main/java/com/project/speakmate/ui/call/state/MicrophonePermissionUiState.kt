package com.project.speakmate.ui.call.state

import androidx.compose.runtime.Immutable

@Immutable
data class MicrophonePermissionUiState(
    val isDenied: Boolean = false,
    val hasRecheckFailed: Boolean = false,
    val hasSettingsLaunchFailed: Boolean = false
)
