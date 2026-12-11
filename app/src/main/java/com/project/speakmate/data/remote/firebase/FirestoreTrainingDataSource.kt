package com.project.speakmate.data.remote.firebase

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.project.speakmate.domain.model.SpeakingLevel
import javax.inject.Inject
import kotlinx.coroutines.tasks.await

class FirestoreTrainingDataSource @Inject constructor(private val firestore: FirebaseFirestore) {
    suspend fun getTrainingPath(level: SpeakingLevel, requireServer: Boolean): DocumentSnapshot =
        getRequired(FirestoreCollection.TRAINING_PATHS, level.name, requireServer, "Training path")

    suspend fun getTrainingGoal(goalId: String, requireServer: Boolean): DocumentSnapshot =
        getRequired(FirestoreCollection.TRAINING_GOALS, goalId, requireServer, "Training goal")

    suspend fun getTrainingUnit(unitId: String, requireServer: Boolean): DocumentSnapshot =
        getRequired(FirestoreCollection.TRAINING_UNITS, unitId, requireServer, "Training unit")

    suspend fun getAssessment(assessmentId: String, requireServer: Boolean): DocumentSnapshot =
        getRequired(FirestoreCollection.GOAL_ASSESSMENTS, assessmentId, requireServer, "Goal assessment")

    suspend fun getVocabulary(id: String): DocumentSnapshot? = getOptional(FirestoreCollection.VOCABULARIES, id)

    suspend fun getGrammar(id: String): DocumentSnapshot? = getOptional(FirestoreCollection.GRAMMAR_POINTS, id)

    suspend fun getPattern(id: String): DocumentSnapshot? = getOptional(FirestoreCollection.SENTENCE_PATTERNS, id)

    private suspend fun getRequired(
        collection: String,
        documentId: String,
        requireServer: Boolean,
        label: String
    ): DocumentSnapshot =
        firestore
            .collection(collection)
            .document(documentId)
            .get(requireServer.toFirestoreSource())
            .await()
            .required("$label $documentId")

    private suspend fun getOptional(collection: String, documentId: String): DocumentSnapshot? =
        firestore.collection(collection).document(documentId).get().await().takeIf { it.exists() }
}
