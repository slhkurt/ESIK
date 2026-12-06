package com.esik.app.ui.viewmodel

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.WorkManager
import com.esik.app.audio.NewsTtsManager
import com.esik.app.audio.TtsNewsItem
import com.esik.app.data.local.EsikDatabase
import com.esik.app.data.model.ChatMessageModel
import com.esik.app.data.model.ChatMessageRole
import com.esik.app.data.model.CommentModel
import com.esik.app.data.model.LocationScope
import com.esik.app.data.model.LocationSelection
import com.esik.app.data.model.NewsArticleEntity
import com.esik.app.data.model.RadioStationModel
import com.esik.app.data.model.UserPreferencesState
import com.esik.app.data.preferences.UserPreferencesStore
import com.esik.app.data.repository.AssistantReply
import com.esik.app.data.repository.NewsAssistantRepository
import com.esik.app.data.repository.RadioRepository
import com.esik.app.data.seed.SeedDataInitializer
import com.esik.app.domain.ArticleEngagement
import com.esik.app.domain.RecommendationEngine
import com.esik.app.domain.RecommendedArticle
import com.esik.app.service.EsikAudioService
import com.esik.app.worker.NewsRetentionWorker
import com.esik.app.worker.DailySummaryWorker
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.UUID

data class AssistantUiMessage(
    val id: String,
    val role: ChatMessageRole,
    val text: String,
    val citedNewsIds: List<String> = emptyList(),
    val localFallback: Boolean = false
)

data class EsikUiState(
    val articles: List<NewsArticleEntity> = emptyList(),
    val visibleArticles: List<NewsArticleEntity> = emptyList(),
    val recommendedArticles: List<RecommendedArticle> = emptyList(),
    val preferences: UserPreferencesState = UserPreferencesState(),
    val selectedFilter: String = "Gündem",
    val searchQuery: String = "",
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isOffline: Boolean = false,
    val errorMessage: String? = null,
    val lastUpdatedEpochMillis: Long? = null,
    val weeklySummary: String = "",
    val weeklySummaryVisible: Boolean = true,
    val stations: List<RadioStationModel> = emptyList(),
    val favoriteStationIds: Set<String> = emptySet(),
    val playingStationId: String? = null,
    val isRadioPlaying: Boolean = false,
    val isBulletinPlaying: Boolean = false,
    val playbackSpeed: Float = 1.0f,
    val assistantMessages: List<AssistantUiMessage> = emptyList(),
    val assistantLoading: Boolean = false,
    val pendingDeletion: Boolean = false,
    val isCellular: Boolean = false,
    val shareArticle: NewsArticleEntity? = null,
    val snackbarMessage: String? = null
)

class EsikViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application.applicationContext
    private val database = EsikDatabase.getInstance(app)
    private val dao = database.newsDao()
    private val preferencesStore = UserPreferencesStore(app)
    private val auth: FirebaseAuth? = runCatching { FirebaseAuth.getInstance() }.getOrNull()
    private val firestore: FirebaseFirestore? = runCatching { FirebaseFirestore.getInstance() }.getOrNull()
    private val radioRepository = RadioRepository(preferencesStore)
    private val recommendationEngine = RecommendationEngine()
    private val tts = NewsTtsManager(app)
    private val mutableUi = MutableStateFlow(EsikUiState())
    val uiState: StateFlow<EsikUiState> = mutableUi.asStateFlow()
    private val engagement = mutableMapOf<String, ArticleEngagement>()
    private var allArticles: List<NewsArticleEntity> = emptyList()
    private var currentPreferences = UserPreferencesState()

    init {
        viewModelScope.launch {
            combine(dao.observeLatest(System.currentTimeMillis()), preferencesStore.state) { articles, prefs ->
                articles to prefs
            }.collect { (articles, prefs) ->
                allArticles = articles
                currentPreferences = prefs
                mutableUi.value = mutableUi.value.copy(
                    articles = articles,
                    preferences = prefs,
                    favoriteStationIds = prefs.favoriteRadioStationIds,
                    isLoading = false,
                    isCellular = isCellularNetwork(),
                    visibleArticles = filterArticles(articles, mutableUi.value.selectedFilter, mutableUi.value.searchQuery, prefs),
                    recommendedArticles = recommendationEngine.rank(articles, engagement.values.toList(), prefs)
                )
                updateWeeklySummary(articles, prefs)
            }
        }
        viewModelScope.launch {
            NewsRetentionWorker.schedule(app)
            val savedPreferences = preferencesStore.state.first()
            if (savedPreferences.notificationsEnabled) DailySummaryWorker.schedule(app, savedPreferences.dailySummaryHour, savedPreferences.dailySummaryMinute)
            refreshNews()
            loadStations()
        }
    }

    fun selectFilter(filter: String) {
        mutableUi.value = mutableUi.value.copy(
            selectedFilter = filter,
            visibleArticles = filterArticles(allArticles, filter, mutableUi.value.searchQuery, currentPreferences)
        )
    }

    fun search(query: String) {
        mutableUi.value = mutableUi.value.copy(
            searchQuery = query,
            visibleArticles = filterArticles(allArticles, mutableUi.value.selectedFilter, query, currentPreferences)
        )
    }

    fun clearSearch() = search("")

    fun selectLocation(location: LocationSelection) {
        viewModelScope.launch {
            runCatching { preferencesStore.updateLocation(location) }
                .onFailure { mutableUi.value = mutableUi.value.copy(snackbarMessage = it.message ?: "Konum kaydedilemedi.") }
            refreshNews()
        }
    }

    fun setTheme(mode: String) {
        viewModelScope.launch {
            runCatching { preferencesStore.updateTheme(mode) }
                .onFailure { mutableUi.value = mutableUi.value.copy(snackbarMessage = it.message) }
        }
    }

    fun setDataSaver(enabled: Boolean) {
        viewModelScope.launch { preferencesStore.setDataSaverWifiOnly(enabled) }
    }

    fun setDailySummary(enabled: Boolean, hour: Int = currentPreferences.dailySummaryHour, minute: Int = currentPreferences.dailySummaryMinute) {
        viewModelScope.launch {
            preferencesStore.setNotificationsEnabled(enabled)
            if (enabled) preferencesStore.setDailySummaryTime(hour, minute)
            else WorkManager.getInstance(app).cancelUniqueWork("esik_daily_summary")
        }
    }

    fun setDailySummaryTime(hour: Int, minute: Int) {
        viewModelScope.launch { preferencesStore.setDailySummaryTime(hour, minute) }
    }

    fun setWeeklySummaryVisible(visible: Boolean) {
        mutableUi.value = mutableUi.value.copy(weeklySummaryVisible = visible)
        viewModelScope.launch { preferencesStore.setWeeklySummaryEnabled(visible) }
    }

    fun addFollowedKeyword(keyword: String) {
        viewModelScope.launch {
            runCatching { preferencesStore.addFollowedKeyword(keyword) }
                .onFailure { mutableUi.value = mutableUi.value.copy(snackbarMessage = it.message ?: "Kelime eklenemedi.") }
        }
    }

    fun removeFollowedKeyword(keyword: String) {
        viewModelScope.launch { preferencesStore.removeFollowedKeyword(keyword) }
    }

    fun toggleFavorite(article: NewsArticleEntity) {
        viewModelScope.launch {
            val next = !article.isBookmarked
            dao.setBookmarked(article.id, next)
            recordEngagement(article.id) { copy(favorited = next) }
        }
    }

    fun toggleLike(article: NewsArticleEntity) {
        viewModelScope.launch {
            dao.toggleLike(article.id)
            recordEngagement(article.id) { copy(liked = !liked) }
        }
    }

    fun recordCardDwell(articleId: String, millis: Long) {
        recordEngagement(articleId) { copy(cardDwellMillis = (cardDwellMillis + millis.coerceAtLeast(0L)).coerceAtMost(600_000L)) }
    }

    fun recordDetailRead(articleId: String, millis: Long) {
        viewModelScope.launch { dao.updateReadMetrics(articleId, System.currentTimeMillis()) }
        recordEngagement(articleId) { copy(detailReadMillis = (detailReadMillis + millis.coerceAtLeast(0L)).coerceAtMost(900_000L)) }
    }

    fun recordAudioListen(articleId: String, millis: Long) {
        recordEngagement(articleId) { copy(audioListenMillis = (audioListenMillis + millis.coerceAtLeast(0L)).coerceAtMost(900_000L)) }
    }

    fun recordShare(articleId: String) = recordEngagement(articleId) { copy(shared = true) }
    fun recordComment(articleId: String) = recordEngagement(articleId) { copy(commented = true) }

    fun refreshNews() {
        viewModelScope.launch {
            mutableUi.value = mutableUi.value.copy(isRefreshing = true, errorMessage = null, isOffline = !hasNetwork())
            try {
                val uid = auth?.currentUser?.uid ?: runCatching { auth?.signInAnonymously()?.await()?.user?.uid }.getOrNull()
                val documents = withContext(Dispatchers.IO) {
                    (firestore ?: throw IllegalStateException("Firebase yapılandırılmadı.")).collection("news_articles")
                        .whereGreaterThan("expiresAtEpochMillis", System.currentTimeMillis())
                        .orderBy("expiresAtEpochMillis", com.google.firebase.firestore.Query.Direction.DESCENDING)
                        .orderBy("publishedAtEpochMillis", com.google.firebase.firestore.Query.Direction.DESCENDING)
                        .limit(150)
                        .get().await().documents
                }
                val mapped = documents.mapNotNull { document ->
                    val data = document.data ?: return@mapNotNull null
                    val published = (data["publishedAtEpochMillis"] as? Number)?.toLong() ?: return@mapNotNull null
                    val expires = (data["expiresAtEpochMillis"] as? Number)?.toLong() ?: return@mapNotNull null
                    if (expires <= System.currentTimeMillis() || published > System.currentTimeMillis() || System.currentTimeMillis() - published > 604_800_000L) return@mapNotNull null
                    NewsArticleEntity(
                        id = document.id,
                        title = data["title"] as? String ?: return@mapNotNull null,
                        summary = data["summary"] as? String ?: "",
                        category = data["category"] as? String ?: "Gündem",
                        imageUrl = data["imageUrl"] as? String,
                        sourceName = data["sourceName"] as? String ?: "Kaynak belirtilmedi",
                        sourceUrl = data["sourceUrl"] as? String ?: "",
                        sourceComparisonNote = data["sourceComparisonNote"] as? String ?: "",
                        verifiedSourceCount = (data["verifiedSourceCount"] as? Number)?.toInt() ?: 0,
                        storyClusterId = data["storyClusterId"] as? String ?: document.id,
                        countryCode = data["countryCode"] as? String ?: "",
                        country = data["country"] as? String ?: "Küresel",
                        region = data["region"] as? String ?: "",
                        city = data["city"] as? String ?: "",
                        publishedAtEpochMillis = published,
                        expiresAtEpochMillis = expires
                    )
                }
                if (mapped.isNotEmpty()) dao.upsertArticles(mapped)
                val activeCount = dao.countActiveArticles(System.currentTimeMillis())
                if (activeCount == 0) {
                    SeedDataInitializer(dao).ensureSeedData()
                    mutableUi.value = mutableUi.value.copy(errorMessage = "Canlı haber kaynağına ulaşılamadı. Örnek haberler çevrimdışı gösteriliyor.")
                } else if (mapped.isEmpty() && !hasNetwork()) {
                    mutableUi.value = mutableUi.value.copy(errorMessage = "Çevrimdışısın. Cihazdaki son haberler gösteriliyor.")
                }
                mutableUi.value = mutableUi.value.copy(lastUpdatedEpochMillis = System.currentTimeMillis(), isOffline = !hasNetwork())
                if (uid == null && !hasNetwork()) mutableUi.value = mutableUi.value.copy(errorMessage = "Bağlantı yok; kayıtlı haberler gösteriliyor.")
            } catch (exception: Exception) {
                if (dao.countActiveArticles(System.currentTimeMillis()) == 0) SeedDataInitializer(dao).ensureSeedData()
                mutableUi.value = mutableUi.value.copy(
                    errorMessage = "Haberler güncellenemedi. Cihazdaki son kayıtlar ve örnek içerik gösteriliyor.",
                    isOffline = !hasNetwork()
                )
            } finally {
                mutableUi.value = mutableUi.value.copy(isRefreshing = false)
            }
        }
    }

    fun askAssistant(question: String) {
        if (question.isBlank()) return
        viewModelScope.launch {
            val userMessage = AssistantUiMessage(UUID.randomUUID().toString(), ChatMessageRole.USER, question)
            mutableUi.value = mutableUi.value.copy(
                assistantMessages = mutableUi.value.assistantMessages + userMessage,
                assistantLoading = true
            )
            val user = auth?.currentUser ?: runCatching { auth?.signInAnonymously()?.await()?.user }.getOrNull()
            val token = runCatching { user?.getIdToken(false)?.await()?.token }.getOrNull()
            val repository = NewsAssistantRepository(
                dao,
                com.esik.app.BuildConfig.GEMINI_PROXY_URL.takeIf { it.isNotBlank() },
                authorizationTokenProvider = { token }
            )
            val reply = when {
                question.contains("hafta", true) -> repository.askWeeklySummary(currentPreferences.location)
                question.contains("5 haber", true) -> repository.askTopFive(currentPreferences.location)
                question.contains("konum", true) -> repository.askLatestInSelectedLocation(currentPreferences.location)
                else -> repository.askTodayWhatHappened(currentPreferences.location)
            }
            mutableUi.value = mutableUi.value.copy(
                assistantMessages = mutableUi.value.assistantMessages + AssistantUiMessage(
                    UUID.randomUUID().toString(), ChatMessageRole.ASSISTANT, reply.text, reply.citedNewsIds, reply.isLocalFallback
                ),
                assistantLoading = false,
                snackbarMessage = reply.errorMessage
            )
        }
    }

    fun reportAssistantReply(message: AssistantUiMessage) {
        submitReport("assistant_answer", message.id, "AI yanıtı bildirildi")
    }

    fun reportComment(commentId: String, reason: String) {
        submitReport("comment", commentId, reason)
    }

    fun deleteComment(commentId: String) {
        viewModelScope.launch {
            runCatching {
                val user = auth?.currentUser ?: throw IllegalStateException("Yorum silmek için oturum açmalısın.")
                val database = firestore ?: throw IllegalStateException("Firebase yapılandırılmadı.")
                val reference = database.collection("news_comments").document(commentId)
                val snapshot = reference.get().await()
                if (snapshot.getString("authorId") != user.uid) {
                    throw SecurityException("Yalnızca kendi yorumunu silebilirsin.")
                }
                reference.delete().await()
                dao.deleteComment(commentId)
            }.onSuccess {
                mutableUi.value = mutableUi.value.copy(snackbarMessage = "Yorumun silindi.")
            }.onFailure { error ->
                mutableUi.value = mutableUi.value.copy(snackbarMessage = error.message ?: "Yorum silinemedi.")
            }
        }
    }

    fun blockUser(userId: String) {
        viewModelScope.launch {
            runCatching { preferencesStore.blockUser(userId) }
                .onSuccess { mutableUi.value = mutableUi.value.copy(snackbarMessage = "Kullanıcı engellendi.") }
                .onFailure { mutableUi.value = mutableUi.value.copy(snackbarMessage = it.message) }
        }
    }

    fun acceptCommentRules(accepted: Boolean) {
        viewModelScope.launch { preferencesStore.setCommentRulesAccepted(accepted) }
    }

    fun submitComment(
        articleId: String,
        body: String,
        onComplete: (Result<Unit>) -> Unit = {}
    ): Result<Unit> {
        val text = body.trim()
        if (!currentPreferences.commentRulesAccepted) return Result.failure(IllegalStateException("Yorum yazmadan önce Topluluk Kuralları'nı onaylamalısın."))
        if (text.length !in 3..1000) return Result.failure(IllegalArgumentException("Yorum 3–1000 karakter arasında olmalıdır."))
        val normalized = text.lowercase()
        val blockedTerms = listOf("orospu", "amk", "sikik", "piç", "şerefsiz", "fuck", "shit")
        if (blockedTerms.any { normalized.contains(it) }) return Result.failure(IllegalArgumentException("Yorum, topluluk kurallarına aykırı olabilecek ifadeler içeriyor."))
        if (Regex("(.)\\1{7,}").containsMatchIn(normalized) || normalized.split(' ').groupingBy { it }.eachCount().values.any { it >= 8 }) {
            return Result.failure(IllegalArgumentException("Yorum spam olarak değerlendirildi."))
        }
        val user = auth?.currentUser ?: return Result.failure(IllegalStateException("Yorum yapmak için giriş yapmalısın."))
        val database = firestore ?: return Result.failure(IllegalStateException("Firebase yapılandırılmadı."))
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val comment = CommentModel(
                UUID.randomUUID().toString(),
                articleId,
                user.uid,
                user.displayName ?: "EŞİK okuyucusu",
                text,
                now,
                now + 604_800_000L
            )
            val result = runCatching {
                database.collection("news_comments").document(comment.id).set(
                    mapOf(
                        "id" to comment.id,
                        "newsId" to articleId,
                        "authorId" to user.uid,
                        "authorDisplayName" to comment.authorDisplayName,
                        "body" to text,
                        "publishedAtEpochMillis" to now,
                        "expiresAtEpochMillis" to comment.expiresAtEpochMillis,
                        "expiresAt" to Timestamp(java.util.Date(comment.expiresAtEpochMillis))
                    )
                ).await()
                dao.upsertComments(listOf(comment))
                recordComment(articleId)
            }
            result.onSuccess {
                mutableUi.value = mutableUi.value.copy(snackbarMessage = "Yorumun yayımlandı.")
            }.onFailure {
                mutableUi.value = mutableUi.value.copy(snackbarMessage = "Yorum gönderilemedi: ${it.message}")
            }
            onComplete(result)
        }
        return Result.success(Unit)
    }

    private fun submitReport(type: String, targetId: String, reason: String) {
        viewModelScope.launch {
            runCatching {
                val now = System.currentTimeMillis()
                val expiresAt = now + 604_800_000L
                val user = auth?.currentUser ?: throw IllegalStateException("Bildirim göndermek için oturum açmalısın.")
                val collection = if (type == "comment") "reported_comments" else "user_reports"
                (firestore ?: throw IllegalStateException("Firebase yapılandırılmadı.")).collection(collection).add(
                    mapOf(
                        "type" to type,
                        "targetId" to targetId,
                        "reason" to reason,
                        "reporterUid" to user.uid,
                        "createdAtEpochMillis" to now,
                        "expiresAtEpochMillis" to expiresAt,
                        "expiresAt" to Timestamp(java.util.Date(expiresAt))
                    )
                ).await()
            }.onSuccess { mutableUi.value = mutableUi.value.copy(snackbarMessage = "Bildirimin alındı. Teşekkür ederiz.") }
                .onFailure { mutableUi.value = mutableUi.value.copy(snackbarMessage = "Bildirim gönderilemedi. Daha sonra tekrar dene.") }
        }
    }

    fun loadStations() {
        viewModelScope.launch {
            val code = currentPreferences.location.countryCode.takeIf { currentPreferences.location.scope != LocationScope.GLOBAL }
            val stations = radioRepository.fetchNewsStations(code)
            mutableUi.value = mutableUi.value.copy(stations = stations, favoriteStationIds = radioRepository.favorites().toSet())
        }
    }

    fun toggleStationFavorite(station: RadioStationModel) {
        viewModelScope.launch {
            val next = station.id !in mutableUi.value.favoriteStationIds
            radioRepository.setFavorite(station.id, next)
            mutableUi.value = mutableUi.value.copy(
                favoriteStationIds = if (next) mutableUi.value.favoriteStationIds + station.id else mutableUi.value.favoriteStationIds - station.id
            )
        }
    }

    fun playStation(station: RadioStationModel) {
        mutableUi.value = mutableUi.value.copy(playingStationId = station.id, isRadioPlaying = true, isBulletinPlaying = false)
        EsikAudioService.startPlayback(app, station.streamUrl, station.name)
    }

    fun pauseRadio() {
        EsikAudioService.pausePlayback(app)
        mutableUi.value = mutableUi.value.copy(isRadioPlaying = false)
    }

    fun speakArticle(article: NewsArticleEntity) {
        EsikAudioService.pausePlayback(app)
        tts.speakArticle(TtsNewsItem(article.id, article.title, article.summary))
        mutableUi.value = mutableUi.value.copy(isRadioPlaying = false, isBulletinPlaying = true)
    }

    fun startBulletin() {
        val items = mutableUi.value.visibleArticles.filterNot { it.isSeedData }.take(7).map { TtsNewsItem(it.id, it.title, it.summary) }
        if (items.isEmpty()) {
            mutableUi.value = mutableUi.value.copy(snackbarMessage = "Sesli bülten için doğrulanmış haber bulunamadı.")
            return
        }
        EsikAudioService.pausePlayback(app)
        tts.startAiBulletin(items)
        mutableUi.value = mutableUi.value.copy(isRadioPlaying = false, isBulletinPlaying = true)
    }

    fun pauseBulletin() {
        tts.pause()
        mutableUi.value = mutableUi.value.copy(isBulletinPlaying = false)
    }

    fun nextBulletinArticle() {
        tts.nextArticle()
    }

    fun setPlaybackSpeed(speed: Float) {
        tts.setSpeed(speed)
        mutableUi.value = mutableUi.value.copy(playbackSpeed = speed)
    }

    fun setShareArticle(article: NewsArticleEntity?) {
        mutableUi.value = mutableUi.value.copy(shareArticle = article)
    }

    fun clearSnackbar() {
        mutableUi.value = mutableUi.value.copy(snackbarMessage = null)
    }

    fun deleteAccountAndAllData() {
        viewModelScope.launch {
            mutableUi.value = mutableUi.value.copy(pendingDeletion = true)
            try {
                val authInstance = auth ?: throw IllegalStateException("Firebase yapılandırılmadı. Hesap silme için Firebase bağlantısı gerekli.")
                val firestoreInstance = firestore ?: throw IllegalStateException("Firebase Firestore yapılandırılmadı.")
                val user = authInstance.currentUser ?: throw IllegalStateException("Silinecek bir kullanıcı oturumu bulunamadı.")
                val uid = user.uid
                val ownedQueries = listOf(
                    "news_comments" to "authorId",
                    "reported_comments" to "reporterUid",
                    "user_reports" to "reporterUid",
                    "user_preferences" to "uid",
                    "chat_messages" to "userId"
                )
                ownedQueries.forEach { (collection, ownerField) ->
                    val snapshot = firestoreInstance.collection(collection).whereEqualTo(ownerField, uid).get().await()
                    snapshot.documents.chunked(400).forEach { batchDocuments ->
                        val batch = firestoreInstance.batch()
                        batchDocuments.forEach { document -> batch.delete(document.reference) }
                        batch.commit().await()
                    }
                }
                user.delete().await()
                database.clearAllTables()
                val prefs = UserPreferencesStore(app)
                prefs.clearAfterAccountDeletion(database)
                mutableUi.value = EsikUiState(snackbarMessage = "Hesabın ve bu cihazdaki tüm EŞİK verileri silindi.")
            } catch (exception: Exception) {
                mutableUi.value = mutableUi.value.copy(
                    pendingDeletion = false,
                    snackbarMessage = "Hesap silinemedi. Güvenlik nedeniyle yeniden giriş gerekebilir: ${exception.message}"
                )
            }
        }
    }

    private fun updateWeeklySummary(articles: List<NewsArticleEntity>, prefs: UserPreferencesState) {
        val recent = articles.filter { !it.isSeedData && System.currentTimeMillis() - it.publishedAtEpochMillis <= 604_800_000L }
            .sortedByDescending { it.publishedAtEpochMillis }.take(5)
        val text = if (recent.isEmpty()) "Bu hafta öne çıkan doğrulanmış haber bulunamadı." else recent.joinToString("\n") { "• ${it.title}" }
        mutableUi.value = mutableUi.value.copy(weeklySummary = text, weeklySummaryVisible = prefs.weeklySummaryEnabled)
    }

    private fun filterArticles(
        articles: List<NewsArticleEntity>,
        filter: String,
        query: String,
        prefs: UserPreferencesState
    ): List<NewsArticleEntity> {
        val active = articles.filter { it.expiresAtEpochMillis > System.currentTimeMillis() }
        val searched = if (query.isBlank()) active else active.filter {
            it.title.contains(query, true) || it.summary.contains(query, true) || it.category.contains(query, true)
        }
        val locationMatches = searched.filter { matchesSelectedLocation(it, prefs.location) }
        val locationPrioritized = if (locationMatches.isNotEmpty()) locationMatches else searched
        return when (filter) {
            "Favoriler" -> locationPrioritized.filter { it.isBookmarked }
            "Sana Özel (AI)" -> recommendationEngine.rank(locationPrioritized, engagement.values.toList(), prefs).map { it.article }
            "Takip Ettiklerim" -> locationPrioritized.filter { article ->
                prefs.followedKeywords.any { keyword -> article.title.contains(keyword, true) || article.summary.contains(keyword, true) }
            }
            "Dünya", "Teknoloji", "Ekonomi", "Bilim", "Spor", "Kültür & Sanat", "Gündem" ->
                locationPrioritized.filter { it.category.equals(filter, true) || (filter == "Gündem" && it.category.equals("News", true)) }
            else -> locationPrioritized.sortedByDescending { it.publishedAtEpochMillis }
        }
    }

    private fun matchesSelectedLocation(article: NewsArticleEntity, location: LocationSelection): Boolean = when (location.scope) {
        LocationScope.GLOBAL -> true
        LocationScope.COUNTRY -> article.countryCode.equals(location.countryCode, true)
        LocationScope.REGION -> article.countryCode.equals(location.countryCode, true) && article.region.equals(location.region, true)
        LocationScope.CITY -> article.countryCode.equals(location.countryCode, true) && article.city.equals(location.city, true)
    }

    private fun recordEngagement(articleId: String, update: ArticleEngagement.() -> ArticleEngagement) {
        val current = engagement[articleId] ?: ArticleEngagement(articleId)
        engagement[articleId] = current.update()
        mutableUi.value = mutableUi.value.copy(
            recommendedArticles = recommendationEngine.rank(allArticles, engagement.values.toList(), currentPreferences),
            visibleArticles = filterArticles(allArticles, mutableUi.value.selectedFilter, mutableUi.value.searchQuery, currentPreferences)
        )
    }

    private fun hasNetwork(): Boolean = isCellularNetwork() || runCatching {
        val manager = app.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        manager.activeNetwork?.let { manager.getNetworkCapabilities(it)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) } == true
    }.getOrDefault(false)

    private fun isCellularNetwork(): Boolean = runCatching {
        val manager = app.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        manager.activeNetwork?.let { manager.getNetworkCapabilities(it)?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) } == true
    }.getOrDefault(false)

    override fun onCleared() {
        tts.shutdown()
        super.onCleared()
    }
}