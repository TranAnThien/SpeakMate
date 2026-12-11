package com.project.speakmate.ui.practice

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.project.speakmate.domain.model.FreePractice
import com.project.speakmate.domain.repository.PracticeRepository
import com.project.speakmate.domain.repository.ScenarioRepository
import com.project.speakmate.domain.repository.ScenarioCatalogSnapshot
import com.project.speakmate.ui.components.ContentFilterUiState
import com.project.speakmate.ui.practice.state.CatalogSyncBanner
import com.project.speakmate.ui.practice.state.ScenarioCatalogPresentation
import com.project.speakmate.ui.practice.state.ScenarioCatalogUiState
import com.project.speakmate.ui.practice.state.ScenarioItemUiState
import com.project.speakmate.utils.AppConstant
import com.project.speakmate.utils.extension.default
import com.project.speakmate.utils.extension.suspendRunCatching
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class PracticeViewModel
@Inject
constructor(
    private val practiceRepository: PracticeRepository,
    private val scenarioRepository: ScenarioRepository
) : ViewModel() {

    private data class MappedCatalog(
        val items: List<ScenarioItemUiState>,
        val failedCount: Int
    )

    private val _uiState = MutableStateFlow(ScenarioCatalogUiState())
    val uiState: StateFlow<ScenarioCatalogUiState> = _uiState.asStateFlow()

    private var catalogItems = emptyList<ScenarioItemUiState>()
    private var catalogJob: Job? = null
    private var hasLoadedCatalog = false

    init {
        loadCatalog()
    }

    fun loadCatalog() {
        catalogJob?.cancel()
        catalogJob =
            viewModelScope.launch {
                _uiState.update {
                    it.copy(
                        presentation = if (hasLoadedCatalog) it.presentation else ScenarioCatalogPresentation.LOADING,
                        isRefreshing = hasLoadedCatalog,
                        hasRefreshError = false,
                        banner = if (hasLoadedCatalog) CatalogSyncBanner.UPDATING else CatalogSyncBanner.NONE
                    )
                }
                val initialResult =
                    suspendRunCatching { practiceRepository.getScenarioCatalogSnapshot(requireServer = false).getOrThrow() }
                ensureActive()
                val initialSnapshot =
                    initialResult.getOrElse {
                        publishCatalogFailure()
                        return@launch
                    }

                var activeSnapshot: ScenarioCatalogSnapshot = initialSnapshot
                var requireServerForDetails = false

                if (initialSnapshot.isFromCache) {
                    if (initialSnapshot.practices.isNotEmpty()) {
                        val cachedMapped = mapToUiState(initialSnapshot.practices, requireServer = false)
                        ensureActive()
                        val cached = cachedMapped.getOrNull()
                        if (cached != null && cached.items.isNotEmpty()) {
                            publishCatalog(
                                practices = initialSnapshot.practices,
                                items = cached.items,
                                isRefreshing = true,
                                banner = CatalogSyncBanner.UPDATING
                            )
                        }
                    }

                    val serverResult =
                        suspendRunCatching { practiceRepository.getScenarioCatalogSnapshot(requireServer = true).getOrThrow() }
                    ensureActive()
                    val serverSnapshot =
                        serverResult.getOrElse {
                            if (hasLoadedCatalog) {
                                publishCatalogFailure()
                            } else if (initialSnapshot.practices.isEmpty()) {
                                _uiState.update { state ->
                                    state.copy(
                                        presentation = ScenarioCatalogPresentation.UNVERIFIED_EMPTY_CACHE,
                                        isRefreshing = false,
                                        hasRefreshError = false,
                                        banner = CatalogSyncBanner.NONE
                                    )
                                }
                            } else {
                                publishCatalogFailure()
                            }
                            return@launch
                        }
                    activeSnapshot = serverSnapshot
                    requireServerForDetails = true
                }

                val practices = activeSnapshot.practices
                if (practices.isEmpty()) {
                    catalogItems = emptyList()
                    hasLoadedCatalog = false
                    _uiState.update {
                        it.copy(
                            presentation = ScenarioCatalogPresentation.UNCONFIGURED,
                            categories = listOf(ContentFilterUiState(id = AppConstant.PRACTICE_CATEGORY_ALL, label = "")),
                            selectedCategoryId = AppConstant.PRACTICE_CATEGORY_ALL,
                            scenarios = emptyList(),
                            isRefreshing = false,
                            hasRefreshError = false,
                            banner = CatalogSyncBanner.NONE
                        )
                    }
                    return@launch
                }

                val mappedResult = mapToUiState(practices, requireServer = requireServerForDetails)
                ensureActive()
                val mapped =
                    mappedResult.getOrElse {
                        publishCatalogFailure()
                        return@launch
                    }

                if (mapped.items.isEmpty()) {
                    if (mapped.failedCount > 0) {
                        publishCatalogFailure()
                    } else {
                        catalogItems = emptyList()
                        hasLoadedCatalog = false
                        _uiState.update {
                            it.copy(
                                presentation = ScenarioCatalogPresentation.EMPTY,
                                categories = buildFilters(practices),
                                selectedCategoryId = AppConstant.PRACTICE_CATEGORY_ALL,
                                scenarios = emptyList(),
                                isRefreshing = false,
                                hasRefreshError = false,
                                banner = CatalogSyncBanner.NONE
                            )
                        }
                    }
                    return@launch
                }

                publishCatalog(
                    practices = practices,
                    items = mapped.items,
                    isRefreshing = false,
                    banner = if (mapped.failedCount > 0) CatalogSyncBanner.PARTIAL_FAILURE else CatalogSyncBanner.NONE
                )
            }
    }

    fun selectCategory(categoryId: String) {
        if (_uiState.value.categories.none { it.id == categoryId }) return
        val filtered = filterItems(categoryId)
        _uiState.update { state ->
            state.copy(
                selectedCategoryId = categoryId,
                scenarios = filtered,
                presentation =
                    if (state.presentation == ScenarioCatalogPresentation.LOADING) state.presentation
                    else getPresentation(filtered)
            )
        }
    }

    fun clearFilter() {
        selectCategory(AppConstant.PRACTICE_CATEGORY_ALL)
    }

    fun showInfo() {
        _uiState.update { it.copy(isInfoVisible = true) }
    }

    fun dismissInfo() {
        _uiState.update { it.copy(isInfoVisible = false) }
    }

    private fun publishCatalog(
        practices: List<FreePractice>,
        items: List<ScenarioItemUiState>,
        isRefreshing: Boolean,
        banner: CatalogSyncBanner
    ) {
        val filters = buildFilters(practices)
        catalogItems = items.distinctBy { it.id }
        hasLoadedCatalog = true
        _uiState.update { state ->
            val selectedId =
                state.selectedCategoryId
                    .takeIf { id -> filters.any { it.id == id } }
                    .default(AppConstant.PRACTICE_CATEGORY_ALL)
            val filtered = filterItems(selectedId)
            state.copy(
                presentation = getPresentation(filtered),
                categories = filters,
                selectedCategoryId = selectedId,
                scenarios = filtered,
                isRefreshing = isRefreshing,
                hasRefreshError = false,
                banner = banner
            )
        }
    }

    private fun publishCatalogFailure() {
        _uiState.update { state ->
            state.copy(
                presentation =
                    if (hasLoadedCatalog) state.presentation
                    else ScenarioCatalogPresentation.LOAD_ERROR,
                isRefreshing = false,
                hasRefreshError = hasLoadedCatalog,
                banner = if (hasLoadedCatalog) CatalogSyncBanner.STALE else CatalogSyncBanner.NONE
            )
        }
    }

    private fun buildFilters(practices: List<FreePractice>): List<ContentFilterUiState> {
        val distinctCategories = practices.map { it.category }.distinct()
        val filters = mutableListOf(ContentFilterUiState(id = AppConstant.PRACTICE_CATEGORY_ALL, label = ""))
        filters.addAll(
            distinctCategories.map { category -> ContentFilterUiState(id = category, label = category) }
        )
        return filters
    }

    private fun filterItems(categoryId: String): List<ScenarioItemUiState> =
        if (categoryId == AppConstant.PRACTICE_CATEGORY_ALL) catalogItems
        else catalogItems.filter { it.categoryLabel == categoryId }

    private fun getPresentation(items: List<ScenarioItemUiState>): ScenarioCatalogPresentation =
        when {
            catalogItems.isEmpty() -> ScenarioCatalogPresentation.UNCONFIGURED
            items.isEmpty() -> ScenarioCatalogPresentation.FILTER_NO_MATCH
            else -> ScenarioCatalogPresentation.POPULATED
        }

    private suspend fun mapToUiState(
        practices: List<FreePractice>,
        requireServer: Boolean
    ): Result<MappedCatalog> =
        suspendRunCatching {
            coroutineScope {
                val results = practices
                    .map { fp ->
                        async {
                            val scenario =
                                try {
                                    scenarioRepository.getScenario(fp.scenarioId, requireServer) ?: return@async null
                                } catch (cancelled: CancellationException) {
                                    throw cancelled
                                } catch (_: Exception) {
                                    return@async null
                                }
                            val metadataResult =
                                practiceRepository.getScenarioPreparationMetadata(scenario.scenarioId, requireServer)
                            metadataResult.exceptionOrNull()?.let { if (it is CancellationException) throw it }
                            val metadata = metadataResult.getOrNull()
                            ScenarioItemUiState(
                                id = fp.practiceId,
                                title = scenario.name,
                                categoryLabel = fp.category,
                                description = scenario.description,
                                imageUrl = metadata?.imageUrl,
                                suggestedLevel = metadata?.suggestedLevel,
                                estimatedDurationMinutes = metadata?.estimatedDurationMinutes
                            )
                        }
                    }
                    .awaitAll()
                val items = results.filterNotNull()
                MappedCatalog(
                    items = items,
                    failedCount = results.size - items.size
                )
            }
        }
}
