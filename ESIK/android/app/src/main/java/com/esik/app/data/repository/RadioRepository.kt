package com.esik.app.data.repository

import com.esik.app.data.model.RadioStationModel
import com.esik.app.data.preferences.UserPreferencesStore
import com.esik.app.data.seed.SeedDataProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL

class RadioRepository(private val preferences: UserPreferencesStore) {
    suspend fun fetchNewsStations(countryCode: String? = null): List<RadioStationModel> = withContext(Dispatchers.IO) {
        val endpoint = if (countryCode.isNullOrBlank()) {
            "https://de1.api.radio-browser.info/json/stations/bytag/news"
        } else {
            "https://de1.api.radio-browser.info/json/stations/bycountrycodeexact/${countryCode.trim().uppercase()}"
        }
        try {
            val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 15_000
                setRequestProperty("User-Agent", "ESIK-News-App/1.0 (open-source Android client)")
                setRequestProperty("Accept", "application/json")
            }
            try {
                if (connection.responseCode !in 200..299) throw IllegalStateException("Radio Browser HTTP ${connection.responseCode}")
                val array = JSONArray(connection.inputStream.bufferedReader().use { it.readText() })
                val stations = (0 until array.length()).mapNotNull { index ->
                    val item = array.optJSONObject(index) ?: return@mapNotNull null
                    val tags = item.optString("tags").lowercase()
                    val isNews = countryCode.isNullOrBlank() || listOf("news", "news-talk", "current affairs", "talk", "gündem").any(tags::contains)
                    val stream = item.optString("url_resolved").ifBlank { item.optString("url") }
                    val name = item.optString("name").trim()
                    if (!isNews || stream.isBlank() || name.isBlank() || !stream.startsWith("http")) return@mapNotNull null
                    RadioStationModel(
                        id = item.optString("stationuuid").ifBlank { stream.hashCode().toString() },
                        name = name,
                        streamUrl = stream,
                        country = item.optString("country"),
                        language = item.optString("language"),
                        category = item.optString("tags").ifBlank { "News" },
                        isDefault = false
                    )
                }.distinctBy { it.id }.take(100)
                if (stations.isEmpty()) throw IllegalStateException("Radio Browser istasyon döndürmedi.")
                stations
            } finally {
                connection.disconnect()
            }
        } catch (exception: Exception) {
            SeedDataProvider.defaultRadioStations()
        }
    }

    suspend fun favorites(): List<String> = preferences.state.first().favoriteRadioStationIds.toList()

    suspend fun setFavorite(stationId: String, favorite: Boolean) {
        require(stationId.isNotBlank()) { "İstasyon kimliği boş olamaz." }
        val current = preferences.state.first().favoriteRadioStationIds
        preferences.setFavoriteRadioStations(if (favorite) current + stationId else current - stationId)
    }
}