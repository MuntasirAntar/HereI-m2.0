package com.example

import android.app.Application
import org.osmdroid.config.Configuration

class HereIamApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        val osmConfig = Configuration.getInstance()
        osmConfig.userAgentValue = "${BuildConfig.APPLICATION_ID}/${BuildConfig.VERSION_NAME}"
        osmConfig.osmdroidTileCache = cacheDir.resolve("osmdroid")
    }
}
