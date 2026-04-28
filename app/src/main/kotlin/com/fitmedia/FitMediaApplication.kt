package com.fitmedia

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class FitMediaApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // FFmpegKit log level will be set in Module 3
    }
}
