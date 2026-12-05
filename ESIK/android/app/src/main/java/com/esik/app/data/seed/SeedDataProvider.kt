package com.esik.app.data.seed

import com.esik.app.data.model.LocationScope
import com.esik.app.data.model.NewsArticleEntity
import com.esik.app.data.model.RadioStationModel
import com.esik.app.data.model.TimelineEventEntity
import kotlin.math.max

object SeedDataProvider {
    const val RETENTION_MILLIS = 604_800_000L

    data class SeedBundle(
        val articles: List<NewsArticleEntity>,
        val timelineEvents: List<TimelineEventEntity>,
        val radioStations: List<RadioStationModel>
    )

    fun create(nowEpochMillis: Long = System.currentTimeMillis()): SeedBundle {
        require(nowEpochMillis > 0L) { "Current time must be positive" }

        val definitions = listOf(
            Triple("seed-climate", "Şehirlerde iklim uyumuna yönelik yeşil alan planları öne çıkıyor", "Gündem"),
            Triple("seed-ai", "Yapay zekâ araştırmalarında güvenilirlik ve şeffaflık gündemde", "Teknoloji"),
            Triple("seed-energy", "Enerji verimliliği yatırımları sanayi gündeminde", "Ekonomi"),
            Triple("seed-space", "Uzay araştırmalarında uluslararası bilimsel iş birlikleri sürüyor", "Bilim"),
            Triple("seed-sport", "Genç sporcular için altyapı programları genişletiliyor", "Spor"),
            Triple("seed-culture", "Kültür kurumları dijital arşiv çalışmalarını artırıyor", "Kültür")
        )

        val articles = definitions.mapIndexed { index, item ->
            val published = nowEpochMillis - (index + 1L) * 60L * 60L * 1000L
            NewsArticleEntity(
                id = item.first,
                title = item.second,
                summary = seedSummary(item.third),
                category = item.third,
                imageUrl = null,
                sourceName = "EŞİK Çevrimdışı Örnek",
                sourceUrl = "https://example.org/esik-offline-sample",
                sourceComparisonNote = "Bu içerik ilk açılış deneyimi için üretilmiş çevrimdışı örnek veridir; canlı haber veya bağımsız kaynak doğrulaması değildir.",
                verifiedSourceCount = 0,
                storyClusterId = item.first,
                countryCode = "",
                country = "Küresel",
                region = "",
                city = "",
                publishedAtEpochMillis = published,
                expiresAtEpochMillis = published + RETENTION_MILLIS,
                isSeedData = true
            )
        }

        val timelineEvents = listOf(
            TimelineEventEntity(
                id = "seed-climate-event-1",
                storyClusterId = "seed-climate",
                title = "Planlama aşaması",
                description = "Örnek olay zincirinin ilk aşaması: yerel ihtiyaçların belirlenmesi.",
                sourceName = "EŞİK Çevrimdışı Örnek",
                sourceUrl = "https://example.org/esik-offline-sample",
                publishedAtEpochMillis = articles.first().publishedAtEpochMillis,
                expiresAtEpochMillis = articles.first().expiresAtEpochMillis
            ),
            TimelineEventEntity(
                id = "seed-climate-event-2",
                storyClusterId = "seed-climate",
                title = "Uygulama seçenekleri",
                description = "Örnek olay zincirinin ikinci aşaması: yeşil alan seçeneklerinin değerlendirilmesi.",
                sourceName = "EŞİK Çevrimdışı Örnek",
                sourceUrl = "https://example.org/esik-offline-sample",
                publishedAtEpochMillis = articles.first().publishedAtEpochMillis + 1L,
                expiresAtEpochMillis = articles.first().expiresAtEpochMillis
            )
        )

        return SeedBundle(articles, timelineEvents, defaultRadioStations())
    }

    fun defaultRadioStations(): List<RadioStationModel> = listOf(
        RadioStationModel(
            id = "radio-trt-world",
            name = "TRT World",
            streamUrl = "https://trtcanlitv.com/radyo",
            country = "Türkiye",
            language = "English",
            category = "News",
            isDefault = true
        ),
        RadioStationModel(
            id = "radio-bbc-world",
            name = "BBC World Service",
            streamUrl = "https://stream.live.vc.bbcmedia.co.uk/bbc_world_service",
            country = "Birleşik Krallık",
            language = "English",
            category = "News",
            isDefault = true
        ),
        RadioStationModel(
            id = "radio-trt-radyo1",
            name = "TRT Radyo 1",
            streamUrl = "https://radio-trt1.live.trt.com.tr/master.m3u8",
            country = "Türkiye",
            language = "Türkçe",
            category = "Genel",
            isDefault = true
        )
    )

    fun isWithinRetention(article: NewsArticleEntity, nowEpochMillis: Long): Boolean =
        article.publishedAtEpochMillis <= nowEpochMillis &&
            article.expiresAtEpochMillis == article.publishedAtEpochMillis + RETENTION_MILLIS &&
            article.expiresAtEpochMillis > nowEpochMillis

    private fun seedSummary(category: String): String = when (category) {
        "Gündem" -> "Bu çevrimdışı örnek; şehirlerin iklim koşullarına uyum, yeşil alan planlaması ve kamusal alanların geliştirilmesi başlıklarını temsil eder. Gerçek haber kaynağına dayalı değildir."
        "Teknoloji" -> "Bu çevrimdışı örnek; yapay zekâ sistemlerinde güvenilirlik, şeffaflık ve denetlenebilirlik tartışmalarını temsil eder. Gerçek haber kaynağına dayalı değildir."
        "Ekonomi" -> "Bu çevrimdışı örnek; enerji verimliliği, üretim süreçleri ve kaynak kullanımının iyileştirilmesi konularını temsil eder. Finansal tavsiye içermez ve gerçek haber kaynağına dayalı değildir."
        "Bilim" -> "Bu çevrimdışı örnek; uzay araştırmalarında bilimsel iş birliği ve bilgi paylaşımı konularını temsil eder. Gerçek haber kaynağına dayalı değildir."
        "Spor" -> "Bu çevrimdışı örnek; genç sporcuların gelişimi ve spor altyapısı programları konularını temsil eder. Gerçek haber kaynağına dayalı değildir."
        else -> "Bu çevrimdışı örnek; kültürel mirasın korunması ve dijital arşivlerin geliştirilmesi konularını temsil eder. Gerçek haber kaynağına dayalı değildir."
    }
}