package com.arbdevai.jejak.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Satu pesan WhatsApp yang tertangkap dari notifikasi.
 * Arsip tidak pernah ikut terhapus mengikuti WhatsApp; penghapusan oleh
 * pengirim hanya mengisi [deletedAt].
 */
@Entity(
    tableName = "archived_messages",
    indices = [Index(value = ["dedupeKey"], unique = true), Index(value = ["messageTime"])]
)
data class ArchivedMessage(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dedupeKey: String,
    val packageName: String,
    val chatTitle: String,
    val sender: String,
    val body: String,
    /** text, photo, video, voice, sticker, gif, document, location, contact, other */
    val mediaKind: String,
    val isGroup: Boolean,
    val messageTime: Long,
    val capturedAt: Long,
    val deletedAt: Long? = null,
    val notificationKey: String = ""
)

/** Log debug di dalam aplikasi. Tidak pernah berisi isi pesan. */
@Entity(tableName = "debug_logs", indices = [Index(value = ["time"])])
data class DebugLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val time: Long,
    val tag: String,
    val detail: String
)

/**
 * Satu file story yang disalin dari folder .Statuses.
 * [state]: active (masih ada di sumber), deleted (hilang < 24 jam),
 * expired (hilang >= 24 jam).
 */
@Entity(
    tableName = "story_items",
    indices = [Index(value = ["sourceName"], unique = true), Index(value = ["firstSeenAt"])]
)
data class StoryItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sourceName: String,
    val sha256: String,
    val sizeBytes: Long,
    val mimeType: String,
    val localPath: String,
    val fileTime: Long,
    val firstSeenAt: Long,
    val goneAt: Long? = null,
    val state: String = STATE_ACTIVE
) {
    companion object {
        const val STATE_ACTIVE = "active"
        const val STATE_DELETED = "deleted"
        const val STATE_EXPIRED = "expired"
    }
}
