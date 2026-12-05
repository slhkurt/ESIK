package com.esik.app

import com.esik.app.data.model.EsikModelConverters
import com.esik.app.data.model.LocationScope
import com.esik.app.data.local.EsikRoomConverters
import com.esik.app.ui.components.shouldSkipRemoteImage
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
    fun dataSaverSkipsRemoteImagesOnlyOnCellularNetworks() {
        assertTrue(shouldSkipRemoteImage(dataSaverWifiOnly = true, isCellularNetwork = true))
        assertFalse(shouldSkipRemoteImage(dataSaverWifiOnly = true, isCellularNetwork = false))
        assertFalse(shouldSkipRemoteImage(dataSaverWifiOnly = false, isCellularNetwork = true))
    }

    @Test
    fun locationConvertersPreserveGlobalAndCitySelections() {
        val location = EsikModelConverters.locationFromFields(
            scope = LocationScope.CITY.name,
            countryCode = "TR",
            country = "Türkiye",
            region = "İstanbul",
            city = "Büyükçekmece"
        )
        val fields = EsikModelConverters.locationToFields(location)
        assertEquals("CITY", fields["scope"])
        assertEquals("TR", fields["countryCode"])
        assertEquals("Büyükçekmece", fields["city"])
        assertEquals("Büyükçekmece / İstanbul, Türkiye", location.displayName())
    }

    @Test
    fun roomLocationConverterRoundTripsCityAndEmptyGlobalFields() {
        val converters = EsikRoomConverters()
        val city = EsikModelConverters.locationFromFields(
            scope = "CITY",
            countryCode = "TR",
            country = "Türkiye",
            region = "İstanbul",
            city = "Büyükçekmece"
        )
        assertEquals(city, converters.stringToLocation(converters.locationToString(city)))

        val global = EsikModelConverters.locationFromFields(
            scope = "GLOBAL",
            countryCode = "",
            country = "Küresel",
            region = "",
            city = ""
        )
        assertEquals(global, converters.stringToLocation(converters.locationToString(global)))
    }

    @Test
    fun invalidLocationScopeFallsBackToGlobal() {
        val location = EsikModelConverters.locationFromFields(
            scope = "INVALID",
            countryCode = "",
            country = "Küresel",
            region = "",
            city = ""
        )
        assertEquals(LocationScope.GLOBAL, location.scope)
    }

    @Test
    fun defaultRadioStationsArePresent() {
        assertTrue(SeedDataProvider.defaultRadioStations().isNotEmpty())
        assertTrue(SeedDataProvider.defaultRadioStations().all { it.streamUrl.startsWith("https://") })
    }
}