package com.task.a31daysandroidai.data.router

import com.task.a31daysandroidai.data.models.CloudPolicy
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.PowerManager

/** Reads the network, battery saver and heat right now. Needs ACCESS_NETWORK_STATE. */
fun readConditions(context: Context, deviceReady: Boolean, policy: CloudPolicy): Conditions {
    val cm = context.getSystemService(ConnectivityManager::class.java)
    val caps = cm.getNetworkCapabilities(cm.activeNetwork)
    val pm = context.getSystemService(PowerManager::class.java)
    return Conditions(
        deviceReady = deviceReady,
        online = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true,
        metered = cm.isActiveNetworkMetered,
        powerSave = pm.isPowerSaveMode,
        thermal = pm.currentThermalStatus,
        cloudPolicy = policy,
    )
}
