package com.esik.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import com.esik.app.ui.theme.EsikTheme

import com.esik.app.ui.components.EsikLogoMark
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            EsikTheme {
                Surface(Modifier.fillMaxSize()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        androidx.compose.foundation.layout.Column(
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            EsikLogoMark(size = 88.dp)
                            Text("EŞİK")
                        }
                    }
                }
            }
        }
        consumeEntryIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeEntryIntent(intent)
    }

    private fun consumeEntryIntent(intent: Intent?) {
        val deepLinkId = intent?.data?.takeIf { it.scheme == "esik" && it.host == "news" }?.lastPathSegment
        val newsId = deepLinkId ?: intent?.getStringExtra(EXTRA_NEWS_ID)
        if (!newsId.isNullOrBlank()) intent?.removeExtra(EXTRA_NEWS_ID)
    }

    companion object {
        const val EXTRA_NEWS_ID = "com.esik.app.extra.NEWS_ID"
        const val EXTRA_SOURCE = "com.esik.app.extra.SOURCE"
        const val EXTRA_WIDGET = "com.esik.app.extra.WIDGET"
    }
}