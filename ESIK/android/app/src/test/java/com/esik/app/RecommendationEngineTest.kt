package com.esik.app

import com.esik.app.data.model.NewsArticleEntity
import com.esik.app.data.model.UserPreferencesState
import com.esik.app.domain.ArticleEngagement
import com.esik.app.domain.RecommendationEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RecommendationEngineTest {
    private val now = 1_800_000_000_000L
    private val engine = RecommendationEngine()

    private fun article(
        id: String,
        title: String,
        summary: String,
        category: String,
        publishedHoursAgo: Long = 1L,
        verified: Int = 3
    ) = NewsArticleEntity(
        id = id,
        title = title,
        summary = summary,
        category = category,
        imageUrl = null,
        sourceName = "Test Source",
        sourceUrl = "https://example.org/$id",
        sourceComparisonNote = "Test fixture",
        verifiedSourceCount = verified,
        storyClusterId = "cluster-$id",
        countryCode = "TR",
        country = "Türkiye",
        region = "İstanbul",
        city = "Büyükçekmece",
        publishedAtEpochMillis = now - publishedHoursAgo * 3_600_000L,
        expiresAtEpochMillis = now - publishedHoursAgo * 3_600_000L + 604_800_000L,
        isSeedData = false
    )

    @Test
    fun followedKeywordAndEngagementIncreaseRecommendationScore() {
        val technology = article("tech", "Yapay zeka çip yatırımı", "Yeni yapay zeka işlemcileri", "Teknoloji")
        val sport = article("sport", "Lig maç sonucu", "Hafta sonu karşılaşması", "Spor")
        val preferences = UserPreferencesState(followedKeywords = setOf("yapay", "zeka"))
        val noSignals = engine.rank(listOf(technology, sport), emptyList(), preferences, now)
        val withSignals = engine.rank(
            listOf(technology, sport),
            listOf(ArticleEngagement("tech", cardDwellMillis = 30_000, detailReadMillis = 90_000, favorited = true, shared = true)),
            preferences,
            now
        )
        val before = noSignals.single { it.article.id == "tech" }.score
        val after = withSignals.single { it.article.id == "tech" }.score
        assertTrue(after > before)
        assertEquals("tech", withSignals.first().article.id)
    }

    @Test
    fun expiredFutureAndSeedArticlesAreExcluded() {
        val expired = article("expired", "Eski haber", "Özet", "Gündem").copy(expiresAtEpochMillis = now - 1)
        val future = article("future", "Gelecek haber", "Özet", "Gündem").copy(publishedAtEpochMillis = now + 1)
        val seed = article("seed", "Örnek haber", "Özet", "Gündem").copy(isSeedData = true)
        val active = article("active", "Güncel haber", "Güncel özet", "Gündem")
        val ranked = engine.rank(listOf(expired, future, seed, active), emptyList(), UserPreferencesState(), now)
        assertEquals(listOf("active"), ranked.map { it.article.id })
    }

    @Test
    fun higherEngagementRanksAboveOtherwiseEquivalentArticle() {
        val first = article("a", "Bilimsel keşif", "Yeni uzay araştırması", "Bilim", publishedHoursAgo = 2)
        val second = article("b", "Bilimsel keşif", "Yeni uzay araştırması", "Bilim", publishedHoursAgo = 2)
        val ranked = engine.rank(
            listOf(first, second),
            listOf(ArticleEngagement("b", liked = true, favorited = true, audioListenMillis = 180_000)),
            UserPreferencesState(),
            now
        )
        assertEquals("b", ranked.first().article.id)
    }

    @Test
    fun emptyInputReturnsEmptyList() {
        assertTrue(engine.rank(emptyList(), emptyList(), UserPreferencesState(), now).isEmpty())
    }
}