package com.project.speakmate.data.local

import android.content.Context
import androidx.core.content.edit
import com.project.speakmate.data.remote.firebase.FirebaseAuthDataSource
import com.project.speakmate.di.ApplicationScope
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.ContinuationInterceptor
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

@Singleton
class ActiveCallLocalDataSource
@Inject
constructor(
    @ApplicationContext private val context: Context,
    @ApplicationScope private val scope: CoroutineScope,
    private val authDataSource: FirebaseAuthDataSource
) {
    companion object {
        private const val PREFERENCES_NAME = "active_call"
        private const val USER_PREFIX = "active_user_"
        private const val OWNER_FIELD = "owner"
        private const val PROCESS_FIELD = "process"
    }

    private val processId = UUID.randomUUID().toString()
    private val preferences by lazy { context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE) }
    private val writer =
        (scope.coroutineContext[ContinuationInterceptor] as? CoroutineDispatcher ?: Dispatchers.IO)
            .limitedParallelism(1)

    fun saveActiveCall(userId: String, ownerId: String) {
        enqueueWrite {
            if (currentUserId() == userId) {
                val marker = JSONObject().put(OWNER_FIELD, ownerId).put(PROCESS_FIELD, processId).toString()
                preferences.edit(commit = true) { putString(USER_PREFIX + userId, marker) }
            }
        }
    }

    fun removeActiveCall(userId: String, ownerId: String) {
        enqueueWrite {
            val key = USER_PREFIX + userId
            val value = preferences.getString(key, null) ?: return@enqueueWrite
            val markerOwner =
                try {
                    JSONObject(value).optString(OWNER_FIELD)
                } catch (_: Exception) {
                    null
                }
            if (markerOwner == null || markerOwner == ownerId) {
                preferences.edit(commit = true) { remove(key) }
            }
        }
    }

    fun removeUserCall(userId: String) {
        enqueueWrite { preferences.edit(commit = true) { remove(USER_PREFIX + userId) } }
    }

    suspend fun consumeInterruptedCall(userId: String): Boolean =
        withContext(writer) {
            try {
                val key = USER_PREFIX + userId
                val value = preferences.getString(key, null)
                val isInterrupted =
                    currentUserId() == userId &&
                        value != null &&
                        JSONObject(value).optString(PROCESS_FIELD) != processId
                if (isInterrupted) preferences.edit(commit = true) { remove(key) }
                isInterrupted
            } catch (_: Exception) {
                false
            }
        }

    private fun enqueueWrite(operation: () -> Unit) {
        scope.launch(writer) {
            try {
                operation()
            } catch (_: Exception) {
            }
        }
    }

    private fun currentUserId(): String? = authDataSource.getCurrentUserId()
}
