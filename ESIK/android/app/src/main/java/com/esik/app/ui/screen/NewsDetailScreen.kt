package com.esik.app.ui.screen

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import com.esik.app.data.local.EsikDatabase
import com.esik.app.data.model.NewsArticleEntity

@Composable
fun NewsDetailScreen(context: Context, newsId: String) {
    var article by remember(newsId) { mutableStateOf<NewsArticleEntity?>(null) }
    var loading by remember(newsId) { mutableStateOf(true) }
    LaunchedEffect(newsId) {
        article = EsikDatabase.getInstance(context).newsDao().getArticle(newsId, System.currentTimeMillis())
        loading = false
    }
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("EŞİK • HABER", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        when {
            loading -> Text("Haber yükleniyor…")
            article == null -> Text("Bu haber cihazında bulunamadı veya 7 günlük saklama süresi sona erdi.")
            else -> {
                Text(article!!.title, style = MaterialTheme.typography.headlineMedium)
                Text(article!!.summary, style = MaterialTheme.typography.bodyLarge)
                Text("Kaynak: ${article!!.sourceName}", style = MaterialTheme.typography.labelMedium)
                Text(article!!.sourceComparisonNote, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}