package com.project.speakmate.ui.training

import com.project.speakmate.domain.model.Scenario
import com.project.speakmate.domain.model.SpeakingLevel
import com.project.speakmate.domain.model.TrainingPath
import com.project.speakmate.domain.repository.TrainingRepository
import kotlinx.coroutines.CompletableDeferred

class FakeUnitResultTrainingRepository : TrainingRepository {
    var path = UnitResultTestFixtures.path
    var failure: Exception? = null
    var pathGate: CompletableDeferred<Unit>? = null
    val serverRequests = mutableListOf<Boolean>()
    var activeRequests = 0

    override suspend fun getTrainingPath(level: SpeakingLevel, requireServer: Boolean): Result<TrainingPath> {
        serverRequests += requireServer
        activeRequests++
        try {
            pathGate?.await()
            val exception = failure
            return if (exception == null) Result.success(path) else Result.failure(exception)
        } finally {
            activeRequests--
        }
    }

    override suspend fun getTrainingPathStructure(level: SpeakingLevel) = Result.success(path)

    override suspend fun getScenario(scenarioId: String, requireServer: Boolean): Result<Scenario> =
        Result.failure(IllegalStateException())

    override suspend fun getScenarioImageUrl(scenarioId: String): Result<String> =
        Result.failure(IllegalStateException())
}
