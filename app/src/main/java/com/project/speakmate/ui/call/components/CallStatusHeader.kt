package com.project.speakmate.ui.call.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.project.speakmate.R
import com.project.speakmate.domain.model.CallActivityType
import com.project.speakmate.domain.model.PlacementRole
import com.project.speakmate.domain.model.SpeakingLevel
import com.project.speakmate.ui.call.state.CallPresentation
import com.project.speakmate.ui.components.assessment.rememberSpeakingLevelLabel
import com.project.speakmate.ui.components.text.BodyText
import com.project.speakmate.ui.components.text.CaptionText
import com.project.speakmate.ui.components.text.DetailText
import com.project.speakmate.ui.components.text.HeadingText
import com.project.speakmate.ui.theme.DesignColor
import com.project.speakmate.ui.theme.DesignTypography

@Composable
fun CallStatusHeader(
    title: String,
    presentation: CallPresentation,
    modifier: Modifier = Modifier,
    durationContent: @Composable () -> Unit,
    isMuted: Boolean = false,
    activityType: CallActivityType = CallActivityType.FREE_PRACTICE,
    activityIndex: Int? = null,
    onShowTitle: () -> Unit = {},
    isCompact: Boolean = false,
    activityLevel: SpeakingLevel? = null,
    activityRole: PlacementRole? = null,
    goalNumber: Int? = null,
    goalTitle: String = "",
    isReplay: Boolean = false,
    shouldSavePractice: Boolean = true
) {
    val isAssessmentCall = activityType == CallActivityType.INITIAL_PLACEMENT ||
        activityType == CallActivityType.REASSESSMENT
    val headerTitle =
        if (activityType == CallActivityType.INITIAL_PLACEMENT) {
            stringResource(R.string.call_placement_title)
        } else if (activityType == CallActivityType.GOAL_ASSESSMENT) {
            stringResource(
                if (isReplay) R.string.call_goal_assessment_replay_title else R.string.goal_assessment_header
            )
        } else if (activityType == CallActivityType.REASSESSMENT) {
            rememberReassessmentCallTitle(
                presentation = presentation,
                activityIndex = activityIndex,
                activityLevel = activityLevel
            )
        } else {
            title
        }
    val showMutedStatus =
        isMuted &&
            (presentation == CallPresentation.LISTENING ||
                presentation == CallPresentation.USER_SPEAKING ||
                presentation == CallPresentation.BARGE_IN)
    val pillBackground =
        when {
            showMutedStatus -> DesignColor.ErrorSurface
            isAssessmentCall && presentation == CallPresentation.CONNECTING ->
                DesignColor.SuccessContainer
            presentation == CallPresentation.READY || presentation == CallPresentation.CONNECTING ->
                DesignColor.SurfaceContainerHigh
            presentation == CallPresentation.PROCESSING || presentation == CallPresentation.FINALIZING ->
                DesignColor.SecondaryContainer
            presentation == CallPresentation.SPEAKING -> DesignColor.PrimaryContainer
            presentation == CallPresentation.PAUSED ||
                presentation == CallPresentation.RECONNECTING ||
                presentation == CallPresentation.MICROPHONE_BLOCKED -> DesignColor.WarningContainer
            presentation == CallPresentation.FAILED -> DesignColor.ErrorSurface
            else -> DesignColor.SuccessContainer
        }
    val pillDotColor =
        when {
            showMutedStatus -> DesignColor.Error
            isAssessmentCall && presentation == CallPresentation.CONNECTING ->
                DesignColor.Success
            presentation == CallPresentation.READY || presentation == CallPresentation.CONNECTING ->
                DesignColor.Outline
            presentation == CallPresentation.PROCESSING || presentation == CallPresentation.FINALIZING ->
                DesignColor.Secondary
            presentation == CallPresentation.SPEAKING -> DesignColor.Primary
            presentation == CallPresentation.PAUSED ||
                presentation == CallPresentation.RECONNECTING ||
                presentation == CallPresentation.MICROPHONE_BLOCKED -> DesignColor.OnWarningContainer
            presentation == CallPresentation.FAILED -> DesignColor.Error
            else -> DesignColor.Success
        }
    val pillTextColor =
        when {
            showMutedStatus -> DesignColor.OnErrorContainer
            isAssessmentCall && presentation == CallPresentation.CONNECTING ->
                DesignColor.OnSuccessContainer
            presentation == CallPresentation.READY || presentation == CallPresentation.CONNECTING ->
                DesignColor.Muted
            presentation == CallPresentation.PROCESSING || presentation == CallPresentation.FINALIZING ->
                DesignColor.OnSecondaryContainer
            presentation == CallPresentation.SPEAKING -> DesignColor.OnPrimaryContainer
            presentation == CallPresentation.PAUSED ||
                presentation == CallPresentation.RECONNECTING ||
                presentation == CallPresentation.MICROPHONE_BLOCKED -> DesignColor.OnWarningContainer
            presentation == CallPresentation.FAILED -> DesignColor.OnErrorContainer
            else -> DesignColor.OnSuccessContainer
        }
    val statusText =
        stringResource(
            when {
                showMutedStatus -> R.string.call_muted
                presentation == CallPresentation.READY -> R.string.call_ready
                presentation == CallPresentation.CONNECTING -> R.string.call_connecting
                presentation == CallPresentation.USER_SPEAKING -> R.string.call_user_speaking
                presentation == CallPresentation.FINALIZING -> R.string.call_finalizing
                presentation == CallPresentation.PROCESSING -> R.string.call_processing
                presentation == CallPresentation.SPEAKING -> R.string.call_speaking
                presentation == CallPresentation.PAUSED -> R.string.call_paused
                presentation == CallPresentation.BARGE_IN -> R.string.call_barge_in
                presentation == CallPresentation.RECONNECTING -> R.string.call_reconnecting
                presentation == CallPresentation.MICROPHONE_BLOCKED -> R.string.call_microphone_blocked
                else -> R.string.call_listening
            }
        )
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(top = if (isCompact) 4.dp else 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        HeadingText(
            text = headerTitle,
            modifier =
                Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(
                        role = Role.Button,
                        onClickLabel = stringResource(R.string.call_show_full_title),
                        onClick = onShowTitle
                    ),
            style = DesignTypography.AppBar,
            color = DesignColor.Text,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (!isCompact || !shouldSavePractice) {
            Spacer(Modifier.height(4.dp))
            val subtitle =
                if (!shouldSavePractice) {
                    stringResource(R.string.call_debug_subtitle)
                } else when (activityType) {
                    CallActivityType.FREE_PRACTICE -> stringResource(R.string.call_free_practice_subtitle)
                    CallActivityType.TRAINING_UNIT ->
                        when {
                            isReplay -> rememberCallUnitReplayLabel(
                                activityIndex = activityIndex,
                                goalNumber = goalNumber
                            )
                            activityIndex != null -> stringResource(R.string.call_unit_subtitle, activityIndex)
                            else -> stringResource(R.string.history_type_unit)
                        }
                    CallActivityType.GOAL_ASSESSMENT -> {
                        val resolvedGoalTitle = goalTitle.ifBlank { title }
                        if (goalNumber != null && resolvedGoalTitle.isNotBlank()) {
                            stringResource(R.string.call_goal_subtitle, goalNumber, resolvedGoalTitle)
                        } else {
                            resolvedGoalTitle.ifBlank { stringResource(R.string.goal_assessment_header) }
                        }
                    }
                    CallActivityType.INITIAL_PLACEMENT -> if (
                        presentation == CallPresentation.CONNECTING && activityLevel != null
                    ) {
                        stringResource(
                            when (activityRole) {
                                PlacementRole.INITIAL, null -> R.string.call_placement_connecting_initial
                                PlacementRole.PROBE -> R.string.call_placement_connecting_probe
                                PlacementRole.CONFIRMATION -> R.string.call_placement_connecting_confirmation
                            },
                            activityLevel.name
                        )
                    } else stringResource(R.string.call_placement_active_subtitle)
                    CallActivityType.REASSESSMENT ->
                        rememberReassessmentCallSubtitle(
                            presentation = presentation,
                            activityIndex = activityIndex,
                            activityLevel = activityLevel
                        )
                }
            CaptionText(text = subtitle, color = DesignColor.Muted, textAlign = TextAlign.Center)
        }
        if (!isCompact && activityType == CallActivityType.REASSESSMENT) {
            ReassessmentCallStep(activityIndex = activityIndex, activityLevel = activityLevel)
        } else if (!isCompact && activityType == CallActivityType.INITIAL_PLACEMENT && activityLevel != null) {
            DetailText(
                text = stringResource(
                    R.string.placement_task_label,
                    activityLevel.name,
                    stringResource(
                        when (activityRole) {
                            PlacementRole.INITIAL, null -> R.string.placement_role_initial
                            PlacementRole.PROBE -> R.string.placement_role_probe
                            PlacementRole.CONFIRMATION -> R.string.placement_role_confirmation
                        }
                    )
                )
            )
        } else if (!isCompact && activityLevel != null) {
            DetailText(text = stringResource(R.string.call_target_level, rememberSpeakingLevelLabel(activityLevel)))
        }
        if (!isCompact && activityRole != null && !isAssessmentCall) {
            DetailText(
                text =
                    stringResource(
                        when (activityRole) {
                            PlacementRole.INITIAL -> R.string.assessment_role_initial
                            PlacementRole.PROBE -> R.string.assessment_role_probe
                            PlacementRole.CONFIRMATION -> R.string.assessment_role_confirmation
                        }
                    )
            )
        }
        Spacer(Modifier.height(16.dp))
        Row(
            modifier =
                Modifier
                    .heightIn(min = 32.dp)
                    .background(pillBackground, CircleShape)
                    .padding(start = 12.dp, top = 6.dp, end = 16.dp, bottom = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(8.dp).background(pillDotColor, CircleShape))
            DetailText(text = statusText, style = DesignTypography.CallStatus, color = pillTextColor)
        }
        Spacer(Modifier.height(8.dp))
        if (presentation != CallPresentation.READY &&
            (isAssessmentCall || presentation != CallPresentation.CONNECTING)) {
            durationContent()
        }
    }
}

@Composable
fun CallDurationLabel(label: String, modifier: Modifier = Modifier) {
    BodyText(text = label, modifier = modifier, style = DesignTypography.CallTimer, color = DesignColor.Text)
}
