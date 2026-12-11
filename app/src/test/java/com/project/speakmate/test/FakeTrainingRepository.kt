package com.project.speakmate.test

import com.project.speakmate.domain.model.SpeakingLevel
import com.project.speakmate.domain.model.TrainingPath
import com.project.speakmate.domain.repository.TrainingRepository
import kotlinx.coroutines.CompletableDeferred

class FakeTrainingRepository(
    var path: TrainingPath = TrainingTestFixtures.getPath(),
    var pathResult: Result<TrainingPath>? = null,
    var imageResult: Result<String> = Result.success("https://example.com/image.jpg"),
    var copyRequestedLevel: Boolean = false,
    var failure: Exception? = null,
    var pathGate: CompletableDeferred<Unit>? = null
) : TrainingRepository {
    val serverRequests = mutableListOf<Boolean>()
    var activeRequests = 0

    override suspend fun getTrainingPath(level: SpeakingLevel, requireServer: Boolean): Result<TrainingPath> {
        serverRequests += requireServer
        activeRequests++
        try {
            pathGate?.await()
            val exception = failure
            if (exception != null) return Result.failure(exception)
            val explicit = pathResult
            if (explicit != null) return explicit
            val resolved = if (copyRequestedLevel) path.copy(targetLevel = level) else path
            return Result.success(resolved)
        } finally {
            activeRequests--
        }
    }

    override suspend fun getTrainingPathStructure(level: SpeakingLevel): Result<TrainingPath> =
        Result.success(if (copyRequestedLevel) path.copy(targetLevel = level) else path)

    override suspend fun getScenarioImageUrl(scenarioId: String): Result<String> = imageResult
}
