package com.esik.app.data.repository

import android.util.Log
import com.esik.app.data.local.NewsDao
import com.esik.app.data.model.LocationScope
import com.esik.app.data.model.LocationSelection
import com.esik.app.data.model.NewsArticleEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class AssistantReply(val text: String, val citedNewsIds: List<String>, val isLocalFallback: Boolean, val errorMessage: String? = null)

class NewsAssistantRepository(
    private val newsDao: NewsDao,
    private val geminiProxyUrl: String? = null,
    private val authorizationTokenProvider: suspend () -> String? = { null }
) {
    private val systemInstruction = "Yalnızca sağlanan güncel haber başlıkları ve özetlerinden tarafsız bilgi aktar; tıbbi, sağlık, hukuki veya yatırım/finansal tavsiye verme; veritabanında olmayan hiçbir bilgiyi uydurma."

    suspend fun askTodayWhatHappened(location: LocationSelection): AssistantReply =
        answer("Bugün ne oldu? Son 7 gündeki güncel haberleri kronolojik ve tarafsız biçimde özetle.", location)

    suspend fun askLatestInSelectedLocation(location: LocationSelection): AssistantReply =
        answer("Seçili konumumda son gelişmeler nelerdir? Önce konumla doğrudan eşleşen haberleri aktar.", location)

    suspend fun askTopFive(location: LocationSelection): AssistantReply =
        answer("Günün en önemli 5 haberini, önem gerekçesini uydurmadan, mevcut başlık ve özetlere dayanarak sırala.", location)

    suspend fun askWeeklySummary(location: LocationSelection): AssistantReply =
        answer("Bu haftanın özeti: yalnızca veritabanında bulunan son 7 günlük haberlerden konu başlıkları halinde özet çıkar.", location)

    suspend fun answer(question: String, location: LocationSelection): AssistantReply {
        val now = System.currentTimeMillis()
        val all = withContext(Dispatchers.IO) { newsDao.getLatestActive(now) }
            .filter { !it.isSeedData && it.publishedAtEpochMillis <= now && it.expiresAtEpochMillis > now && now - it.publishedAtEpochMillis <= 604_800_000L }
        if (all.isEmpty()) return AssistantReply(
            "Son 7 gün içinde asistanın güvenilir biçimde özetleyebileceği doğrulanmış haber bulunamadı. Yeni haberler eşitlendiğinde tekrar deneyebilirsin.",
            emptyList(), true, "Yerel haber verisi bulunamadı."
        )

        val local = all.filter { matchesLocation(it, location) }
        val localIds = local.map { it.id }.toSet()
        val prioritized = (local + all.filterNot { it.id in localIds })
            .sortedWith(compareByDescending<NewsArticleEntity> { matchesLocation(it, location) }.thenByDescending { it.publishedAtEpochMillis })
            .take(18)
        val context = prioritized.joinToString("\n\n") { article ->
            "[NEWS_ID=${article.id}] [TARİH=${article.publishedAtEpochMillis}] [KONUM=${article.city.ifBlank { article.region.ifBlank { article.country } }}] [KATEGORİ=${article.category}] [KAYNAK=${article.sourceName}]\nBAŞLIK: ${article.title}\nÖZET: ${article.summary}"
        }
        val localFallback = buildLocalSummary(prioritized, location)
        if (geminiProxyUrl.isNullOrBlank()) return AssistantReply(
            localFallback, prioritized.map { it.id }, true, "Güvenli Gemini proxy adresi yapılandırılmadı; yerel haber özeti gösteriliyor."
        )

        return try {
            val token = authorizationTokenProvider()?.takeIf { it.isNotBlank() }
                ?: throw SecurityException("Gemini proxy için Supabase oturumu doğrulanamadı.")
            val generated = withContext(Dispatchers.IO) { callGeminiProxy(question, context, token) }
            val citedIds = Regex("""NEWS_ID=([A-Za-z0-9_-]+)""").findAll(generated).map { it.groupValues[1] }.distinct()
                .filter { id -> prioritized.any { it.id == id } }.toList()
            val finalText = if (citedIds.isEmpty()) "$generated\n\nNot: AI yanıtında doğrulanabilir haber kimliği bulunmadı." else generated
            AssistantReply(finalText, citedIds, false)
        } catch (exception: Exception) {
            Log.w(TAG, "Gemini proxy unavailable; local summary returned", exception)
            AssistantReply(localFallback, prioritized.map { it.id }, true, "AI servisine güvenli bağlantı kurulamadı. Yerel haber özeti gösteriliyor.")
        }
    }

    private fun callGeminiProxy(question: String, context: String, bearerToken: String): String {
        val prompt = "Kullanıcı sorusu: $question\n\nKAYNAK HABER VERİSİ:\n$context\n\nKurallar: Türkçe yanıtla. Kaynakta bulunmayan ayrıntı ekleme. Her olgusal paragrafın sonunda kullandığın haber kimliklerini [NEWS_ID=id] biçiminde belirt. Sağlık, tıbbi, hukuk ve yatırım/finans tavsiyesi verme. Veri yetersizse açıkça söyle."
        val payload = JSONObject().apply {
            put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemInstruction))))
            put("contents", JSONArray().put(JSONObject().put("role", "user").put("parts", JSONArray().put(JSONObject().put("text", prompt)))))
        }
        val connection = (URL(geminiProxyUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 12_000
            readTimeout = 25_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Authorization", "Bearer $bearerToken")
        }
        try {
            connection.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val response = stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            if (status !in 200..299) throw IllegalStateException("AI sunucusu HTTP $status")
            val json = JSONObject(response)
            json.optString("text").takeIf { it.isNotBlank() }?.let { return it }
            val candidates = json.optJSONArray("candidates") ?: throw IllegalStateException("AI yanıtı boş.")
            val parts = candidates.optJSONObject(0)?.optJSONObject("content")?.optJSONArray("parts")
                ?: throw IllegalStateException("AI yanıt biçimi geçersiz.")
            return (0 until parts.length()).mapNotNull { parts.optJSONObject(it)?.optString("text") }
                .filter { it.isNotBlank() }.joinToString("\n").ifBlank { throw IllegalStateException("AI metin üretmedi.") }
        } finally {
            connection.disconnect()
        }
    }

    private fun matchesLocation(article: NewsArticleEntity, location: LocationSelection): Boolean = when (location.scope) {
        LocationScope.GLOBAL -> true
        LocationScope.COUNTRY -> article.countryCode.equals(location.countryCode, true)
        LocationScope.REGION -> article.countryCode.equals(location.countryCode, true) && article.region.equals(location.region, true)
        LocationScope.CITY -> article.countryCode.equals(location.countryCode, true) && article.city.equals(location.city, true)
    }

    private fun buildLocalSummary(articles: List<NewsArticleEntity>, location: LocationSelection): String {
        val local = articles.filter { matchesLocation(it, location) }
        val localIds = local.map { it.id }.toSet()
        val ordered = (local + articles.filterNot { it.id in localIds }).distinctBy { it.id }
        return buildString {
            append("EŞİK yerel haber özeti — ").append(location.displayName()).append("\n\n")
            if (local.isEmpty() && location.scope != LocationScope.GLOBAL) {
                append("Seçili konumla doğrudan eşleşen haber bulunamadı. Aşağıda son 7 günden en güncel genel haberler yer alıyor.\n\n")
            }
            ordered.take(7).forEachIndexed { index, article ->
                append(index + 1).append(". ").append(article.title).append("\n")
                append(article.summary).append("\nKaynak: ").append(article.sourceName)
                    .append(" · [NEWS_ID=").append(article.id).append("]\n\n")
            }
            append("Bu özet yalnızca cihazdaki son 7 günlük haber kayıtlarından oluşturuldu. Bu içerik tıbbi, hukuki veya yatırım tavsiyesi değildir.")
        }
    }

    companion object { private const val TAG = "NewsAssistantRepository" }
}