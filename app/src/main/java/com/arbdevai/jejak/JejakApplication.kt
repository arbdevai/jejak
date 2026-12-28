package com.arbdevai.jejak

import android.app.Application
import com.arbdevai.jejak.data.JejakDatabase

class JejakApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // Init database sejak awal supaya listener dan UI memakai instance sama.
        JejakDatabase.get(this)
    }
}
