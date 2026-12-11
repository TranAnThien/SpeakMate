package com.project.speakmate.ui.practice

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.BrokenImage
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.project.speakmate.R
import com.project.speakmate.ui.components.assessment.rememberSpeakingLevelLabel
import com.project.speakmate.ui.components.lottie.AnimatedMascot
import com.project.speakmate.ui.components.lottie.MascotAnimation
import com.project.speakmate.ui.practice.components.parseMarkdownBold
import com.project.speakmate.ui.practice.state.ScenarioPreparationLoadError
import com.project.speakmate.ui.practice.state.ScenarioPreparationPresentation
import com.project.speakmate.ui.practice.state.ScenarioPreparationUiState
import com.project.speakmate.ui.theme.DesignColor
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScenarioPreparationScreen(
    state: ScenarioPreparationUiState,
    onBack: () -> Unit,
    onStartCall: () -> Unit,
    modifier: Modifier = Modifier,
    onRetry: () -> Unit = {},
    onBackToCatalog: () -> Unit = onBack,
    noticeContent: @Composable () -> Unit = {}
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = DesignColor.Background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.practice_preparation_header),
                        style = MaterialTheme.typography.titleLarge,
                        color = DesignColor.Text
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.accessibility_back),
                            tint = DesignColor.Text
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = DesignColor.Background
                )
            )
        },
        bottomBar = {
            when (state.presentation) {
                ScenarioPreparationPresentation.REMOVED -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
                    ) {
                        Button(
                            onClick = onBackToCatalog,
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
                                text = stringResource(R.string.practice_summary_return_catalog),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }

                ScenarioPreparationPresentation.SUCCESS -> {
                    when {
                        state.isStarting -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
                            ) {
                                BusyVerifyButton(label = stringResource(R.string.practice_verifying_call))
                            }
                        }

                        state.isReloading -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
                            ) {
                                BusyVerifyButton(label = stringResource(R.string.practice_reloading_scenario))
                            }
                        }

                        state.hasRefreshError -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    color = DesignColor.WarningContainer
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.WarningAmber,
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp),
                                            tint = DesignColor.OnWarningContainer
                                        )
                                        Text(
                                            text = stringResource(R.string.practice_verification_failed_banner),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = DesignColor.OnWarningContainer
                                        )
                                    }
                                }
                                Button(
                                    onClick = onRetry,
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
                                        text = stringResource(R.string.practice_reload_action),
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }

                        else -> {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                color = DesignColor.Background,
                                border = BorderStroke(1.dp, DesignColor.Border)
                            ) {
                                Box(modifier = Modifier.padding(16.dp)) {
                                    Button(
                                        onClick = onStartCall,
                                        enabled = state.scenario != null &&
                                            state.loadError != ScenarioPreparationLoadError.REMOVED,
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
                                            text = stringResource(R.string.practice_start_call),
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                ScenarioPreparationPresentation.LOADING,
                ScenarioPreparationPresentation.ERROR -> Unit
            }
        },
        snackbarHost = { noticeContent() }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (state.presentation) {
                ScenarioPreparationPresentation.LOADING -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(48.dp),
                            color = DesignColor.Primary
                        )
                        Text(
                            text = stringResource(R.string.practice_loading),
                            style = MaterialTheme.typography.bodyMedium,
                            color = DesignColor.Muted
                        )
                    }
                }

                ScenarioPreparationPresentation.REMOVED -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.practice_prep_eyebrow_prefix),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = DesignColor.Muted
                        )
                        Text(
                            text = stringResource(R.string.practice_removed_title),
                            style = MaterialTheme.typography.headlineSmall,
                            color = DesignColor.Text
                        )
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = DesignColor.Surface,
                            border = BorderStroke(1.dp, DesignColor.Border)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.practice_removed_card_title),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = DesignColor.Text
                                )
                                Text(
                                    text = stringResource(R.string.practice_removed_card_body),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = DesignColor.Muted
                                )
                            }
                        }
                    }
                }

                ScenarioPreparationPresentation.ERROR -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
                    ) {
                        AnimatedMascot(
                            animation = MascotAnimation.NETWORK_ERROR,
                            modifier = Modifier.size(160.dp)
                        )
                        Text(
                            text = stringResource(R.string.practice_prep_error_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = DesignColor.Text,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = stringResource(R.string.practice_prep_error_description),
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
                                text = stringResource(R.string.content_reload),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }

                ScenarioPreparationPresentation.SUCCESS -> {
                    var hasImageFailed by remember(state.imageUrl) { mutableStateOf(false) }
                    val eyebrowPrefix = stringResource(R.string.practice_prep_eyebrow_prefix)
                    val levelLabel = state.suggestedLevel?.let { rememberSpeakingLevelLabel(it) }
                    val eyebrow = remember(eyebrowPrefix, state.category, levelLabel) {
                        listOfNotNull(
                            eyebrowPrefix,
                            state.category.trim().takeIf(String::isNotBlank)?.uppercase(Locale.getDefault()),
                            levelLabel
                        ).joinToString(" · ")
                    }
                    val formattedContext = remember(state.context) { state.context.parseMarkdownBold() }
                    val formattedTips = remember(state.preCallHint) { state.preCallHint.parseMarkdownBold() }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (state.imageUrl.isNotBlank() && !hasImageFailed) {
                            AsyncImage(
                                model = state.imageUrl,
                                contentDescription = null,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(214.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(DesignColor.PrimaryContainer),
                                contentScale = ContentScale.Crop,
                                onError = { hasImageFailed = true }
                            )
                        } else {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(214.dp),
                                shape = RoundedCornerShape(16.dp),
                                color = DesignColor.SurfaceContainer,
                                border = BorderStroke(1.dp, DesignColor.Border)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.BrokenImage,
                                        contentDescription = null,
                                        modifier = Modifier.size(48.dp),
                                        tint = DesignColor.Muted
                                    )
                                }
                            }
                            Text(
                                text = stringResource(R.string.preparation_image_unavailable),
                                style = MaterialTheme.typography.bodyMedium,
                                color = DesignColor.Muted
                            )
                        }

                        Text(
                            text = eyebrow,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = DesignColor.Muted
                        )
                        Text(
                            text = state.title,
                            style = MaterialTheme.typography.headlineSmall,
                            color = DesignColor.Text
                        )

                        if (state.isReloading) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(24.dp),
                                    strokeWidth = 2.dp,
                                    color = DesignColor.Primary
                                )
                                Text(
                                    text = stringResource(R.string.practice_loading),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = DesignColor.Muted
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = DesignColor.Surface,
                            border = BorderStroke(1.dp, DesignColor.Border)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text =
                                        if (state.aiRole.isNotBlank())
                                            stringResource(R.string.practice_context_with_role, state.aiRole)
                                        else stringResource(R.string.practice_context_heading),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = DesignColor.Text
                                )
                                Text(
                                    text = formattedContext,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = DesignColor.Muted
                                )
                            }
                        }

                        if (state.preCallHint.isNotBlank()) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = DesignColor.SurfaceContainer
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.practice_hint_heading),
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = DesignColor.Text
                                    )
                                    Text(
                                        text = formattedTips,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = DesignColor.Muted
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BusyVerifyButton(label: String) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
        shape = CircleShape,
        color = DesignColor.PrimaryContainer
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = DesignColor.OnPrimaryContainer
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = DesignColor.OnPrimaryContainer
            )
        }
    }
}
