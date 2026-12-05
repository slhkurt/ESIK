package com.esik.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.esik.app.ui.components.EsikLogoMark
import com.esik.app.ui.screen.AiBriefingScreen
import com.esik.app.ui.screen.NewsDetailScreen
import com.esik.app.ui.theme.EsikTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    private var openBriefing by mutableStateOf(false)
    private var briefingPrompt by mutableStateOf("Bugün ne oldu?")
    private var selectedNewsId by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        consumeEntryIntent(intent)
        setContent {
            EsikTheme {
                Surface(Modifier.fillMaxSize()) {
                    when {
                        selectedNewsId != null -> NewsDetailScreen(applicationContext, selectedNewsId!!)
                        openBriefing -> AiBriefingScreen(applicationContext, briefingPrompt)
                        else -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            androidx.compose.foundation.layout.Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                EsikLogoMark(size = 88.dp)
                                Text("EŞİK")
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeEntryIntent(intent)
    }

    private fun consumeEntryIntent(intent: Intent?) {
        val deepLinkId = intent?.data?.takeIf { it.scheme == "esik" && it.host == "news" }?.lastPathSegment
        val newsId = deepLinkId ?: intent?.getStringExtra(EXTRA_NEWS_ID)
        if (!newsId.isNullOrBlank()) {
            selectedNewsId = newsId
            openBriefing = false
            intent?.removeExtra(EXTRA_NEWS_ID)
        }
        if (intent?.getBooleanExtra(EXTRA_OPEN_AI_BRIEFING, false) == true) {
            selectedNewsId = null
            openBriefing = true
            briefingPrompt = intent.getStringExtra(EXTRA_BRIEFING_PROMPT) ?: "Bugün ne oldu?"
            intent.removeExtra(EXTRA_OPEN_AI_BRIEFING)
        }
    }

    companion object {
        const val EXTRA_NEWS_ID = "com.esik.app.extra.NEWS_ID"
        const val EXTRA_SOURCE = "com.esik.app.extra.SOURCE"
        const val EXTRA_WIDGET = "com.esik.app.extra.WIDGET"
        const val EXTRA_OPEN_AI_BRIEFING = "com.esik.app.extra.OPEN_AI_BRIEFING"
        const val EXTRA_BRIEFING_PROMPT = "com.esik.app.extra.BRIEFING_PROMPT"
    }
}