package com.esik.app.domain

import com.esik.app.data.model.NewsArticleEntity
import com.esik.app.data.model.UserPreferencesState
import kotlin.math.ln
import kotlin.math.sqrt

data class ArticleEngagement(
    val articleId: String,
    val cardDwellMillis: Long = 0L,
    val detailReadMillis: Long = 0L,
    val audioListenMillis: Long = 0L,
    val newsletterListenMillis: Long = 0L,
    val liked: Boolean = false,
    val favorited: Boolean = false,
    val keywordFollowed: Boolean = false,
    val shared: Boolean = false,
    val commented: Boolean = false
)

data class RecommendedArticle(val article: NewsArticleEntity, val score: Double)

class RecommendationEngine {
    fun rank(
        articles: List<NewsArticleEntity>,
        engagement: List<ArticleEngagement>,
        preferences: UserPreferencesState,
        nowEpochMillis: Long = System.currentTimeMillis()
    ): List<RecommendedArticle> {
        val active = articles.filter { it.expiresAtEpochMillis > nowEpochMillis && it.publishedAtEpochMillis <= nowEpochMillis && !it.isSeedData }
        if (active.isEmpty()) return emptyList()
        val signals = engagement.associateBy { it.articleId }
        val categoryWeights = categoryWeights(active, signals)
        val keywordWeights = keywordWeights(active, signals, preferences.followedKeywords)
        val profileTokens = buildProfile(active, signals, preferences.followedKeywords)
        val documentFrequency = mutableMapOf<String, Int>()
        val tokenized = active.associate { it.id to tokens("${it.title} ${it.summary} ${it.category}") }
        tokenized.values.flatten().toSet().forEach { token -> documentFrequency[token] = tokenized.values.count { token in it } }
        return active.map { article ->
            val signal = signals[article.id] ?: ArticleEngagement(article.id)
            val terms = tokenized[article.id].orEmpty()
            val cosine = cosineSimilarity(tfIdf(terms, documentFrequency, active.size), profileTokens)
            val category = categoryWeights[article.category.lowercase()] ?: 0.0
            val keyword = keywordWeights.filterKeys { it in terms }.values.sum().coerceAtMost(5.0)
            val recencyHours = ((nowEpochMillis - article.publishedAtEpochMillis).coerceAtLeast(0L) / 3_600_000.0)
            val recency = 1.0 / (1.0 + recencyHours / 12.0)
            val interaction = engagementScore(signal)
            val quality = (article.verifiedSourceCount.coerceAtMost(5) * 0.35) + if (article.isLiked) 0.4 else 0.0
            RecommendedArticle(article, cosine * 5.0 + category + keyword + interaction + recency + quality)
        }.sortedWith(compareByDescending<RecommendedArticle> { it.score }.thenByDescending { it.article.publishedAtEpochMillis })
    }

    private fun engagementScore(s: ArticleEngagement): Double =
        (s.cardDwellMillis.coerceAtMost(60_000L) / 60_000.0) * 0.5 +
            (s.detailReadMillis.coerceAtMost(180_000L) / 180_000.0) * 1.5 +
            (s.audioListenMillis.coerceAtMost(300_000L) / 300_000.0) * 1.4 +
            (s.newsletterListenMillis.coerceAtMost(300_000L) / 300_000.0) * 1.6 +
            (if (s.liked) 1.2 else 0.0) + (if (s.favorited) 1.8 else 0.0) +
            (if (s.keywordFollowed) 2.0 else 0.0) + (if (s.shared) 0.8 else 0.0) +
            (if (s.commented) 1.0 else 0.0)

    private fun categoryWeights(articles: List<NewsArticleEntity>, signals: Map<String, ArticleEngagement>): Map<String, Double> {
        val counts = articles.groupingBy { it.category.lowercase() }.eachCount()
        val total = counts.values.sum().coerceAtLeast(1)
        return counts.mapValues { (category, count) ->
            val interacted = articles.filter { it.category.lowercase() == category }.sumOf { engagementScore(signals[it.id] ?: ArticleEngagement(it.id)) }
            (interacted / count.coerceAtLeast(1)) + ln(1.0 + total.toDouble() / count.coerceAtLeast(1))
        }
    }

    private fun keywordWeights(articles: List<NewsArticleEntity>, signals: Map<String, ArticleEngagement>, followed: Set<String>): Map<String, Double> {
        val weights = mutableMapOf<String, Double>()
        followed.forEach { weights[it] = 2.5 }
        articles.forEach { article ->
            val score = engagementScore(signals[article.id] ?: ArticleEngagement(article.id))
            if (score > 0.0) tokens("${article.title} ${article.summary}").forEach { token ->
                weights[token] = (weights[token] ?: 0.0) + score * 0.08
            }
        }
        return weights
    }

    private fun buildProfile(articles: List<NewsArticleEntity>, signals: Map<String, ArticleEngagement>, followed: Set<String>): Map<String, Double> {
        val profile = mutableMapOf<String, Double>()
        followed.forEach { profile[it] = 3.0 }
        articles.forEach { article ->
            val score = engagementScore(signals[article.id] ?: ArticleEngagement(article.id))
            if (score > 0.0) tokens("${article.title} ${article.summary} ${article.category}").forEach { token ->
                profile[token] = (profile[token] ?: 0.0) + score
            }
        }
        return profile
    }

    private fun tfIdf(tokens: List<String>, df: Map<String, Int>, documentCount: Int): Map<String, Double> {
        val counts = tokens.groupingBy { it }.eachCount()
        val size = tokens.size.coerceAtLeast(1)
        return counts.mapValues { (term, count) -> (count.toDouble() / size) * ln(1.0 + documentCount.toDouble() / (1 + (df[term] ?: 0))) }
    }

    private fun cosineSimilarity(left: Map<String, Double>, right: Map<String, Double>): Double {
        if (left.isEmpty() || right.isEmpty()) return 0.0
        val dot = left.entries.sumOf { (key, value) -> value * (right[key] ?: 0.0) }
        val leftNorm = sqrt(left.values.sumOf { it * it })
        val rightNorm = sqrt(right.values.sumOf { it * it })
        return if (leftNorm == 0.0 || rightNorm == 0.0) 0.0 else dot / (leftNorm * rightNorm)
    }

    private fun tokens(text: String): List<String> = Regex("[\\p{L}\\p{N}]{2,}").findAll(text.lowercase()).map { it.value }.toList()
}