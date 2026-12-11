package com.zeyad.musicflow

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ---------------------------------------------------------------- قائمة القوائم

@Composable
fun PlaylistsScreen(vm: PlayerVM, onOpen: (String) -> Unit) {
    var showCreateDialog by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { ScreenTitle(stringResource(R.string.title_playlists)) }
            FilledIconButton(
                onClick = { showCreateDialog = true },
                modifier = Modifier.padding(end = 16.dp),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null)
            }
        }
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(vm.playlists, key = { it.id }) { playlist ->
                PlaylistCard(playlist) { onOpen(playlist.id) }
            }
        }
    }

    if (showCreateDialog) {
        CreatePlaylistDialog(
            onCreate = { vm.createPlaylist(it) },
            onDismiss = { showCreateDialog = false },
        )
    }
}

@Composable
private fun PlaylistCard(playlist: Playlist, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(CardBackground)
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Cover(size = 52.dp)
        Spacer(Modifier.width(14.dp))
        Column {
            Text(playlist.name, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            Text(
                text = stringResource(R.string.songs_count, playlist.songIds.size),
                color = MutedText,
                fontSize = 13.sp,
            )
        }
    }
}

@Composable
private fun CreatePlaylistDialog(onCreate: (String) -> Unit, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.new_playlist)) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                placeholder = { Text(stringResource(R.string.playlist_name)) },
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onCreate(name); onDismiss() },
                enabled = name.isNotBlank(),
            ) { Text(stringResource(R.string.create)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

// ---------------------------------------------------------------- تفاصيل قائمة

@Composable
fun PlaylistDetailScreen(vm: PlayerVM, playlistId: String, onBack: () -> Unit) {
    val playlist = vm.playlists.firstOrNull { it.id == playlistId }
    if (playlist == null) {
        LaunchedEffect(Unit) { onBack() }
        return
    }

    val songs = vm.songsOf(playlist)
    var mode by remember { mutableStateOf(Mode.ORDER) }
    var artist by remember { mutableStateOf<String?>(null) }
    var showPicker by remember { mutableStateOf(false) }
    val visibleSongs = if (artist == null) songs else songs.filter { it.artist == artist }

    Column(Modifier.fillMaxSize()) {
        PlaylistHeader(playlist.name, onBack) { vm.deletePlaylist(playlist.id) }
        ModeChips(selected = mode) { mode = it }
        ArtistChips(
            artists = songs.map { it.artist }.distinct().sorted(),
            selected = artist,
        ) { artist = it }

        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { vm.playPlaylist(playlist, mode, artist) }) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.play))
            }
            OutlinedButton(onClick = { showPicker = true }) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.add_songs))
            }
        }

        LazyColumn {
            itemsIndexed(visibleSongs, key = { _, song -> song.id }) { index, song ->
                SongRow(
                    song = song,
                    isActive = vm.current?.id == song.id,
                    onClick = { vm.play(visibleSongs, index) },
                ) {
                    IconButton(onClick = { vm.removeFromPlaylist(playlist.id, song.id) }) {
                        Icon(Icons.Rounded.Close, contentDescription = null)
                    }
                }
            }
        }
    }

    if (showPicker) {
        SongPickerDialog(
            candidates = vm.songs.filter { it.id !in playlist.songIds },
            onConfirm = { vm.addToPlaylist(playlist.id, it) },
            onDismiss = { showPicker = false },
        )
    }
}

@Composable
private fun PlaylistHeader(name: String, onBack: () -> Unit, onDelete: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null) }
        Text(name, fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        IconButton(onClick = onDelete) { Icon(Icons.Rounded.Delete, contentDescription = null) }
    }
}

@Composable
private fun ModeChips(selected: Mode, onSelect: (Mode) -> Unit) {
    Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Mode.values().forEach { mode ->
            FilterChip(
                selected = mode == selected,
                onClick = { onSelect(mode) },
                label = { Text(stringResource(mode.labelRes)) },
            )
        }
    }
}

@Composable
private fun ArtistChips(artists: List<String>, selected: String?, onSelect: (String?) -> Unit) {
    if (artists.size < 2) return
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            FilterChip(
                selected = selected == null,
                onClick = { onSelect(null) },
                label = { Text(stringResource(R.string.all_artists)) },
            )
        }
        items(artists) { name ->
            FilterChip(
                selected = selected == name,
                onClick = { onSelect(name) },
                label = { Text(name) },
            )
        }
    }
}

@Composable
private fun SongPickerDialog(
    candidates: List<Song>,
    onConfirm: (List<Long>) -> Unit,
    onDismiss: () -> Unit,
) {
    var selected by remember { mutableStateOf(setOf<Long>()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.pick_songs)) },
        text = {
            LazyColumn {
                items(candidates, key = { it.id }) { song ->
                    PickerRow(song, checked = song.id in selected) { selected = selected.toggled(song.id) }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(selected.toList()); onDismiss() },
                enabled = selected.isNotEmpty(),
            ) { Text(stringResource(R.string.add_count, selected.size)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun PickerRow(song: Song, checked: Boolean, onToggle: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = null)
        Spacer(Modifier.width(8.dp))
        SongTexts(song)
    }
}

private fun Set<Long>.toggled(id: Long): Set<Long> = if (id in this) this - id else this + id
