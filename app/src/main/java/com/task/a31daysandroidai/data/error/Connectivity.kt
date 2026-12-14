package com.task.a31daysandroidai.data.error

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities

/** Whether the phone has internet right now, and if it's metered. Until [init] runs (e.g. in unit tests) it says online. */
object Connectivity {
    private var manager: ConnectivityManager? = null

    fun init(context: Context) {
        manager = context.applicationContext.getSystemService(ConnectivityManager::class.java)
    }

    val isOnline: Boolean
        get() {
            val cm = manager ?: return true
            val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
            return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }

    /** Mobile data or a metered hotspot. Until [init] runs it says unmetered. */
    val isMetered: Boolean
        get() = manager?.isActiveNetworkMetered ?: false
}
