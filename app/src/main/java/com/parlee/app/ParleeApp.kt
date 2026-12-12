package com.parlee.app

import android.app.Application
import com.google.firebase.Firebase
import com.google.firebase.initialize

class ParleeApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        Firebase.initialize(this)
        // Debug: DebugAppCheckProviderFactory (src/debug); release: Play Integrity (src/release).
        installAppCheck()
        container = AppContainer(this)
    }
}
