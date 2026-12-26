package com.fctools.matchdaysiu

import android.app.Application
import com.fctools.matchdaysiu.service.Notify

class MatchdayApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        Notify.ensureChannels(this)
    }
}
