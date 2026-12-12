package com.zeyad.musicflow

import android.Manifest
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel

/** القوائم هي الشاشة الأساسية، فهي أول تاب. */
private enum class AppTab(val icon: ImageVector, @StringRes val label: Int) {
    PLAYLISTS(Icons.Rounded.LibraryMusic, R.string.tab_playlists),
    LIBRARY(Icons.Rounded.MusicNote, R.string.tab_songs),
    QUEUE(Icons.AutoMirrored.Rounded.QueueMusic, R.string.tab_queue),
    SOUND(Icons.Rounded.Equalizer, R.string.tab_sound),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
        )
        setContent { MusicFlowTheme { MusicFlowApp() } }
    }
}

@Composable
private fun MusicFlowApp(vm: PlayerVM = viewModel()) {
    RequestMediaPermissions(onResult = { vm.loadSongs() })

    var tab by rememberSaveable { mutableStateOf(AppTab.PLAYLISTS) }
    var openPlaylistId by rememberSaveable { mutableStateOf<String?>(null) }
    var showPlayer by rememberSaveable { mutableStateOf(false) }

    BackHandler(enabled = openPlaylistId != null) { openPlaylistId = null }

    Box(Modifier.fillMaxSize().background(AppBackground)) {
        Scaffold(
            containerColor = Color.Transparent,
            bottomBar = {
                Column {
                    MiniPlayer(vm) { showPlayer = true }
                    BottomBar(selected = tab) {
                        tab = it
                        openPlaylistId = null
                    }
                }
            },
        ) { padding ->
            Box(Modifier.padding(padding)) {
                when (tab) {
                    AppTab.PLAYLISTS -> {
                        val playlistId = openPlaylistId
                        if (playlistId == null) {
                            PlaylistsScreen(vm) { openPlaylistId = it }
                        } else {
                            PlaylistDetailScreen(vm, playlistId) { openPlaylistId = null }
                        }
                    }
                    AppTab.LIBRARY -> SongsScreen(vm)
                    AppTab.QUEUE -> QueueScreen(vm)
                    AppTab.SOUND -> SoundScreen()
                }
            }
        }
        if (showPlayer) NowPlayingScreen(vm) { showPlayer = false }
    }
}

@Composable
private fun BottomBar(selected: AppTab, onSelect: (AppTab) -> Unit) {
    NavigationBar(containerColor = CardBackground) {
        AppTab.values().forEach { tab ->
            NavigationBarItem(
                selected = tab == selected,
                onClick = { onSelect(tab) },
                icon = { Icon(tab.icon, contentDescription = null) },
                label = { Text(stringResource(tab.label)) },
            )
        }
    }
}

@Composable
private fun RequestMediaPermissions(onResult: () -> Unit) {
    val permissions = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arrayOf(Manifest.permission.READ_MEDIA_AUDIO, Manifest.permission.POST_NOTIFICATIONS)
        } else {
            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        onResult()
    }
    LaunchedEffect(Unit) { launcher.launch(permissions) }
}
