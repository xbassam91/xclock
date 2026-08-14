package com.mizwala.sundial

import android.app.Application
import com.mizwala.sundial.notify.Notifications

class MizwalaApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        Notifications.ensureChannels(this)
    }
}
