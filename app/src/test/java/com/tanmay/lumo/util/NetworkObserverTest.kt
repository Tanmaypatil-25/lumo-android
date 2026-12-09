package com.tanmay.lumo.util

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.ArgumentCaptor
import org.mockito.ArgumentMatchers.any
import org.mockito.ArgumentMatchers.anyInt
import org.mockito.MockedConstruction
import org.mockito.Mockito
import org.mockito.Mockito.mock
import org.mockito.Mockito.mockConstruction
import org.mockito.Mockito.never
import org.mockito.Mockito.times
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`

class NetworkObserverTest {

    private lateinit var mockContext: Context
    private lateinit var mockConnectivityManager: ConnectivityManager
    private lateinit var mockNetwork: Network
    private lateinit var mockCapabilities: NetworkCapabilities
    private lateinit var mockNetworkRequest: NetworkRequest
    private lateinit var mockBuilderConstruction: MockedConstruction<NetworkRequest.Builder>
    private lateinit var callbackCaptor: ArgumentCaptor<ConnectivityManager.NetworkCallback>

    private var observer: NetworkObserver? = null

    @Before
    fun setup() {
        mockContext = mock(Context::class.java)
        mockConnectivityManager = mock(ConnectivityManager::class.java)
        mockNetwork = mock(Network::class.java)
        mockCapabilities = mock(NetworkCapabilities::class.java)
        mockNetworkRequest = mock(NetworkRequest::class.java)
        callbackCaptor = ArgumentCaptor.forClass(ConnectivityManager.NetworkCallback::class.java)

        `when`(mockContext.applicationContext).thenReturn(mockContext)

        mockBuilderConstruction = mockConstruction(NetworkRequest.Builder::class.java) { mock, _ ->
            `when`(mock.addCapability(anyInt())).thenReturn(mock)
            `when`(mock.build()).thenReturn(mockNetworkRequest)
        }
    }

    @After
    fun tearDown() {
        mockBuilderConstruction.close()
        observer?.unregister()
        observer = null
    }

    private fun createObserver(): NetworkObserver {
        val obs = NetworkObserver(mockContext, mockConnectivityManager)
        observer = obs
        return obs
    }

    private fun setupConnectedState() {
        `when`(mockConnectivityManager.activeNetwork).thenReturn(mockNetwork)
        `when`(mockConnectivityManager.getNetworkCapabilities(mockNetwork)).thenReturn(mockCapabilities)
        `when`(mockCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)).thenReturn(true)
        `when`(mockCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)).thenReturn(true)
    }

    private fun setupDisconnectedState() {
        `when`(mockConnectivityManager.activeNetwork).thenReturn(null)
    }

    // ==========================================
    // 1. Initial Connectivity State
    // ==========================================

    @Test
    fun initialState_whenActiveNetworkIsNull_isOffline() {
        setupDisconnectedState()
        val obs = createObserver()
        assertFalse(obs.isOnline.value)
    }

    @Test
    fun initialState_whenCapabilitiesIsNull_isOffline() {
        `when`(mockConnectivityManager.activeNetwork).thenReturn(mockNetwork)
        `when`(mockConnectivityManager.getNetworkCapabilities(mockNetwork)).thenReturn(null)

        val obs = createObserver()
        assertFalse(obs.isOnline.value)
    }

    @Test
    fun initialState_whenInternetCapabilityMissing_isOffline() {
        `when`(mockConnectivityManager.activeNetwork).thenReturn(mockNetwork)
        `when`(mockConnectivityManager.getNetworkCapabilities(mockNetwork)).thenReturn(mockCapabilities)
        `when`(mockCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)).thenReturn(false)
        `when`(mockCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)).thenReturn(true)

        val obs = createObserver()
        assertFalse(obs.isOnline.value)
    }

    @Test
    fun initialState_whenValidatedCapabilityMissing_isOffline() {
        `when`(mockConnectivityManager.activeNetwork).thenReturn(mockNetwork)
        `when`(mockConnectivityManager.getNetworkCapabilities(mockNetwork)).thenReturn(mockCapabilities)
        `when`(mockCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)).thenReturn(true)
        `when`(mockCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)).thenReturn(false)

        val obs = createObserver()
        assertFalse(obs.isOnline.value)
    }

    @Test
    fun initialState_whenBothCapabilitiesPresent_isOnline() {
        setupConnectedState()
        val obs = createObserver()
        assertTrue(obs.isOnline.value)
    }

    @Test
    fun initialState_whenSecurityExceptionThrown_isOffline() {
        `when`(mockConnectivityManager.activeNetwork).thenThrow(SecurityException("Permission denied"))
        val obs = createObserver()
        assertFalse(obs.isOnline.value)
    }

    @Test
    fun initialState_whenRuntimeExceptionThrown_isOffline() {
        `when`(mockConnectivityManager.activeNetwork).thenThrow(RuntimeException("System service error"))
        val obs = createObserver()
        assertFalse(obs.isOnline.value)
    }

    // ==========================================
    // 2. Network Callback Behaviour
    // ==========================================

    @Test
    fun onAvailable_triggersConnectivityRecheck() {
        setupDisconnectedState()
        val obs = createObserver()
        assertFalse(obs.isOnline.value)

        verify(mockConnectivityManager).registerNetworkCallback(any(), callbackCaptor.capture())

        setupConnectedState()
        callbackCaptor.value.onAvailable(mockNetwork)

        assertTrue(obs.isOnline.value)
    }

    @Test
    fun onLost_triggersConnectivityRecheck() {
        setupConnectedState()
        val obs = createObserver()
        assertTrue(obs.isOnline.value)

        verify(mockConnectivityManager).registerNetworkCallback(any(), callbackCaptor.capture())

        setupDisconnectedState()
        callbackCaptor.value.onLost(mockNetwork)

        assertFalse(obs.isOnline.value)
    }

    @Test
    fun onCapabilitiesChanged_triggersConnectivityRecheck() {
        setupDisconnectedState()
        val obs = createObserver()
        assertFalse(obs.isOnline.value)

        verify(mockConnectivityManager).registerNetworkCallback(any(), callbackCaptor.capture())

        setupConnectedState()
        callbackCaptor.value.onCapabilitiesChanged(mockNetwork, mockCapabilities)

        assertTrue(obs.isOnline.value)
    }

    @Test
    fun repeatedCallbackEvents_doesNotCauseIncorrectStateTransitions() {
        setupConnectedState()
        val obs = createObserver()
        verify(mockConnectivityManager).registerNetworkCallback(any(), callbackCaptor.capture())

        callbackCaptor.value.onAvailable(mockNetwork)
        callbackCaptor.value.onAvailable(mockNetwork)
        callbackCaptor.value.onCapabilitiesChanged(mockNetwork, mockCapabilities)

        assertTrue(obs.isOnline.value)
    }

    @Test
    fun callbackEvent_resultingInUnvalidatedCapabilities_keepsObserverOffline() {
        setupDisconnectedState()
        val obs = createObserver()
        verify(mockConnectivityManager).registerNetworkCallback(any(), callbackCaptor.capture())

        `when`(mockConnectivityManager.activeNetwork).thenReturn(mockNetwork)
        `when`(mockConnectivityManager.getNetworkCapabilities(mockNetwork)).thenReturn(mockCapabilities)
        `when`(mockCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)).thenReturn(true)
        `when`(mockCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)).thenReturn(false)

        callbackCaptor.value.onCapabilitiesChanged(mockNetwork, mockCapabilities)

        assertFalse(obs.isOnline.value)
    }

    @Test
    fun callbackEvent_resultingInValidatedInternetConnectivity_updatesObserverOnline() {
        setupDisconnectedState()
        val obs = createObserver()
        assertFalse(obs.isOnline.value)
        verify(mockConnectivityManager).registerNetworkCallback(any(), callbackCaptor.capture())

        setupConnectedState()
        callbackCaptor.value.onAvailable(mockNetwork)

        assertTrue(obs.isOnline.value)
    }

    // ==========================================
    // 3. Manual Connectivity Actions
    // ==========================================

    @Test
    fun checkConnection_refreshesExposedStateFlowAndReturnsCurrentStatus() {
        setupDisconnectedState()
        val obs = createObserver()
        assertFalse(obs.isOnline.value)

        setupConnectedState()
        val result = obs.checkConnection()

        assertTrue(result)
        assertTrue(obs.isOnline.value)
    }

    @Test
    fun markOffline_setsExposedStateToFalse() {
        setupConnectedState()
        val obs = createObserver()
        assertTrue(obs.isOnline.value)

        obs.markOffline()

        assertFalse(obs.isOnline.value)
    }

    @Test
    fun subsequentCheckConnection_restoresStateToTrueIfConnected() {
        setupConnectedState()
        val obs = createObserver()
        obs.markOffline()
        assertFalse(obs.isOnline.value)

        val result = obs.checkConnection()

        assertTrue(result)
        assertTrue(obs.isOnline.value)
    }

    // ==========================================
    // 4. Registration and Cleanup
    // ==========================================

    @Test
    fun init_registersNetworkCallbackWithExpectedRequest() {
        setupDisconnectedState()
        createObserver()

        verify(mockConnectivityManager).registerNetworkCallback(
            any(NetworkRequest::class.java),
            any(ConnectivityManager.NetworkCallback::class.java)
        )
    }

    @Test
    fun unregister_unregistersExactCallbackRegistered() {
        setupDisconnectedState()
        val obs = createObserver()
        verify(mockConnectivityManager).registerNetworkCallback(any(), callbackCaptor.capture())

        obs.unregister()

        verify(mockConnectivityManager).unregisterNetworkCallback(callbackCaptor.value)
    }

    @Test
    fun unregister_whenRegistrationFailed_isSafe() {
        `when`(mockConnectivityManager.registerNetworkCallback(any(), any<ConnectivityManager.NetworkCallback>()))
            .thenThrow(RuntimeException("Registration failed"))

        val obs = createObserver()

        obs.unregister()

        verify(mockConnectivityManager, never()).unregisterNetworkCallback(any<ConnectivityManager.NetworkCallback>())
    }

    @Test
    fun unregister_repeatedCalls_doesNotCauseInvalidSecondUnregisterOperation() {
        setupDisconnectedState()
        val obs = createObserver()
        verify(mockConnectivityManager).registerNetworkCallback(any(), callbackCaptor.capture())

        obs.unregister()
        obs.unregister()

        verify(mockConnectivityManager, times(1)).unregisterNetworkCallback(callbackCaptor.value)
    }

    @Test
    fun unregister_whenRuntimeExceptionThrown_allowsSubsequentRetryToSucceed() {
        setupDisconnectedState()
        val obs = createObserver()
        verify(mockConnectivityManager).registerNetworkCallback(any(), callbackCaptor.capture())
        val callback = callbackCaptor.value

        Mockito.doThrow(RuntimeException("Transient system failure"))
            .doNothing()
            .`when`(mockConnectivityManager).unregisterNetworkCallback(callback)

        try {
            obs.unregister()
            assertTrue("Expected RuntimeException was not thrown", false)
        } catch (e: RuntimeException) {
            assertEquals("Transient system failure", e.message)
        }

        obs.unregister()

        verify(mockConnectivityManager, times(2)).unregisterNetworkCallback(callback)
    }

    @Test
    fun unregister_whenIllegalArgumentExceptionThrown_treatsAsCompletedCleanup() {
        setupDisconnectedState()
        val obs = createObserver()
        verify(mockConnectivityManager).registerNetworkCallback(any(), callbackCaptor.capture())
        val callback = callbackCaptor.value

        `when`(mockConnectivityManager.unregisterNetworkCallback(callback))
            .thenThrow(IllegalArgumentException("Callback not registered"))

        obs.unregister()
        obs.unregister()

        verify(mockConnectivityManager, times(1)).unregisterNetworkCallback(callback)
    }
}
