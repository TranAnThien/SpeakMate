package com.project.speakmate.ui.call

import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.project.speakmate.R
import com.project.speakmate.ui.call.components.CallExitNoticeCard
import kotlinx.coroutines.launch

@Composable
fun CallPermissionNoticeRoute(isNoticeReady: Boolean, viewModel: CallViewModel, modifier: Modifier = Modifier) {
    val hostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    val message by rememberUpdatedState(stringResource(R.string.call_permission_settings_unavailable))
    LaunchedEffect(isNoticeReady, viewModel, lifecycleOwner) {
        if (isNoticeReady) {
            lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                if (viewModel.consumeSettingsUnavailableNotice()) {
                    scope.launch { hostState.showSnackbar(message) }
                }
            }
        }
    }
    SnackbarHost(hostState = hostState, modifier = modifier) { data ->
        CallExitNoticeCard(message = data.visuals.message)
    }
}
