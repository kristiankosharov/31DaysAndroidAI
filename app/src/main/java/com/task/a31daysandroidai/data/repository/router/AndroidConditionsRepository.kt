package com.task.a31daysandroidai.data.repository.router

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import com.task.a31daysandroidai.data.models.CloudPolicy
import com.task.a31daysandroidai.data.router.NetworkState
import com.task.a31daysandroidai.data.router.readConditions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

class AndroidConditionsRepository(private val context: Context) : ConditionsRepository {

    override fun read(deviceReady: Boolean, policy: CloudPolicy) = readConditions(context, deviceReady, policy)

    override fun network(): Flow<NetworkState> = callbackFlow {
        val cm = context.getSystemService(ConnectivityManager::class.java)
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                trySend(caps.toState())
            }

            override fun onLost(network: Network) {
                trySend(NetworkState(online = false, metered = false))
            }
        }
        trySend(cm.getNetworkCapabilities(cm.activeNetwork)?.toState() ?: NetworkState(online = false, metered = false))
        cm.registerDefaultNetworkCallback(callback)
        awaitClose { cm.unregisterNetworkCallback(callback) }
    }.distinctUntilChanged()

    private fun NetworkCapabilities.toState() = NetworkState(
        online = hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED),
        metered = !hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED),
    )
}
