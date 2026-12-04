package com.project.speakmate.ui.training

import androidx.lifecycle.SavedStateHandle
import com.project.speakmate.data.session.PracticeCompletionTestFixtures
import com.project.speakmate.domain.model.AssessmentOutcome
import com.project.speakmate.domain.model.CallActivityContext
import com.project.speakmate.domain.model.TrainingActivity
import com.project.speakmate.domain.model.TrainingProgress
import com.project.speakmate.domain.model.TrainingStage
import com.project.speakmate.domain.model.User
import com.project.speakmate.domain.rules.PracticeCompletionRules
import com.project.speakmate.domain.rules.TrainingProgressTestFixtures

object UnitResultTestFixtures {
    private const val UNIT_ID_ARGUMENT = "unitId"
    private const val ATTEMPT_ID_ARGUMENT = "attemptId"
    private const val IS_REPLAY_ARGUMENT = "isReplay"
    private const val SCENARIO_TITLE_ARGUMENT = "scenarioTitle"
    private const val SCENARIO_DESCRIPTION_ARGUMENT = "scenarioDescription"
    const val ATTEMPT_ID = "unit-result-attempt"
    const val VIEW_MODEL_KEY = "unit-result"
    const val LAST_UNIT_INDEX = 2
    val path = TrainingProgressTestFixtures.getPath(listOf(LAST_UNIT_INDEX + 1, 1)).copy(
        targetLevel = PracticeCompletionTestFixtures.training.targetLevel
    )

    fun arguments(
        unitIndex: Int = LAST_UNIT_INDEX,
        isReplay: Boolean = false,
        scenarioTitle: String = "",
        scenarioDescription: String = ""
    ) = SavedStateHandle(
        mapOf(
            UNIT_ID_ARGUMENT to path.goals[0].units[unitIndex].unitId,
            ATTEMPT_ID_ARGUMENT to ATTEMPT_ID,
            IS_REPLAY_ARGUMENT to isReplay,
            SCENARIO_TITLE_ARGUMENT to scenarioTitle,
            SCENARIO_DESCRIPTION_ARGUMENT to scenarioDescription
        )
    )

    fun user(
        progress: TrainingProgress = TrainingProgress(
            currentGoalOrder = 0,
            currentUnitOrder = LAST_UNIT_INDEX,
            stage = TrainingStage.GOAL_ASSESSMENT
        )
    ) = User(
        userId = PracticeCompletionTestFixtures.USER_ID,
        displayName = "Student",
        email = "student@example.com",
        photoUrl = "",
        level = path.targetLevel,
        trainingProgress = progress
    )

    fun completion(
        unitIndex: Int = LAST_UNIT_INDEX,
        outcome: AssessmentOutcome = PracticeCompletionTestFixtures.evaluated()
    ) = PracticeCompletionRules.createCompletion(
        attemptId = ATTEMPT_ID,
        practice = PracticeCompletionTestFixtures.practice().copy(
            context = CallActivityContext.Training(
                PracticeCompletionTestFixtures.training.copy(
                    scenario = PracticeCompletionTestFixtures.scenario.copy(
                        scenarioId = path.goals[0].units[unitIndex].scenarioId
                    ),
                    activity = TrainingActivity.UnitActivity(goalIndex = 0, unitIndex = unitIndex)
                )
            )
        ),
        outcome = outcome
    )
}
