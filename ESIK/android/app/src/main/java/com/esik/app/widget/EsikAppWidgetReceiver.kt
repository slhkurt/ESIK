package com.esik.app.widget

import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.text.Text
import com.esik.app.MainActivity

class EsikHomeWidget : GlanceAppWidget() {
    @Composable
    override fun Content() {
        val context = LocalContext.current
        val openApp = Intent(context, MainActivity::class.java).apply {
            putExtra(MainActivity.EXTRA_SOURCE, "widget")
            putExtra(MainActivity.EXTRA_WIDGET, true)
        }
        Text(text = "EŞİK", modifier = GlanceModifier.clickable(actionStartActivity(openApp)))
    }
}

class EsikAppWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = EsikHomeWidget()
}