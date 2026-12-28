package com.arbdevai.jejak.listener

import android.app.Notification
import android.os.Bundle
import androidx.core.app.NotificationCompat

/** Hasil parse satu notifikasi WhatsApp, bebas dari tipe Android untuk diuji. */
data class ParsedMessage(
    val sender: String,
    val body: String,
    val time: Long,
    val mediaKind: String
)

data class ParsedNotification(
    val chatTitle: String,
    val isGroup: Boolean,
    val messages: List<ParsedMessage>,
    val deletionSender: String?,
    val extrasKeys: List<String>,
    val source: String
)

object NotificationParser {

    private val deletionPatterns = listOf(
        "pesan ini dihapus",
        "pesan ini telah dihapus",
        "this message was deleted",
        "anda menghapus pesan ini",
        "you deleted this message"
    )

    fun isDeletionText(text: String): Boolean {
        val lower = text.lowercase().trim()
        return deletionPatterns.any { lower.contains(it) }
    }

    fun mediaKindOf(body: String): String {
        val lower = body.lowercase()
        return when {
            lower.contains("sekali lihat") || lower.contains("view once") -> "viewonce"
            lower.startsWith("\uD83D\uDCF7") || lower.contains("foto") || lower.contains("photo") -> "photo"
            lower.startsWith("\uD83C\uDFA5") || lower.contains("video") -> "video"
            lower.contains("pesan suara") || lower.contains("voice message") ||
                lower.contains("audio") -> "voice"
            lower.contains("stiker") || lower.contains("sticker") -> "sticker"
            lower.contains("gif") -> "gif"
            lower.contains("dokumen") || lower.contains("document") -> "document"
            lower.contains("lokasi") || lower.contains("location") -> "location"
            lower.contains("kontak") || lower.contains("contact") -> "contact"
            else -> "text"
        }
    }

    /**
     * Parse notifikasi WA. Jalur utama MessagingStyle (android.messages +
     * historic); cadangan judul/teks/bigText/inbox bila style tidak ada.
     * Pesan placeholder penghapusan tidak diarsipkan sebagai pesan baru,
     * melainkan dilaporkan lewat [ParsedNotification.deletionSender].
     */
    fun parse(notification: Notification, postTime: Long): ParsedNotification {
        val extras: Bundle = notification.extras ?: Bundle()
        val keys = extras.keySet().sorted()
        val conversationTitle = extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)
            ?.toString()?.trim().orEmpty()
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val chatTitle = conversationTitle.ifBlank { title }

        val style = runCatching {
            NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(notification)
        }.getOrNull()

        val raw = mutableListOf<ParsedMessage>()
        var source = "fallback"
        var deletionSender: String? = null

        if (style != null) {
            source = "messagingStyle"
            val selfName = style.user?.name?.toString()?.trim().orEmpty()
            val all = style.historicMessages + style.messages
            for (msg in all) {
                val body = msg.text?.toString()?.trim().orEmpty()
                if (body.isBlank()) continue
                val sender = msg.person?.name?.toString()?.trim()
                    .orEmpty().ifBlank { chatTitle }
                if (selfName.isNotBlank() && sender == selfName) continue
                if (isDeletionText(body)) {
                    deletionSender = sender
                    continue
                }
                val time = if (msg.timestamp > 0) msg.timestamp else postTime
                raw += ParsedMessage(sender, body, time, mediaKindOf(body))
            }
        }

        if (raw.isEmpty() && deletionSender == null) {
            val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
                ?.toString()?.trim().orEmpty()
            val text = extras.getCharSequence(Notification.EXTRA_TEXT)
                ?.toString()?.trim().orEmpty()
            val lines = extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)
                ?.map { it.toString().trim() }?.filter { it.isNotBlank() }.orEmpty()
            val candidates = when {
                lines.isNotEmpty() -> lines
                bigText.isNotBlank() -> listOf(bigText)
                text.isNotBlank() -> listOf(text)
                else -> emptyList()
            }
            for (line in candidates) {
                // Format grup cadangan: "Pengirim: isi pesan"
                val sender: String
                val body: String
                val colon = line.indexOf(": ")
                if (conversationTitle.isNotBlank() && colon in 1..40) {
                    sender = line.substring(0, colon).trim()
                    body = line.substring(colon + 2).trim()
                } else {
                    sender = chatTitle
                    body = line
                }
                if (body.isBlank()) continue
                if (isDeletionText(body)) {
                    deletionSender = sender
                    continue
                }
                raw += ParsedMessage(sender, body, postTime, mediaKindOf(body))
            }
        }

        val isGroup = conversationTitle.isNotBlank() &&
            raw.any { it.sender != chatTitle }
        return ParsedNotification(
            chatTitle = chatTitle,
            isGroup = isGroup,
            messages = raw.distinctBy { "${it.sender}|${it.time / 1000}|${it.body}" },
            deletionSender = deletionSender,
            extrasKeys = keys,
            source = source
        )
    }
}
