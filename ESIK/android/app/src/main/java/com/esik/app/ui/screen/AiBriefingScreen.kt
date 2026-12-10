package com.esik.app.ui.screen

import io.github.jan.supabase.auth.auth
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.esik.app.BuildConfig
import com.esik.app.data.local.EsikDatabase
import com.esik.app.data.preferences.UserPreferencesStore
import com.esik.app.data.repository.AssistantReply
import com.esik.app.data.repository.NewsAssistantRepository
import com.esik.app.data.remote.SupabaseClientProvider
import kotlinx.coroutines.flow.first

@Composable
fun AiBriefingScreen(context: Context, prompt: String = "Bugün ne oldu?") {
    var reply by remember { mutableStateOf<AssistantReply?>(null) }
    var loading by remember { mutableStateOf(true) }
    LaunchedEffect(prompt) {
        loading = true
        val preferences = UserPreferencesStore(context).state.first()
        val token = runCatching {
            val auth = SupabaseClientProvider.client.auth
            if (auth.currentUserOrNull() == null) auth.signInAnonymously()
            auth.currentAccessTokenOrNull()
        }.getOrNull()
        val repository = NewsAssistantRepository(
            EsikDatabase.getInstance(context).newsDao(),
            BuildConfig.GEMINI_PROXY_URL.takeIf { it.isNotBlank() },
            authorizationTokenProvider = { token }
        )
        reply = when {
            prompt.contains("hafta", true) -> repository.askWeeklySummary(preferences.location)
            prompt.contains("5 haber", true) -> repository.askTopFive(preferences.location)
            prompt.contains("konum", true) -> repository.askLatestInSelectedLocation(preferences.location)
            else -> repository.askTodayWhatHappened(preferences.location)
        }
        loading = false
    }
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("EŞİK AI", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Text(prompt, style = MaterialTheme.typography.headlineMedium)
        if (loading) CircularProgressIndicator()
        reply?.let {
            Text(it.text, style = MaterialTheme.typography.bodyLarge)
            if (it.isLocalFallback) Text(it.errorMessage ?: "Yerel özet kullanılıyor.", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
            if (it.citedNewsIds.isNotEmpty()) Text("İlgili haber kimlikleri: ${it.citedNewsIds.joinToString()}", style = MaterialTheme.typography.labelSmall)
        }
    }
}