package com.project.speakmate.ui.placement

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.project.speakmate.R
import com.project.speakmate.domain.model.ReassessmentTransition
import com.project.speakmate.ui.components.header.BackAppBar
import com.project.speakmate.ui.placement.components.PromotionResultActions
import com.project.speakmate.ui.placement.components.PromotionResultContent
import com.project.speakmate.ui.placement.state.PromotionResultUiState
import com.project.speakmate.ui.theme.DesignColor

@Composable
fun PromotionResultScreen(
    state: PromotionResultUiState,
    onBack: () -> Unit,
    onOpenPromotedPath: () -> Unit,
    onReturnToCurrentPath: () -> Unit,
    onRetryAssessment: () -> Unit,
    modifier: Modifier = Modifier,
    onRetrySave: () -> Unit = {},
    onOpenProfile: () -> Unit = {}
) {
    val isPromoted = state.transition is ReassessmentTransition.Promoted
    val actions: @Composable () -> Unit = {
        PromotionResultActions(
            state = state,
            onOpenPromotedPath = onOpenPromotedPath,
            onReturnToCurrentPath = onReturnToCurrentPath,
            onRetryAssessment = onRetryAssessment,
            onRetrySave = onRetrySave,
            onOpenProfile = onOpenProfile,
            modifier = Modifier.fillMaxWidth()
        )
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DesignColor.Background)
    ) {
        if (isPromoted && !state.isResultSaved || state.transition is ReassessmentTransition.NotEligible ||
            state.transition is ReassessmentTransition.Stopped &&
            state.transition.reason != ReassessmentTransition.StopReason.TECHNICAL_RETRY_LIMIT) {
            BackAppBar(title = stringResource(R.string.promotion_header), onBack = onBack)
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            PromotionResultContent(
                state = state,
                modifier = Modifier.fillMaxWidth(),
                actions = { if (!isPromoted) actions() }
            )
        }
        if (isPromoted) {
            Box(modifier = Modifier.fillMaxWidth().padding(16.dp)) { actions() }
        }
    }
}
