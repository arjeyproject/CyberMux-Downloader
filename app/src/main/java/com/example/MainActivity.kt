package com.example

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.PreferencesRepository
import com.example.data.repository.DownloadRepository
import com.example.domain.model.UserPreferences
import com.example.ui.CyberMuxMainShell
import com.example.ui.onboarding.SoftGateOnboardingScreen
import com.example.ui.theme.CyberMuxTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    @Inject
    lateinit var preferencesRepository: PreferencesRepository

    @Inject
    lateinit var downloadRepository: DownloadRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val prefs by preferencesRepository.preferencesFlow.collectAsStateWithLifecycle(
                initialValue = UserPreferences()
            )

            CyberMuxTheme(
                themeMode = prefs.themeMode,
                language = prefs.language
            ) {
                AnimatedContent(
                    targetState = prefs.isAppUnlocked,
                    transitionSpec = {
                        (fadeIn(tween(360)) + scaleIn(initialScale = 0.96f)) togetherWith
                            fadeOut(tween(240))
                    },
                    label = "root_gate_transition"
                ) { unlocked ->
                    if (!unlocked) {
                        SoftGateOnboardingScreen()
                    } else {
                        CyberMuxMainShell(
                            preferences = prefs,
                            downloadRepository = downloadRepository
                        )
                    }
                }
            }
        }
    }
}
