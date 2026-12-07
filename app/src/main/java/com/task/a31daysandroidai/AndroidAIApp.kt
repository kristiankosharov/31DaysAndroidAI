package com.task.a31daysandroidai

import android.app.Application
import com.google.firebase.Firebase
import com.google.firebase.appcheck.appCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory
import com.google.firebase.initialize
import com.task.a31daysandroidai.data.error.Connectivity

/** Registered in AndroidManifest.xml. Runs once, before any screen or AI call. */
class AndroidAIApp : Application() {

    override fun onCreate() {
        super.onCreate()
        Firebase.initialize(context = this)
        // App Check proves requests come from this app: a debug token on dev builds, Play Integrity in release.
        Firebase.appCheck.installAppCheckProviderFactory(
            if (BuildConfig.DEBUG) DebugAppCheckProviderFactory.getInstance()
            else PlayIntegrityAppCheckProviderFactory.getInstance(),
        )
        Connectivity.init(this)
    }
}
