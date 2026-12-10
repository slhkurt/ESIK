package com.esik.app.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class RemoteNewsArticle(
    val id: String,
    val title: String,
    val summary: String,
    @SerialName("summary_bullets") val summaryBullets: List<String> = emptyList(),
    val category: String = "Gündem",
    @SerialName("image_url") val imageUrl: String? = null,
    @SerialName("source_name") val sourceName: String,
    @SerialName("author_name") val authorName: String = "",
    @SerialName("source_url") val sourceUrl: String,
    @SerialName("source_comparison_note") val sourceComparisonNote: String = "",
    @SerialName("verified_source_count") val verifiedSourceCount: Int = 1,
    @SerialName("story_cluster_id") val storyClusterId: String,
    @SerialName("country_code") val countryCode: String = "",
    val country: String = "Küresel",
    val region: String = "",
    val city: String = "",
    @SerialName("published_at_epoch_millis") val publishedAtEpochMillis: Long,
    @SerialName("expires_at_epoch_millis") val expiresAtEpochMillis: Long
)

@Serializable
data class RemoteComment(
    val id: String,
    @SerialName("news_id") val newsId: String,
    @SerialName("author_id") val authorId: String? = null,
    @SerialName("legacy_author_id") val legacyAuthorId: String? = null,
    @SerialName("author_display_name") val authorDisplayName: String,
    val body: String,
    @SerialName("published_at_epoch_millis") val publishedAtEpochMillis: Long,
    @SerialName("expires_at_epoch_millis") val expiresAtEpochMillis: Long
)

@Serializable
data class RemoteReport(
    val type: String,
    @SerialName("target_id") val targetId: String,
    val reason: String,
    @SerialName("reporter_uid") val reporterUid: String,
    @SerialName("created_at_epoch_millis") val createdAtEpochMillis: Long,
    @SerialName("expires_at_epoch_millis") val expiresAtEpochMillis: Long
)

@Serializable
data class RemoteTimelineEvent(
    val id: String,
    @SerialName("story_cluster_id") val storyClusterId: String,
    val title: String,
    val description: String = "",
    @SerialName("source_name") val sourceName: String,
    @SerialName("source_url") val sourceUrl: String,
    @SerialName("published_at_epoch_millis") val publishedAtEpochMillis: Long,
    @SerialName("expires_at_epoch_millis") val expiresAtEpochMillis: Long
)
