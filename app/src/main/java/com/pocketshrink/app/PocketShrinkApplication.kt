package com.pocketshrink.app

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class PocketShrinkApplication : Application() {
    override fun onCreate() {
        super.onCreate()
    }
}
