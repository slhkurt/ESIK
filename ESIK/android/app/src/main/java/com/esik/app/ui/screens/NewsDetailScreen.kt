package com.esik.app.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.esik.app.data.local.EsikDatabase
import com.esik.app.data.model.CommentModel
import com.esik.app.data.model.NewsArticleEntity
import com.esik.app.data.model.TimelineEventEntity
import com.esik.app.ui.components.ShareBottomSheet
import com.esik.app.ui.viewmodel.EsikViewModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun NewsDetailScreen(
    context: Context,
    newsId: String,
    onBack: () -> Unit = {},
    viewModel: EsikViewModel = viewModel()
) {
    val appContext = LocalContext.current
    val state by viewModel.uiState.collectAsState()
    val dao = remember(context) { EsikDatabase.getInstance(context).newsDao() }
    val nowMillis = System.currentTimeMillis()
    val article by dao.observeArticle(newsId, nowMillis).collectAsState(initial = null)
    var loading by remember(newsId) { mutableStateOf(true) }
    var commentText by remember(newsId) { mutableStateOf("") }
    var message by remember(newsId) { mutableStateOf<String?>(null) }
    var shareVisible by remember(newsId) { mutableStateOf(false) }
    var isSpeaking by remember(newsId) { mutableStateOf(false) }
    var fontScale by remember(newsId) { mutableFloatStateOf(1f) }
    val listState = rememberLazyListState()
    val comments by dao.observeComments(newsId, nowMillis).collectAsState(initial = emptyList())
    val clusterId = article?.storyClusterId.orEmpty()
    val timeline by remember(clusterId) { dao.observeStoryTimeline(clusterId, nowMillis) }.collectAsState(initial = emptyList())

    LaunchedEffect(newsId) {
        loading = false
        withContext(Dispatchers.IO) { dao.updateReadMetrics(newsId, System.currentTimeMillis()) }
    }
    androidx.compose.runtime.DisposableEffect(newsId, clusterId, dao) {
        val registration = runCatching {
            FirebaseFirestore.getInstance().collection("news_comments")
                .whereEqualTo("newsId", newsId)
                .whereGreaterThan("expiresAtEpochMillis", System.currentTimeMillis())
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        android.util.Log.w("NewsDetailScreen", "Live comment listener failed", error)
                    } else {
                        val incoming = snapshot?.documents.orEmpty().mapNotNull { document ->
                            val data = document.data ?: return@mapNotNull null
                            val published = (data["publishedAtEpochMillis"] as? Number)?.toLong() ?: return@mapNotNull null
                            val expires = (data["expiresAtEpochMillis"] as? Number)?.toLong() ?: return@mapNotNull null
                            if (expires <= System.currentTimeMillis() || System.currentTimeMillis() - published > 604_800_000L) return@mapNotNull null
                            CommentModel(
                                id = document.id,
                                newsId = data["newsId"] as? String ?: newsId,
                                authorId = data["authorId"] as? String ?: return@mapNotNull null,
                                authorDisplayName = data["authorDisplayName"] as? String ?: "EŞİK okuyucusu",
                                body = data["body"] as? String ?: return@mapNotNull null,
                                publishedAtEpochMillis = published,
                                expiresAtEpochMillis = expires
                            )
                        }
                        CoroutineScope(Dispatchers.IO).launch { dao.replaceCommentsForNews(newsId, incoming) }
                    }
                }
        }.getOrNull()
        val timelineRegistration = if (clusterId.isBlank()) null else runCatching {
            FirebaseFirestore.getInstance().collection("events").document(clusterId).collection("timeline")
                .whereGreaterThan("expiresAtEpochMillis", System.currentTimeMillis())
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        android.util.Log.w("NewsDetailScreen", "Live timeline listener failed", error)
                    } else {
                        val events = snapshot?.documents.orEmpty().mapNotNull { document ->
                            val data = document.data ?: return@mapNotNull null
                            val published = (data["publishedAtEpochMillis"] as? Number)?.toLong() ?: return@mapNotNull null
                            val expires = (data["expiresAtEpochMillis"] as? Number)?.toLong() ?: return@mapNotNull null
                            if (expires <= System.currentTimeMillis() || System.currentTimeMillis() - published > 604_800_000L) return@mapNotNull null
                            TimelineEventEntity(
                                id = document.id,
                                storyClusterId = data["storyClusterId"] as? String ?: clusterId,
                                title = data["title"] as? String ?: return@mapNotNull null,
                                description = data["description"] as? String ?: "",
                                sourceName = data["sourceName"] as? String ?: "",
                                sourceUrl = data["sourceUrl"] as? String ?: "",
                                publishedAtEpochMillis = published,
                                expiresAtEpochMillis = expires
                            )
                        }
                        if (events.isNotEmpty()) {
                            CoroutineScope(Dispatchers.IO).launch { dao.upsertTimelineEvents(events) }
                        }
                    }
                }
        }.getOrNull()
        onDispose {
            registration?.remove()
            timelineRegistration?.remove()
        }
    }
    if (shareVisible && article != null) ShareBottomSheet(article = article!!, onDismiss = { shareVisible = false })

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { if (isSpeaking) viewModel.pauseBulletin(); onBack() }) { Text("← Geri") }
            Spacer(Modifier.weight(1f))
            Text("EŞİK • HABER", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        }
        LinearProgressIndicator(
            progress = {
                val total = listState.layoutInfo.totalItemsCount
                if (total <= 1) 0f else (listState.firstVisibleItemIndex.toFloat() / (total - 1).toFloat()).coerceIn(0f, 1f)
            },
            Modifier.fillMaxWidth()
        )
        when {
            loading -> Text("Haber yükleniyor…", Modifier.padding(20.dp))
            article == null -> Text("Bu haber cihazında bulunamadı veya 7 günlük saklama süresi sona erdi.", Modifier.padding(20.dp))
            else -> {
                val current = article!!
                val bullets = current.summary.lines().map { it.trim().removePrefix("•").removePrefix("-").trim() }.filter { it.isNotBlank() }.take(3)
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    state = listState,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        Text(current.category.uppercase(), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                        Text(current.title, style = MaterialTheme.typography.headlineMedium.copy(fontSize = MaterialTheme.typography.headlineMedium.fontSize * fontScale))
                        Text("EŞİK · " + java.text.SimpleDateFormat("dd.MM.yyyy HH:mm", java.util.Locale("tr", "TR")).format(java.util.Date(current.publishedAtEpochMillis)), style = MaterialTheme.typography.labelSmall)
                        if (current.isSeedData) Text("ÖRNEK İÇERİK — doğrulanmış güncel haber değildir.", color = MaterialTheme.colorScheme.error)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = { fontScale = (fontScale - 0.1f).coerceAtLeast(0.8f) }) { Text("A−") }
                            TextButton(onClick = { fontScale = (fontScale + 0.1f).coerceAtMost(1.5f) }) { Text("A+") }
                            Spacer(Modifier.weight(1f))
                            TextButton(onClick = { viewModel.toggleFavorite(current) }) { Text(if (current.isBookmarked) "★ Kaydedildi" else "☆ Favorilere Kaydet") }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { shareVisible = true }) { Text("Paylaş") }
                            Button(onClick = {
                                if (isSpeaking) { viewModel.pauseBulletin(); isSpeaking = false }
                                else { viewModel.speakArticle(current); isSpeaking = true }
                            }) { Text(if (isSpeaking) "■ Durdur" else "▶ Sesli Dinle") }
                        }
                    }
                    item {
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("AI HIZLI ÖZETİ", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("Yapay zekâ tarafından oluşturulmuştur. Önemli ayrıntıları orijinal kaynakla karşılaştırın.")
                                bullets.forEachIndexed { index, bullet -> Text((index + 1).toString() + ". " + bullet, fontSize = 15.sp * fontScale) }
                                if (bullets.size < 3) Text("Bu haber için üç ayrı özet maddesi mevcut değil.")
                            }
                        }
                    }
                    item {
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("FARKLI BAKIŞLAR / KAYNAK KARŞILAŞTIRMASI", style = MaterialTheme.typography.titleMedium)
                                Text(current.sourceComparisonNote.ifBlank { "Kaynak karşılaştırması henüz sağlanmadı." }, fontSize = 14.sp * fontScale)
                                Text("Karşılaştırılan doğrulanmış kaynak: " + current.verifiedSourceCount)
                            }
                        }
                    }
                    item {
                        Text("Olay Zaman Tüneli", style = MaterialTheme.typography.titleLarge)
                        Text("Aynı olay kümesindeki son 7 günlük gelişmeler.", style = MaterialTheme.typography.bodySmall)
                    }
                    if (timeline.isEmpty()) item { Text("Bu olay için zaman tüneli kaydı bulunamadı.") }
                    else items(timeline, key = { it.id }) { event -> TimelineRow(event, appContext) }
                    item {
                        Text("Orijinal Kaynak", style = MaterialTheme.typography.titleLarge)
                        Text(current.sourceName, fontWeight = FontWeight.SemiBold)
                        val validUrl = current.sourceUrl.startsWith("https://") || current.sourceUrl.startsWith("http://")
                        if (validUrl) TextButton(onClick = { openExternalUrl(appContext, current.sourceUrl) }) { Text("Orijinal makaleyi aç ↗") }
                        else Text("Bu haber için geçerli bir kaynak bağlantısı sağlanmadı.")
                    }
                    item {
                        Text("Moderasyonlu Canlı Yorumlar", style = MaterialTheme.typography.titleLarge)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = state.preferences.commentRulesAccepted, onCheckedChange = viewModel::acceptCommentRules)
                            Text("Topluluk Kuralları'nı okudum ve kabul ediyorum.")
                        }
                        OutlinedTextField(
                            value = commentText, onValueChange = { commentText = it },
                            modifier = Modifier.fillMaxWidth(), label = { Text("Yorumunu yaz") }, minLines = 2,
                            enabled = state.preferences.commentRulesAccepted
                        )
                        Button(
                            onClick = {
                                val submittedText = commentText
                                val result = viewModel.submitComment(newsId, submittedText) { completion ->
                                    message = completion.fold(
                                        onSuccess = { "Yorumun başarıyla yayımlandı." },
                                        onFailure = { "Yorum gönderilemedi: ${it.message}" }
                                    )
                                    if (completion.isSuccess) commentText = ""
                                }
                                message = result.exceptionOrNull()?.message ?: "Yorum gönderiliyor…"
                            },
                            enabled = state.preferences.commentRulesAccepted && commentText.trim().length in 3..1000
                        ) { Text("Yorumu gönder") }
                        message?.let { Text(it, color = MaterialTheme.colorScheme.secondary) }
                        Text("Yorumlar gönderim öncesi küfür ve spam filtresinden geçirilir. Bildirimler moderasyon incelemesine iletilir.", style = MaterialTheme.typography.bodySmall)
                    }
                    if (comments.isEmpty()) item { Text("Henüz yorum yok. İlk yorumu sen yaz.") }
                    else items(comments, key = { it.id }) { comment ->
                        CommentCard(
                            comment = comment,
                            blocked = comment.authorId in state.preferences.blockedUserIds,
                            canDelete = runCatching { FirebaseAuth.getInstance().currentUser?.uid == comment.authorId }.getOrDefault(false),
                            onReport = { viewModel.reportComment(comment.id, "Kullanıcı bildirimi") },
                            onBlock = { viewModel.blockUser(comment.authorId) },
                            onDelete = { viewModel.deleteComment(comment.id) }
                        )
                    }
                }
            }
        }
    }
}

private fun openExternalUrl(context: Context, url: String) {
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
}

@Composable
private fun TimelineRow(event: TimelineEventEntity, context: Context) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(java.text.SimpleDateFormat("dd.MM.yyyy HH:mm", java.util.Locale("tr", "TR")).format(java.util.Date(event.publishedAtEpochMillis)), style = MaterialTheme.typography.labelSmall)
            Text(event.title, style = MaterialTheme.typography.titleMedium)
            Text(event.description)
            TextButton(
                onClick = { openExternalUrl(context, event.sourceUrl) },
                enabled = event.sourceUrl.startsWith("https://") || event.sourceUrl.startsWith("http://")
            ) { Text("Bu gelişmenin kaynağını aç") }
        }
    }
}

@Composable
private fun CommentCard(
    comment: CommentModel,
    blocked: Boolean,
    canDelete: Boolean,
    onReport: () -> Unit,
    onBlock: () -> Unit,
    onDelete: () -> Unit
) {
    if (blocked) return
    var confirmDelete by remember(comment.id) { mutableStateOf(false) }
    if (confirmDelete) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Yorumu sil") },
            text = { Text("Bu yorum kalıcı olarak silinsin mi?") },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; onDelete() }) { Text("Sil") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Vazgeç") }
            }
        )
    }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(comment.authorDisplayName, style = MaterialTheme.typography.labelLarge)
            Text(comment.body)
            Row {
                TextButton(onClick = onReport) { Text("Yorumu Bildir") }
                TextButton(onClick = onBlock) { Text("Kullanıcıyı Engelle") }
                if (canDelete) TextButton(onClick = { confirmDelete = true }) { Text("Yorumumu Sil") }
            }
        }
    }
}
