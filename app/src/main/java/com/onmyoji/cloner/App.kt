package com.onmyoji.cloner

import android.app.Application
import android.content.Context
import android.util.Log
import com.onmyoji.cloner.engine.BlackBoxEngine

/**
 * The virtualization core runs guest apps in helper processes that also load this Application,
 * so the core has to be attached here, before anything else.
 */
class App : Application() {

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base)
        runCatching { BlackBoxEngine.attach(base) }
            .onFailure { Log.e("App", "engine attach failed", it) }
    }

    override fun onCreate() {
        super.onCreate()
        runCatching { BlackBoxEngine.create() }
            .onFailure { Log.e("App", "engine create failed", it) }
    }
}
