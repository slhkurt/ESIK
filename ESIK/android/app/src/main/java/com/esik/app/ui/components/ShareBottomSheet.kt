package com.esik.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.esik.app.data.model.NewsArticleEntity
import com.esik.app.share.ShareManager

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareBottomSheet(article: NewsArticleEntity, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val manager = ShareManager(context)
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Haberi paylaş")
            Text(article.title)
            Button(onClick = { manager.shareText(article); onDismiss() }, Modifier.fillMaxWidth()) { Text("Sistem paylaşım menüsü") }
            TextButton(onClick = { manager.shareToWhatsApp(article); onDismiss() }, Modifier.fillMaxWidth()) { Text("WhatsApp") }
            TextButton(onClick = { manager.shareToTelegram(article); onDismiss() }, Modifier.fillMaxWidth()) { Text("Telegram") }
            TextButton(onClick = { manager.shareToSms(article); onDismiss() }, Modifier.fillMaxWidth()) { Text("SMS") }
            TextButton(onClick = { manager.shareEditorialCard(article); onDismiss() }, Modifier.fillMaxWidth()) { Text("EŞİK Haber Kartı Görseli") }
            TextButton(onClick = { manager.shareToInstagramStories(article); onDismiss() }, Modifier.fillMaxWidth()) { Text("Instagram Hikâyeleri") }
            TextButton(onClick = { manager.copyText(manager.buildShareText(article)); onDismiss() }, Modifier.fillMaxWidth()) { Text("Metni panoya kopyala") }
        }
    }
}