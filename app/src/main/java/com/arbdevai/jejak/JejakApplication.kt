package com.arbdevai.jejak

import android.app.Application
import com.arbdevai.jejak.data.JejakDatabase
import com.arbdevai.jejak.data.SettingsStore
import com.arbdevai.jejak.story.StoryScanScheduler

class JejakApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // Init database sejak awal supaya listener dan UI memakai instance sama.
        JejakDatabase.get(this)
        if (SettingsStore(this).storyFolderUri != null) {
            StoryScanScheduler.schedulePeriodic(this)
        }
    }
}
