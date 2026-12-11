package com.project.speakmate.app

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.project.speakmate.R
import com.project.speakmate.domain.model.CallActivityContext
import com.project.speakmate.domain.model.Scenario
import com.project.speakmate.ui.call.CallRoute
import com.project.speakmate.ui.theme.SpeakMateTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class DebugCallActivity : ComponentActivity() {
    companion object {
        private const val SCENARIO_ID = "debug_coffee_shop"
        private const val DESCRIPTION = "A customer is ordering a drink at a coffee shop."
        private const val PROMPT =
            "You are the barista and the learner is the customer. Help them order a drink, choose a size, and confirm the order. " +
                "Speak only in English. Stay in character, keep replies brief, and ask one natural follow-up at a time. " +
                "Remember the customer's choices and refer to them in later turns."
    }

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(AppLocaleProvider.wrap(base))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setupSpeakMateWindow()
        val scenario = createScenario()
        setContent {
            SpeakMateTheme {
                SpeakMateWindowContent {
                    CallRoute(
                        activityContext = CallActivityContext.FreePractice(scenario),
                        onExit = ::finish,
                        shouldSavePractice = false
                    )
                }
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSpeakMateSystemBars(window)
    }

    private fun createScenario(): Scenario = Scenario(
        scenarioId = SCENARIO_ID,
        name = getString(R.string.call_debug_scenario_name),
        description = DESCRIPTION,
        promptTemplate = PROMPT
    )
}
