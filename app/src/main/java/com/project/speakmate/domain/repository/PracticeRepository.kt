package com.project.speakmate.domain.repository

import com.project.speakmate.domain.model.FreePractice
import com.project.speakmate.domain.model.ScenarioPreparationMetadata

interface PracticeRepository {
    suspend fun getScenarioCatalog(requireServer: Boolean = false): Result<List<FreePractice>>
    suspend fun getScenarioPreparationMetadata(scenarioId: String, requireServer: Boolean = false): Result<ScenarioPreparationMetadata>
}
