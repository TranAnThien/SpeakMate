package com.project.speakmate.data.repository

import com.project.speakmate.data.session.CallSessionManager
import com.project.speakmate.data.session.FakeCallSessionMedia
import com.project.speakmate.domain.model.CallActivityContext
import com.project.speakmate.domain.model.CallActivityType
import com.project.speakmate.domain.model.RequiredAction
import com.project.speakmate.domain.model.Scenario
import com.project.speakmate.domain.model.SpeakingLevel
import com.project.speakmate.domain.model.TrainingActivity
import com.project.speakmate.domain.model.TrainingActivityScenario
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CallRepositoryImplTest {
    companion object {
        private const val GOAL = "Ask for a medium latte"
        private const val ACTION_ID = "action-id"
        private const val ACTION_DESCRIPTION = "Order a drink"
        private const val ROLE_START = "You are a voice conversation partner"
        private const val RESTRICTION = "Do not correct the learner"
        private const val ACTION_STEERING = "create natural situations where each required action could happen"
        private const val TRAINING_HINT = "give one short hint or an example phrase"
        private const val ASSESSMENT_TURNS = "takes at least four turns"
    }

    private val scenario = Scenario("cafe", "Cafe", "Order a drink", "Act as a barista")

    @Test
    fun placementPromptContainsLevelGoalAndAssessmentRulesWithoutActionSteering() = runTest {
        val prompt = getPrompt(
            CallActivityContext.Assessment(
                scenario = scenario,
                activityType = CallActivityType.INITIAL_PLACEMENT,
                communicativeGoal = GOAL,
                targetLevel = SpeakingLevel.A2
            )
        )
        assertTrue(prompt.startsWith(ROLE_START))
        assertTrue(prompt.contains("${scenario.name}\n${scenario.description}\n${scenario.promptTemplate}\n"))
        assertTrue(prompt.contains("Learner target level: A2."))
        assertTrue(prompt.contains("Communicative goal: $GOAL"))
        assertTrue(prompt.contains("Activity: Initial Placement."))
        assertTrue(prompt.contains(ASSESSMENT_TURNS))
        assertTrue(prompt.contains(RESTRICTION))
        assertFalse(prompt.contains(ACTION_STEERING))
        assertFalse(prompt.contains("Required actions"))
    }

    @Test
    fun freePracticePromptHasNoGoalLevelOrAssessmentRestriction() = runTest {
        val prompt = getPrompt(CallActivityContext.FreePractice(scenario))
        assertTrue(prompt.startsWith(ROLE_START))
        assertTrue(prompt.contains(scenario.promptTemplate))
        assertTrue(prompt.endsWith("without explaining grammar."))
        assertTrue(prompt.contains("Activity: Free Practice."))
        assertFalse(prompt.contains("Communicative goal:"))
        assertFalse(prompt.contains("Learner target level:"))
        assertFalse(prompt.contains(RESTRICTION))
    }

    @Test
    fun trainingUnitPromptListsRequiredActionsAndAllowsGuidance() = runTest {
        val prompt = getPrompt(createTraining(TrainingActivity.UnitActivity(goalIndex = 0, unitIndex = 0)))
        assertTrue(prompt.contains("Learner target level: B1."))
        assertTrue(prompt.contains("Required actions the learner should perform in this conversation:\n- $ACTION_DESCRIPTION"))
        assertFalse(prompt.contains(ACTION_ID))
        assertTrue(prompt.contains("Activity: Guided Roleplay Training Unit."))
        assertTrue(prompt.contains(TRAINING_HINT))
        assertFalse(prompt.contains(RESTRICTION))
    }

    @Test
    fun goalAssessmentPromptSteersActionsWithoutHints() = runTest {
        val prompt = getPrompt(createTraining(TrainingActivity.GoalAssessmentActivity(goalIndex = 0)))
        assertTrue(prompt.contains("- $ACTION_DESCRIPTION"))
        assertTrue(prompt.contains("Activity: Goal Assessment."))
        assertTrue(prompt.contains(ACTION_STEERING))
        assertTrue(prompt.contains(RESTRICTION))
        assertFalse(prompt.contains(TRAINING_HINT))
    }

    private fun createTraining(activity: TrainingActivity): CallActivityContext.Training =
        CallActivityContext.Training(
            TrainingActivityScenario(
                scenario = scenario,
                activity = activity,
                targetLevel = SpeakingLevel.B1,
                communicativeGoal = GOAL,
                requiredActions = listOf(RequiredAction(ACTION_ID, ACTION_DESCRIPTION))
            )
        )

    private fun TestScope.getPrompt(context: CallActivityContext): String {
        val media = FakeCallSessionMedia()
        val manager = CallSessionManager(
            { media },
            StandardTestDispatcher(testScheduler),
            nowMillis = { testScheduler.currentTime }
        )
        try {
            manager.setForeground(true)
            CallRepositoryImpl(manager).startCall(context)
            runCurrent()
            return checkNotNull(media.connectedPrompt)
        } finally {
            manager.close()
            runCurrent()
        }
    }
}
