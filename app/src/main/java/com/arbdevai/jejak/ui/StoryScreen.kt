package com.arbdevai.jejak.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun StoryScreen(vm: JejakViewModel) {
    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        ScreenHeader("Story", "Tersalin sebelum dihapus atau kedaluwarsa")
        Spacer(Modifier.height(12.dp))
        EmptyState(
            title = "Izin folder story belum diberikan",
            body = "Berikan izin folder .Statuses di tab Izin supaya foto dan video story disalin ke arsip sebelum hilang."
        )
    }
}
