package com.esik.app.ui.screens

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.pullrefresh.PullRefreshIndicator
import androidx.compose.material.pullrefresh.pullRefresh
import androidx.compose.material.pullrefresh.rememberPullRefreshState
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.esik.app.ads.AdManager
import com.esik.app.data.model.LocationScope
import com.esik.app.data.model.LocationSelection
import com.esik.app.data.model.NewsArticleEntity
import com.esik.app.ui.components.EditorialFallbackCover
import com.esik.app.ui.components.ShareBottomSheet
import com.esik.app.ui.components.EsikLogoMark
import com.esik.app.ui.viewmodel.EsikViewModel
import com.esik.app.ui.viewmodel.EsikUiState
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterialApi::class)
@Composable
fun HomeFeedScreen(
    onOpenBriefing: () -> Unit,
    onOpenRadio: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenLogin: () -> Unit,
    onOpenArticle: (String) -> Unit,
    viewModel: EsikViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    var showLocation by remember { mutableStateOf(false) }
    var searchVisible by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }
    var keyword by remember { mutableStateOf("") }
    var shareTarget by remember { mutableStateOf<NewsArticleEntity?>(null) }

    if (showLocation) {
        var country by remember { mutableStateOf("Türkiye") }
        var region by remember { mutableStateOf("İstanbul") }
        var city by remember { mutableStateOf("Büyükçekmece") }
        AlertDialog(
            onDismissRequest = { showLocation = false },
            title = { Text("Haber konumu") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { viewModel.selectLocation(LocationSelection()); showLocation = false }) { Text("Küresel") }
                    OutlinedTextField(country, { country = it }, label = { Text("Ülke") }, singleLine = true)
                    OutlinedTextField(region, { region = it }, label = { Text("Bölge / İl") }, singleLine = true)
                    OutlinedTextField(city, { city = it }, label = { Text("Şehir / İlçe") }, singleLine = true)
                }
            },
            confirmButton = { TextButton(onClick = {
                viewModel.selectLocation(LocationSelection(LocationScope.CITY, "TR", country, region, city))
                showLocation = false
            }) { Text("Uygula") } },
            dismissButton = { TextButton(onClick = { showLocation = false }) { Text("Vazgeç") } }
        )
    }
    shareTarget?.let { article -> ShareBottomSheet(article) { shareTarget = null } }

    Scaffold { inset ->
        Column(Modifier.fillMaxSize().padding(inset)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                EsikLogoMark(size = 34.dp)
                Text("EŞİK", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                TextButton(onClick = { showLocation = true }) { Text("⌖ ${state.preferences.location.displayName()}") }
                IconButton(onClick = { searchVisible = !searchVisible }) { Text("⌕") }
                IconButton(onClick = onOpenSettings) { Text("⚙") }
                IconButton(onClick = { viewModel.setTheme(if (state.preferences.themeMode == "DARK") "LIGHT" else "DARK") }) { Text("◐") }
            }
            if (searchVisible) OutlinedTextField(
                search, { search = it; viewModel.search(it) }, Modifier.fillMaxWidth().padding(horizontal = 14.dp),
                label = { Text("Haberlerde ara") }, singleLine = true,
                trailingIcon = { TextButton(onClick = { search = ""; viewModel.clearSearch(); searchVisible = false }) { Text("Kapat") } }
            )
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Favoriler", "Sana Özel (AI)", "Takip Ettiklerim", "Gündem", "Dünya", "Teknoloji", "Ekonomi", "Bilim", "Spor", "Kültür & Sanat").forEach { name ->
                    FilterChip(state.selectedFilter == name, { viewModel.selectFilter(name) }, label = { Text(name) })
                }
            }
            if (state.selectedFilter == "Takip Ettiklerim") {
                Column(Modifier.padding(horizontal = 14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(keyword, { keyword = it }, Modifier.weight(1f), label = { Text("Takip edilecek kelime") }, singleLine = true)
                        Button(onClick = { viewModel.addFollowedKeyword(keyword); keyword = "" }, enabled = keyword.isNotBlank() && state.preferences.followedKeywords.size < 8) { Text("Ekle") }
                    }
                    Row(Modifier.horizontalScroll(rememberScrollState())) {
                        state.preferences.followedKeywords.forEach { word -> TextButton(onClick = { viewModel.removeFollowedKeyword(word) }) { Text("$word ×") } }
                    }
                }
            }
            if (state.weeklySummaryVisible && state.weeklySummary.isNotBlank()) {
                Card(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 5.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                    Column(Modifier.padding(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Bu Hafta EŞİK'te Öne Çıkanlar", Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                            TextButton(onClick = { viewModel.setWeeklySummaryVisible(false) }) { Text("Kapat") }
                        }
                        Text(state.weeklySummary, maxLines = 3, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
                        TextButton(onClick = onOpenBriefing) { Text("Haftanın Kapanışını oku") }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                TextButton(onClick = onOpenBriefing) { Text("Bugün Ne Oldu?") }
                TextButton(onClick = onOpenRadio) { Text("Canlı Radyo") }
                TextButton(onClick = onOpenLogin) { Text("Hesap") }
            }
            if (state.errorMessage != null || state.isOffline) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(state.errorMessage ?: "Çevrimdışısın; kayıtlı haberler gösteriliyor.", Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                    TextButton(onClick = viewModel::refreshNews) { Text("Yeniden dene") }
                }
            }
            state.lastUpdatedEpochMillis?.let {
                val minutes = ((System.currentTimeMillis() - it).coerceAtLeast(0) / 60_000L)
                Text("Son güncelleme: $minutes dk önce", Modifier.padding(horizontal = 16.dp), style = MaterialTheme.typography.labelSmall)
            }
            val refreshState = rememberPullRefreshState(state.isRefreshing, viewModel::refreshNews)
            Box(Modifier.fillMaxSize().pullRefresh(refreshState)) {
                when {
                    state.isLoading -> LazyColumn(contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp)) { items(5) { ShimmerCard() } }
                    state.visibleArticles.isEmpty() -> Column(Modifier.fillMaxSize().padding(32.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(if (state.selectedFilter == "Favoriler") "Henüz favori haberin yok." else "Bu filtrede haber bulunamadı.")
                        TextButton(onClick = { viewModel.selectFilter("Gündem") }) { Text("Gündem'e dön") }
                    }
                    else -> LazyColumn(contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        itemsIndexed(state.visibleArticles, key = { _, article -> article.id }) { index, article ->
                            NewsCard(article, state, onOpen = { onOpenArticle(article.id) }, onLike = { viewModel.toggleLike(article) }, onFavorite = { viewModel.toggleFavorite(article) }, onListen = {
                                viewModel.recordAudioListen(article.id, 20_000L)
                                viewModel.speakArticle(article)
                            }, onShare = { shareTarget = article })
                            if ((index + 1) % 6 == 0) AdBanner(context)
                        }
                    }
                }
                PullRefreshIndicator(state.isRefreshing, refreshState, Modifier.align(Alignment.TopCenter))
            }
        }
    }
}

@Composable
private fun NewsCard(article: NewsArticleEntity, state: EsikUiState, onOpen: () -> Unit, onLike: () -> Unit, onFavorite: () -> Unit, onListen: () -> Unit, onShare: () -> Unit) {
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
        Column {
            Column(Modifier.clickable(onClick = onOpen)) {
                if (!state.preferences.dataSaverWifiOnly || !state.isCellular) {
                    if (!article.imageUrl.isNullOrBlank()) AsyncImage(article.imageUrl, article.title, Modifier.fillMaxWidth().height(170.dp), contentScale = ContentScale.Crop)
                    else EditorialFallbackCover(article.category, Modifier.fillMaxWidth())
                } else EditorialFallbackCover(article.category, Modifier.fillMaxWidth(), true, true)
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(article.sourceName, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(6.dp))
                        if (article.verifiedSourceCount >= 3) Text("✓ 3 kaynaktan doğrulandı", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                    }
                    if (article.storyClusterId.isNotBlank()) Text("Olay zinciri", style = MaterialTheme.typography.labelSmall)
                    Text(article.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    Text(article.summary, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(relativeTime(article.publishedAtEpochMillis), style = MaterialTheme.typography.labelSmall)
                }
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                TextButton(onClick = onLike) { Text(if (article.isLiked) "♥" else "♡") }
                TextButton(onClick = onOpen) { Text("Yorum") }
                TextButton(onClick = onFavorite) { Text(if (article.isBookmarked) "★" else "☆") }
                TextButton(onClick = onListen) { Text("Dinle") }
                TextButton(onClick = onShare) { Text("Paylaş") }
            }
        }
    }
}

@Composable
private fun ShimmerCard() {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Box(Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceVariant))
            Box(Modifier.fillMaxWidth(0.5f).height(12.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant))
            Box(Modifier.fillMaxWidth(0.9f).height(20.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant))
            Box(Modifier.fillMaxWidth().height(14.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant))
        }
    }
}

@Composable
private fun AdBanner(context: Context) {
    AndroidView(factory = {
        AdView(context).apply {
            setAdSize(AdSize.BANNER)
            adUnitId = AdManager.TEST_BANNER_AD_UNIT_ID
            loadAd(AdManager(context).createTestAdRequest())
        }
    }, modifier = Modifier.fillMaxWidth().height(58.dp))
}

private fun relativeTime(epoch: Long): String {
    val minutes = ((System.currentTimeMillis() - epoch).coerceAtLeast(0L) / 60_000L)
    return when {
        minutes < 60 -> "$minutes dk önce"
        minutes < 1440 -> "${minutes / 60} saat önce"
        else -> "${minutes / 1440} gün önce"
    }
}