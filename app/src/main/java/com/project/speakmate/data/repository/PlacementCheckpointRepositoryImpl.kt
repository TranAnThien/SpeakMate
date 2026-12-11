package com.project.speakmate.data.repository

import com.project.speakmate.data.dto.PlacementCheckpointDto
import com.project.speakmate.data.local.PlacementCheckpointLocalDataSource
import com.project.speakmate.domain.model.PlacementCheckpoint
import com.project.speakmate.domain.repository.PlacementCheckpointRepository
import javax.inject.Inject

class PlacementCheckpointRepositoryImpl @Inject constructor(
    private val localDataSource: PlacementCheckpointLocalDataSource
) : PlacementCheckpointRepository {
    override suspend fun getCheckpoint(userId: String): PlacementCheckpoint? {
        val json = localDataSource.getCheckpoint(userId) ?: return null
        val checkpoint = PlacementCheckpointDto(json).toPlacementCheckpoint()
        if (checkpoint == null || checkpoint.userId != userId) {
            localDataSource.clearCheckpoint(userId)
            return null
        }
        return checkpoint
    }

    override suspend fun saveCheckpoint(checkpoint: PlacementCheckpoint) {
        localDataSource.saveCheckpoint(checkpoint.userId, PlacementCheckpointDto.fromCheckpoint(checkpoint).toJson())
    }

    override suspend fun clearCheckpoint(userId: String) {
        localDataSource.clearCheckpoint(userId)
    }
}
