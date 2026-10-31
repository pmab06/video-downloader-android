package com.pmab06.videodownloader

import android.app.Application

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        Notifications.createChannels(this)
        Downloads.load(this)
        if (Settings(this).shortcutNotification) Notifications.showShortcut(this)
    }
}
