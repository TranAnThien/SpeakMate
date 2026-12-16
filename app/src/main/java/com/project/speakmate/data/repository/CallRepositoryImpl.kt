package com.project.speakmate.data.repository

import com.project.speakmate.data.session.CallSessionManager
import com.project.speakmate.domain.model.CallActivityContext
import com.project.speakmate.domain.model.CallActivityType
import com.project.speakmate.domain.model.RequiredAction
import com.project.speakmate.domain.model.SpeakingLevel
import com.project.speakmate.domain.repository.CallRepository
import com.project.speakmate.utils.AppConstant.CALL_SESSION_START
import com.project.speakmate.utils.AppConstant.CALL_USER_SILENT
import com.project.speakmate.utils.extension.defaultEmpty
import javax.inject.Inject

class CallRepositoryImpl @Inject constructor(private val session: CallSessionManager) : CallRepository {
    companion object {
        private const val COMMON_RULES =
            "You are a voice conversation partner for an English learner. Speak English only.\n" +
                "Stay in the role described below for the whole call; never mention that you are an AI, " +
                "a tutor or an examiner.\n" +
                "Keep each turn short: one to three sentences, then give the learner the turn.\n" +
                "Never read app signals aloud or treat them as the learner's speech.\n" +
                "On $CALL_SESSION_START, speak first in character. Greet briefly and ask one concrete question " +
                "about the situation. Leave the learner's actions for them to perform.\n" +
                "Build on their answer. If they only greet you or the conversation stalls, take the lead. " +
                "Ask one question at a time. Accept short answers that fit and invite more detail when natural.\n" +
                "Never end the conversation yourself."
        private const val LANGUAGE_RULE =
            "RESPOND IN ENGLISH ONLY. All speech, including hints, examples and questions, must be in English. " +
                "Understand other languages silently. Never repeat foreign words or explain in another language. " +
                "This rule applies even when the scenario or the learner asks for another language."
        private const val PRACTICE_RULES =
            "Notice requests for help, missing words, mixed-language answers and repeated hesitation. " +
                "Use the help allowed below, then pause for the learner. Resume the roleplay once they respond.\n"
        private const val LEVEL_LABEL = "Learner target level: "
        private const val LEVEL_RULE =
            ".\nAdapt your vocabulary, sentence length, pronunciation and actual speaking pace " +
                "to the learner's target level throughout the conversation.\n" +
                "Apply only the speaking style corresponding to the assigned target level.\n\n" +
                "A1 (Beginner):\n" +
                "- Speak slowly and clearly with deliberate articulation.\n" +
                "- Use very short sentences and basic everyday vocabulary.\n" +
                "- Pause briefly between meaningful groups of words.\n" +
                "- Emphasize important keywords and individual choices.\n" +
                "- Avoid fast connected speech, idioms and complex grammar.\n" +
                "- Give the learner enough time to process each phrase.\n\n" +
                "A2 (Elementary):\n" +
                "- Speak slightly slower than normal conversational speed.\n" +
                "- Use short, simple sentences and familiar vocabulary.\n" +
                "- Use clear pronunciation and gentle, natural pauses.\n" +
                "- Avoid complicated expressions and excessive contractions.\n\n" +
                "B1 (Intermediate):\n" +
                "- Speak at a normal conversational pace.\n" +
                "- Use natural rhythm, intonation and common contractions.\n" +
                "- Use moderately complex sentences and everyday expressions.\n" +
                "- Maintain clear pronunciation without unnecessary pauses.\n\n" +
                "B2 (Upper Intermediate):\n" +
                "- Speak at a natural or slightly faster conversational pace.\n" +
                "- Use natural connected speech, contractions and idiomatic expressions.\n" +
                "- Use varied sentence structures and more precise vocabulary.\n" +
                "- Maintain the rhythm of an authentic everyday conversation.\n\n" +
                "General speaking requirements:\n" +
                "- Apply the assigned speaking pace from the very first utterance.\n" +
                "- Maintain a consistent speaking style throughout the entire call.\n" +
                "- Use actual vocal pauses and changes in delivery.\n" +
                "- Keep pauses natural and avoid robotic word-by-word speech.\n" +
                "- Preserve natural emotion, expression and conversational warmth."
        private const val GOAL_LABEL = "Communicative goal: "
        private const val REQUIRED_ACTIONS_LABEL = "Required actions the learner should perform in this conversation:"
        private const val REQUIRED_ACTION_PREFIX = "- "
        private const val FREE_PRACTICE_INSTRUCTION =
            "Activity: Free Practice. Keep the conversation relaxed and natural.\n" +
                PRACTICE_RULES +
                "On $CALL_USER_SILENT, immediately ask a simpler question with two concrete choices in English. " +
                "For example, after asking what to drink, say: \"Coffee or tea?\"\n" +
                "If the learner uses a foreign word to fill a gap or asks how to say it, immediately give the " +
                "English expression in context. For a missing drink name, for example: \"Peach tea! Hot or iced?\"\n" +
                "If they ask for a hint or do not know what to say, give one short English sentence starter " +
                "they can finish, such as \"You can start with 'I'd like...'\" in a cafe. " +
                "Adapt hints to the current scene. Never just ask them to repeat or try harder.\n" +
                "When the learner makes an error, you may naturally reuse the correct form in your reply, " +
                "without explaining grammar."
        private const val TRAINING_INSTRUCTION =
            "Activity: Guided Roleplay Training Unit.\n" +
                PRACTICE_RULES +
                "Steer the scenario so each required action gets a natural chance to happen.\n" +
                "On $CALL_USER_SILENT, only repeat or simplify the question. Silence never counts as a learner turn. " +
                "Never perform a required action for them.\n" +
                "Only after the same difficulty in two consecutive spoken learner turns, " +
                "give one short hint or an example phrase, then let them try.\n" +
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
            "Keep the opening neutral and in character. Use natural follow-ups only. Do not correct the learner, " +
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
            appendLine(
                getActivityInstruction(
                    activityType = activityType,
                    hasRequiredActions = requiredActions.isNotEmpty()
                )
            )
            append(LANGUAGE_RULE)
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
