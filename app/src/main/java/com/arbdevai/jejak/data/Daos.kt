package com.arbdevai.jejak.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MessageDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(message: ArchivedMessage): Long

    @Query("SELECT * FROM archived_messages ORDER BY messageTime DESC LIMIT 1000")
    fun observeAll(): Flow<List<ArchivedMessage>>

    @Query(
        "SELECT * FROM archived_messages WHERE chatTitle LIKE '%' || :q || '%' " +
            "OR sender LIKE '%' || :q || '%' OR body LIKE '%' || :q || '%' " +
            "ORDER BY messageTime DESC LIMIT 1000"
    )
    fun observeSearch(q: String): Flow<List<ArchivedMessage>>

    @Query("SELECT COUNT(*) FROM archived_messages")
    fun observeCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM archived_messages WHERE deletedAt IS NOT NULL")
    fun observeDeletedCount(): Flow<Int>

    /**
     * Tandai pesan terakhir yang belum terhapus di chat ini (dan pengirim ini
     * bila diketahui) sebagai dihapus pengirim. Mengembalikan baris terdampak.
     */
    @Query(
        "UPDATE archived_messages SET deletedAt = :deletedAt WHERE id = (" +
            "SELECT id FROM archived_messages WHERE chatTitle = :chatTitle " +
            "AND (:sender = '' OR sender = :sender) AND deletedAt IS NULL " +
            "AND messageTime <= :deletedAt ORDER BY messageTime DESC LIMIT 1)"
    )
    suspend fun markLatestDeleted(chatTitle: String, sender: String, deletedAt: Long): Int

    @Query("DELETE FROM archived_messages WHERE id = :id")
    suspend fun deleteById(id: Long): Int
}

@Dao
interface DebugLogDao {
    @Insert
    suspend fun insert(log: DebugLog): Long

    @Query("SELECT * FROM debug_logs ORDER BY time DESC LIMIT 300")
    fun observeAll(): Flow<List<DebugLog>>

    @Query("DELETE FROM debug_logs")
    suspend fun clear(): Int

    @Query(
        "DELETE FROM debug_logs WHERE id NOT IN " +
            "(SELECT id FROM debug_logs ORDER BY time DESC LIMIT 1000)"
    )
    suspend fun trim(): Int
}

@Dao
interface StoryDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(item: StoryItem): Long

    @Query("SELECT * FROM story_items ORDER BY firstSeenAt DESC LIMIT 1000")
    fun observeAll(): Flow<List<StoryItem>>

    @Query("SELECT * FROM story_items WHERE state = 'active'")
    suspend fun activeItems(): List<StoryItem>

    @Query("SELECT sourceName FROM story_items")
    suspend fun allSourceNames(): List<String>

    @Query("UPDATE story_items SET state = :state, goneAt = :goneAt WHERE id = :id")
    suspend fun markGone(id: Long, state: String, goneAt: Long): Int

    @Query("DELETE FROM story_items WHERE id = :id")
    suspend fun deleteById(id: Long): Int

    @Query("SELECT COUNT(*) FROM story_items WHERE state = 'deleted'")
    fun observeDeletedCount(): Flow<Int>
}
