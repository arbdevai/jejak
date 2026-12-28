package com.arbdevai.jejak.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.arbdevai.jejak.BuildConfig

fun isListenerEnabled(context: Context): Boolean =
    NotificationManagerCompat.getEnabledListenerPackages(context)
        .contains(context.packageName)

fun isBatteryUnrestricted(context: Context): Boolean {
    val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    return pm.isIgnoringBatteryOptimizations(context.packageName)
}

@Composable
fun SettingsScreen(vm: JejakViewModel, refreshTick: Int) {
    val context = LocalContext.current
    val logs by vm.debugLogs.collectAsStateWithLifecycle()
    var localTick by remember { mutableIntStateOf(0) }
    val tick = refreshTick + localTick

    val listenerActive = remember(tick) { isListenerEnabled(context) }
    val batteryOk = remember(tick) { isBatteryUnrestricted(context) }
    val notifPermission = remember(tick) {
        Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
    }
    var notifyOnDelete by remember(tick) {
        androidx.compose.runtime.mutableStateOf(vm.repo.settings.notifyOnDelete)
    }
    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { localTick++ }

    LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        item {
            ScreenHeader("Izin", "Semua data tersimpan lokal di HP ini")
            Spacer(Modifier.height(8.dp))
        }
        item {
            PermissionRow(
                icon = Icons.Filled.Notifications,
                title = "Akses notifikasi",
                body = "Menangkap isi pesan WhatsApp dari notifikasi sebelum dihapus. " +
                    "Pratinjau pesan di notifikasi WhatsApp harus menyala.",
                active = listenerActive,
                actionLabel = if (listenerActive) "Ubah" else "Aktifkan",
                onAction = {
                    context.startActivity(
                        Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                    )
                }
            )
            HorizontalDivider(color = JejakColors.Border)
        }
        item {
            PermissionRow(
                icon = Icons.Filled.BatteryChargingFull,
                title = "Baterai tanpa batas",
                body = "Supaya pesan dan story tetap tersimpan tidak dimatikan sistem.",
                active = batteryOk,
                actionLabel = if (batteryOk) "Ubah" else "Aktifkan",
                onAction = {
                    runCatching {
                        context.startActivity(
                            Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                                data = Uri.parse("package:${context.packageName}")
                            }
                        )
                    }.onFailure {
                        context.startActivity(
                            Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                        )
                    }
                }
            )
            HorizontalDivider(color = JejakColors.Border)
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Peringatan pesan dihapus",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        if (notifPermission) "Notifikasi saat pengirim menghapus pesan."
                        else "Izin notifikasi aplikasi belum diberikan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = JejakColors.Muted
                    )
                }
                if (!notifPermission && Build.VERSION.SDK_INT >= 33) {
                    Button(onClick = {
                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }) { Text("Izinkan") }
                } else {
                    Switch(
                        checked = notifyOnDelete,
                        onCheckedChange = {
                            notifyOnDelete = it
                            vm.repo.settings.notifyOnDelete = it
                        }
                    )
                }
            }
            HorizontalDivider(color = JejakColors.Border)
        }
        item {
            UpdateSection(vm)
            HorizontalDivider(color = JejakColors.Border)
        }
        item {
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Log debug",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                IconButton(onClick = { vm.clearLogs() }) {
                    Icon(Icons.Filled.Delete, contentDescription = "Bersihkan log")
                }
            }
            Text(
                "Hanya nama field dan hitungan, tanpa isi pesan. Berguna untuk " +
                    "memastikan notifikasi WhatsApp terbaca di HP ini.",
                style = MaterialTheme.typography.bodySmall,
                color = JejakColors.Muted
            )
            Spacer(Modifier.height(8.dp))
            if (logs.isEmpty()) {
                Text(
                    "Belum ada log. Aktifkan akses notifikasi, lalu terima pesan WhatsApp.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = JejakColors.Muted
                )
            }
        }
        items(logs, key = { it.id }) { log ->
            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                Text(
                    "${formatTime(log.time)} · ${log.tag}",
                    style = MaterialTheme.typography.labelMedium,
                    color = JejakColors.Accent,
                    fontWeight = FontWeight.SemiBold
                )
                Text(log.detail, style = MaterialTheme.typography.bodySmall)
            }
            HorizontalDivider(color = JejakColors.Border)
        }
        item {
            Spacer(Modifier.height(20.dp))
            Text(
                "Jejak versi ${BuildConfig.VERSION_NAME}",
                style = MaterialTheme.typography.bodySmall,
                color = JejakColors.Muted
            )
            Spacer(Modifier.height(90.dp))
        }
    }
}

@Composable
fun PermissionRow(
    icon: ImageVector,
    title: String,
    body: String,
    active: Boolean,
    actionLabel: String,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(icon, contentDescription = null, tint = JejakColors.Accent)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                body,
                style = MaterialTheme.typography.bodySmall,
                color = JejakColors.Muted
            )
            Spacer(Modifier.height(6.dp))
            StatusChip(if (active) "Aktif" else "Belum aktif", active)
        }
        Spacer(Modifier.width(8.dp))
        Button(onClick = onAction) { Text(actionLabel) }
    }
}
