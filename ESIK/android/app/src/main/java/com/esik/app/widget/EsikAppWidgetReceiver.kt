package com.esik.app.widget

import androidx.compose.runtime.Composable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.text.Text

class EsikHomeWidget : GlanceAppWidget() {
    @Composable
    override fun Content() {
        Text(text = "EŞİK")
    }
}

class EsikAppWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = EsikHomeWidget()
}