package com.project.speakmate.domain.rules

object CallTranscriptRules {
    fun isValidSelection(text: String, start: Int, word: String): Boolean =
        word.isNotBlank() &&
            start in text.indices &&
            word.length <= text.length - start &&
            text.regionMatches(start, word, 0, word.length)
}
