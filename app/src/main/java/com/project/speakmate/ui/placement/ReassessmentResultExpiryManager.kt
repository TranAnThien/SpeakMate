package com.project.speakmate.ui.placement

import com.project.speakmate.domain.rules.ReassessmentRules
import dagger.hilt.android.scopes.ViewModelScoped
import java.time.Clock
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@ViewModelScoped
class ReassessmentResultExpiryManager @Inject constructor(private val clock: Clock) {
    private var expiryJob: Job? = null

    fun schedule(scope: CoroutineScope, startedAtMillis: Long, onExpired: suspend () -> Unit) {
        cancel()
        expiryJob = scope.launch {
            val nowMillis = clock.millis()
            val delayMillis = if (nowMillis < startedAtMillis) 0L else {
                (ReassessmentRules.getEvidenceExpiryMillis(startedAtMillis) - nowMillis).coerceAtLeast(0L)
            }
            delay(delayMillis)
            onExpired()
        }
    }

    fun cancel() {
        expiryJob?.cancel()
        expiryJob = null
    }
}
