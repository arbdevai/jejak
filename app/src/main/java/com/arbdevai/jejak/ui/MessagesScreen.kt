package com.arbdevai.jejak.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.arbdevai.jejak.data.ArchivedMessage

@Composable
fun MessagesScreen(vm: JejakViewModel, listenerActive: Boolean) {
    val messages by vm.messages.collectAsStateWithLifecycle()
    val query by vm.query.collectAsStateWithLifecycle()
    var toDelete by remember { mutableStateOf<ArchivedMessage?>(null) }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        ScreenHeader("Jejak", "Pesan WhatsApp yang tertangkap sebelum dihapus")
        Spacer(Modifier.height(12.dp))
        Row {
            StatusChip(
                if (listenerActive) "Notifikasi aktif" else "Notifikasi belum aktif",
                listenerActive
            )
        }
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = query,
            onValueChange = { vm.query.value = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Cari nama atau isi pesan") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            singleLine = true
        )
        Spacer(Modifier.height(8.dp))
        if (messages.isEmpty()) {
            EmptyState(
                title = if (query.isBlank()) "Belum ada pesan tertangkap" else "Tidak ditemukan",
                body = when {
                    query.isNotBlank() -> "Tidak ada arsip yang cocok dengan pencarian."
                    !listenerActive ->
                        "Aktifkan akses notifikasi di tab Izin, lalu pesan WhatsApp yang masuk akan diarsipkan di sini."
                    else ->
                        "Pesan WhatsApp yang masuk akan muncul di sini. Chat yang di-mute dan pesan saat WhatsApp terbuka bisa tidak tertangkap."
                }
            )
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(messages, key = { it.id }) { msg ->
                    MessageRow(msg, onLongPress = { toDelete = msg })
                    HorizontalDivider(color = JejakColors.Border)
                }
            }
        }
    }

    toDelete?.let { msg ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text("Hapus dari arsip?") },
            text = { Text("Pesan dari ${msg.sender} ini dihapus permanen dari Jejak.") },
            confirmButton = {
                TextButton(onClick = { vm.deleteMessage(msg.id); toDelete = null }) {
                    Text("Hapus", color = JejakColors.Danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { toDelete = null }) { Text("Batal") }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MessageRow(msg: ArchivedMessage, onLongPress: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = {}, onLongClick = onLongPress)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.Top
    ) {
        AvatarInitial(msg.chatTitle.ifBlank { msg.sender })
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    msg.chatTitle.ifBlank { msg.sender },
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    formatTime(msg.messageTime),
                    style = MaterialTheme.typography.labelSmall,
                    color = JejakColors.Muted
                )
            }
            Text(msg.body, style = MaterialTheme.typography.bodyMedium)
            val label = mediaLabel(msg.mediaKind)
            val meta = buildString {
                if (msg.deletedAt != null) append("Dihapus ${formatTime(msg.deletedAt)}")
                else append("Tertangkap ${formatTime(msg.capturedAt)}")
                if (msg.isGroup) append(" · ${msg.sender}")
                if (label.isNotBlank()) append(" · $label")
            }
            Text(
                meta,
                style = MaterialTheme.typography.labelMedium,
                color = if (msg.deletedAt != null) JejakColors.Accent else JejakColors.Muted,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
