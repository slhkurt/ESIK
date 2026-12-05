package com.esik.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.esik.app.data.model.ChatMessageRole
import com.esik.app.ui.viewmodel.AssistantUiMessage
import com.esik.app.ui.viewmodel.EsikViewModel

@Composable
fun AiBriefingScreen(
    onBack: () -> Unit,
    onOpenNews: (String) -> Unit,
    initialPrompt: String = "Bugün ne oldu?",
    viewModel: EsikViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()
    var input by remember { mutableStateOf("") }
    LaunchedEffect(initialPrompt) { viewModel.askAssistant(initialPrompt) }
    val prompts = listOf("Bugün ne oldu?", "Seçili konumumda son gelişmeler", "Günün en önemli 5 haberi", "Bu haftanın özeti")
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Bugün Ne Oldu?", style = MaterialTheme.typography.headlineSmall)
            TextButton(onClick = onBack) { Text("Geri") }
        }
        Text("EŞİK AI yalnızca cihazdaki son 7 günlük haber kayıtlarını ve kaynak özetlerini kullanır. Yanıtlar tarafsız bilgi amaçlıdır; sağlık, tıbbi, hukuki veya yatırım tavsiyesi değildir.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            prompts.forEach { prompt ->
                FilterChip(selected = false, onClick = { viewModel.askAssistant(prompt) }, label = { Text(prompt, maxLines = 1) })
            }
        }
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(state.assistantMessages, key = { it.id }) { message ->
                AssistantMessageCard(message, state.articles.associate { it.id to it.title }, onReport = { viewModel.reportAssistantReply(message) }, onOpenNews = onOpenNews)
            }
            if (state.assistantLoading) item { CircularProgressIndicator() }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(input, { input = it }, Modifier.weight(1f), label = { Text("Bir soru sor") }, maxLines = 3)
            Button(onClick = { viewModel.askAssistant(input); input = "" }, enabled = input.isNotBlank() && !state.assistantLoading) { Text("Gönder") }
        }
    }
}

@Composable
private fun AssistantMessageCard(message: AssistantUiMessage, articleTitles: Map<String, String>, onReport: () -> Unit, onOpenNews: (String) -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(if (message.role == ChatMessageRole.USER) "Sen" else "EŞİK AI", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Text(message.text, style = MaterialTheme.typography.bodyMedium)
            if (message.localFallback) Text("Yerel haber özeti kullanıldı.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
            message.citedNewsIds.forEach { id ->
                TextButton(onClick = { onOpenNews(id) }) { Text("İlgili haberi aç · ${articleTitles[id] ?: id}") }
            }
            if (message.role == ChatMessageRole.ASSISTANT) TextButton(onClick = onReport) { Text("Yanıtı Bildir") }
        }
    }
}