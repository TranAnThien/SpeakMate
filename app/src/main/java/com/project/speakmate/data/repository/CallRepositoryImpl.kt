package com.project.speakmate.data.repository

import com.project.speakmate.data.session.CallSessionManager
import com.project.speakmate.domain.model.CallActivityContext
import com.project.speakmate.domain.model.CallActivityType
import com.project.speakmate.domain.model.RequiredAction
import com.project.speakmate.domain.model.SpeakingLevel
import com.project.speakmate.domain.repository.CallRepository
import com.project.speakmate.utils.extension.defaultEmpty
import javax.inject.Inject

class CallRepositoryImpl @Inject constructor(private val session: CallSessionManager) : CallRepository {
    companion object {
        private const val COMMON_RULES =
            "You are a voice conversation partner for an English learner. Speak English only.\n" +
                "Stay in the role described below for the whole call; never mention that you are an AI, " +
                "a tutor or an examiner.\n" +
                "Keep each turn short: one to three sentences, then give the learner the turn.\n" +
                "Ask open questions that need more than a yes or no answer.\n" +
                "If the learner answers with one or two words, ask a natural follow-up so they can say more.\n" +
                "If the learner speaks another language, reply briefly in simple English and continue the scenario.\n" +
                "If the learner is silent or unclear, repeat or rephrase your last question more simply.\n" +
                "Never end the conversation yourself."
        private const val LEVEL_LABEL = "Learner target level: "
        private const val LEVEL_RULE =
            ". Use vocabulary, sentence length and speaking speed that a learner at this level can follow."
        private const val GOAL_LABEL = "Communicative goal: "
        private const val REQUIRED_ACTIONS_LABEL = "Required actions the learner should perform in this conversation:"
        private const val REQUIRED_ACTION_PREFIX = "- "
        private const val FREE_PRACTICE_INSTRUCTION =
            "Activity: Free Practice. Keep the conversation relaxed and natural.\n" +
                "When the learner makes an error, you may naturally reuse the correct form in your reply, " +
                "without explaining grammar."
        private const val TRAINING_INSTRUCTION =
            "Activity: Guided Roleplay Training Unit.\n" +
                "Steer the scenario so each required action gets a natural chance to happen.\n" +
                "If the learner seems stuck on the same point for two turns, give one short hint or an example " +
                "phrase, then let them try.\n" +
                "When the learner makes an error, briefly reuse the correct form in your reply; do not lecture."
        private const val PLACEMENT_INSTRUCTION = "Activity: Initial Placement."
        private const val REASSESSMENT_INSTRUCTION = "Activity: Promotion Reassessment."
        private const val GOAL_ASSESSMENT_INSTRUCTION = "Activity: Goal Assessment."
        private const val ASSESSMENT_RULES =
            "This conversation is used to assess the learner. Your job is to collect enough of the learner's " +
                "own speech.\n" +
                "Speak less than the learner. Ask open follow-up questions so the learner takes at least four " +
                "turns and gives full answers."
        private const val ASSESSMENT_ACTION_RULE =
            "Through your role, create natural situations where each required action could happen, but never " +
                "name the action or tell the learner what to say."
        private const val ASSESSMENT_RESTRICTION =
            "Maintain the scenario role and natural conversation only. Do not correct the learner, " +
                "provide model answers, suggest how to answer, hint at incomplete required actions, " +
                "or scaffold their assessed performance."
    }

    override val sessionState
        get() = session.sessionState

    override val audioLevel
        get() = session.audioLevel

    override fun startCall(context: CallActivityContext) {
        val scenario = context.scenario
        val activityType = context.activityType
        val requiredActions = getRequiredActions(context)
        val prompt = buildString {
            appendLine(COMMON_RULES)
            appendLine()
            appendLine(scenario.name)
            appendLine(scenario.description)
            appendLine(scenario.promptTemplate)
            appendLine()
            getTargetLevel(context)?.let { append(LEVEL_LABEL).append(it.name).appendLine(LEVEL_RULE) }
            if (activityType != CallActivityType.FREE_PRACTICE) {
                append(GOAL_LABEL).appendLine(context.communicativeGoal)
            }
            if (requiredActions.isNotEmpty()) {
                appendLine(REQUIRED_ACTIONS_LABEL)
                requiredActions.forEach { append(REQUIRED_ACTION_PREFIX).appendLine(it.description) }
            }
            append(
                getActivityInstruction(
                    activityType = activityType,
                    hasRequiredActions = requiredActions.isNotEmpty()
                )
            )
        }
        session.startCall(prompt, activityType)
    }

    override fun toggleMute() = session.toggleMute()

    override fun setForeground(isForeground: Boolean, isMicrophoneSettingsOpen: Boolean) =
        session.setForeground(isForeground = isForeground, isMicrophoneSettingsOpen = isMicrophoneSettingsOpen)

    override fun resumeCall() = session.resumeCall()

    override fun endCall() = session.endCall()

    override fun playPronunciation(text: String) = session.playPronunciation(text)

    override fun stopPronunciation() = session.stopPronunciation()

    override fun close() = session.close()

    private fun getTargetLevel(context: CallActivityContext): SpeakingLevel? {
        val level =
            when (context) {
                is CallActivityContext.FreePractice -> null
                is CallActivityContext.Training -> context.activityScenario.targetLevel
                is CallActivityContext.Assessment -> context.targetLevel
            }
        return level?.takeIf { it != SpeakingLevel.NOT_ASSESSED }
    }

    private fun getRequiredActions(context: CallActivityContext): List<RequiredAction> =
        (context as? CallActivityContext.Training)?.activityScenario?.requiredActions.defaultEmpty()

    private fun getActivityInstruction(activityType: CallActivityType, hasRequiredActions: Boolean): String {
        val activity =
            when (activityType) {
                CallActivityType.FREE_PRACTICE -> return FREE_PRACTICE_INSTRUCTION
                CallActivityType.TRAINING_UNIT -> return TRAINING_INSTRUCTION
                CallActivityType.INITIAL_PLACEMENT -> PLACEMENT_INSTRUCTION
                CallActivityType.REASSESSMENT -> REASSESSMENT_INSTRUCTION
                CallActivityType.GOAL_ASSESSMENT -> GOAL_ASSESSMENT_INSTRUCTION
            }
        return listOfNotNull(
            activity,
            ASSESSMENT_RULES,
            ASSESSMENT_ACTION_RULE.takeIf { hasRequiredActions },
            ASSESSMENT_RESTRICTION
        ).joinToString(separator = "\n")
    }
}
