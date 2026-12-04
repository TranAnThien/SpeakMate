package com.project.speakmate.ui.call

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.project.speakmate.domain.model.CallActivityContext
import com.project.speakmate.domain.model.CallActivityType
import com.project.speakmate.domain.model.Scenario
import com.project.speakmate.ui.call.state.MicrophonePermissionPresentation
import com.project.speakmate.ui.call.state.CallPresentation
import com.project.speakmate.utils.AppConstant

@Immutable
class CallPermissionController(
    val onRequestStart: () -> Unit,
    val onRecheckPermission: () -> Unit,
    val onDismissPermission: () -> Unit,
    val onRequestPermission: () -> Unit,
    val onOpenSettings: () -> Unit
)

@Composable
fun rememberCallPermissionController(
    viewModel: CallViewModel,
    scenario: Scenario,
    activityType: CallActivityType,
    communicativeGoal: String,
    activityContext: CallActivityContext?,
    shouldSavePractice: Boolean = true
): CallPermissionController {
    val contextState = rememberUpdatedState(LocalContext.current)
    val activityState = rememberUpdatedState(LocalActivity.current)
    val scenarioState = rememberUpdatedState(scenario)
    val activityTypeState = rememberUpdatedState(activityType)
    val communicativeGoalState = rememberUpdatedState(communicativeGoal)
    val activityContextState = rememberUpdatedState(activityContext)
    val shouldSavePracticeState = rememberUpdatedState(shouldSavePractice)
    val permission = Manifest.permission.RECORD_AUDIO
    val isAwaitingSettingsState = rememberSaveable { mutableStateOf(false) }
    val isPermissionRequestInProgressState = rememberSaveable { mutableStateOf(false) }
    val shouldOpenSettingsState = rememberSaveable { mutableStateOf(false) }

    LifecycleEventEffect(Lifecycle.Event.ON_START) { viewModel.setForeground(isForeground = true) }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        if (activityState.value?.isChangingConfigurations != true) {
            viewModel.setForeground(
                isForeground = false,
                isMicrophoneSettingsOpen = isAwaitingSettingsState.value
            )
        }
    }

    fun hasMicrophonePermission(): Boolean =
        ContextCompat.checkSelfPermission(contextState.value, permission) == PackageManager.PERMISSION_GRANTED

    fun startWithPermission() {
        shouldOpenSettingsState.value = false
        val currentScenario = scenarioState.value
        val currentActivityType = activityTypeState.value
        val callContext =
            activityContextState.value
                ?: when (currentActivityType) {
                    CallActivityType.FREE_PRACTICE -> CallActivityContext.FreePractice(currentScenario)
                    CallActivityType.INITIAL_PLACEMENT,
                    CallActivityType.REASSESSMENT ->
                        CallActivityContext.Assessment(
                            scenario = currentScenario,
                            activityType = currentActivityType,
                            communicativeGoal = communicativeGoalState.value
                        )
                    else -> {
                        viewModel.showConfigurationError()
                        return
                    }
                }
        viewModel.startCall(context = callContext, shouldSavePractice = shouldSavePracticeState.value)
    }

    fun requestStart() {
        if (hasMicrophonePermission()) startWithPermission()
        else
            viewModel.showMicrophonePermission(
                if (shouldOpenSettingsState.value) MicrophonePermissionPresentation.DENIED
                else MicrophonePermissionPresentation.RATIONALE
            )
    }

    fun dismissPermission() {
        isAwaitingSettingsState.value = false
        viewModel.dismissMicrophonePermission()
        viewModel.exitCall()
    }

    fun recheckPermission() {
        if (viewModel.uiState.value.presentation == CallPresentation.MICROPHONE_BLOCKED) {
            viewModel.resumeCall()
        } else if (hasMicrophonePermission()) {
            startWithPermission()
        } else {
            viewModel.showMicrophoneRecheckFailed()
        }
    }

    val permissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
            isPermissionRequestInProgressState.value = false
            if (viewModel.uiState.value.microphonePermission != null) {
                if (isGranted && hasMicrophonePermission()) {
                    startWithPermission()
                } else {
                    shouldOpenSettingsState.value =
                        activityState.value?.let {
                            !ActivityCompat.shouldShowRequestPermissionRationale(it, permission)
                        } == true
                    viewModel.showMicrophonePermission(MicrophonePermissionPresentation.DENIED)
                }
            }
        }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (isAwaitingSettingsState.value) {
            isAwaitingSettingsState.value = false
            val state = viewModel.uiState.value
            if (state.microphonePermission != null || state.presentation == CallPresentation.MICROPHONE_BLOCKED) {
                recheckPermission()
            }
        }
    }
    return remember(viewModel, permissionLauncher) {
        CallPermissionController(
            onRequestStart = { requestStart() },
            onRecheckPermission = { recheckPermission() },
            onDismissPermission = { dismissPermission() },
            onRequestPermission = {
                if (!isPermissionRequestInProgressState.value) {
                    if (hasMicrophonePermission()) {
                        startWithPermission()
                    } else {
                        isPermissionRequestInProgressState.value = true
                        try {
                            permissionLauncher.launch(permission)
                        } catch (_: IllegalStateException) {
                            isPermissionRequestInProgressState.value = false
                            viewModel.showMicrophonePermission(MicrophonePermissionPresentation.DENIED)
                        } catch (_: SecurityException) {
                            isPermissionRequestInProgressState.value = false
                            viewModel.showMicrophonePermission(MicrophonePermissionPresentation.DENIED)
                        }
                    }
                }
            },
            onOpenSettings = {
                isAwaitingSettingsState.value = true
                val currentContext = contextState.value
                val intent =
                    Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts(AppConstant.PACKAGE_URI_SCHEME, currentContext.packageName, null)
                    )
                try {
                    currentContext.startActivity(intent)
                } catch (_: ActivityNotFoundException) {
                    isAwaitingSettingsState.value = false
                    viewModel.showSettingsUnavailableNotice()
                } catch (_: SecurityException) {
                    isAwaitingSettingsState.value = false
                    viewModel.showSettingsUnavailableNotice()
                }
            }
        )
    }
}
