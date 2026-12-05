package com.esik.app

import com.esik.app.data.model.LocationSelection
import com.esik.app.data.model.NewsArticleEntity
import com.esik.app.data.model.UserPreferencesState
import com.esik.app.domain.ArticleEngagement
import com.esik.app.domain.RecommendationEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RecommendationEngineTest {
    private fun article(id: String, title: String, category: String, published: Long = 900_000L) = NewsArticleEntity(
        id, title, "Yapay zekâ ve teknoloji alanındaki gelişmeler.", category, null, "Test kaynak", "https://example.org",
        "Test", 2, id, "TR", "Türkiye", "İstanbul", "Büyükçekmece", published, published + 604_800_000L
    )

    @Test
    fun followedKeywordsAndInteractionsRaiseRelevantArticle() {
        val articles = listOf(
            article("a", "Yapay zekâ araştırmalarında yeni gelişme", "Teknoloji"),
            article("b", "Kültür sanat etkinlikleri duyuruldu", "Kültür")
        )
        val preferences = UserPreferencesState(location = LocationSelection(), followedKeywords = setOf("yapay", "zeka"))
        val engagement = listOf(ArticleEngagement("a", cardDwellMillis = 30_000L, detailReadMillis = 90_000L, liked = true, favorited = true))
        val ranked = RecommendationEngine().rank(articles, engagement, preferences, 1_000_000L)
        assertEquals("a", ranked.first().article.id)
        assertTrue(ranked.first().score > ranked.last().score)
    }

    @Test
    fun expiredAndSeedArticlesAreExcluded() {
        val expired = article("expired", "Eski haber", "Gündem", 1L)
        val seed = article("seed", "Örnek haber", "Gündem").copy(isSeedData = true)
        val result = RecommendationEngine().rank(listOf(expired, seed), emptyList(), UserPreferencesState(), 604_800_002L)
        assertTrue(result.isEmpty())
    }

    @Test
    fun deterministicTieBreakUsesPublicationTime() {
        val older = article("old", "Gündem gelişmesi", "Gündem", 800_000L)
        val newer = article("new", "Gündem gelişmesi", "Gündem", 900_000L)
        val result = RecommendationEngine().rank(listOf(older, newer), emptyList(), UserPreferencesState(), 1_000_000L)
        assertEquals("new", result.first().article.id)
    }
}