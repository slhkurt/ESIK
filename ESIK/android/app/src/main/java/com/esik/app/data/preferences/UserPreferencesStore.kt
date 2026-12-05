package com.esik.app.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.esik.app.data.local.EsikDatabase
import com.esik.app.data.model.LocationScope
import com.esik.app.data.model.LocationSelection
import com.esik.app.data.model.UserPreferencesState
import com.esik.app.worker.DailySummaryWorker
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.esikPreferences by preferencesDataStore(name = "esik_user_preferences")

class UserPreferencesStore(private val context: Context) {
    private object Keys {
        val theme = stringPreferencesKey("theme_mode")
        val locationScope = stringPreferencesKey("location_scope")
        val countryCode = stringPreferencesKey("location_country_code")
        val country = stringPreferencesKey("location_country")
        val region = stringPreferencesKey("location_region")
        val city = stringPreferencesKey("location_city")
        val dataSaver = booleanPreferencesKey("data_saver_wifi_only")
        val notifications = booleanPreferencesKey("notifications_enabled")
        val autoplay = booleanPreferencesKey("audio_autoplay_enabled")
        val onboarding = booleanPreferencesKey("onboarding_completed")
        val summaryHour = intPreferencesKey("daily_summary_hour")
        val summaryMinute = intPreferencesKey("daily_summary_minute")
        val keywords = stringSetPreferencesKey("followed_keywords")
        val blockedUsers = stringSetPreferencesKey("blocked_user_ids")
        val commentRules = booleanPreferencesKey("comment_rules_accepted")
        val weeklySummary = booleanPreferencesKey("weekly_summary_enabled")
        val favoriteStations = stringSetPreferencesKey("favorite_radio_station_ids")
    }

    val state: Flow<UserPreferencesState> = context.esikPreferences.data
        .catch { exception ->
            if (exception is IOException) emit(androidx.datastore.preferences.core.emptyPreferences())
            else throw exception
        }
        .map { p ->
            val scope = runCatching { LocationScope.valueOf(p[Keys.locationScope] ?: "GLOBAL") }.getOrDefault(LocationScope.GLOBAL)
            UserPreferencesState(
                themeMode = p[Keys.theme] ?: "SYSTEM",
                location = LocationSelection(scope, p[Keys.countryCode] ?: "", p[Keys.country] ?: "Küresel", p[Keys.region] ?: "", p[Keys.city] ?: ""),
                dataSaverWifiOnly = p[Keys.dataSaver] ?: false,
                notificationsEnabled = p[Keys.notifications] ?: true,
                audioAutoplayEnabled = p[Keys.autoplay] ?: false,
                onboardingCompleted = p[Keys.onboarding] ?: false,
                dailySummaryHour = (p[Keys.summaryHour] ?: 20).coerceIn(0, 23),
                dailySummaryMinute = (p[Keys.summaryMinute] ?: 30).coerceIn(0, 59),
                followedKeywords = (p[Keys.keywords] ?: emptySet()).take(8).toSet(),
                blockedUserIds = p[Keys.blockedUsers] ?: emptySet(),
                commentRulesAccepted = p[Keys.commentRules] ?: false,
                weeklySummaryEnabled = p[Keys.weeklySummary] ?: true,
                favoriteRadioStationIds = p[Keys.favoriteStations] ?: emptySet()
            )
        }

    suspend fun updateLocation(location: LocationSelection) {
        if (location.scope == LocationScope.GLOBAL) {
            context.esikPreferences.edit { p ->
                p[Keys.locationScope] = LocationScope.GLOBAL.name
                p[Keys.countryCode] = ""
                p[Keys.country] = "Küresel"
                p[Keys.region] = ""
                p[Keys.city] = ""
            }
            return
        }
        require(location.country.isNotBlank() && location.countryCode.isNotBlank()) { "Ülke ve ülke kodu zorunludur." }
        if (location.scope == LocationScope.REGION || location.scope == LocationScope.CITY) require(location.region.isNotBlank()) { "Bölge bilgisi zorunludur." }
        if (location.scope == LocationScope.CITY) require(location.city.isNotBlank()) { "Şehir bilgisi zorunludur." }
        context.esikPreferences.edit { p ->
            p[Keys.locationScope] = location.scope.name
            p[Keys.countryCode] = location.countryCode.uppercase()
            p[Keys.country] = location.country
            p[Keys.region] = location.region
            p[Keys.city] = location.city
        }
    }

    suspend fun updateTheme(mode: String) {
        require(mode in setOf("LIGHT", "DARK", "SYSTEM")) { "Tema LIGHT, DARK veya SYSTEM olmalıdır." }
        context.esikPreferences.edit { it[Keys.theme] = mode }
    }

    suspend fun setDataSaverWifiOnly(enabled: Boolean) { context.esikPreferences.edit { it[Keys.dataSaver] = enabled } }
    suspend fun setNotificationsEnabled(enabled: Boolean) { context.esikPreferences.edit { it[Keys.notifications] = enabled } }
    suspend fun setAudioAutoplayEnabled(enabled: Boolean) { context.esikPreferences.edit { it[Keys.autoplay] = enabled } }
    suspend fun setOnboardingCompleted(completed: Boolean) { context.esikPreferences.edit { it[Keys.onboarding] = completed } }

    suspend fun setDailySummaryTime(hour: Int, minute: Int) {
        require(hour in 0..23 && minute in 0..59) { "Geçersiz özet saati." }
        context.esikPreferences.edit { p -> p[Keys.summaryHour] = hour; p[Keys.summaryMinute] = minute }
        DailySummaryWorker.schedule(context, hour, minute)
    }

    suspend fun setFollowedKeywords(values: Collection<String>) {
        val cleaned = values.map { it.trim().lowercase() }.filter { it.isNotBlank() }.distinct().take(8).toSet()
        context.esikPreferences.edit { it[Keys.keywords] = cleaned }
    }

    suspend fun addFollowedKeyword(value: String) {
        val keyword = value.trim().lowercase()
        require(keyword.isNotBlank()) { "Anahtar kelime boş olamaz." }
        context.esikPreferences.edit { p ->
            val current = p[Keys.keywords] ?: emptySet()
            require(keyword in current || current.size < 8) { "En fazla 8 anahtar kelime takip edilebilir." }
            p[Keys.keywords] = current + keyword
        }
    }

    suspend fun removeFollowedKeyword(value: String) {
        val keyword = value.trim().lowercase()
        context.esikPreferences.edit { p -> p[Keys.keywords] = (p[Keys.keywords] ?: emptySet()) - keyword }
    }

    suspend fun setBlockedUsers(values: Collection<String>) {
        context.esikPreferences.edit { it[Keys.blockedUsers] = values.map { id -> id.trim() }.filter { id -> id.isNotBlank() }.toSet() }
    }

    suspend fun blockUser(userId: String) {
        require(userId.isNotBlank()) { "Kullanıcı kimliği boş olamaz." }
        context.esikPreferences.edit { p -> p[Keys.blockedUsers] = (p[Keys.blockedUsers] ?: emptySet()) + userId.trim() }
    }

    suspend fun unblockUser(userId: String) {
        context.esikPreferences.edit { p -> p[Keys.blockedUsers] = (p[Keys.blockedUsers] ?: emptySet()) - userId.trim() }
    }

    suspend fun setCommentRulesAccepted(accepted: Boolean) { context.esikPreferences.edit { it[Keys.commentRules] = accepted } }
    suspend fun setWeeklySummaryEnabled(enabled: Boolean) { context.esikPreferences.edit { it[Keys.weeklySummary] = enabled } }
    suspend fun setFavoriteRadioStations(ids: Set<String>) { context.esikPreferences.edit { it[Keys.favoriteStations] = ids } }

    suspend fun clearAfterAccountDeletion(database: EsikDatabase) {
        database.clearAllTables()
        context.esikPreferences.edit { it.clear() }
    }
}