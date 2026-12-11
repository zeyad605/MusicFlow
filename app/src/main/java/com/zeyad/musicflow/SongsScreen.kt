package com.zeyad.musicflow

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

@Composable
fun SongsScreen(vm: PlayerVM) {
    var query by remember { mutableStateOf("") }
    val visibleSongs = remember(vm.songs, query) { vm.songs.matching(query) }

    Column(Modifier.fillMaxSize()) {
        ScreenTitle(stringResource(R.string.title_songs))
        SearchField(query) { query = it }
        PlayButtons(
            onPlayAll = { vm.play(visibleSongs) },
            onShuffle = { vm.shuffleAll() },
        )
        if (vm.songs.isEmpty()) {
            EmptyMessage(stringResource(R.string.no_songs))
        } else {
            LazyColumn {
                itemsIndexed(visibleSongs, key = { _, song -> song.id }) { index, song ->
                    SongRow(
                        song = song,
                        isActive = vm.current?.id == song.id,
                        onClick = { vm.play(visibleSongs, index) },
                    ) {
                        AddToPlaylistMenu(vm, song)
                    }
                }
            }
        }
    }
}

private fun List<Song>.matching(query: String): List<Song> =
    if (query.isBlank()) this
    else filter { it.title.contains(query, ignoreCase = true) || it.artist.contains(query, ignoreCase = true) }

@Composable
private fun SearchField(query: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = query,
        onValueChange = onChange,
        singleLine = true,
        placeholder = { Text(stringResource(R.string.search_hint)) },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
    )
}

@Composable
private fun PlayButtons(onPlayAll: () -> Unit, onShuffle: () -> Unit) {
    Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = onPlayAll) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
            Spacer(Modifier.width(4.dp))
            Text(stringResource(R.string.play_all))
        }
        OutlinedButton(onClick = onShuffle) {
            Icon(Icons.Rounded.Shuffle, contentDescription = null)
            Spacer(Modifier.width(4.dp))
            Text(stringResource(R.string.shuffle))
        }
    }
}

@Composable
private fun AddToPlaylistMenu(vm: PlayerVM, song: Song) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(Icons.Rounded.Add, contentDescription = null)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            if (vm.playlists.isEmpty()) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.create_playlist_first)) },
                    onClick = { expanded = false },
                )
            }
            vm.playlists.forEach { playlist ->
                DropdownMenuItem(
                    text = { Text(playlist.name) },
                    onClick = {
                        vm.addToPlaylist(playlist.id, listOf(song.id))
                        expanded = false
                    },
                )
            }
        }
    }
}
