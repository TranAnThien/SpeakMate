package com.project.speakmate.domain.model

enum class ReassessmentStep(val role: PlacementRole, val isNextLevel: Boolean) {
    CURRENT_CONFIRMATION(PlacementRole.CONFIRMATION, false),
    NEXT_PROBE(PlacementRole.PROBE, true),
    NEXT_CONFIRMATION(PlacementRole.CONFIRMATION, true)
}
