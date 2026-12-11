package com.project.speakmate.ui.call.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.project.speakmate.R
import com.project.speakmate.domain.model.CallActivityType
import com.project.speakmate.ui.call.state.CallActivityUiState
import com.project.speakmate.ui.components.button.DialogActions
import com.project.speakmate.ui.components.dialog.MessageDialog

@Composable
fun CallEndConfirmation(
    activity: CallActivityUiState,
    hasUserSpeech: Boolean,
    hasInterimOnlySpeech: Boolean,
    onConfirmEndCall: () -> Unit,
    onContinueCall: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activityType = activity.type
    val shouldSavePractice = activity.shouldSavePractice
    val isSilent = !hasUserSpeech && !hasInterimOnlySpeech
    val isAssessment = activityType == CallActivityType.GOAL_ASSESSMENT ||
        activityType == CallActivityType.INITIAL_PLACEMENT || activityType == CallActivityType.REASSESSMENT
    MessageDialog(
        title = stringResource(
            when {
                !shouldSavePractice -> R.string.call_end_confirmation_title
                hasInterimOnlySpeech -> R.string.call_end_interim_title
                isSilent -> R.string.call_end_silent_title
                isAssessment -> R.string.call_end_assessment_title
                else -> R.string.call_end_confirmation_title
            }
        ),
        description = stringResource(
            when {
                !shouldSavePractice -> R.string.call_end_debug_description
                hasInterimOnlySpeech -> R.string.call_end_interim_description
                isSilent -> R.string.call_end_silent_description
                activityType == CallActivityType.FREE_PRACTICE -> R.string.call_end_free_spoken_description
                activityType == CallActivityType.TRAINING_UNIT && activity.isReplay ->
                    R.string.call_end_unit_replay_description
                activityType == CallActivityType.TRAINING_UNIT -> R.string.call_end_confirmation_description
                activityType == CallActivityType.GOAL_ASSESSMENT -> R.string.call_end_goal_description
                else -> R.string.call_end_assessment_description
            }
        ),
        onDismiss = onContinueCall,
        modifier = modifier
    ) {
        DialogActions(
            primaryText = stringResource(
                if (shouldSavePractice && isSilent) R.string.call_end_silent_confirm else R.string.call_confirm_end
            ),
            secondaryText = stringResource(
                if (shouldSavePractice && (isSilent || hasInterimOnlySpeech)) {
                    R.string.call_stay
                } else {
                    R.string.call_continue
                }
            ),
            onPrimaryAction = onConfirmEndCall,
            onSecondaryAction = onContinueCall,
            isDestructive = true
        )
    }
}
