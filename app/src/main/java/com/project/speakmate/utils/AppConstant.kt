package com.project.speakmate.utils

object AppConstant {
    const val HISTORY_FILTER_ALL = "all"
    const val ASSESSMENT_RETENTION_MILLIS = 24 * 60 * 60 * 1_000L
    const val MAX_ASSESSMENT_AUDIO_MILLIS = 5 * 60 * 1_000L
    const val PRONUNCIATION_START_TIMEOUT_MILLIS = 10_000L
    const val STATUS_CONTAINER_ALPHA = 0.12f
    const val HISTORY_PREFETCH_ITEM_COUNT = 4
    const val TRANSCRIPT_ACCESSIBILITY_WORDS_PER_PAGE = 28
    const val CALL_MASCOT_IDLE_MARKER = "idle"
    const val CALL_MASCOT_LISTENING_MARKER = "listening"
    const val CALL_MASCOT_THINKING_MARKER = "thinking"
    const val CALL_MASCOT_SPEAKING_MARKER = "speaking"
    const val CALL_MASCOT_MUTED_MARKER = "muted"
    const val CALL_MASCOT_ERROR_MARKER = "error"
    const val DICTIONARY_LOG_TAG = "DictionaryRepository"
    const val GEMINI_API_KEY = "GEMINI_API_KEY"
    const val GEMINI_API_KEYS = "GEMINI_API_KEYS"
    const val CALL_INPUT_SAMPLE_RATE = 16_000
    const val CALL_SESSION_START = "[SESSION_START]"
    const val CALL_USER_SILENT = "[USER_SILENT]"
    const val CALL_OUTPUT_SAMPLE_RATE = 24_000
    const val PCM16_BYTES_PER_SAMPLE = 2
    const val BITS_PER_BYTE = 8
    const val MILLIS_PER_SECOND = 1_000
    const val SECONDS_PER_MINUTE = 60L
    const val MINUTES_PER_HOUR = 60L
    const val TOO_MANY_REQUESTS = 429
    const val PRACTICE_CATEGORY_ALL = "ALL"
    const val HISTORY_FILTER_GOALS = "goal_assessment"
    const val HISTORY_FILTER_LESSONS = "training_unit"
    const val HISTORY_FILTER_FREE_PRACTICE = "free_practice"
    const val DISPLAY_DATE_PATTERN = "dd/MM/yyyy"
    const val DURATION_FORMAT = "%02d:%02d"
    const val PACKAGE_URI_SCHEME = "package"
}
