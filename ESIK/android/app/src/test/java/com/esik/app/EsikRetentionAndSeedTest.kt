package com.esik.app

import com.esik.app.data.model.NewsArticleEntity
import com.esik.app.data.seed.SeedDataProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EsikRetentionAndSeedTest {
    @Test
    fun seedContainsAtLeastSixArticlesAndEachExpiresAfterSevenDays() {
        val now = 1_800_000_000_000L
        val bundle = SeedDataProvider.create(now)
        assertTrue(bundle.articles.size >= 6)
        bundle.articles.forEach { article ->
            assertEquals(
                article.publishedAtEpochMillis + 604_800_000L,
                article.expiresAtEpochMillis
            )
            assertTrue(article.publishedAtEpochMillis <= now)
            assertTrue(article.expiresAtEpochMillis > now)
            assertTrue(article.isSeedData)
        }
    }

    @Test
    fun seedTimelineContainsOrderedEventsForSameStoryCluster() {
        val bundle = SeedDataProvider.create(1_800_000_000_000L)
        val events = bundle.timelineEvents
        assertTrue(events.size >= 2)
        assertEquals(1, events.map { it.storyClusterId }.distinct().size)
        assertTrue(events.zipWithNext().all { (first, second) ->
            first.publishedAtEpochMillis <= second.publishedAtEpochMillis
        })
    }

    @Test
    fun seedFavoritesStartEmptyAndCanBeRepresentedByBookmarkFlag() {
        val bundle = SeedDataProvider.create(1_800_000_000_000L)
        assertTrue(bundle.articles.none { it.isBookmarked })
        val bookmarked = bundle.articles.first().copy(isBookmarked = true)
        assertTrue(bookmarked.isBookmarked)
        assertFalse(bundle.articles.first().isBookmarked)
    }

    @Test
    fun retentionPredicateRejectsExpiredAndMalformedRecords() {
        val now = 1_800_000_000_000L
        val valid = SeedDataProvider.create(now).articles.first()
        assertTrue(SeedDataProvider.isWithinRetention(valid, now))
        assertFalse(SeedDataProvider.isWithinRetention(valid.copy(expiresAtEpochMillis = now), now))
        assertFalse(SeedDataProvider.isWithinRetention(valid.copy(expiresAtEpochMillis = valid.expiresAtEpochMillis + 1L), now))
    }

    @Test
    fun defaultRadioStationsArePresent() {
        assertTrue(SeedDataProvider.defaultRadioStations().isNotEmpty())
        assertTrue(SeedDataProvider.defaultRadioStations().all { it.streamUrl.startsWith("https://") })
    }
}