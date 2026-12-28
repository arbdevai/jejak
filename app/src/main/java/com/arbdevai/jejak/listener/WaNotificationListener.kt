package com.arbdevai.jejak.listener

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.arbdevai.jejak.data.ArchivedMessage
import com.arbdevai.jejak.data.JejakRepository
import com.arbdevai.jejak.story.StoryScanScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Mendengarkan notifikasi WhatsApp dan mengarsipkan isinya sebelum
 * pengirim sempat menghapus. Hanya paket WhatsApp yang diproses;
 * isi pesan tidak pernah ditulis ke logcat maupun log debug.
 */
class WaNotificationListener : NotificationListenerService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var repo: JejakRepository

    override fun onCreate() {
        super.onCreate()
        repo = JejakRepository(this)
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    override fun onListenerConnected() {
        scope.launch { repo.log("listener", "terhubung") }
    }

    override fun onListenerDisconnected() {
        scope.launch { repo.log("listener", "terputus, meminta rebind") }
        runCatching { requestRebind(android.content.ComponentName(this, javaClass)) }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val notif = sbn ?: return
        if (notif.packageName !in WA_PACKAGES) return
        if (notif.notification.flags and Notification.FLAG_GROUP_SUMMARY != 0) {
            scope.launch { repo.log("notif", "ringkasan grup dilewati") }
            return
        }
        val parsed = NotificationParser.parse(notif.notification, notif.postTime)
        scope.launch {
            repo.log(
                "notif",
                "sumber=${parsed.source} chat='${parsed.chatTitle}' grup=${parsed.isGroup} " +
                    "pesan=${parsed.messages.size} hapus=${parsed.deletionSender != null} " +
                    "extras=${parsed.extrasKeys.joinToString(",")}"
            )
            var archived = 0
            for (msg in parsed.messages) {
                val inserted = repo.archiveMessage(
                    ArchivedMessage(
                        dedupeKey = JejakRepository.dedupeKey(
                            parsed.chatTitle, msg.sender, msg.time, msg.body
                        ),
                        packageName = notif.packageName,
                        chatTitle = parsed.chatTitle,
                        sender = msg.sender,
                        body = msg.body,
                        mediaKind = msg.mediaKind,
                        isGroup = parsed.isGroup,
                        messageTime = msg.time,
                        capturedAt = System.currentTimeMillis(),
                        notificationKey = notif.key ?: ""
                    )
                )
                if (inserted) archived++
            }
            if (archived > 0) repo.log("arsip", "$archived pesan baru dari '${parsed.chatTitle}'")

            val deletionSender = parsed.deletionSender
            if (deletionSender != null) {
                val now = System.currentTimeMillis()
                val marked = repo.markLatestDeleted(parsed.chatTitle, deletionSender, now)
                repo.log(
                    "hapus",
                    "placeholder di '${parsed.chatTitle}' dari '$deletionSender', ditandai=$marked"
                )
                if (marked > 0 && repo.settings.notifyOnDelete) {
                    notifyDeletion(parsed.chatTitle, deletionSender)
                }
            }
            // Aktivitas WhatsApp sering berbarengan dengan story baru.
            StoryScanScheduler.enqueueThrottled(this@WaNotificationListener)
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?, rankingMap: RankingMap?, reason: Int) {
        val notif = sbn ?: return
        if (notif.packageName !in WA_PACKAGES) return
        // Notifikasi hilang saja tidak cukup bukti penghapusan (bisa di-swipe
        // user atau dibuka), jadi hanya dicatat untuk diagnosis.
        scope.launch { repo.log("notif-hilang", "reason=$reason key=${notif.key?.take(24)}") }
    }

    private fun notifyDeletion(chatTitle: String, sender: String) {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID, "Pesan terhapus", NotificationManager.IMPORTANCE_DEFAULT
        ).apply { description = "Peringatan saat pesan WhatsApp dihapus pengirimnya" }
        manager.createNotificationChannel(channel)
        val who = if (sender.isBlank() || sender == chatTitle) chatTitle else "$sender di $chatTitle"
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Pesan dihapus pengirimnya")
            .setContentText("$who menghapus pesan. Isinya tersimpan di Jejak.")
            .setAutoCancel(true)
            .build()
        runCatching {
            NotificationManagerCompat.from(this)
                .notify((System.currentTimeMillis() % 100000).toInt(), notification)
        }
    }

    companion object {
        val WA_PACKAGES = setOf("com.whatsapp", "com.whatsapp.w4b")
        private const val CHANNEL_ID = "pesan_terhapus"
    }
}
