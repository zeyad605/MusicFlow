package com.zeyad.musicflow

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource

@Composable
fun QueueScreen(vm: PlayerVM) {
    Column(Modifier.fillMaxSize()) {
        ScreenTitle(stringResource(R.string.title_queue))
        QueueList(vm, Modifier.fillMaxSize())
    }
}

/**
 * ترتيب التشغيل الحالي: تحريك الأغاني أو شيلها من الدور من غير ما تتأثر القائمة الأصلية.
 * بيتعرض في تاب "التشغيل" وكمان جوه شاشة المشغّل جنب أزرار التالي والسابق.
 */
@Composable
fun QueueList(vm: PlayerVM, modifier: Modifier = Modifier) {
    if (vm.queue.isEmpty()) {
        EmptyMessage(stringResource(R.string.nothing_playing), modifier)
        return
    }
    LazyColumn(modifier) {
        itemsIndexed(vm.queue) { index, song ->
            SongRow(
                song = song,
                isActive = index == vm.currentIndex,
                onClick = { vm.skipToIndex(index) },
            ) {
                IconButton(onClick = { vm.moveInQueue(index, index - 1) }, enabled = index > 0) {
                    Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = null)
                }
                IconButton(
                    onClick = { vm.moveInQueue(index, index + 1) },
                    enabled = index < vm.queue.lastIndex,
                ) {
                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null)
                }
                IconButton(onClick = { vm.removeFromQueue(index) }) {
                    Icon(Icons.Rounded.Close, contentDescription = null)
                }
            }
        }
    }
}
