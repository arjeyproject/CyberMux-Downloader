package com.example

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.UrlParser
import com.example.data.local.PreferencesRepository
import com.example.domain.model.AppLanguage
import com.example.domain.model.UserPreferences
import com.example.ui.home.HomeEvent
import com.example.ui.home.HomeViewModel
import com.example.ui.home.QuickDownloadSheet
import com.example.ui.theme.CyberMuxTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * Transparent Share Sheet receiver launched via ACTION_SEND (text/plain) that displays the
 * CyberMux Quick Download Bottom Sheet overlay without leaving the source application.
 */
@AndroidEntryPoint
class ShareReceiverActivity : AppCompatActivity() {

    @Inject
    lateinit var preferencesRepository: PreferencesRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val sharedText = if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            intent.getStringExtra(Intent.EXTRA_TEXT)
        } else {
            null
        }
        val extractedUrl = UrlParser.extractFirstUrl(sharedText)
        if (extractedUrl == null) {
            Toast.makeText(this, "No valid media link found", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        setContent {
            val prefs by preferencesRepository.preferencesFlow.collectAsStateWithLifecycle(
                initialValue = UserPreferences()
            )
            val isPersian = prefs.language == AppLanguage.PERSIAN

            CyberMuxTheme(
                themeMode = prefs.themeMode,
                language = prefs.language
            ) {
                val viewModel: HomeViewModel = hiltViewModel()
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()

                LaunchedEffect(extractedUrl) {
                    viewModel.fetchMediaForSheet(extractedUrl)
                }

                LaunchedEffect(Unit) {
                    viewModel.events.collect { event ->
                        when (event) {
                            is HomeEvent.DownloadEnqueued -> {
                                Toast.makeText(
                                    this@ShareReceiverActivity,
                                    if (isPersian) "به صف دانلود اضافه شد" else "Added to CyberMux download queue",
                                    Toast.LENGTH_SHORT
                                ).show()
                                finish()
                            }
                            is HomeEvent.ShowMessage -> {
                                Toast.makeText(this@ShareReceiverActivity, event.message, Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }

                QuickDownloadSheet(
                    uiState = uiState,
                    nsfwBlurMask = prefs.nsfwBlurMask,
                    isPersian = isPersian,
                    onDismiss = {
                        viewModel.dismissQuickSheet()
                        finish()
                    },
                    onRetryFetch = { viewModel.fetchMediaForSheet(extractedUrl) },
                    onSelectPreset = viewModel::selectPreset,
                    onSelectCustomFormat = viewModel::selectCustomFormat,
                    onSelectContainer = viewModel::selectContainer,
                    onTogglePlaylistItem = viewModel::togglePlaylistEntry,
                    onSelectAllPlaylist = viewModel::selectAllPlaylistEntries,
                    onUpdateOptions = { thumb, meta, subs, chaps, sb, aria, vault, cli ->
                        viewModel.updateSheetOptions(thumb, meta, subs, chaps, sb, aria, vault, cli)
                    },
                    onConfirmDownload = {
                        viewModel.confirmSheetDownload(onDone = { finish() })
                    }
                )
            }
        }
    }
}
