package com.arbdevai.jejak.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.arbdevai.jejak.BuildConfig
import com.arbdevai.jejak.update.UpdateInfo
import com.arbdevai.jejak.update.UpdateManager
import kotlinx.coroutines.launch
import java.io.File

private sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data class Available(val info: UpdateInfo) : UpdateState
    data class Downloading(val info: UpdateInfo, val progress: Int) : UpdateState
    data class Ready(val info: UpdateInfo, val file: File) : UpdateState
    data class Message(val text: String) : UpdateState
}

@Composable
fun UpdateSection(vm: JejakViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var state by remember { mutableStateOf<UpdateState>(UpdateState.Idle) }

    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Update aplikasi",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    "Versi terpasang ${BuildConfig.VERSION_NAME}. " +
                        "Update diambil dari rilis GitHub Jejak.",
                    style = MaterialTheme.typography.bodySmall,
                    color = JejakColors.Muted
                )
            }
            Button(
                enabled = state !is UpdateState.Checking &&
                    state !is UpdateState.Downloading,
                onClick = {
                    state = UpdateState.Checking
                    scope.launch {
                        state = try {
                            val info = UpdateManager.checkLatest()
                            vm.repo.settings.lastUpdateCheckAt = System.currentTimeMillis()
                            if (info == null) {
                                UpdateState.Message("Sudah versi terbaru.")
                            } else {
                                UpdateState.Available(info)
                            }
                        } catch (e: Exception) {
                            UpdateState.Message(
                                "Gagal memeriksa update: ${e.message ?: "jaringan bermasalah"}"
                            )
                        }
                    }
                }
            ) { Text("Cek update") }
        }

        when (val s = state) {
            is UpdateState.Checking -> StatusText("Memeriksa rilis terbaru...")
            is UpdateState.Message -> StatusText(s.text)
            is UpdateState.Available -> {
                Spacer(Modifier.height(10.dp))
                Text(
                    "Versi ${s.info.versionName} tersedia.",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(8.dp))
                Button(onClick = {
                    state = UpdateState.Downloading(s.info, 0)
                    scope.launch {
                        val file = UpdateManager.download(context, s.info) { progress ->
                            state = UpdateState.Downloading(s.info, progress)
                        }
                        state = if (file != null) {
                            UpdateState.Ready(s.info, file)
                        } else {
                            UpdateState.Message(
                                "Unduhan gagal atau file tidak valid. Coba lagi."
                            )
                        }
                    }
                }) { Text("Unduh update") }
            }
            is UpdateState.Downloading -> {
                Spacer(Modifier.height(10.dp))
                Text(
                    "Mengunduh versi ${s.info.versionName}: ${s.progress}%",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { s.progress / 100f },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            is UpdateState.Ready -> {
                Spacer(Modifier.height(10.dp))
                Text(
                    "Versi ${s.info.versionName} siap dipasang.",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(8.dp))
                Button(onClick = {
                    val opened = UpdateManager.install(context, s.file)
                    if (!opened) {
                        state = UpdateState.Message(
                            "Izinkan Jejak memasang aplikasi, lalu ketuk Pasang lagi " +
                                "dari Cek update."
                        )
                    }
                }) { Text("Pasang update") }
            }
            is UpdateState.Idle -> Unit
        }
    }
}

@Composable
private fun StatusText(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        color = JejakColors.Muted,
        modifier = Modifier.padding(top = 8.dp)
    )
}

/** Popup senyap sekali sehari bila ada versi baru. */
@Composable
fun AutoUpdateDialog(vm: JejakViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var info by remember { mutableStateOf<UpdateInfo?>(null) }
    var progress by remember { mutableIntStateOf(-1) }

    LaunchedEffect(Unit) {
        val last = vm.repo.settings.lastUpdateCheckAt
        if (System.currentTimeMillis() - last < 24L * 60 * 60 * 1000) return@LaunchedEffect
        runCatching {
            val found = UpdateManager.checkLatest()
            vm.repo.settings.lastUpdateCheckAt = System.currentTimeMillis()
            info = found
        }
    }

    info?.let { update ->
        AlertDialog(
            onDismissRequest = { if (progress < 0) info = null },
            title = { Text("Update Jejak ${update.versionName}") },
            text = {
                if (progress >= 0) {
                    Column {
                        Text("Mengunduh: $progress%")
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { progress / 100f },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                } else {
                    Text("Versi baru tersedia. Unduh dan pasang sekarang?")
                }
            },
            confirmButton = {
                TextButton(
                    enabled = progress < 0,
                    onClick = {
                        progress = 0
                        scope.launch {
                            val file = UpdateManager.download(context, update) { pct ->
                                progress = pct
                            }
                            if (file != null) {
                                UpdateManager.install(context, file)
                            }
                            progress = -1
                            info = null
                        }
                    }
                ) { Text("Unduh") }
            },
            dismissButton = {
                TextButton(
                    enabled = progress < 0,
                    onClick = { info = null }
                ) { Text("Nanti") }
            }
        )
    }
}
