package com.esik.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.esik.app.ui.viewmodel.EsikUiState

@Composable
fun MiniAudioPlayerBar(state: EsikUiState, onPauseRadio: () -> Unit, onPauseBulletin: () -> Unit, onOpenAudio: () -> Unit) {
    Surface(tonalElevation = 4.dp, color = MaterialTheme.colorScheme.secondaryContainer) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(when { state.isRadioPlaying -> "● CANLI RADYO"; state.isBulletinPlaying -> "EŞİK AI Sesli Bülten"; else -> "EŞİK Sesli İçerik" }, Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
            TextButton(onClick = onOpenAudio) { Text("Aç") }
            if (state.isRadioPlaying || state.isBulletinPlaying) Button(onClick = { if (state.isRadioPlaying) onPauseRadio() else onPauseBulletin() }) { Text("Duraklat") }
        }
    }
}