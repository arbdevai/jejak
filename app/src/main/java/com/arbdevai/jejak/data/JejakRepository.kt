package com.arbdevai.jejak.data

import android.content.Context
import kotlinx.coroutines.flow.Flow
import java.security.MessageDigest

class JejakRepository(context: Context) {
    private val db = JejakDatabase.get(context)
    val settings = SettingsStore(context)

    fun messages(query: String): Flow<List<ArchivedMessage>> =
        if (query.isBlank()) db.messageDao().observeAll()
        else db.messageDao().observeSearch(query.trim())

    fun messageCount(): Flow<Int> = db.messageDao().observeCount()
    fun deletedMessageCount(): Flow<Int> = db.messageDao().observeDeletedCount()
    fun stories(): Flow<List<StoryItem>> = db.storyDao().observeAll()
    fun deletedStoryCount(): Flow<Int> = db.storyDao().observeDeletedCount()
    fun debugLogs(): Flow<List<DebugLog>> = db.debugLogDao().observeAll()

    suspend fun archiveMessage(message: ArchivedMessage): Boolean =
        db.messageDao().insert(message) > 0

    suspend fun markLatestDeleted(chatTitle: String, sender: String, at: Long): Int =
        db.messageDao().markLatestDeleted(chatTitle, sender, at)

    suspend fun deleteMessage(id: Long) {
        db.messageDao().deleteById(id)
    }

    suspend fun deleteStory(item: StoryItem) {
        db.storyDao().deleteById(item.id)
        runCatching { java.io.File(item.localPath).delete() }
    }

    /** Log debug tanpa isi pesan: hanya nama field, hitungan, dan pola. */
    suspend fun log(tag: String, detail: String) {
        runCatching {
            db.debugLogDao().insert(
                DebugLog(time = System.currentTimeMillis(), tag = tag, detail = detail.take(500))
            )
            db.debugLogDao().trim()
        }
    }

    suspend fun clearLogs() {
        db.debugLogDao().clear()
    }

    companion object {
        fun dedupeKey(chat: String, sender: String, time: Long, body: String): String {
            val raw = "$chat|$sender|${time / 1000}|$body"
            val digest = MessageDigest.getInstance("SHA-256")
                .digest(raw.toByteArray(Charsets.UTF_8))
            return digest.joinToString("") { "%02x".format(it) }
        }
    }
}
