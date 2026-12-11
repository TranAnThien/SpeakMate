package com.project.speakmate.ui.practice

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.project.speakmate.R
import com.project.speakmate.ui.components.ContentFilterRow
import com.project.speakmate.ui.components.ContentFilterUiState
import com.project.speakmate.ui.components.lottie.AnimatedMascot
import com.project.speakmate.ui.components.lottie.MascotAnimation
import com.project.speakmate.ui.practice.components.FreePracticeInfoBottomSheet
import com.project.speakmate.ui.practice.components.ScenarioCard
import com.project.speakmate.ui.practice.state.CatalogSyncBanner
import com.project.speakmate.ui.practice.state.ScenarioCatalogPresentation
import com.project.speakmate.ui.practice.state.ScenarioCatalogUiState
import com.project.speakmate.ui.practice.state.ScenarioItemUiState
import com.project.speakmate.ui.theme.DesignColor
import com.project.speakmate.utils.AppConstant

private val UpdatingBannerBorder = Color(0xFFCFD8E6)
private val PartialBannerBorder = Color(0xFFF3D399)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScenarioCatalogScreen(
    state: ScenarioCatalogUiState,
    onSelectCategory: (String) -> Unit,
    onSelectScenario: (String) -> Unit,
    onRetry: () -> Unit,
    onReturnToPath: () -> Unit,
    modifier: Modifier = Modifier,
    onInfoClick: () -> Unit = {},
    onDismissInfo: () -> Unit = {},
    onClearFilter: () -> Unit = {}
) {
    if (state.isInfoVisible) {
        FreePracticeInfoBottomSheet(onDismiss = onDismissInfo)
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = DesignColor.Background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.practice_catalog_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = DesignColor.Text
                    )
                },
                actions = {
                    IconButton(onClick = onInfoClick) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = stringResource(R.string.practice_info_action),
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
        ) {
            when (state.presentation) {
                ScenarioCatalogPresentation.LOADING -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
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

                ScenarioCatalogPresentation.EMPTY -> CatalogCenterStateView(
                    animation = MascotAnimation.EMPTY_STATE,
                    title = stringResource(R.string.practice_empty_title),
                    body = stringResource(R.string.practice_empty_description),
                    ctaLabel = stringResource(R.string.content_reload),
                    onCtaClick = onRetry,
                    modifier = Modifier.fillMaxSize()
                )

                ScenarioCatalogPresentation.UNCONFIGURED -> CatalogCenterStateView(
                    animation = MascotAnimation.EMPTY_STATE,
                    title = stringResource(R.string.practice_unconfigured_title),
                    body = stringResource(R.string.practice_unconfigured_description),
                    ctaLabel = stringResource(R.string.goal_assessment_return_to_path),
                    onCtaClick = onReturnToPath,
                    modifier = Modifier.fillMaxSize()
                )

                ScenarioCatalogPresentation.UNVERIFIED_EMPTY_CACHE -> CatalogCenterStateView(
                    animation = MascotAnimation.NETWORK_ERROR,
                    title = stringResource(R.string.practice_unverified_cache_title),
                    body = stringResource(R.string.practice_unverified_cache_description),
                    ctaLabel = stringResource(R.string.content_reload),
                    onCtaClick = onRetry,
                    modifier = Modifier.fillMaxSize()
                )

                ScenarioCatalogPresentation.LOAD_ERROR -> CatalogCenterStateView(
                    animation = MascotAnimation.NETWORK_ERROR,
                    title = stringResource(R.string.practice_error_title),
                    body = stringResource(R.string.practice_error_description),
                    ctaLabel = stringResource(R.string.content_reload),
                    onCtaClick = onRetry,
                    modifier = Modifier.fillMaxSize()
                )

                ScenarioCatalogPresentation.POPULATED,
                ScenarioCatalogPresentation.FILTER_NO_MATCH -> {
                    val allLabel = stringResource(R.string.practice_category_all)
                    val filters =
                        remember(state.categories, allLabel) {
                            state.categories.map { category ->
                                if (category.id == AppConstant.PRACTICE_CATEGORY_ALL) {
                                    category.copy(label = allLabel)
                                } else {
                                    category
                                }
                            }
                        }

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 48.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        item(key = "catalog-banner", contentType = CatalogSyncBanner::class) {
                            CatalogBannerItem(
                                banner = state.banner,
                                onRetry = onRetry
                            )
                        }

                        item(key = "catalog-filters", contentType = ContentFilterUiState::class) {
                            ContentFilterRow(
                                filters = filters,
                                selectedId = state.selectedCategoryId,
                                onSelectFilter = onSelectCategory
                            )
                        }

                        if (state.presentation == ScenarioCatalogPresentation.FILTER_NO_MATCH ||
                            state.scenarios.isEmpty()) {
                            item(key = "catalog-filter-no-match", contentType = "catalog-filter-no-match") {
                                CatalogCenterStateView(
                                    animation = MascotAnimation.EMPTY_STATE,
                                    title = stringResource(R.string.practice_filter_no_match_title),
                                    body = stringResource(R.string.practice_filter_no_match_description),
                                    ctaLabel = stringResource(R.string.practice_clear_filter),
                                    onCtaClick = onClearFilter
                                )
                            }
                        } else {
                            items(
                                items = state.scenarios,
                                key = { scenario -> "scenario:${scenario.id}" },
                                contentType = { ScenarioItemUiState::class }
                            ) { scenario ->
                                val onSelect =
                                    remember(scenario.id, onSelectScenario) { { onSelectScenario(scenario.id) } }
                                ScenarioCard(scenario, onSelect)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CatalogBannerItem(
    banner: CatalogSyncBanner,
    onRetry: () -> Unit
) {
    when (banner) {
        CatalogSyncBanner.NONE -> {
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
                        text = stringResource(R.string.practice_intro_title),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = DesignColor.Text
                    )
                    Text(
                        text = stringResource(R.string.practice_intro_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = DesignColor.Muted
                    )
                }
            }
        }

        CatalogSyncBanner.UPDATING -> {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = DesignColor.SecondaryContainer,
                border = BorderStroke(1.dp, UpdatingBannerBorder)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = DesignColor.Primary
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.practice_banner_updating_title),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = DesignColor.Text
                        )
                        Text(
                            text = stringResource(R.string.practice_banner_updating_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = DesignColor.Muted
                        )
                    }
                }
            }
        }

        CatalogSyncBanner.PARTIAL_FAILURE -> {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = DesignColor.WarningContainer,
                    border = BorderStroke(1.dp, PartialBannerBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.WarningAmber,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = DesignColor.OnWarningContainer
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = stringResource(R.string.practice_banner_partial_title),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = DesignColor.OnWarningContainer
                            )
                            Text(
                                text = stringResource(R.string.practice_banner_partial_body),
                                style = MaterialTheme.typography.bodyMedium,
                                color = DesignColor.OnWarningContainer
                            )
                        }
                    }
                }
                FilledTonalButton(
                    onClick = onRetry,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = DesignColor.SecondaryContainer,
                        contentColor = DesignColor.OnSecondaryContainer
                    )
                ) {
                    Text(
                        text = stringResource(R.string.practice_retry_update),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }

        CatalogSyncBanner.STALE -> {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = DesignColor.SurfaceContainer
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.practice_banner_stale_title),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            color = DesignColor.Text
                        )
                        Text(
                            text = stringResource(R.string.practice_banner_stale_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = DesignColor.Text
                        )
                    }
                }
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
                        text = stringResource(R.string.practice_retry_update),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun CatalogCenterStateView(
    animation: MascotAnimation,
    title: String,
    body: String,
    ctaLabel: String,
    onCtaClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
    ) {
        AnimatedMascot(
            animation = animation,
            modifier = Modifier.size(160.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = DesignColor.Text,
            textAlign = TextAlign.Center
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = DesignColor.Muted,
            textAlign = TextAlign.Center
        )
        Button(
            onClick = onCtaClick,
            modifier = Modifier.height(48.dp),
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = DesignColor.Primary,
                contentColor = DesignColor.OnPrimary
            ),
            contentPadding = PaddingValues(horizontal = 24.dp)
        ) {
            Text(ctaLabel, style = MaterialTheme.typography.labelLarge)
        }
    }
}
