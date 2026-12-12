package com.zeyad.musicflow

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private fun playPauseIcon(isPlaying: Boolean): ImageVector =
    if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow

// ---------------------------------------------------------------- المشغّل المصغّر

@Composable
fun MiniPlayer(vm: PlayerVM, onClick: () -> Unit) {
    val song = vm.current ?: return
    Column(
        modifier = Modifier
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(CardBackground)
            .clickable(onClick = onClick),
    ) {
        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Cover(size = 44.dp, cornerRadius = 10.dp)
            Spacer(Modifier.width(10.dp))
            SongTexts(song, Modifier.weight(1f))
            IconButton(onClick = { vm.skipToPrevious() }) { Icon(Icons.Rounded.SkipPrevious, contentDescription = null) }
            IconButton(onClick = { vm.togglePlayback() }) { Icon(playPauseIcon(vm.isPlaying), contentDescription = null) }
            IconButton(onClick = { vm.skipToNext() }) { Icon(Icons.Rounded.SkipNext, contentDescription = null) }
        }
        LinearProgressIndicator(
            progress = { vm.progressFraction },
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp),
        )
    }
}

// ---------------------------------------------------------------- شاشة التشغيل الكاملة

@Composable
fun NowPlayingScreen(vm: PlayerVM, onClose: () -> Unit) {
    BackHandler(onBack = onClose)
    val song = vm.current
    if (song == null) {
        LaunchedEffect(Unit) { onClose() }
        return
    }
    var showQueue by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PlayerBackdrop)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, modifier = Modifier.size(32.dp))
            }
            IconButton(onClick = { showQueue = !showQueue }) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                    contentDescription = null,
                    tint = if (showQueue) Purple else Color.White,
                )
            }
        }

        if (showQueue) {
            SongTexts(song, Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            QueueList(vm, Modifier.weight(1f).fillMaxWidth())
        } else {
            CurrentSongArt(song, Modifier.weight(1f))
        }

        Spacer(Modifier.height(12.dp))
        SeekBar(vm)
        Spacer(Modifier.height(12.dp))
        PlaybackControls(vm)
    }
}

@Composable
private fun CurrentSongArt(song: Song, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Cover(size = 280.dp, cornerRadius = 28.dp)
        Spacer(Modifier.height(28.dp))
        Text(song.title, fontSize = 24.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 2)
        Text(song.artist, color = MutedText, fontSize = 16.sp)
    }
}

@Composable
private fun SeekBar(vm: PlayerVM) {
    var dragValue by remember { mutableStateOf<Float?>(null) }
    val maxValue = vm.durationMs.coerceAtLeast(1L).toFloat()
    val shown = dragValue ?: vm.positionMs.toFloat()

    Slider(
        value = shown.coerceIn(0f, maxValue),
        onValueChange = { dragValue = it },
        onValueChangeFinished = {
            dragValue?.let { vm.seekTo(it.toLong()) }
            dragValue = null
        },
        valueRange = 0f..maxValue,
    )
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(formatTime(shown.toLong()), fontSize = 12.sp, color = MutedText)
        Text(formatTime(vm.durationMs), fontSize = 12.sp, color = MutedText)
    }
}

@Composable
private fun PlaybackControls(vm: PlayerVM) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
        IconButton(onClick = { vm.skipToPrevious() }, modifier = Modifier.size(56.dp)) {
            Icon(Icons.Rounded.SkipPrevious, contentDescription = null, modifier = Modifier.size(36.dp))
        }
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(AccentBrush)
                .clickable { vm.togglePlayback() },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = playPauseIcon(vm.isPlaying),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(40.dp),
            )
        }
        IconButton(onClick = { vm.skipToNext() }, modifier = Modifier.size(56.dp)) {
            Icon(Icons.Rounded.SkipNext, contentDescription = null, modifier = Modifier.size(36.dp))
        }
    }
}
