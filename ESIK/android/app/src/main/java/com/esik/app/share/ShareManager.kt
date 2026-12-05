package com.esik.app.share

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import androidx.core.content.FileProvider
import com.esik.app.data.model.NewsArticleEntity
import java.io.File
import java.io.FileOutputStream
import java.net.URL
import kotlin.math.max

class ShareManager(private val context: Context) {
    fun buildShareText(article: NewsArticleEntity): String {
        val summary = article.summary.replace(Regex("\\s+"), " ").trim().take(240)
        return "${article.title}\n\n$summary\n\nEŞİK • AI Haber Özeti\nGoogle Play'de Ücretsiz İndir: https://play.google.com/store/apps/details?id=com.esik.app\nHaberi aç: esik://news/${Uri.encode(article.id)}"
    }

    fun copyText(text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("EŞİK haber paylaşımı", text))
    }

    fun shareText(article: NewsArticleEntity, targetPackage: String? = null) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, article.title)
            putExtra(Intent.EXTRA_TEXT, buildShareText(article))
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (targetPackage != null) setPackage(targetPackage)
        }
        context.startActivity(if (targetPackage == null) Intent.createChooser(intent, "EŞİK ile paylaş").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) else intent)
    }

    fun shareToWhatsApp(article: NewsArticleEntity) = shareText(article, "com.whatsapp")
    fun shareToTelegram(article: NewsArticleEntity) = shareText(article, "org.telegram.messenger")
    fun shareToSms(article: NewsArticleEntity) = shareText(article, "com.google.android.apps.messaging")

    fun createEditorialCard(article: NewsArticleEntity): Uri {
        val width = 1080
        val height = 1920
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val background = loadArticleImage(article.imageUrl, width, height)
        if (background != null) {
            canvas.drawBitmap(background, null, Rect(0, 0, width, height), Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            if (background !== bitmap) background.recycle()
        } else {
            drawFallback(canvas, width, height, article.category)
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xB8000000.toInt() })
        val margin = 92f
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            textSize = 76f
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            setShadowLayer(8f, 0f, 4f, 0xAA000000.toInt())
        }
        val summaryPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFF3F5EF.toInt()
            textSize = 42f
            typeface = Typeface.create("sans-serif", Typeface.NORMAL)
        }
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFC8A45D.toInt() }
        val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF171B16.toInt()
            textSize = 30f
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
        }
        drawWrappedText(canvas, article.title, margin, 460f, width - margin * 2, titlePaint, 92f, 8)
        val badgeTop = 980f
        canvas.drawRoundRect(RectF(margin, badgeTop, margin + 310f, badgeTop + 58f), 24f, 24f, badgePaint)
        canvas.drawText("AI HABER ÖZETİ", margin + 22f, badgeTop + 40f, badgeTextPaint)
        drawWrappedText(canvas, article.summary, margin, badgeTop + 130f, width - margin * 2, summaryPaint, 60f, 8)
        drawLogoMark(canvas, width - 235f, height - 320f, 150f)
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            textSize = 29f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        }
        canvas.drawText("EŞİK • AI Haber Özeti", margin, height - 145f, footerPaint)
        footerPaint.textSize = 25f
        canvas.drawText("Google Play'de Ücretsiz İndir", margin, height - 95f, footerPaint)
        val folder = File(context.cacheDir, "shared").apply { mkdirs() }
        val output = File(folder, "esik-news-${article.id.hashCode()}.png")
        FileOutputStream(output).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", output)
    }

    fun shareEditorialCard(article: NewsArticleEntity) {
        val uri = createEditorialCard(article)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, buildShareText(article))
            clipData = ClipData.newUri(context.contentResolver, "EŞİK Haber Kartı", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, "EŞİK Haber Kartını paylaş").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun shareToInstagramStories(article: NewsArticleEntity) {
        val uri = createEditorialCard(article)
        val intent = Intent("com.instagram.share.ADD_TO_STORY").apply {
            setPackage("com.instagram.android")
            type = "image/png"
            putExtra("source_application", context.packageName)
            putExtra("interactive_asset_uri", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            clipData = ClipData.newUri(context.contentResolver, "EŞİK Haber Kartı", uri)
        }
        context.startActivity(intent)
    }

    private fun loadArticleImage(url: String?, width: Int, height: Int): Bitmap? {
        if (url.isNullOrBlank()) return null
        return runCatching {
            val connection = URL(url).openConnection().apply { connectTimeout = 5_000; readTimeout = 7_000 }
            connection.getInputStream().use { BitmapFactory.decodeStream(it) }
        }.getOrNull()?.let { source ->
            val scale = max(width.toFloat() / source.width, height.toFloat() / source.height)
            val scaled = Bitmap.createScaledBitmap(source, (source.width * scale).toInt(), (source.height * scale).toInt(), true)
            if (scaled !== source) source.recycle()
            Bitmap.createBitmap(scaled, (scaled.width - width) / 2, (scaled.height - height) / 2, width, height).also {
                if (it !== scaled) scaled.recycle()
            }
        }
    }

    private fun drawFallback(canvas: Canvas, width: Int, height: Int, category: String) {
        val base = when (category.lowercase()) {
            "teknoloji" -> 0xFF263C48.toInt()
            "ekonomi" -> 0xFF34452F.toInt()
            "spor" -> 0xFF70402F.toInt()
            "bilim" -> 0xFF3D355C.toInt()
            else -> 0xFF34443A.toInt()
        }
        canvas.drawColor(base)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x55FFFFFF }
        canvas.drawCircle(width * 0.72f, height * 0.35f, width * 0.28f, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 8f
        canvas.drawCircle(width * 0.72f, height * 0.35f, width * 0.20f, paint)
        paint.color = 0xFFC8A45D.toInt()
        paint.style = Paint.Style.FILL
        canvas.drawCircle(width * 0.72f, height * 0.35f, 18f, paint)
    }

    private fun drawLogoMark(canvas: Canvas, x: Float, y: Float, size: Float) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFF5F6F1.toInt()
            style = Paint.Style.STROKE
            strokeWidth = size * 0.075f
            strokeCap = Paint.Cap.ROUND
        }
        val path = Path().apply {
            moveTo(x + size * 0.18f, y + size * 0.82f)
            cubicTo(x + size * 0.18f, y + size * 0.45f, x + size * 0.34f, y + size * 0.20f, x + size * 0.5f, y + size * 0.18f)
            cubicTo(x + size * 0.66f, y + size * 0.20f, x + size * 0.82f, y + size * 0.45f, x + size * 0.82f, y + size * 0.82f)
        }
        canvas.drawPath(path, paint)
        canvas.drawLine(x + size * 0.14f, y + size * 0.82f, x + size * 0.86f, y + size * 0.82f, paint)
        paint.style = Paint.Style.FILL
        paint.color = 0xFFC8A45D.toInt()
        canvas.drawCircle(x + size * 0.5f, y + size * 0.22f, size * 0.07f, paint)
    }

    private fun drawWrappedText(canvas: Canvas, text: String, x: Float, startY: Float, maxWidth: Float, paint: Paint, lineHeight: Float, maxLines: Int) {
        var y = startY
        var lineCount = 0
        val words = text.split(Regex("\\s+"))
        var line = StringBuilder()
        for (word in words) {
            val candidate = if (line.isEmpty()) word else "$line $word"
            if (paint.measureText(candidate) > maxWidth && line.isNotEmpty()) {
                canvas.drawText(line.toString(), x, y, paint)
                y += lineHeight
                line = StringBuilder(word)
                lineCount += 1
                if (lineCount >= maxLines) break
            } else {
                if (line.isNotEmpty()) line.append(' ')
                line.append(word)
            }
        }
        if (lineCount < maxLines && line.isNotEmpty()) canvas.drawText(line.toString(), x, y, paint)
    }
}