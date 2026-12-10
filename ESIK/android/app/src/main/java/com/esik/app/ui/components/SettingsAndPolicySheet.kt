package com.esik.app.ui.components

import io.github.jan.supabase.auth.auth
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.esik.app.data.remote.SupabaseClientProvider
import com.esik.app.ui.viewmodel.EsikViewModel
import com.esik.app.ui.viewmodel.EsikUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsAndPolicySheet(state: EsikUiState, viewModel: EsikViewModel, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val supabaseUid = remember { runCatching { SupabaseClientProvider.client.auth.currentUserOrNull()?.id }.getOrNull() }
    var confirmDelete by remember { mutableStateOf(false) }
    var hour by remember(state.preferences.dailySummaryHour) { mutableStateOf(state.preferences.dailySummaryHour.toString()) }
    var minute by remember(state.preferences.dailySummaryMinute) { mutableStateOf(state.preferences.dailySummaryMinute.toString()) }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Ayarlar ve EŞİK hakkında", style = MaterialTheme.typography.headlineSmall)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column(Modifier.weight(1f)) {
                    Text("Günün Özeti Bildirimi", style = MaterialTheme.typography.titleMedium)
                    Text("Her gün seçtiğin saatte", style = MaterialTheme.typography.bodySmall)
                }
                Switch(checked = state.preferences.notificationsEnabled, onCheckedChange = { viewModel.setDailySummary(it) })
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(hour, { hour = it.filter(Char::isDigit).take(2) }, Modifier.weight(1f), label = { Text("Saat") }, singleLine = true)
                OutlinedTextField(minute, { minute = it.filter(Char::isDigit).take(2) }, Modifier.weight(1f), label = { Text("Dakika") }, singleLine = true)
                Button(onClick = {
                    val h = hour.toIntOrNull()
                    val m = minute.toIntOrNull()
                    if (h != null && m != null && h in 0..23 && m in 0..59) viewModel.setDailySummaryTime(h, m)
                }) { Text("Kaydet") }
            }
            HorizontalDivider()
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column(Modifier.weight(1f)) {
                    Text("Veri Tasarrufu Modu", style = MaterialTheme.typography.titleMedium)
                    Text("Görselleri yalnızca Wi-Fi'da yükle", style = MaterialTheme.typography.bodySmall)
                }
                Switch(state.preferences.dataSaverWifiOnly, viewModel::setDataSaver)
            }
            Text("Tema Seçimi", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("LIGHT" to "Açık", "DARK" to "Koyu", "SYSTEM" to "Sistem").forEach { (mode, label) ->
                    TextButton(onClick = { viewModel.setTheme(mode) }) { Text(if (state.preferences.themeMode == mode) "✓ $label" else label) }
                }
            }
            HorizontalDivider()
            Text("Künye, Kaynak Politikası ve İletişim", style = MaterialTheme.typography.titleMedium)
            Text("EŞİK kamuya açık RSS akışlarını ve kaynak bağlantılarını kullanır; yapay zekâ haber başlıkları ve özetleri üzerinden tarafsız özet oluşturur. AI özetleri kaynak haberin yerine geçmez. Uygulama sağlık, tıbbi, hukuki veya yatırım/finansal tavsiye vermez.", style = MaterialTheme.typography.bodySmall)
            Text("Geliştirici iletişim: salih.kurt.1511@gmail.com", style = MaterialTheme.typography.bodySmall)
            TextButton(onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://slhkurt.github.io/ESIK/contact.html"))) }) {
                Text("İletişim ve yayıncı bilgileri")
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/slhkurt/ESIK"))) }) { Text("Kaynak kodu") }
                TextButton(onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://slhkurt.github.io/ESIK/privacy.html"))) }) { Text("Gizlilik") }
                TextButton(onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://slhkurt.github.io/ESIK/editorial-policy.html"))) }) { Text("Editoryal ilkeler") }
                TextButton(onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/slhkurt/ESIK/blob/main/ACCOUNT_DELETION.md"))) }) { Text("Hesap silme talebi") }
            }
            Text("Supabase kullanıcı kimliği: ${supabaseUid ?: "Hazırlanıyor"}", style = MaterialTheme.typography.bodySmall)
            TextButton(
                enabled = !supabaseUid.isNullOrBlank(),
                onClick = {
                    supabaseUid?.let { uid ->
                        val clipboard = context.getSystemService(ClipboardManager::class.java)
                        clipboard?.setPrimaryClip(ClipData.newPlainText("EŞİK Supabase kullanıcı kimliği", uid))
                        Toast.makeText(context, "Hesap kimliği kopyalandı.", Toast.LENGTH_SHORT).show()
                    }
                }
            ) { Text("Hesap kimliğini kopyala") }
            Button(onClick = { confirmDelete = true }, Modifier.fillMaxWidth()) { Text("Hesabımı ve Tüm Verilerimi Kalıcı Olarak Sil") }
            TextButton(onClick = onDismiss, Modifier.fillMaxWidth()) { Text("Kapat") }
        }
    }
    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { Text("Kalıcı hesap silme") },
        text = { Text("Hesabın ve bu cihaza ait veriler silinmeye çalışılacak. Bu işlem geri alınamaz. Devam etmek istiyor musun?") },
        confirmButton = {
            TextButton(onClick = { confirmDelete = false; viewModel.deleteAccountAndAllData(); onDismiss() }) { Text("Evet, sil") }
        },
        dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Vazgeç") } }
    )
}