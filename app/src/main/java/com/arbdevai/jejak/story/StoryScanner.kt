package com.arbdevai.jejak.story

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.arbdevai.jejak.data.JejakDatabase
import com.arbdevai.jejak.data.JejakRepository
import com.arbdevai.jejak.data.SettingsStore
import com.arbdevai.jejak.data.StoryItem
import java.io.File
import java.security.MessageDigest

data class ScanResult(
    val ok: Boolean,
    val message: String,
    val copied: Int = 0,
    val markedDeleted: Int = 0,
    val markedExpired: Int = 0,
    val present: Int = 0
)

/**
 * Menyalin file story baru dari folder .Statuses (izin SAF dari user)
 * ke arsip aplikasi, dan menandai file yang hilang dari sumber:
 * hilang sebelum 24 jam sejak pertama terlihat = dihapus pengirim,
 * sesudahnya = kedaluwarsa.
 */
object StoryScanner {

    private val mediaExtensions = setOf("jpg", "jpeg", "png", "webp", "mp4", "mov", "3gp")
    private const val DAY_MS = 24L * 60 * 60 * 1000

    suspend fun scan(context: Context): ScanResult {
        val app = context.applicationContext
        val settings = SettingsStore(app)
        val repo = JejakRepository(app)
        val treeUri = settings.storyFolderUri
            ?: return finish(settings, repo, ScanResult(false, "Folder story belum dipilih"))
        val root = try { DocumentFile.fromTreeUri(app, treeUri) } catch (_: Exception) { null }
        if (root == null || !root.exists() || !root.canRead()) {
            return finish(
                settings, repo,
                ScanResult(false, "Folder story tidak bisa dibaca, izin mungkin dicabut")
            )
        }
        val statuses = resolveStatusesFolder(root)
            ?: return finish(
                settings, repo,
                ScanResult(
                    false,
                    "Folder .Statuses tidak ditemukan di pilihan ini. " +
                        "Pilih folder .Statuses, atau folder Media di atasnya."
                )
            )

        val files = try {
            statuses.listFiles().toList()
        } catch (_: Exception) {
            return finish(settings, repo, ScanResult(false, "Gagal membaca daftar file story"))
        }.filter { file ->
            file.isFile && file.length() > 0 &&
                file.name?.substringAfterLast('.', "")?.lowercase() in mediaExtensions
        }

        val db = JejakDatabase.get(app)
        val dao = db.storyDao()
        val known = dao.allSourceNames().toSet()
        val archiveDir = File(app.filesDir, "stories").apply { mkdirs() }
        var copied = 0
        val now = System.currentTimeMillis()

        for (file in files) {
            val name = file.name ?: continue
            if (name in known) continue
            val dest = File(archiveDir, name)
            val hash = runCatching {
                app.contentResolver.openInputStream(file.uri)?.use { input ->
                    val digest = MessageDigest.getInstance("SHA-256")
                    dest.outputStream().use { output ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            digest.update(buffer, 0, read)
                            output.write(buffer, 0, read)
                        }
                    }
                    digest.digest().joinToString("") { "%02x".format(it) }
                }
            }.getOrNull()
            if (hash == null || !dest.exists() || dest.length() == 0L) {
                runCatching { dest.delete() }
                repo.log("story", "gagal menyalin $name")
                continue
            }
            val inserted = dao.insert(
                StoryItem(
                    sourceName = name,
                    sha256 = hash,
                    sizeBytes = dest.length(),
                    mimeType = mimeOf(name),
                    localPath = dest.absolutePath,
                    fileTime = file.lastModified(),
                    firstSeenAt = now
                )
            )
            if (inserted > 0) copied++
        }

        val presentNames = files.mapNotNull { it.name }.toSet()
        var markedDeleted = 0
        var markedExpired = 0
        for (item in dao.activeItems()) {
            if (item.sourceName in presentNames) continue
            val age = now - item.firstSeenAt
            if (age < DAY_MS) {
                dao.markGone(item.id, StoryItem.STATE_DELETED, now)
                markedDeleted++
            } else {
                dao.markGone(item.id, StoryItem.STATE_EXPIRED, now)
                markedExpired++
            }
        }

        return finish(
            settings, repo,
            ScanResult(
                ok = true,
                message = "Pindai selesai: ${files.size} file di sumber, " +
                    "$copied baru disalin, $markedDeleted ditandai dihapus, " +
                    "$markedExpired kedaluwarsa",
                copied = copied,
                markedDeleted = markedDeleted,
                markedExpired = markedExpired,
                present = files.size
            )
        )
    }

    private suspend fun finish(
        settings: SettingsStore,
        repo: JejakRepository,
        result: ScanResult
    ): ScanResult {
        settings.lastStoryScanAt = System.currentTimeMillis()
        settings.lastStoryScanResult = result.message
        repo.log("story", result.message)
        return result
    }

    /**
     * User bisa memilih .Statuses langsung, folder Media, atau folder
     * WhatsApp di atasnya. Cari turun maksimal dua tingkat.
     */
    private fun resolveStatusesFolder(root: DocumentFile): DocumentFile? {
        if (root.name == ".Statuses") return root
        val direct = try { root.findFile(".Statuses") } catch (_: Exception) { null }
        if (direct != null && direct.isDirectory) return direct
        val media = try { root.findFile("Media") } catch (_: Exception) { null }
        if (media != null && media.isDirectory) {
            val nested = try { media.findFile(".Statuses") } catch (_: Exception) { null }
            if (nested != null && nested.isDirectory) return nested
        }
        // Folder pilihan sendiri berisi file media: pakai apa adanya.
        val hasMedia = try {
            root.listFiles().any {
                it.isFile && it.name?.substringAfterLast('.', "")?.lowercase() in mediaExtensions
            }
        } catch (_: Exception) {
            false
        }
        return if (hasMedia) root else null
    }

    fun mimeOf(name: String): String =
        when (name.substringAfterLast('.', "").lowercase()) {
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "webp" -> "image/webp"
            "mp4" -> "video/mp4"
            "mov" -> "video/quicktime"
            "3gp" -> "video/3gpp"
            else -> "application/octet-stream"
        }

    fun isVideo(item: StoryItem): Boolean = item.mimeType.startsWith("video/")
}
