package com.arbdevai.jejak.ui

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.arbdevai.jejak.data.StoryItem
import com.arbdevai.jejak.story.StoryScanScheduler
import com.arbdevai.jejak.story.StoryScanner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun StoryScreen(vm: JejakViewModel, refreshTick: Int) {
    val context = LocalContext.current
    val stories by vm.stories.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var localTick by remember { mutableIntStateOf(0) }
    var scanning by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<StoryItem?>(null) }
    val tick = refreshTick + localTick

    val folderUri = remember(tick) { vm.repo.settings.storyFolderUri }
    val lastResult = remember(tick) { vm.repo.settings.lastStoryScanResult }
    val lastScanAt = remember(tick) { vm.repo.settings.lastStoryScanAt }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            vm.repo.settings.storyFolderUri = uri
            StoryScanScheduler.schedulePeriodic(context)
            scope.launch {
                scanning = true
                StoryScanner.scan(context)
                scanning = false
                localTick++
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        ScreenHeader("Story", "Foto dan video story yang sudah tersimpan di HP ini.")
        Spacer(Modifier.height(12.dp))
        StatRow(
            listOf(
                Stat(stories.count { it.state == StoryItem.STATE_DELETED }.toString(), "dihapus pengirim"),
                Stat(stories.count { it.state == StoryItem.STATE_ACTIVE }.toString(), "masih tayang"),
                Stat(stories.size.toString(), "total arsip")
            )
        )
        Spacer(Modifier.height(12.dp))
        var storyFilter by remember { mutableStateOf("Semua") }
        FilterChips(listOf("Semua", "Dihapus", "Kedaluwarsa"), storyFilter) { storyFilter = it }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatusChip(
                if (folderUri != null) "Folder story aktif" else "Folder belum dipilih",
                folderUri != null
            )
            if (lastScanAt > 0) {
                StatusChip("Pindai ${formatTime(lastScanAt)}", true)
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { picker.launch(null) }) {
                Icon(Icons.Filled.FolderOpen, contentDescription = null)
                Text(if (folderUri == null) " Pilih folder story" else " Ganti folder")
            }
            OutlinedButton(
                enabled = folderUri != null && !scanning,
                onClick = {
                    scope.launch {
                        scanning = true
                        StoryScanner.scan(context)
                        scanning = false
                        localTick++
                    }
                }
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null)
                Text(if (scanning) " Memindai..." else " Pindai sekarang")
            }
        }
        if (folderUri == null) {
            Text(
                "Di pemilih folder, buka Android > media > com.whatsapp > " +
                    "WhatsApp > Media, lalu pilih folder .Statuses. Bila folder " +
                    "itu tidak terlihat, pilih folder Media saja, Jejak turun sendiri.",
                style = MaterialTheme.typography.bodySmall,
                color = JejakColors.Muted,
                modifier = Modifier.padding(top = 10.dp)
            )
        }
        Text(
            "Nama pengirim tidak ikut tersimpan di file story.",
            style = MaterialTheme.typography.bodySmall,
            color = JejakColors.Muted,
            modifier = Modifier.padding(top = 10.dp)
        )
        if (lastResult.isNotBlank()) {
            Text(
                lastResult,
                style = MaterialTheme.typography.bodySmall,
                color = JejakColors.Muted,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
        Spacer(Modifier.height(12.dp))

        if (stories.isEmpty()) {
            EmptyState(
                title = if (folderUri == null) "Izin folder story belum diberikan"
                else "Belum ada story tersimpan",
                body = if (folderUri == null)
                    "Berikan izin folder .Statuses supaya foto dan video story disalin ke arsip sebelum hilang."
                else
                    "Story yang sudah ter-download ke HP akan tersimpan pada pindai berikutnya. " +
                        "Nama pengirim tidak ada di file story, jadi arsip urut waktu."
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(stories.filter { item -> when (storyFilter) { "Dihapus" -> item.state == StoryItem.STATE_DELETED; "Kedaluwarsa" -> item.state == StoryItem.STATE_EXPIRED; else -> true } }, key = { it.id }) { item ->
                    StoryTile(item) { selected = item }
                }
            }
        }
    }

    selected?.let { item ->
        StoryViewerDialog(
            item = item,
            onDismiss = { selected = null },
            onDelete = {
                vm.deleteStory(item)
                selected = null
            }
        )
    }
}

@Composable
private fun StoryTile(item: StoryItem, onClick: () -> Unit) {
    val thumb by produceState<Bitmap?>(initialValue = null, item.localPath) {
        value = withContext(Dispatchers.IO) { loadThumbnail(item) }
    }
    Box(
        modifier = Modifier
            .aspectRatio(0.72f)
            .clip(RoundedCornerShape(16.dp))
            .background(JejakColors.Surface)
            .clickable { onClick() }
    ) {
        thumb?.let {
            Image(
                bitmap = it.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        if (StoryScanner.isVideo(item)) {
            Icon(
                Icons.Filled.PlayArrow,
                contentDescription = "Video",
                tint = JejakColors.Text,
                modifier = Modifier.align(Alignment.Center)
            )
        }
        when (item.state) {
            StoryItem.STATE_DELETED -> Stamp("DIHAPUS", Modifier.align(Alignment.TopEnd))
            StoryItem.STATE_EXPIRED -> Stamp("KEDALUWARSA", Modifier.align(Alignment.TopEnd))
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .background(JejakColors.Bg.copy(alpha = 0.72f))
                .padding(10.dp)
        ) {
            Text(
                "Story ${formatTime(item.firstSeenAt)}",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                when (item.state) {
                    StoryItem.STATE_DELETED -> "Dihapus pengirim ${formatTime(item.goneAt ?: 0)}"
                    StoryItem.STATE_EXPIRED -> "Kedaluwarsa"
                    else -> "Masih tayang"
                },
                style = MaterialTheme.typography.labelSmall,
                color = JejakColors.Muted
            )
        }
    }
}

@Composable
private fun Stamp(text: String, modifier: Modifier) {
    Text(
        text,
        modifier = modifier
            .padding(8.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(JejakColors.Danger)
            .padding(horizontal = 7.dp, vertical = 3.dp),
        style = MaterialTheme.typography.labelSmall,
        color = androidx.compose.ui.graphics.Color.White,
        fontWeight = FontWeight.ExtraBold
    )
}

private fun loadThumbnail(item: StoryItem): Bitmap? = runCatching {
    if (StoryScanner.isVideo(item)) {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(item.localPath)
            retriever.getFrameAtTime(0, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
        } finally {
            retriever.release()
        }
    } else {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(item.localPath, bounds)
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= 360) sample *= 2
        BitmapFactory.decodeFile(
            item.localPath,
            BitmapFactory.Options().apply { inSampleSize = sample }
        )
    }
}.getOrNull()

@Composable
private fun StoryViewerDialog(item: StoryItem, onDismiss: () -> Unit, onDelete: () -> Unit) {
    val context = LocalContext.current
    var confirmDelete by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Story ${formatTime(item.firstSeenAt)}") },
        text = {
            Column {
                StoryMediaView(item)
                Spacer(Modifier.height(10.dp))
                Text(
                    when (item.state) {
                        StoryItem.STATE_DELETED ->
                            "Dihapus pengirim ${formatTime(item.goneAt ?: 0)}. Salinan ini tetap tersimpan."
                        StoryItem.STATE_EXPIRED -> "Sudah kedaluwarsa di WhatsApp."
                        else -> "Masih tayang di WhatsApp."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = JejakColors.Muted
                )
            }
        },
        confirmButton = {
            Row {
                TextButton(onClick = { saveStoryToGallery(context, item) }) { Text("Simpan") }
                TextButton(onClick = { shareStory(context, item) }) { Text("Bagikan") }
                TextButton(onClick = onDismiss) { Text("Tutup") }
            }
        },
        dismissButton = {
            TextButton(onClick = { confirmDelete = true }) {
                Text("Hapus arsip", color = JejakColors.Danger)
            }
        }
    )
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Hapus salinan story?") },
            text = { Text("File salinan di Jejak dihapus permanen.") },
            confirmButton = {
                TextButton(onClick = onDelete) { Text("Hapus", color = JejakColors.Danger) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun StoryMediaView(item: StoryItem) {
    if (StoryScanner.isVideo(item)) {
        androidx.compose.ui.viewinterop.AndroidView(
            factory = { ctx ->
                android.widget.VideoView(ctx).apply {
                    setVideoPath(item.localPath)
                    setMediaController(android.widget.MediaController(ctx).also {
                        it.setAnchorView(this)
                    })
                    setOnPreparedListener { it.isLooping = true; start() }
                }
            },
            modifier = Modifier.fillMaxWidth().aspectRatio(0.72f)
        )
    } else {
        val bitmap by produceState<Bitmap?>(initialValue = null, item.localPath) {
            value = withContext(Dispatchers.IO) {
                runCatching { BitmapFactory.decodeFile(item.localPath) }.getOrNull()
            }
        }
        bitmap?.let {
            Image(
                bitmap = it.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxWidth().aspectRatio(0.72f)
            )
        } ?: Text("File tidak bisa dibaca.", color = JejakColors.Muted)
    }
}

private fun shareStory(context: android.content.Context, item: StoryItem) {
    runCatching {
        val uri = androidx.core.content.FileProvider.getUriForFile(
            context, "${context.packageName}.provider", File(item.localPath)
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = item.mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Bagikan story"))
    }
}

private fun saveStoryToGallery(context: android.content.Context, item: StoryItem) {
    val isVideo = StoryScanner.isVideo(item)
    val collection = if (isVideo) {
        android.provider.MediaStore.Video.Media.EXTERNAL_CONTENT_URI
    } else {
        android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI
    }
    runCatching {
        val values = android.content.ContentValues().apply {
            put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME, "jejak-${item.sourceName}")
            put(android.provider.MediaStore.MediaColumns.MIME_TYPE, item.mimeType)
            if (android.os.Build.VERSION.SDK_INT >= 29) {
                put(
                    android.provider.MediaStore.MediaColumns.RELATIVE_PATH,
                    if (isVideo) "Movies/Jejak" else "Pictures/Jejak"
                )
            }
        }
        val uri = context.contentResolver.insert(collection, values) ?: return
        context.contentResolver.openOutputStream(uri)?.use { output ->
            File(item.localPath).inputStream().use { it.copyTo(output) }
        }
        android.widget.Toast.makeText(context, "Tersimpan ke galeri", android.widget.Toast.LENGTH_SHORT)
            .show()
    }.onFailure {
        android.widget.Toast.makeText(context, "Gagal menyimpan", android.widget.Toast.LENGTH_SHORT)
            .show()
    }
}
