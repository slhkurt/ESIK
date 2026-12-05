package com.esik.app.ui.screen

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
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
import com.esik.app.data.local.EsikDatabase
import com.esik.app.data.model.NewsArticleEntity
import com.esik.app.ui.viewmodel.EsikViewModel

@Composable
fun NewsDetailScreen(context: Context, newsId: String, onBack: () -> Unit = {}, viewModel: EsikViewModel = viewModel()) {
    var article by remember(newsId) { mutableStateOf<NewsArticleEntity?>(null) }
    var loading by remember(newsId) { mutableStateOf(true) }
    var commentText by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    val state by viewModel.uiState.collectAsState()
    val dao = remember(context) { EsikDatabase.getInstance(context).newsDao() }
    val comments by dao.observeComments(newsId, System.currentTimeMillis()).collectAsState(initial = emptyList())

    LaunchedEffect(newsId) {
        article = dao.getArticle(newsId, System.currentTimeMillis())
        loading = false
    }
    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TextButton(onClick = onBack) { Text("← Geri") }
        Text("EŞİK • HABER", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        when {
            loading -> Text("Haber yükleniyor…")
            article == null -> Text("Bu haber cihazında bulunamadı veya 7 günlük saklama süresi sona erdi.")
            else -> {
                Text(article!!.title, style = MaterialTheme.typography.headlineMedium)
                Text(article!!.summary, style = MaterialTheme.typography.bodyLarge)
                Text("Kaynak: ${article!!.sourceName}", style = MaterialTheme.typography.labelMedium)
                Text(article!!.sourceComparisonNote, style = MaterialTheme.typography.bodySmall)
                Text("Yorumlar", style = MaterialTheme.typography.titleLarge)
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Checkbox(checked = state.preferences.commentRulesAccepted, onCheckedChange = viewModel::acceptCommentRules)
                    Text("Topluluk Kuralları'nı okudum ve kabul ediyorum.", style = MaterialTheme.typography.bodySmall)
                }
                OutlinedTextField(commentText, { commentText = it }, Modifier.fillMaxWidth(), label = { Text("Yorumunu yaz") }, minLines = 2)
                Button(onClick = {
                    val result = viewModel.submitComment(newsId, commentText)
                    message = result.exceptionOrNull()?.message ?: "Yorumun gönderim kuyruğuna alındı."
                    if (result.isSuccess) commentText = ""
                }, enabled = state.preferences.commentRulesAccepted && commentText.trim().length >= 3) { Text("Yorumu gönder") }
                message?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(comments, key = { it.id }) { comment ->
                        androidx.compose.material3.Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(10.dp)) {
                                Text(comment.authorDisplayName, style = MaterialTheme.typography.labelLarge)
                                Text(comment.body)
                                Row {
                                    TextButton(onClick = { viewModel.reportComment(comment.id, "Kullanıcı bildirimi") }) { Text("Yorumu Bildir") }
                                    TextButton(onClick = { viewModel.blockUser(comment.authorId) }) { Text("Kullanıcıyı Engelle") }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}