@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.zeyad.musicflow

import android.Manifest
import android.graphics.Color as AColor
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay

private val Purple = Color(0xFF8B6CFF)
private val Pink = Color(0xFFFF5C93)
private val Bg = Color(0xFF0D0D14)
private val CardBg = Color(0xFF181824)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AColor.TRANSPARENT)
        )
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Purple, secondary = Pink, background = Bg, surface = CardBg,
                    onBackground = Color.White, onSurface = Color.White
                )
            ) { App() }
        }
    }
}

@Composable
fun App(vm: PlayerVM = viewModel()) {
    val perms = remember {
        if (Build.VERSION.SDK_INT >= 33) arrayOf(Manifest.permission.READ_MEDIA_AUDIO, Manifest.permission.POST_NOTIFICATIONS)
        else arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { vm.loadSongs() }
    LaunchedEffect(Unit) { launcher.launch(perms) }

    var tab by rememberSaveable { mutableIntStateOf(0) }
    var openPl by rememberSaveable { mutableStateOf<String?>(null) }
    var showPlayer by rememberSaveable { mutableStateOf(false) }
    var pos by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) { while (true) { pos = vm.position; delay(500) } }

    Box(Modifier.fillMaxSize().background(Bg)) {
        Scaffold(
            containerColor = Color.Transparent,
            bottomBar = {
                Column {
                    MiniPlayer(vm, pos) { showPlayer = true }
                    NavigationBar(containerColor = CardBg) {
                        NavigationBarItem(tab == 0, { tab = 0 }, { Icon(Icons.Rounded.MusicNote, null) }, label = { Text("الأغاني") })
                        NavigationBarItem(tab == 1, { tab = 1; openPl = null }, { Icon(Icons.Rounded.LibraryMusic, null) }, label = { Text("القوائم") })
                        NavigationBarItem(tab == 2, { tab = 2 }, { Icon(Icons.AutoMirrored.Rounded.QueueMusic, null) }, label = { Text("التشغيل") })
                    }
                }
            }
        ) { pad ->
            Box(Modifier.padding(pad)) {
                when {
                    tab == 0 -> SongsTab(vm)
                    tab == 1 && openPl != null -> PlaylistScreen(vm, openPl!!) { openPl = null }
                    tab == 1 -> PlaylistsTab(vm) { openPl = it }
                    else -> QueueTab(vm)
                }
            }
        }
        if (showPlayer) NowPlaying(vm, pos) { showPlayer = false }
    }
}

// ---------------- Shared pieces ----------------

@Composable
fun Cover(size: Dp, round: Dp = 14.dp) {
    Box(
        Modifier.size(size).clip(RoundedCornerShape(round))
            .background(Brush.linearGradient(listOf(Purple, Pink))),
        contentAlignment = Alignment.Center
    ) { Icon(Icons.Rounded.MusicNote, null, tint = Color.White.copy(.9f), modifier = Modifier.size(size / 2)) }
}

@Composable
fun SongRow(s: Song, active: Boolean, onClick: () -> Unit, trailing: @Composable RowScope.() -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Cover(48.dp, 12.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(s.title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold,
                color = if (active) Purple else Color.White)
            Text(s.artist, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 13.sp, color = Color.White.copy(.6f))
        }
        trailing()
    }
}

@Composable
fun Title(text: String) = Text(text, fontSize = 28.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(16.dp))

fun fmt(ms: Long): String { val s = ms / 1000; return "%d:%02d".format(s / 60, s % 60) }

// ---------------- Songs ----------------

@Composable
fun SongsTab(vm: PlayerVM) {
    var q by remember { mutableStateOf("") }
    val shown = remember(vm.songs, q) {
        if (q.isBlank()) vm.songs
        else vm.songs.filter { it.title.contains(q, true) || it.artist.contains(q, true) }
    }
    Column(Modifier.fillMaxSize()) {
        Title("أغاني الجهاز")
        OutlinedTextField(
            q, { q = it }, singleLine = true, placeholder = { Text("ابحث عن أغنية أو مغني") },
            leadingIcon = { Icon(Icons.Rounded.Search, null) },
            shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
        )
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button({ vm.play(shown) }) { Icon(Icons.Rounded.PlayArrow, null); Spacer(Modifier.width(4.dp)); Text("تشغيل الكل") }
            OutlinedButton({ vm.shuffleAll() }) { Icon(Icons.Rounded.Shuffle, null); Spacer(Modifier.width(4.dp)); Text("عشوائي") }
        }
        if (vm.songs.isEmpty()) {
            Box(Modifier.fillMaxSize(), Alignment.Center) { Text("مفيش أغاني، اتأكد إنك سمحت بالإذن", color = Color.White.copy(.6f)) }
        } else LazyColumn {
            itemsIndexed(shown) { i, s ->
                SongRow(s, vm.current?.id == s.id, { vm.play(shown, i) }) { AddMenu(vm, s) }
            }
        }
    }
}

@Composable
fun AddMenu(vm: PlayerVM, s: Song) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton({ open = true }) { Icon(Icons.Rounded.Add, null) }
        DropdownMenu(open, { open = false }) {
            if (vm.playlists.isEmpty()) DropdownMenuItem({ Text("اعمل قائمة الأول من تاب القوائم") }, { open = false })
            vm.playlists.forEach { p ->
                DropdownMenuItem({ Text(p.name) }, { vm.addToPlaylist(p.id, listOf(s.id)); open = false })
            }
        }
    }
}

// ---------------- Playlists ----------------

@Composable
fun PlaylistsTab(vm: PlayerVM, onOpen: (String) -> Unit) {
    var creating by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { Title("قوائم التشغيل") }
            FilledIconButton({ creating = true }, Modifier.padding(end = 16.dp)) { Icon(Icons.Rounded.Add, null) }
        }
        LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(vm.playlists) { p ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(CardBg)
                        .clickable { onOpen(p.id) }.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Cover(52.dp, 14.dp)
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(p.name, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        Text("${p.songIds.size} أغنية", color = Color.White.copy(.6f), fontSize = 13.sp)
                    }
                }
            }
        }
    }
    if (creating) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { creating = false },
            title = { Text("قائمة جديدة") },
            text = { OutlinedTextField(name, { name = it }, singleLine = true, placeholder = { Text("اسم القائمة") }) },
            confirmButton = {
                TextButton({ if (name.isNotBlank()) vm.createPlaylist(name); creating = false }) { Text("إنشاء") }
            },
            dismissButton = { TextButton({ creating = false }) { Text("إلغاء") } }
        )
    }
}

@Composable
fun PlaylistScreen(vm: PlayerVM, id: String, onBack: () -> Unit) {
    val p = vm.playlists.firstOrNull { it.id == id }
    if (p == null) { LaunchedEffect(Unit) { onBack() }; return }
    val all = p.songIds.mapNotNull { vm.songById[it] }
    var mode by remember { mutableStateOf(Mode.ORDER) }
    var artist by remember { mutableStateOf<String?>(null) }
    var picker by remember { mutableStateOf(false) }
    val artists = all.map { it.artist }.distinct().sorted()
    val shown = if (artist == null) all else all.filter { it.artist == artist }

    Column(Modifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, null) }
            Text(p.name, fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            IconButton({ vm.deletePlaylist(p.id) }) { Icon(Icons.Rounded.Delete, null) }
        }
        Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Mode.values().forEach { m -> FilterChip(mode == m, { mode = m }, { Text(m.label) }) }
        }
        if (artists.size > 1) {
            LazyRow(contentPadding = PaddingValues(16.dp, 0.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item { FilterChip(artist == null, { artist = null }, { Text("كل المغنيين") }) }
                items(artists) { a -> FilterChip(artist == a, { artist = a }, { Text(a) }) }
            }
        }
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button({ vm.playPlaylist(p, mode, artist) }) { Icon(Icons.Rounded.PlayArrow, null); Spacer(Modifier.width(4.dp)); Text("تشغيل") }
            OutlinedButton({ picker = true }) { Icon(Icons.Rounded.Add, null); Spacer(Modifier.width(4.dp)); Text("إضافة أغاني") }
        }
        LazyColumn {
            itemsIndexed(shown) { i, s ->
                SongRow(s, vm.current?.id == s.id, { vm.play(shown, i) }) {
                    IconButton({ vm.removeFromPlaylist(p.id, s.id) }) { Icon(Icons.Rounded.Close, null) }
                }
            }
        }
    }
    if (picker) {
        var sel by remember { mutableStateOf(setOf<Long>()) }
        AlertDialog(
            onDismissRequest = { picker = false },
            title = { Text("اختار الأغاني") },
            text = {
                LazyColumn {
                    items(vm.songs.filter { it.id !in p.songIds }) { s ->
                        Row(
                            Modifier.fillMaxWidth().clickable { sel = if (s.id in sel) sel - s.id else sel + s.id },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(s.id in sel, null)
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(s.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(s.artist, fontSize = 12.sp, color = Color.White.copy(.6f), maxLines = 1)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton({ vm.addToPlaylist(p.id, sel.toList()); picker = false }) { Text("إضافة (${sel.size})") } },
            dismissButton = { TextButton({ picker = false }) { Text("إلغاء") } }
        )
    }
}

// ---------------- Queue ----------------

@Composable
fun QueueTab(vm: PlayerVM) {
    Column(Modifier.fillMaxSize()) {
        Title("ترتيب التشغيل")
        if (vm.queue.isEmpty()) {
            Box(Modifier.fillMaxSize(), Alignment.Center) { Text("مفيش حاجة شغالة دلوقتي", color = Color.White.copy(.6f)) }
        } else LazyColumn {
            itemsIndexed(vm.queue) { i, s ->
                SongRow(s, i == vm.currentIndex, { vm.skipTo(i) }) {
                    IconButton({ vm.move(i, i - 1) }, enabled = i > 0) { Icon(Icons.Rounded.KeyboardArrowUp, null) }
                    IconButton({ vm.move(i, i + 1) }, enabled = i < vm.queue.lastIndex) { Icon(Icons.Rounded.KeyboardArrowDown, null) }
                    IconButton({ vm.removeFromQueue(i) }) { Icon(Icons.Rounded.Close, null) }
                }
            }
        }
    }
}

// ---------------- Players ----------------

@Composable
fun MiniPlayer(vm: PlayerVM, pos: Long, onClick: () -> Unit) {
    val s = vm.current ?: return
    Column(
        Modifier.padding(horizontal = 8.dp, vertical = 4.dp).clip(RoundedCornerShape(18.dp))
            .background(CardBg).clickable(onClick = onClick)
    ) {
        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Cover(44.dp, 10.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(s.title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold)
                Text(s.artist, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 12.sp, color = Color.White.copy(.6f))
            }
            IconButton({ vm.previous() }) { Icon(Icons.Rounded.SkipPrevious, null) }
            IconButton({ vm.toggle() }) { Icon(if (vm.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null) }
            IconButton({ vm.next() }) { Icon(Icons.Rounded.SkipNext, null) }
        }
        val d = vm.duration
        LinearProgressIndicator(
            progress = { if (d > 0) (pos.toFloat() / d).coerceIn(0f, 1f) else 0f },
            modifier = Modifier.fillMaxWidth().height(2.dp)
        )
    }
}

@Composable
fun NowPlaying(vm: PlayerVM, pos: Long, onClose: () -> Unit) {
    BackHandler(onBack = onClose)
    val s = vm.current
    if (s == null) { LaunchedEffect(Unit) { onClose() }; return }
    var drag by remember { mutableStateOf<Float?>(null) }
    val dur = vm.duration

    Column(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF2A1B5E), Bg)))
            .statusBarsPadding().navigationBarsPadding().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(Modifier.fillMaxWidth()) { IconButton(onClose) { Icon(Icons.Rounded.KeyboardArrowDown, null, Modifier.size(32.dp)) } }
        Spacer(Modifier.weight(1f))
        Cover(280.dp, 28.dp)
        Spacer(Modifier.height(28.dp))
        Text(s.title, fontSize = 24.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 2)
        Text(s.artist, color = Color.White.copy(.65f), fontSize = 16.sp)
        Spacer(Modifier.height(24.dp))
        Slider(
            value = drag ?: pos.toFloat().coerceAtMost(dur.toFloat().coerceAtLeast(1f)),
            onValueChange = { drag = it },
            onValueChangeFinished = { drag?.let { vm.seek(it.toLong()) }; drag = null },
            valueRange = 0f..dur.toFloat().coerceAtLeast(1f)
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(fmt(drag?.toLong() ?: pos), fontSize = 12.sp, color = Color.White.copy(.6f))
            Text(fmt(dur), fontSize = 12.sp, color = Color.White.copy(.6f))
        }
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            IconButton({ vm.previous() }, Modifier.size(56.dp)) { Icon(Icons.Rounded.SkipPrevious, null, Modifier.size(36.dp)) }
            Box(
                Modifier.size(72.dp).clip(CircleShape).background(Brush.linearGradient(listOf(Purple, Pink)))
                    .clickable { vm.toggle() },
                contentAlignment = Alignment.Center
            ) { Icon(if (vm.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, Modifier.size(40.dp), tint = Color.White) }
            IconButton({ vm.next() }, Modifier.size(56.dp)) { Icon(Icons.Rounded.SkipNext, null, Modifier.size(36.dp)) }
        }
        Spacer(Modifier.weight(1f))
    }
}
