package com.esik.app.widget

import android.content.Context
import android.content.Intent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.esik.app.MainActivity
import com.esik.app.data.local.EsikDatabase
import com.esik.app.data.preferences.UserPreferencesStore
import kotlinx.coroutines.flow.first

class EsikAppWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val now = System.currentTimeMillis()
        val dao = EsikDatabase.getInstance(context).newsDao()
        val preferences = UserPreferencesStore(context).state.first()
        val articles = dao.getLatestActive(now)
            .filter { it.expiresAtEpochMillis > now && now - it.publishedAtEpochMillis <= 604_800_000L }
            .sortedByDescending { it.publishedAtEpochMillis }
            .take(3)
        val compactTitle = articles.firstOrNull()?.title ?: "Günün Özeti Hazır"
        provideContent {
            val size = LocalSize.current
            val compact = size.height < 145.dp || size.width < 220.dp
            Column(
                modifier = GlanceModifier.fillMaxSize().background(Color(0xFF101B19)).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalAlignment = Alignment.Start
            ) {
                Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("EŞİK", style = TextStyle(color = ColorProvider(Color(0xFFF4F1E8))))
                    Spacer(GlanceModifier.width(8.dp))
                    Text(
                        "↻",
                        modifier = GlanceModifier.clickable(actionRunCallback<RefreshEsikWidgetAction>()),
                        style = TextStyle(color = ColorProvider(Color(0xFFB8D6A5)))
                    )
                }
                Text(
                    if (compact) compactTitle else "⌖ " + preferences.location.displayName(),
                    modifier = GlanceModifier.fillMaxWidth().clickable(actionStartActivity(Intent(context, MainActivity::class.java))),
                    style = TextStyle(color = ColorProvider(Color(0xFFB8D6A5)))
                )
                if (compact) {
                    Text(
                        "Günün Özeti Hazır",
                        modifier = GlanceModifier.fillMaxWidth().clickable(
                            actionStartActivity(Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_OPEN_AI_BRIEFING, true))
                        ),
                        style = TextStyle(color = ColorProvider(Color(0xFFFFFFFF)))
                    )
                } else {
                    articles.forEach { article ->
                        Text(
                            "• " + article.title,
                            modifier = GlanceModifier.fillMaxWidth().clickable(
                                actionStartActivity(Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_NEWS_ID, article.id))
                            ).padding(vertical = 3.dp),
                            maxLines = 1,
                            style = TextStyle(color = ColorProvider(Color(0xFFF4F1E8)))
                        )
                    }
                    Text(
                        "Bugün Ne Oldu?  →",
                        modifier = GlanceModifier.fillMaxWidth().clickable(
                            actionStartActivity(Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_OPEN_AI_BRIEFING, true))
                        ).padding(top = 4.dp),
                        style = TextStyle(color = ColorProvider(Color(0xFFB8D6A5)))
                    )
                }
            }
        }
    }
}

class RefreshEsikWidgetAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: androidx.glance.action.ActionParameters) {
        EsikAppWidget().updateAll(context)
    }
}
