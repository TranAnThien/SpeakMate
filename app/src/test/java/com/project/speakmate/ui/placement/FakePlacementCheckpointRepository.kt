package com.project.speakmate.ui.placement

import com.project.speakmate.domain.model.PlacementCheckpoint
import com.project.speakmate.domain.repository.PlacementCheckpointRepository
import kotlinx.coroutines.CompletableDeferred

class FakePlacementCheckpointRepository(
    var saved: PlacementCheckpoint? = null
) : PlacementCheckpointRepository {
    var clearCalls = 0
    var clearFailure: Exception? = null
    var clearGate: CompletableDeferred<Unit>? = null

    override suspend fun getCheckpoint(userId: String): PlacementCheckpoint? {
        return saved?.takeIf { it.userId == userId }
    }

    override suspend fun saveCheckpoint(checkpoint: PlacementCheckpoint) {
        saved = checkpoint
    }

    override suspend fun clearCheckpoint(userId: String) {
        clearCalls++
        clearGate?.await()
        clearFailure?.let { throw it }
        saved = null
    }
}
