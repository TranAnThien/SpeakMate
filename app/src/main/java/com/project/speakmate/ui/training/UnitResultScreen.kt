package com.project.speakmate.ui.training

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.airbnb.lottie.compose.LottieConstants
import com.project.speakmate.R
import com.project.speakmate.ui.components.lottie.AnimatedMascot
import com.project.speakmate.ui.components.lottie.MascotAnimation
import com.project.speakmate.ui.theme.DesignColor
import com.project.speakmate.ui.training.state.ActionCheckStatus
import com.project.speakmate.ui.training.state.CriterionStatus
import com.project.speakmate.ui.training.state.LessonResultUiState
import com.project.speakmate.ui.training.state.RequiredActionResultUi
import com.project.speakmate.ui.training.state.ResultOutcome
import com.project.speakmate.ui.training.state.SaveStatusKind
import com.project.speakmate.ui.training.state.SpeakingCriterionResultUi
import com.project.speakmate.utils.AppConstant
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun LessonResultScreen(
    uiState: LessonResultUiState,
    onBackClick: () -> Unit,
    onPrimaryClick: () -> Unit,
    onSecondaryClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (uiState) {
        LessonResultUiState.Grading -> GradingView(
            onBackToPathClick = onSecondaryClick,
            modifier = modifier,
        )

        is LessonResultUiState.GradingPending -> StatusActionView(
            pillLabel = uiState.pillLabel,
            pillBg = DesignColor.WarningContainer,
            pillFg = DesignColor.OnWarningContainer,
            pillIcon = Icons.Outlined.WarningAmber,
            mascotMarker = AppConstant.CALL_MASCOT_MUTED_MARKER,
            mascotFallbackRes = R.drawable.img_call_muted,
            title = uiState.title,
            body = uiState.body,
            primaryLabel = "Thử chấm lại",
            primaryEnabled = true,
            secondaryLabel = "Lưu phiên chưa đánh giá",
            onPrimaryClick = onPrimaryClick,
            onSecondaryClick = onSecondaryClick,
            modifier = modifier,
        )

        LessonResultUiState.GradingRetrying -> StatusActionView(
            pillLabel = "Đang chấm lại",
            pillBg = DesignColor.PrimaryContainer,
            pillFg = DesignColor.OnPrimaryContainer,
            mascotMarker = AppConstant.CALL_MASCOT_THINKING_MARKER,
            mascotFallbackRes = R.drawable.img_call_processing,
            title = "Đang chấm lại bản ghi",
            body = "Yêu cầu đang chạy. Bạn có thể rời màn; phiên vẫn ở phần đang chờ.",
            primaryLabel = "Đang chấm lại",
            primaryEnabled = false,
            secondaryLabel = "Về lịch sử",
            showSpinner = true,
            onPrimaryClick = {},
            onSecondaryClick = onSecondaryClick,
            modifier = modifier,
        )

        LessonResultUiState.EvidenceExpired -> StatusActionView(
            pillLabel = "Hết hạn bản ghi",
            pillBg = DesignColor.WarningContainer,
            pillFg = DesignColor.OnWarningContainer,
            title = "Bản ghi đã hết hạn",
            body = "Không thể chấm lại bản ghi này. Phiên hoàn tất hợp lệ được lưu chưa đánh giá và không tăng tiến độ.",
            primaryLabel = "Xem trạng thái lưu",
            primaryEnabled = true,
            secondaryLabel = "Về lộ trình",
            onPrimaryClick = onPrimaryClick,
            onSecondaryClick = onSecondaryClick,
            modifier = modifier,
        )

        LessonResultUiState.Unavailable -> ResultUnavailableView(
            onReviewLessonClick = onPrimaryClick,
            onBackToPathClick = onSecondaryClick,
            modifier = modifier,
        )

        is LessonResultUiState.SaveFlow -> ResultSaveFlowView(
            state = uiState,
            onPrimaryClick = onPrimaryClick,
            onSecondaryClick = onSecondaryClick,
            modifier = modifier,
        )

        is LessonResultUiState.Detail -> ResultDetailView(
            state = uiState,
            onBackClick = onBackClick,
            onPrimaryClick = onPrimaryClick,
            onSecondaryClick = onSecondaryClick,
            modifier = modifier,
        )
    }
}

@Composable
private fun GradingView(
    onBackToPathClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(modifier = modifier.fillMaxSize(), color = DesignColor.Background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 32.dp, start = 16.dp, end = 16.dp, bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically),
            ) {
                AnimatedMascot(
                    animation = MascotAnimation.CALL_MASCOT,
                    marker = AppConstant.CALL_MASCOT_THINKING_MARKER,
                    fallbackRes = R.drawable.img_call_processing,
                    iterations = LottieConstants.IterateForever,
                    modifier = Modifier.size(240.dp),
                )

                Column(
                    modifier = Modifier.widthIn(max = 320.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Đang chấm bài nói của bạn",
                        style = MaterialTheme.typography.headlineSmall,
                        color = DesignColor.Text,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = "Bạn có thể về Lộ trình trong khi chờ. Bài tiếp theo sẽ mở khi kết quả đạt được lưu thành công.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = DesignColor.Muted,
                        textAlign = TextAlign.Center,
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = DesignColor.Primary,
                    )
                    Text(
                        text = "Đang chấm bài nói...",
                        style = MaterialTheme.typography.bodySmall,
                        color = DesignColor.Muted,
                    )
                }
            }

            OutlinedButton(
                onClick = onBackToPathClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = CircleShape,
                border = BorderStroke(1.dp, DesignColor.Outline),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = DesignColor.Primary),
            ) {
                Text("Về lộ trình", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun StatusActionView(
    pillLabel: String,
    pillBg: Color,
    pillFg: Color,
    title: String,
    body: String,
    primaryLabel: String,
    primaryEnabled: Boolean,
    secondaryLabel: String,
    pillIcon: ImageVector? = null,
    mascotMarker: String? = null,
    mascotFallbackRes: Int = R.drawable.img_call_error,
    showSpinner: Boolean = false,
    onPrimaryClick: () -> Unit,
    onSecondaryClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(modifier = modifier.fillMaxSize(), color = DesignColor.Background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 32.dp, start = 16.dp, end = 16.dp, bottom = 24.dp),
        ) {
            Text(
                text = "Kết quả bài học",
                style = MaterialTheme.typography.titleLarge,
                color = DesignColor.Text,
                modifier = Modifier.fillMaxWidth(),
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
            ) {
                if (mascotMarker != null) {
                    AnimatedMascot(
                        animation = MascotAnimation.CALL_MASCOT,
                        marker = mascotMarker,
                        fallbackRes = mascotFallbackRes,
                        iterations = LottieConstants.IterateForever,
                        modifier = Modifier.size(184.dp),
                    )
                } else {
                    AnimatedMascot(
                        animation = MascotAnimation.NETWORK_ERROR,
                        modifier = Modifier.size(184.dp),
                    )
                }

                Surface(shape = CircleShape, color = pillBg) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (showSpinner) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp,
                                color = pillFg,
                            )
                        } else if (pillIcon != null) {
                            Icon(
                                imageVector = pillIcon,
                                contentDescription = null,
                                tint = DesignColor.Text,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                        Text(
                            text = pillLabel,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = pillFg,
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = DesignColor.Text,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = body,
                        style = MaterialTheme.typography.bodyMedium,
                        color = DesignColor.Muted,
                        textAlign = TextAlign.Center,
                    )
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = onPrimaryClick,
                        enabled = primaryEnabled,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DesignColor.Primary,
                            contentColor = DesignColor.OnPrimary,
                            disabledContainerColor = DesignColor.PrimaryContainer,
                            disabledContentColor = DesignColor.OnPrimaryContainer,
                        ),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (showSpinner) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = DesignColor.OnPrimaryContainer,
                                )
                            }
                            Text(primaryLabel, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    OutlinedButton(
                        onClick = onSecondaryClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, DesignColor.Outline),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = DesignColor.Primary),
                    ) {
                        Text(secondaryLabel, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun ResultUnavailableView(
    onReviewLessonClick: () -> Unit,
    onBackToPathClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(modifier = modifier.fillMaxSize(), color = DesignColor.Background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "Kết quả bài học",
                style = MaterialTheme.typography.titleLarge,
                color = DesignColor.Text,
                modifier = Modifier.fillMaxWidth(),
            )
            AnimatedMascot(
                animation = MascotAnimation.NETWORK_ERROR,
                modifier = Modifier.size(172.dp),
            )
            Text(
                text = "Không mở được kết quả Unit",
                style = MaterialTheme.typography.headlineSmall,
                color = DesignColor.Text,
                textAlign = TextAlign.Center,
            )
            Text(
                text = "Không có mã lần luyện hợp lệ để khôi phục. Hãy quay lại học liệu hoặc Lộ trình.",
                style = MaterialTheme.typography.bodyLarge,
                color = DesignColor.Muted,
                textAlign = TextAlign.Center,
            )
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Button(
                    onClick = onReviewLessonClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DesignColor.Primary,
                        contentColor = DesignColor.OnPrimary,
                    ),
                ) {
                    Text("Xem lại bài", style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = onBackToPathClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, DesignColor.Outline),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = DesignColor.Primary),
                ) {
                    Text("Về lộ trình", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun ResultSaveFlowView(
    state: LessonResultUiState.SaveFlow,
    onPrimaryClick: () -> Unit,
    onSecondaryClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val defaultPrimaryLabel = when (state.statusKind) {
        SaveStatusKind.Saving -> "Tiếp tục học"
        SaveStatusKind.Saved -> "Xem chi tiết kết quả"
        SaveStatusKind.SaveErrorRetryable,
        SaveStatusKind.AutoRetryCountdown -> "Thử lưu lại"
        SaveStatusKind.PermissionDenied,
        SaveStatusKind.Conflict,
        SaveStatusKind.InvalidPayload -> "Xem trong Lịch sử"
        SaveStatusKind.SavedButProgressReadError -> "Tải lại tiến độ"
    }
    val primaryLabel = state.primaryCtaLabel ?: defaultPrimaryLabel
    val secondaryLabel = when (state.statusKind) {
        SaveStatusKind.SaveErrorRetryable,
        SaveStatusKind.AutoRetryCountdown -> "Xem trong Lịch sử"
        else -> "Về lộ trình"
    }
    val isPrimaryEnabled = state.statusKind != SaveStatusKind.Saving

    val (statusBg, statusFg) = when (state.statusKind) {
        SaveStatusKind.Saving -> DesignColor.PrimaryContainer to DesignColor.OnPrimaryContainer
        SaveStatusKind.Saved,
        SaveStatusKind.SavedButProgressReadError -> DesignColor.SuccessContainer to DesignColor.OnSuccessContainer
        SaveStatusKind.AutoRetryCountdown -> DesignColor.WarningContainer to DesignColor.OnWarningContainer
        SaveStatusKind.SaveErrorRetryable,
        SaveStatusKind.PermissionDenied,
        SaveStatusKind.Conflict,
        SaveStatusKind.InvalidPayload -> DesignColor.ErrorSurface to DesignColor.OnErrorContainer
    }

    Surface(modifier = modifier.fillMaxSize(), color = DesignColor.Background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 32.dp, start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Kết quả bài học",
                style = MaterialTheme.typography.titleLarge,
                color = DesignColor.Text,
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = state.scoreHeadline,
                            fontSize = 32.sp,
                            lineHeight = 40.sp,
                            color = DesignColor.Text,
                            modifier = Modifier.weight(1f),
                        )
                        AnimatedMascot(
                            animation = MascotAnimation.CALL_MASCOT,
                            marker = AppConstant.CALL_MASCOT_IDLE_MARKER,
                            fallbackRes = R.drawable.img_placement_mascot,
                            iterations = LottieConstants.IterateForever,
                            modifier = Modifier.size(144.dp),
                        )
                    }
                }

                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = statusBg,
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                when (state.statusKind) {
                                    SaveStatusKind.Saving -> CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = statusFg,
                                    )
                                    SaveStatusKind.Saved,
                                    SaveStatusKind.SavedButProgressReadError -> Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = statusFg,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    SaveStatusKind.AutoRetryCountdown -> Icon(
                                        imageVector = Icons.Outlined.Schedule,
                                        contentDescription = null,
                                        tint = statusFg,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    else -> Icon(
                                        imageVector = Icons.Outlined.ErrorOutline,
                                        contentDescription = null,
                                        tint = statusFg,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Text(
                                    text = state.statusTitle,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = statusFg,
                                )
                            }
                            Text(
                                text = state.statusBody,
                                style = MaterialTheme.typography.bodyMedium.copy(color = statusFg),
                            )
                        }
                    }
                }

                if (state.requiredActions.isNotEmpty()) {
                    item {
                        Text(
                            text = state.actionsSectionTitle,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = DesignColor.Text,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }

                    items(state.requiredActions, key = { it.id }) { action ->
                        RequiredActionRow(action = action)
                    }
                }

                if (state.criteria.isNotEmpty()) {
                    item {
                        Text(
                            text = state.criteriaSectionTitle,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = DesignColor.Text,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }

                    items(state.criteria, key = { it.id }) { criterion ->
                        CriterionResultRow(criterion = criterion)
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = onPrimaryClick,
                    enabled = isPrimaryEnabled,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DesignColor.Primary,
                        contentColor = DesignColor.OnPrimary,
                        disabledContainerColor = DesignColor.SurfaceContainerHigh,
                        disabledContentColor = DesignColor.Outline,
                    ),
                ) {
                    Text(primaryLabel, style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = onSecondaryClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, DesignColor.Outline),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = DesignColor.Primary),
                ) {
                    Text(secondaryLabel, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ResultDetailView(
    state: LessonResultUiState.Detail,
    onBackClick: () -> Unit,
    onPrimaryClick: () -> Unit,
    onSecondaryClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val (headerBg, headerFg) = when (state.outcome) {
        ResultOutcome.Pass -> DesignColor.SuccessContainer to DesignColor.OnSuccessContainer
        ResultOutcome.Partial -> DesignColor.WarningContainer to DesignColor.OnWarningContainer
        ResultOutcome.FailRequiredAction,
        ResultOutcome.FailCriteria -> DesignColor.ErrorSurface to DesignColor.OnErrorContainer
        ResultOutcome.InsufficientEvidence -> DesignColor.SurfaceContainerHigh to DesignColor.Text
    }
    val messageColor = if (state.outcome == ResultOutcome.InsufficientEvidence) {
        DesignColor.Muted
    } else {
        headerFg
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = DesignColor.Background,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Kết quả bài học", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Quay lại",
                            tint = DesignColor.Text,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = DesignColor.Background,
                ),
            )
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Button(
                    onClick = onPrimaryClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DesignColor.Primary,
                        contentColor = DesignColor.OnPrimary,
                    ),
                ) {
                    Text(state.primaryCtaLabel, style = MaterialTheme.typography.labelLarge)
                }
                TextButton(
                    onClick = onSecondaryClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.textButtonColors(contentColor = DesignColor.Primary),
                ) {
                    Text(state.secondaryCtaLabel, style = MaterialTheme.typography.labelLarge)
                }
            }
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(28.dp),
                    color = headerBg,
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (state.outcome == ResultOutcome.Pass) {
                            CelebrationMascot(modifier = Modifier.size(240.dp))
                        } else {
                            AnimatedMascot(
                                animation = MascotAnimation.CALL_MASCOT,
                                marker = AppConstant.CALL_MASCOT_IDLE_MARKER,
                                fallbackRes = R.drawable.img_placement_mascot,
                                iterations = LottieConstants.IterateForever,
                                modifier = Modifier.size(240.dp),
                            )
                        }
                        Text(
                            text = state.headerTitle,
                            style = MaterialTheme.typography.headlineSmall.copy(color = headerFg),
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = state.headerMessage,
                            style = MaterialTheme.typography.bodyMedium.copy(color = messageColor),
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }

            if (state.requiredActions.isNotEmpty()) {
                item {
                    Text(
                        text = state.actionsSectionTitle,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = DesignColor.Text,
                    )
                }

                items(state.requiredActions, key = { it.id }) { action ->
                    RequiredActionRow(action = action)
                }
            }

            item {
                Text(
                    text = state.criteriaSectionTitle,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = DesignColor.Text,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }

            items(state.criteria, key = { it.id }) { criterion ->
                CriterionResultRow(criterion = criterion)
            }
        }
    }
}

@Composable
private fun CelebrationMascot(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "celebrationConfetti")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "confettiPhase",
    )

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val rad = phase * 2f * PI.toFloat()

            fun drawPiece(
                xRatio: Float,
                yRatio: Float,
                color: Color,
                isCircle: Boolean,
                baseAngle: Float,
                phaseOffset: Float,
            ) {
                val dy = sin(rad + phaseOffset) * 5.dp.toPx()
                val center = Offset(w * xRatio, h * yRatio + dy)
                if (isCircle) {
                    drawCircle(color = color, radius = 4.5.dp.toPx(), center = center)
                } else {
                    val rw = 11.dp.toPx()
                    val rh = 5.5.dp.toPx()
                    rotate(degrees = baseAngle + sin(rad + phaseOffset) * 12f, pivot = center) {
                        drawRoundRect(
                            color = color,
                            topLeft = Offset(center.x - rw / 2f, center.y - rh / 2f),
                            size = Size(rw, rh),
                            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                        )
                    }
                }
            }

            drawPiece(0.18f, 0.25f, Color(0xFFF59E0B), isCircle = false, baseAngle = -55f, phaseOffset = 0.0f)
            drawPiece(0.28f, 0.14f, Color(0xFF1E3A8A), isCircle = true, baseAngle = 0f, phaseOffset = 1.1f)
            drawPiece(0.16f, 0.45f, Color(0xFF16A34A), isCircle = false, baseAngle = -35f, phaseOffset = 2.0f)
            drawPiece(0.15f, 0.68f, Color(0xFFEA580C), isCircle = true, baseAngle = 0f, phaseOffset = 3.2f)

            drawPiece(0.67f, 0.13f, Color(0xFFF59E0B), isCircle = true, baseAngle = 0f, phaseOffset = 0.7f)
            drawPiece(0.79f, 0.27f, Color(0xFF1E3A8A), isCircle = false, baseAngle = 45f, phaseOffset = 1.9f)
            drawPiece(0.84f, 0.48f, Color(0xFFEA580C), isCircle = false, baseAngle = -55f, phaseOffset = 2.8f)
            drawPiece(0.86f, 0.69f, Color(0xFF16A34A), isCircle = true, baseAngle = 0f, phaseOffset = 4.1f)
        }

        AnimatedMascot(
            animation = MascotAnimation.CALL_MASCOT,
            marker = AppConstant.CALL_MASCOT_IDLE_MARKER,
            fallbackRes = R.drawable.img_placement_mascot,
            iterations = LottieConstants.IterateForever,
            modifier = Modifier.size(184.dp),
        )
    }
}

@Composable
private fun RequiredActionRow(action: RequiredActionResultUi) {
    val (icon, tint, defaultDesc) = when (action.status) {
        ActionCheckStatus.Done -> Triple(Icons.Rounded.CheckCircle, DesignColor.OnSuccessContainer, "Hoàn thành")
        ActionCheckStatus.NotDone -> Triple(Icons.Outlined.Cancel, DesignColor.OnErrorContainer, "Chưa hoàn thành")
        ActionCheckStatus.NotEvaluated -> Triple(Icons.Outlined.Info, DesignColor.Muted, "Chưa đánh giá")
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = DesignColor.Surface,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = action.title,
                    style = MaterialTheme.typography.bodyMedium.copy(color = DesignColor.Text),
                )
                Text(
                    text = action.customDescription ?: defaultDesc,
                    fontSize = 12.sp,
                    color = DesignColor.Muted,
                )
            }
        }
    }
}

@Composable
private fun CriterionResultRow(criterion: SpeakingCriterionResultUi) {
    val (chipLabel, chipBg, chipFg) = when (criterion.status) {
        CriterionStatus.Pass -> Triple("Đạt", DesignColor.SuccessContainer, DesignColor.OnSuccessContainer)
        CriterionStatus.Fail -> Triple("Chưa đạt", DesignColor.ErrorSurface, DesignColor.OnErrorContainer)
        CriterionStatus.Pending -> Triple("Chưa đánh giá", DesignColor.SurfaceContainerHigh, DesignColor.Muted)
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = DesignColor.Surface,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = criterion.name,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = DesignColor.Text,
                )
                Text(
                    text = criterion.description,
                    fontSize = 12.sp,
                    color = DesignColor.Muted,
                )
            }
            Surface(shape = CircleShape, color = chipBg) {
                Text(
                    text = chipLabel,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = chipFg,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }
    }
}
