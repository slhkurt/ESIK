package com.esik.app.data.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "news_articles", indices = [Index("expiresAtEpochMillis"), Index("publishedAtEpochMillis"), Index("isBookmarked"), Index("storyClusterId"), Index("category"), Index("city"), Index("countryCode")])
data class NewsArticleEntity(
    @PrimaryKey val id: String,
    val title: String,
    val summary: String,
    val category: String,
    val imageUrl: String?,
    val sourceName: String,
    @ColumnInfo(defaultValue = "''") val authorName: String = "",
    val sourceUrl: String,
    val sourceComparisonNote: String,
    val verifiedSourceCount: Int,
    val storyClusterId: String,
    val countryCode: String,
    val country: String,
    val region: String,
    val city: String,
    val publishedAtEpochMillis: Long,
    val expiresAtEpochMillis: Long,
    val isBookmarked: Boolean = false,
    val isLiked: Boolean = false,
    val readCount: Int = 0,
    val lastReadAtEpochMillis: Long? = null,
    val isSeedData: Boolean = false
)

@Entity(tableName = "news_comments", foreignKeys = [ForeignKey(entity = NewsArticleEntity::class, parentColumns = ["id"], childColumns = ["newsId"], onDelete = ForeignKey.CASCADE)], indices = [Index("newsId"), Index("expiresAtEpochMillis")])
data class CommentModel(
    @PrimaryKey val id: String,
    val newsId: String,
    val authorId: String,
    val authorDisplayName: String,
    val body: String,
    val publishedAtEpochMillis: Long,
    val expiresAtEpochMillis: Long
)

@Entity(tableName = "story_timeline", indices = [Index("storyClusterId"), Index("expiresAtEpochMillis")])
data class TimelineEventEntity(
    @PrimaryKey val id: String,
    val storyClusterId: String,
    val title: String,
    val description: String,
    val sourceName: String,
    val sourceUrl: String,
    val publishedAtEpochMillis: Long,
    val expiresAtEpochMillis: Long
)

data class ChatMessageModel(val id: String, val conversationId: String, val role: ChatMessageRole, val content: String, val createdAtEpochMillis: Long)
enum class ChatMessageRole { USER, ASSISTANT, SYSTEM }
data class RadioStationModel(val id: String, val name: String, val streamUrl: String, val country: String, val language: String, val category: String, val isDefault: Boolean)

data class LocationSelection(
    val scope: LocationScope = LocationScope.GLOBAL,
    val countryCode: String = "",
    val country: String = "Küresel",
    val region: String = "",
    val city: String = ""
) {
    fun displayName(): String = when {
        scope == LocationScope.GLOBAL -> "Küresel"
        city.isNotBlank() && region.isNotBlank() -> "$city / $region, $country"
        region.isNotBlank() -> "$region, $country"
        else -> country
    }
}
enum class LocationScope { GLOBAL, COUNTRY, REGION, CITY }

data class UserPreferencesState(
    val themeMode: String = "SYSTEM",
    val location: LocationSelection = LocationSelection(),
    val dataSaverWifiOnly: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val audioAutoplayEnabled: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val dailySummaryHour: Int = 20,
    val dailySummaryMinute: Int = 30,
    val followedKeywords: Set<String> = emptySet(),
    val blockedUserIds: Set<String> = emptySet(),
    val commentRulesAccepted: Boolean = false,
    val weeklySummaryEnabled: Boolean = true,
    val favoriteRadioStationIds: Set<String> = emptySet()
)

object EsikModelConverters {
    fun locationFromFields(scope: String, countryCode: String, country: String, region: String, city: String): LocationSelection =
        LocationSelection(runCatching { LocationScope.valueOf(scope) }.getOrDefault(LocationScope.GLOBAL), countryCode, country, region, city)

    fun locationToFields(location: LocationSelection): Map<String, String> = mapOf(
        "scope" to location.scope.name, "countryCode" to location.countryCode, "country" to location.country,
        "region" to location.region, "city" to location.city
    )

    fun chatRoleFromString(value: String): ChatMessageRole = runCatching { ChatMessageRole.valueOf(value) }.getOrDefault(ChatMessageRole.USER)
}