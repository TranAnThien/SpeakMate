package com.project.speakmate.ui.practice.state

import androidx.compose.runtime.Immutable
import com.project.speakmate.ui.components.ContentFilterUiState

enum class CatalogSyncBanner {
    NONE,
    UPDATING,
    PARTIAL_FAILURE,
    STALE
}

@Immutable
data class ScenarioCatalogUiState(
    val presentation: ScenarioCatalogPresentation = ScenarioCatalogPresentation.POPULATED,
    val categories: List<ContentFilterUiState> = emptyList(),
    val selectedCategoryId: String = "",
    val scenarios: List<ScenarioItemUiState> = emptyList(),
    val isRefreshing: Boolean = false,
    val hasRefreshError: Boolean = false,
    val banner: CatalogSyncBanner = CatalogSyncBanner.NONE,
    val isInfoVisible: Boolean = false
)
