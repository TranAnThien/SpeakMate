package com.project.speakmate.data.remote.ai

import java.io.IOException

class GeminiHttpException(
    val statusCode: Int,
    val errorBody: String? = null,
    val retryAfterHeader: String? = null
) : IOException() {
    companion object {
        const val UNKNOWN_STATUS = -1
    }
}
