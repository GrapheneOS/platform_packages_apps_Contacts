package com.android.contacts.data.connectivity.repository

import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import io.mockk.every
import io.mockk.mockk
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ConnectivityRepositoryImplTest {

    private val connectivityManager = mockk<ConnectivityManager>()
    private val network = mockk<Network>()
    private val capabilities = mockk<NetworkCapabilities>()

    private val repository = ConnectivityRepositoryImpl(connectivityManager)

    @Test
    fun isNetworkConnected_whenThereIsNoActiveNetwork_returnsFalse() {
        every { connectivityManager.activeNetwork } returns null

        assertFalse(repository.isNetworkConnected())
    }

    @Test
    fun isNetworkConnected_whenCapabilitiesAreUnavailable_returnsFalse() {
        every { connectivityManager.activeNetwork } returns network
        every { connectivityManager.getNetworkCapabilities(network) } returns null

        assertFalse(repository.isNetworkConnected())
    }

    @Test
    fun isNetworkConnected_whenNetworkHasInternet_returnsTrue() {
        givenActiveNetwork(hasInternet = true)

        assertTrue(repository.isNetworkConnected())
    }

    @Test
    fun isNetworkConnected_whenNetworkHasNoInternet_returnsFalse() {
        givenActiveNetwork(hasInternet = false)

        assertFalse(repository.isNetworkConnected())
    }

    private fun givenActiveNetwork(hasInternet: Boolean) {
        every { connectivityManager.activeNetwork } returns network
        every { connectivityManager.getNetworkCapabilities(network) } returns capabilities
        every {
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } returns hasInternet
    }
}
