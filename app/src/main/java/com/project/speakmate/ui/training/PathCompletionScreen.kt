package com.project.speakmate.ui.training

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.project.speakmate.R
import com.project.speakmate.ui.components.lottie.AnimatedMascot
import com.project.speakmate.ui.components.lottie.MascotAnimation
import com.project.speakmate.ui.theme.DesignColor
import com.project.speakmate.ui.training.state.PathCompletionUiState
import com.project.speakmate.utils.extension.defaultEmpty

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PathCompletionScreen(
    state: PathCompletionUiState,
    onBack: () -> Unit,
    onStartPromotion: () -> Unit,
    onReturnToPath: () -> Unit,
    onReviewPath: () -> Unit,
    onFreePractice: () -> Unit,
    modifier: Modifier = Modifier,
    onRetry: () -> Unit = onReturnToPath,
    isPromotionEnabled: Boolean = true
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = DesignColor.Background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.path_completion_header),
                        style = MaterialTheme.typography.titleLarge,
                        color = DesignColor.Text
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.content_back),
                            tint = DesignColor.Text
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = DesignColor.Background
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 24.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            when {
                state.isLoading -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(48.dp),
                            color = DesignColor.Primary
                        )
                        Text(
                            text = stringResource(R.string.path_completion_loading_title),
                            style = MaterialTheme.typography.headlineSmall,
                            color = DesignColor.Text,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = stringResource(R.string.path_completion_loading_description),
                            style = MaterialTheme.typography.bodyMedium,
                            color = DesignColor.Muted,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                state.hasLoadError || !state.isCompleted -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        AnimatedMascot(
                            animation = MascotAnimation.NETWORK_ERROR,
                            modifier = Modifier.size(160.dp)
                        )
                        Text(
                            text = stringResource(R.string.training_error_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = DesignColor.Text,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = stringResource(R.string.training_error_description),
                            style = MaterialTheme.typography.bodyMedium,
                            color = DesignColor.Muted,
                            textAlign = TextAlign.Center
                        )
                        Button(
                            onClick = onRetry,
                            modifier = Modifier.height(48.dp),
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = DesignColor.Primary,
                                contentColor = DesignColor.OnPrimary
                            ),
                            contentPadding = PaddingValues(horizontal = 24.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.content_retry),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }

                else -> {
                    val levelLabel = state.level.name
                    val nextLevelLabel = state.nextLevel?.name.defaultEmpty()
                    val bodyText =
                        if (state.isHighestLevel) stringResource(R.string.path_completion_b2_notice)
                        else stringResource(R.string.path_completion_runtime_description, levelLabel)
                    val primaryCta =
                        if (state.isHighestLevel) stringResource(R.string.path_completion_b2_cta)
                        else stringResource(R.string.path_completion_promote, nextLevelLabel)
                    val secondaryCta =
                        if (state.isHighestLevel) stringResource(R.string.path_completion_review, levelLabel)
                        else stringResource(R.string.goal_assessment_return_to_path)

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        AnimatedMascot(
                            animation = MascotAnimation.PATH_COMPLETE,
                            modifier = Modifier.size(202.dp)
                        )

                        Column(
                            modifier = Modifier.widthIn(max = 320.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.path_completion_title, levelLabel),
                                style = MaterialTheme.typography.headlineSmall,
                                color = DesignColor.Text,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = bodyText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = DesignColor.Muted,
                                textAlign = TextAlign.Center
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = if (state.isHighestLevel) onFreePractice else onStartPromotion,
                                enabled = state.isHighestLevel || isPromotionEnabled,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = DesignColor.Primary,
                                    contentColor = DesignColor.OnPrimary
                                )
                            ) {
                                Text(
                                    text = primaryCta,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                            TextButton(
                                onClick = if (state.isHighestLevel) onReviewPath else onReturnToPath,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                shape = CircleShape,
                                colors = ButtonDefaults.textButtonColors(
                                    contentColor = DesignColor.Primary
                                )
                            ) {
                                Text(
                                    text = secondaryCta,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
