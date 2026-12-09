package com.tanmay.lumo.util

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import androidx.annotation.VisibleForTesting
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class NetworkObserver @VisibleForTesting internal constructor(
    context: Context,
    private val connectivityManager: ConnectivityManager =
        context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
) {

    private var isRegistered = false

    private val _isOnline = MutableStateFlow(checkInitialConnection())
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            updateConnectionStatus()
        }

        override fun onLost(network: Network) {
            updateConnectionStatus()
        }

        override fun onCapabilitiesChanged(
            network: Network,
            networkCapabilities: NetworkCapabilities
        ) {
            updateConnectionStatus()
        }
    }

    init {
        try {
            val networkRequest = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            connectivityManager.registerNetworkCallback(networkRequest, networkCallback)
            isRegistered = true
        } catch (e: Exception) {
            isRegistered = false
            _isOnline.value = checkInitialConnection()
        }
    }

    fun unregister() {
        if (!isRegistered) return
        try {
            connectivityManager.unregisterNetworkCallback(networkCallback)
            isRegistered = false
        } catch (e: IllegalArgumentException) {
            isRegistered = false
        }
    }

    private fun updateConnectionStatus() {
        val currentStatus = checkInitialConnection()
        _isOnline.value = currentStatus
    }

    fun checkInitialConnection(): Boolean {
        return try {
            val activeNetwork = connectivityManager.activeNetwork ?: return false
            val capabilities = connectivityManager.getNetworkCapabilities(activeNetwork) ?: return false
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                    capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        } catch (e: Exception) {
            false
        }
    }

    fun checkConnection(): Boolean {
        val currentStatus = checkInitialConnection()
        _isOnline.value = currentStatus
        return currentStatus
    }

    fun markOffline() {
        _isOnline.value = false
    }

    companion object {
        @Volatile
        private var INSTANCE: NetworkObserver? = null

        fun getInstance(context: Context): NetworkObserver {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: NetworkObserver(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
}
