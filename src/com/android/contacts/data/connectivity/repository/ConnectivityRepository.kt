package com.android.contacts.data.connectivity.repository

import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import javax.inject.Inject

internal interface ConnectivityRepository {
    fun isNetworkConnected(): Boolean
}

internal class ConnectivityRepositoryImpl @Inject constructor(
    private val connectivityManager: ConnectivityManager,
) : ConnectivityRepository {

    override fun isNetworkConnected(): Boolean {
        val network = connectivityManager.activeNetwork ?: return false
        return connectivityManager.getNetworkCapabilities(network)
            ?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
    }
}
