package com.project.speakmate.data.remote.ai

object GeminiConfig {
    private const val HOST = "https://generativelanguage.googleapis.com"
    private const val API_VERSION = "v1beta"
    const val API_BASE_URL = "$HOST/$API_VERSION/"
    const val INTERACTIONS_ENDPOINT = "${API_BASE_URL}interactions"
    const val UPLOAD_ENDPOINT = "$HOST/upload/$API_VERSION/files"
    const val LIVE_ENDPOINT =
        "$HOST/ws/google.ai.generativelanguage.$API_VERSION.GenerativeService.BidiGenerateContent"
    const val LIVE_MODEL = "models/gemini-3.8-live"
    val GRADING_MODELS = listOf("gemini-3.5-flash-lite")
    const val GRADING_THINKING_LEVEL = "minimal"
    const val GRADING_LOG_TAG = "GeminiGrading"
}
