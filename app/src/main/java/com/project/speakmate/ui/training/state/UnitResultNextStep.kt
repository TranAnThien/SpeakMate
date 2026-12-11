package com.project.speakmate.ui.training.state

import androidx.compose.runtime.Immutable

@Immutable
sealed interface UnitResultNextStep {
    data class UnitOpened(val unitNumber: Int, val unitTitle: String, val goalTitle: String) : UnitResultNextStep

    data class GoalAssessmentOpened(val goalTitle: String, val completedUnitCount: Int) : UnitResultNextStep

    data class ReplayCurrentUnit(val unitNumber: Int, val unitTitle: String) : UnitResultNextStep

    data class ReplayCurrentGoalAssessment(val goalTitle: String) : UnitResultNextStep
}
