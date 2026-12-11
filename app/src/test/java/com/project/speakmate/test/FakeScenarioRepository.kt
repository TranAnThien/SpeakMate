package com.project.speakmate.test

import com.project.speakmate.domain.model.Scenario
import com.project.speakmate.domain.model.ScenarioPreparationMetadata
import com.project.speakmate.domain.repository.ScenarioRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay

class FakeScenarioRepository(
    var scenario: Scenario? =
        Scenario(
            scenarioId = "scenario-unit-1",
            name = "Scenario",
            description = "Bối cảnh: Scenario context",
            promptTemplate = "Prompt"
        ),
    var copyRequestedId: Boolean = false,
    var failure: Exception? = null,
    var gate: CompletableDeferred<Unit>? = null,
    var delayMillis: Long = 0L
) : ScenarioRepository {
    val requestedScenarioIds = mutableListOf<String>()

    override suspend fun getScenario(scenarioId: String, requireServer: Boolean): Scenario? {
        requestedScenarioIds += scenarioId
        if (delayMillis > 0L) delay(delayMillis)
        gate?.await()
        failure?.let { throw it }
        val resolved = scenario ?: return null
        return if (copyRequestedId) resolved.copy(scenarioId = scenarioId) else resolved
    }

    override suspend fun getScenarioPreparationMetadata(
        scenarioId: String,
        requireServer: Boolean
    ): ScenarioPreparationMetadata = ScenarioPreparationMetadata("", "", "", "")

    override suspend fun getScenarioImageUrl(scenarioId: String): String = ""
}
