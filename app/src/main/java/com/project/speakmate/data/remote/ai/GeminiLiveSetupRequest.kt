package com.project.speakmate.data.remote.ai

import com.project.speakmate.domain.model.Scenario
import org.json.JSONArray
import org.json.JSONObject

object GeminiLiveSetupRequest {
    fun buildSetup(scenario: Scenario, resumptionHandle: String?): String {
        val generationConfig = JSONObject().put(GeminiWireField.RESPONSE_MODALITIES, JSONArray().put(GeminiWireField.AUDIO_MODALITY))
        val systemInstruction = JSONObject().put(GeminiWireField.PARTS, JSONArray().put(JSONObject().put(GeminiWireField.TEXT, scenario.promptTemplate)))
        val realtimeConfig = JSONObject().put(GeminiWireField.AUTOMATIC_ACTIVITY_DETECTION, JSONObject().put(GeminiWireField.DISABLED, false))
        val setup = JSONObject().put(GeminiWireField.MODEL, GeminiConfig.LIVE_MODEL)
            .put(GeminiWireField.GENERATION_CONFIG, generationConfig)
            .put(GeminiWireField.SYSTEM_INSTRUCTION, systemInstruction)
            .put(GeminiWireField.REALTIME_INPUT_CONFIG, realtimeConfig)
            .put(GeminiWireField.INPUT_AUDIO_TRANSCRIPTION, JSONObject())
            .put(GeminiWireField.OUTPUT_AUDIO_TRANSCRIPTION, JSONObject())
            .put(GeminiWireField.SESSION_RESUMPTION, JSONObject().apply { resumptionHandle?.let { put(GeminiWireField.RESUMPTION_HANDLE, it) } })
            .put(GeminiWireField.CONTEXT_WINDOW_COMPRESSION, JSONObject().put(GeminiWireField.SLIDING_WINDOW, JSONObject()))
        return JSONObject().put(GeminiWireField.SETUP, setup).toString()
    }
}
