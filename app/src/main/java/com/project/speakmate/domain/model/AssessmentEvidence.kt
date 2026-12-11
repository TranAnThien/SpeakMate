package com.project.speakmate.domain.model

data class AssessmentEvidence(
    val targetLevel: SpeakingLevel,
    val communicativeGoal: String,
    val requiredActions: List<RequiredAction>,
    val callOutcome: CallOutcome,
    val failure: CallFailure?,
    val hasUserSpeech: Boolean,
    val transcript: List<TranscriptMessage>,
    val audioDurationMillis: Long?,
    val assessmentAudioId: String? = null,
    val expiresAtMillis: Long? = null,
    val userId: String? = null,
    val feedbackLanguage: AppLanguage = AppLanguage.VIETNAMESE
) {
    companion object {
        fun fromCallSession(
            targetLevel: SpeakingLevel,
            communicativeGoal: String,
            session: CallSessionState,
            userId: String,
            expiresAtMillis: Long,
            requiredActions: List<RequiredAction> = emptyList(),
            transcript: List<TranscriptMessage> = session.transcript
        ): AssessmentEvidence =
            AssessmentEvidence(
                targetLevel = targetLevel,
                communicativeGoal = communicativeGoal,
                requiredActions = requiredActions,
                callOutcome = checkNotNull(session.outcome),
                failure = session.failure,
                hasUserSpeech = session.hasUserSpeech,
                transcript = transcript,
                audioDurationMillis = session.assessmentAudioDurationMillis,
                assessmentAudioId = session.assessmentAudioId,
                expiresAtMillis = expiresAtMillis,
                userId = userId
            )
    }
}
