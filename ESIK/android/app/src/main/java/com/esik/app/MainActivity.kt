package com.esik.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.esik.app.ui.components.MiniAudioPlayerBar
import com.esik.app.ui.components.SettingsAndPolicySheet
import com.esik.app.ui.screens.AiBriefingScreen
import com.esik.app.ui.screens.HomeFeedScreen
import com.esik.app.ui.screens.LoginScreen
import com.esik.app.ui.screens.NewsDetailScreen
import com.esik.app.ui.screens.RadioAndBulletinScreen
import com.esik.app.ui.theme.EsikTheme
import com.esik.app.ui.theme.EsikThemeMode
import com.esik.app.ui.viewmodel.EsikViewModel
import com.esik.app.worker.DailySummaryWorker
import com.esik.app.worker.NewsRetentionWorker

class MainActivity : ComponentActivity() {
    private var initialNewsId by mutableStateOf<String?>(null)
    private var openBriefingInitially by mutableStateOf(false)

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            getSharedPreferences(PREFERENCES_NAME, MODE_PRIVATE).edit()
                .putBoolean(KEY_NOTIFICATION_PERMISSION_REQUESTED, true)
                .apply()
            if (!granted) {
                android.util.Log.i("MainActivity", "Notification permission was not granted; daily summary remains available in-app.")
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightNavigationBars = true
        consumeEntryIntent(intent)
        DailySummaryWorker.schedule(this)
        NewsRetentionWorker.schedule(this)
        com.esik.app.ads.AdManager(this).requestConsent(this) { _, error ->
            if (error != null) android.util.Log.i("MainActivity", "UMP consent flow: $error")
            requestNotificationPermissionIfNeeded()
        }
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

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT < 33) return
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) return
        val preferences = getSharedPreferences(PREFERENCES_NAME, MODE_PRIVATE)
        if (preferences.getBoolean(KEY_NOTIFICATION_PERMISSION_REQUESTED, false)) return
        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    private fun consumeEntryIntent(intent: Intent?) {
        val deepLinkId = intent?.data?.takeIf { it.scheme == "esik" && it.host == "news" }
            ?.pathSegments?.firstOrNull()
        initialNewsId = deepLinkId ?: intent?.getStringExtra(EXTRA_NEWS_ID)
        openBriefingInitially = intent?.getBooleanExtra(EXTRA_OPEN_AI_BRIEFING, false) == true
    }

    companion object {
        private const val PREFERENCES_NAME = "esik_runtime"
        private const val KEY_NOTIFICATION_PERMISSION_REQUESTED = "notification_permission_requested"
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

    LaunchedEffect(initialNewsId, openBriefingInitially) {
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
                Box(Modifier.weight(1f)) {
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
                            NewsDetailScreen(
                                context = androidx.compose.ui.platform.LocalContext.current,
                                newsId = selectedNewsId!!,
                                onBack = { screen = "home" },
                                viewModel = viewModel
                            )
                        } else {
                            LaunchedEffect(Unit) { screen = "home" }
                        }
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
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    NavigationBarItem(
                        selected = screen == "home" || screen == "article" || screen == "login",
                        onClick = { screen = "home" },
                        icon = { Text("⌂") },
                        label = { Text("Ana Akış") }
                    )
                    NavigationBarItem(
                        selected = screen == "briefing",
                        onClick = { screen = "briefing" },
                        icon = { Text("✦") },
                        label = { Text("AI Asistan") }
                    )
                    NavigationBarItem(
                        selected = screen == "radio",
                        onClick = { screen = "radio" },
                        icon = { Text("♫") },
                        label = { Text("Radyo & Bülten") }
                    )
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
