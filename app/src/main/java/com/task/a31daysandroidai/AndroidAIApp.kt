package com.task.a31daysandroidai

import android.app.Application
import com.google.firebase.Firebase
import com.google.firebase.appcheck.appCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory
import com.google.firebase.initialize
import com.task.a31daysandroidai.data.error.CloudGate
import com.task.a31daysandroidai.data.error.Connectivity
import com.task.a31daysandroidai.di.AppModule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Registered in AndroidManifest.xml. Runs once, before any screen or AI call. */
class AndroidAIApp : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        Firebase.initialize(context = this)
        // App Check proves requests come from this app: a debug token on dev builds, Play Integrity in release.
        Firebase.appCheck.installAppCheckProviderFactory(
            if (BuildConfig.DEBUG) DebugAppCheckProviderFactory.getInstance()
            else PlayIntegrityAppCheckProviderFactory.getInstance(),
        )
        Connectivity.init(this)
        // Every Gemini call in every feature checks the "Use the cloud" setting before it leaves the phone.
        CloudGate.follow(AppModule.cloudPolicies(this), appScope)
    }
}
