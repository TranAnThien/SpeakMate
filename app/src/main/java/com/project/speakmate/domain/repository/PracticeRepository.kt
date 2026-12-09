package com.project.speakmate.domain.repository

import com.project.speakmate.domain.model.FreePractice
import com.project.speakmate.domain.model.Scenario
import com.project.speakmate.domain.model.ScenarioPreparationMetadata

data class ScenarioCatalogSnapshot(
    val practices: List<FreePractice>,
    val isFromCache: Boolean = false
)

interface PracticeRepository {
    suspend fun getScenarioCatalog(requireServer: Boolean = false): Result<List<FreePractice>>
    suspend fun getScenarioCatalogSnapshot(requireServer: Boolean = false): Result<ScenarioCatalogSnapshot> =
        getScenarioCatalog(requireServer).map { ScenarioCatalogSnapshot(practices = it, isFromCache = false) }
    suspend fun getScenario(scenarioId: String, requireServer: Boolean = false): Result<Scenario>
    suspend fun getScenarioPreparationMetadata(scenarioId: String, requireServer: Boolean = false): Result<ScenarioPreparationMetadata>
}
