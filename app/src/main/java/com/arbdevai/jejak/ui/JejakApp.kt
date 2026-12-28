package com.arbdevai.jejak.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel

private enum class Tab(val label: String, val icon: ImageVector) {
    PESAN("Pesan", Icons.Filled.ChatBubble),
    STORY("Story", Icons.Filled.Image),
    IZIN("Izin", Icons.Filled.Settings)
}

@Composable
fun JejakApp(vm: JejakViewModel = viewModel()) {
    var tab by remember { mutableStateOf(Tab.PESAN) }
    var resumeTick by remember { mutableIntStateOf(0) }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) resumeTick++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val listenerActive = remember(resumeTick) { isListenerEnabled(context) }

    Scaffold(
        containerColor = JejakColors.Bg,
        bottomBar = {
            Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(50))
                        .background(JejakColors.Surface)
                        .border(1.dp, JejakColors.Border, RoundedCornerShape(50))
                        .padding(6.dp)
                ) {
                    for (t in Tab.entries) {
                        if (t == tab) {
                            Button(
                                onClick = { tab = t },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = JejakColors.Accent.copy(alpha = 0.2f),
                                    contentColor = JejakColors.Accent
                                )
                            ) {
                                Icon(t.icon, contentDescription = null)
                                Text(" ${t.label}")
                            }
                        } else {
                            TextButton(
                                onClick = { tab = t },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(t.icon, contentDescription = null, tint = JejakColors.Muted)
                                Text(" ${t.label}", color = JejakColors.Muted)
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(top = 16.dp)
        ) {
            AutoUpdateDialog(vm)
            when (tab) {
                Tab.PESAN -> MessagesScreen(vm, listenerActive)
                Tab.STORY -> StoryScreen(vm, resumeTick)
                Tab.IZIN -> SettingsScreen(vm, resumeTick)
            }
        }
    }
}
