package com.arbdevai.jejak

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.arbdevai.jejak.ui.JejakApp
import com.arbdevai.jejak.ui.JejakTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            JejakTheme {
                JejakApp()
            }
        }
    }
}
