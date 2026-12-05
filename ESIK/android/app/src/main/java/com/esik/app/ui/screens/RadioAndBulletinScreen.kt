package com.esik.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.esik.app.data.model.RadioStationModel
import com.esik.app.ui.viewmodel.EsikViewModel

@Composable
fun RadioAndBulletinScreen(onBack: () -> Unit, viewModel: EsikViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsState()
    var query by remember { mutableStateOf("") }
    var favoritesOnly by remember { mutableStateOf(false) }
    val stations = state.stations.filter { it.name.contains(query, true) || it.country.contains(query, true) }
        .filter { !favoritesOnly || it.id in state.favoriteStationIds }
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Canlı Haber Radyoları", style = MaterialTheme.typography.headlineSmall)
            TextButton(onClick = onBack) { Text("Geri") }
        }
        OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), label = { Text("Radyo ara") }, singleLine = true)
        FilterChip(selected = favoritesOnly, onClick = { favoritesOnly = !favoritesOnly }, label = { Text("Favori istasyonlar") })
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("EŞİK AI Sesli Bülten", style = MaterialTheme.typography.titleLarge)
                Text("Son 7 günlük haberlerden 5–7 kısa özet")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { if (state.isBulletinPlaying) viewModel.pauseBulletin() else viewModel.startBulletin() }) {
                        Text(if (state.isBulletinPlaying) "Duraklat" else "Oynat")
                    }
                    TextButton(onClick = viewModel::nextBulletinArticle) { Text("Sonraki haber") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1.0f, 1.25f, 1.5f).forEach { speed ->
                        FilterChip(state.playbackSpeed == speed, { viewModel.setPlaybackSpeed(speed) }, label = { Text("${speed}x") })
                    }
                }
            }
        }
        Text("Haber Radyoları", style = MaterialTheme.typography.titleMedium)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(stations, key = { it.id }) { station ->
                StationRow(station, station.id in state.favoriteStationIds, station.id == state.playingStationId && state.isRadioPlaying,
                    onFavorite = { viewModel.toggleStationFavorite(station) },
                    onPlay = { if (state.isRadioPlaying && state.playingStationId == station.id) viewModel.pauseRadio() else viewModel.playStation(station) })
            }
        }
    }
}

@Composable
private fun StationRow(station: RadioStationModel, favorite: Boolean, playing: Boolean, onFavorite: () -> Unit, onPlay: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Column(Modifier.weight(1f)) {
                Text(station.name, style = MaterialTheme.typography.titleMedium)
                Text(listOf(station.country, station.language).filter { it.isNotBlank() }.joinToString(" · "), style = MaterialTheme.typography.bodySmall)
                if (playing) Text("● Şu anda çalıyor", color = MaterialTheme.colorScheme.primary)
            }
            TextButton(onClick = onFavorite) { Text(if (favorite) "★" else "☆") }
            Button(onClick = onPlay) { Text(if (playing) "Duraklat" else "Dinle") }
        }
    }
}