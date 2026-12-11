package com.project.speakmate.domain.rules

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CallTranscriptRulesTest {
    @Test
    fun acceptsOnlyExactNonBlankRangesWithinText() {
        assertTrue(CallTranscriptRules.isValidSelection("Hello coffee world", 6, "coffee"))
        assertFalse(CallTranscriptRules.isValidSelection("Hello coffee world", 6, "tea"))
        assertFalse(CallTranscriptRules.isValidSelection("Hello coffee world", -1, "Hello"))
        assertFalse(CallTranscriptRules.isValidSelection("Hello coffee world", 15, "world"))
        assertFalse(CallTranscriptRules.isValidSelection("Hello coffee world", 5, " "))
    }
}
