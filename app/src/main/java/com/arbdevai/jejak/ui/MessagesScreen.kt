package com.arbdevai.jejak.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.arbdevai.jejak.data.ArchivedMessage
import java.util.Calendar

private val FILTERS = listOf("Semua", "Chat", "Grup", "Foto", "Suara")

@Composable
fun MessagesScreen(vm: JejakViewModel, listenerActive: Boolean) {
    val messages by vm.messages.collectAsStateWithLifecycle()
    val stories by vm.stories.collectAsStateWithLifecycle()
    val query by vm.query.collectAsStateWithLifecycle()
    var filter by remember { mutableStateOf("Semua") }
    var toDelete by remember { mutableStateOf<ArchivedMessage?>(null) }

    val startOfDay = remember {
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
    val deletedToday = messages.count { (it.deletedAt ?: 0) >= startOfDay }
    val visible = messages.filter { msg ->
        when (filter) {
            "Chat" -> !msg.isGroup
            "Grup" -> msg.isGroup
            "Foto" -> msg.mediaKind == "photo" || msg.mediaKind == "video"
            "Suara" -> msg.mediaKind == "voice"
            else -> true
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        BannerHeader(
            active = listenerActive,
            activeLabel = if (listenerActive) "Aktif" else "Belum aktif"
        )
        Spacer(Modifier.height(12.dp))
        StatRow(
            listOf(
                Stat(deletedToday.toString(), "dihapus hari ini"),
                Stat(stories.size.toString(), "story tersimpan"),
                Stat(messages.size.toString(), "total arsip")
            )
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = query,
            onValueChange = { vm.query.value = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Cari nama atau isi pesan") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            singleLine = true
        )
        Spacer(Modifier.height(10.dp))
        FilterChips(FILTERS, filter) { filter = it }
        Spacer(Modifier.height(6.dp))

        if (visible.isEmpty()) {
            EmptyState(
                title = when {
                    query.isNotBlank() || filter != "Semua" -> "Tidak ditemukan"
                    else -> "Belum ada pesan tersimpan"
                },
                body = when {
                    query.isNotBlank() || filter != "Semua" ->
                        "Tidak ada arsip yang cocok. Coba kata atau filter lain."
                    !listenerActive ->
                        "Aktifkan akses notifikasi di tab Izin. Sesudah itu, pesan WhatsApp yang masuk tersimpan di sini."
                    else ->
                        "Pesan WhatsApp yang masuk akan tersimpan di sini. Chat yang di-mute dan pesan saat WhatsApp terbuka bisa tidak tersimpan."
                }
            )
        } else {
            val grouped = visible.groupBy { msg ->
                when {
                    msg.messageTime >= startOfDay -> "HARI INI"
                    msg.messageTime >= startOfDay - 24L * 60 * 60 * 1000 -> "KEMARIN"
                    else -> "LEBIH LAMA"
                }
            }
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                for ((section, rows) in grouped) {
                    item(key = "sec-$section") {
                        Text(
                            section,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = JejakColors.Muted,
                            modifier = Modifier.padding(start = 4.dp, top = 14.dp, bottom = 7.dp)
                        )
                    }
                    item(key = "card-$section") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    JejakColors.Surface,
                                    RoundedCornerShape(22.dp)
                                )
                                .padding(horizontal = 14.dp)
                        ) {
                            rows.forEachIndexed { index, msg ->
                                MessageRow(msg, onLongPress = { toDelete = msg })
                                if (index < rows.lastIndex) {
                                    HorizontalDivider(color = JejakColors.Border)
                                }
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(16.dp)) }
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
            .padding(vertical = 10.dp),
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
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    formatTime(msg.messageTime),
                    style = MaterialTheme.typography.labelSmall,
                    color = JejakColors.Muted
                )
            }
            Text(
                msg.body,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            val label = mediaLabel(msg.mediaKind)
            Row(
                modifier = Modifier.padding(top = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (msg.deletedAt != null) {
                    Text(
                        "Dihapus ${formatTime(msg.deletedAt)}",
                        modifier = Modifier
                            .background(
                                JejakColors.Danger.copy(alpha = 0.16f),
                                RoundedCornerShape(50)
                            )
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFFF6961),
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    buildString {
                        append(if (msg.isGroup) "Grup" else "Chat")
                        if (msg.isGroup) append(" · ${msg.sender}")
                        if (label.isNotBlank()) append(" · $label")
                        if (msg.deletedAt == null) {
                            append(" · tersimpan ${formatTime(msg.capturedAt)}")
                        }
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = JejakColors.Muted
                )
            }
        }
    }
}
