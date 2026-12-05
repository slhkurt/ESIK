package com.esik.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.esik.app.data.model.ChatMessageRole
import com.esik.app.ui.components.MiniAudioPlayerBar
import com.esik.app.ui.components.SettingsAndPolicySheet
import com.esik.app.ui.screen.NewsDetailScreen
import com.esik.app.ui.screens.AiBriefingScreen
import com.esik.app.ui.screens.HomeFeedScreen
import com.esik.app.ui.screens.LoginScreen
import com.esik.app.ui.screens.RadioAndBulletinScreen
import com.esik.app.ui.theme.EsikTheme
import com.esik.app.ui.theme.EsikThemeMode
import com.esik.app.ui.viewmodel.EsikViewModel

class MainActivity : ComponentActivity() {
    private var initialNewsId by mutableStateOf<String?>(null)
    private var openBriefingInitially by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        com.esik.app.ads.AdManager(this).requestConsent(this) { _, _ -> }
        consumeEntryIntent(intent)
        setContent {
            EsikRoot(
                initialNewsId = initialNewsId,
                openBriefingInitially = openBriefingInitially,
                onInitialIntentConsumed = {
                    initialNewsId = null
                    openBriefingInitially = false
                }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeEntryIntent(intent)
    }

    private fun consumeEntryIntent(intent: Intent?) {
        initialNewsId = intent?.data?.takeIf { it.scheme == "esik" && it.host == "news" }?.lastPathSegment
            ?: intent?.getStringExtra(EXTRA_NEWS_ID)
        openBriefingInitially = intent?.getBooleanExtra(EXTRA_OPEN_AI_BRIEFING, false) == true
    }

    companion object {
        const val EXTRA_NEWS_ID = "com.esik.app.extra.NEWS_ID"
        const val EXTRA_SOURCE = "com.esik.app.extra.SOURCE"
        const val EXTRA_WIDGET = "com.esik.app.extra.WIDGET"
        const val EXTRA_OPEN_AI_BRIEFING = "com.esik.app.extra.OPEN_AI_BRIEFING"
        const val EXTRA_BRIEFING_PROMPT = "com.esik.app.extra.BRIEFING_PROMPT"
    }
}

@Composable
private fun EsikRoot(
    initialNewsId: String?,
    openBriefingInitially: Boolean,
    onInitialIntentConsumed: () -> Unit
) {
    val viewModel: EsikViewModel = viewModel()
    val state by viewModel.uiState.collectAsState()
    var screen by remember { mutableStateOf(if (openBriefingInitially) "briefing" else if (initialNewsId != null) "article" else "home") }
    var selectedNewsId by remember { mutableStateOf(initialNewsId) }
    var settingsVisible by remember { mutableStateOf(false) }

    androidx.compose.runtime.LaunchedEffect(initialNewsId, openBriefingInitially) {
        if (!initialNewsId.isNullOrBlank()) {
            selectedNewsId = initialNewsId
            screen = "article"
            onInitialIntentConsumed()
        } else if (openBriefingInitially) {
            screen = "briefing"
            onInitialIntentConsumed()
        }
    }

    val theme = when (state.preferences.themeMode) {
        "LIGHT" -> EsikThemeMode.LIGHT
        "DARK" -> EsikThemeMode.DARK
        else -> EsikThemeMode.SYSTEM
    }
    EsikTheme(mode = theme) {
        Surface(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize()) {
                androidx.compose.foundation.layout.Box(Modifier.weight(1f)) {
                    when (screen) {
                        "briefing" -> AiBriefingScreen(
                            onBack = { screen = "home" },
                            onOpenNews = { id -> selectedNewsId = id; screen = "article" },
                            initialPrompt = "Bugün ne oldu?",
                            viewModel = viewModel
                        )
                        "radio" -> RadioAndBulletinScreen(onBack = { screen = "home" }, viewModel = viewModel)
                        "login" -> LoginScreen(onFinished = { screen = "home" })
                        "article" -> if (selectedNewsId != null) {
                            NewsDetailScreen(androidx.compose.ui.platform.LocalContext.current, selectedNewsId!!, onBack = { screen = "home" }, viewModel = viewModel)
                        } else screen = "home"
                        else -> HomeFeedScreen(
                            onOpenBriefing = { screen = "briefing" },
                            onOpenRadio = { screen = "radio" },
                            onOpenSettings = { settingsVisible = true },
                            onOpenLogin = { screen = "login" },
                            onOpenArticle = { id -> selectedNewsId = id; screen = "article" },
                            viewModel = viewModel
                        )
                    }
                }
                MiniAudioPlayerBar(
                    state = state,
                    onPauseRadio = viewModel::pauseRadio,
                    onPauseBulletin = viewModel::pauseBulletin,
                    onOpenAudio = { screen = "radio" }
                )
            }
            if (settingsVisible) SettingsAndPolicySheet(state, viewModel) { settingsVisible = false }
        }
    }
}