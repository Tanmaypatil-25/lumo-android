package com.tanmay.lumo

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tanmay.lumo.ui.auth.AuthViewModel
import com.tanmay.lumo.ui.auth.LoginScreen
import com.tanmay.lumo.ui.theme.LumoTheme
import com.tanmay.lumo.data.local.SessionManager
import com.tanmay.lumo.ui.auth.AuthViewModelFactory
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.tanmay.lumo.ui.auth.AuthenticatedScreen
import com.tanmay.lumo.data.remote.RetrofitClient
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.tanmay.lumo.ui.auth.SignupScreen
import com.tanmay.lumo.ui.chat.ChatViewModel
import com.tanmay.lumo.ui.chat.HomeScreen
import com.tanmay.lumo.data.remote.SocketManager
import com.tanmay.lumo.BuildConfig
import com.tanmay.lumo.util.NetworkObserver
import com.tanmay.lumo.ui.common.NoInternetScreen
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.tanmay.lumo.ui.chat.ChatViewModelFactory

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)

        setContent {

            LumoTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {

                var showSignup by remember {
                    mutableStateOf(false)
                }

                val sessionManager = SessionManager(applicationContext)

                val isLoggedIn by sessionManager.isLoggedIn.collectAsState(
                    initial = false
                )

                val token by sessionManager.token.collectAsState(
                    initial = null
                )

                val authViewModel: AuthViewModel = viewModel(
                    factory = AuthViewModelFactory(sessionManager)
                )

                val chatViewModel: ChatViewModel = viewModel(
                    factory = ChatViewModelFactory()
                )

                LaunchedEffect(isLoggedIn) {
                    if (isLoggedIn) {
                        authViewModel.checkAuth()
                    }
                }

                LaunchedEffect(isLoggedIn, token) {

                    if (
                        isLoggedIn &&
                        !token.isNullOrBlank()
                    ) {

                        SocketManager.connect(
                            serverUrl = BuildConfig.BASE_URL,
                            token = token!!
                        )

                    } else {

                        SocketManager.disconnect()
                    }
                }

                val networkObserver = remember { NetworkObserver.getInstance(applicationContext) }
                val isOnline by networkObserver.isOnline.collectAsState()

                val currentUser by authViewModel.currentUser.collectAsState()
                val authUiState by authViewModel.uiState.collectAsState()

                if (!isOnline) {
                    NoInternetScreen(
                        onRetry = {
                            networkObserver.checkConnection()
                        }
                    )
                } else if (isLoggedIn) {
                    HomeScreen(
                        chatViewModel = chatViewModel,
                        currentUser = currentUser,
                        authUiState = authUiState,
                        onLogout = {
                            authViewModel.logout()
                        },
                        onUpdateCurrentUser = { updatedUser ->
                            authViewModel.updateCurrentUser(updatedUser)
                        },
                        onResetAuthUiState = {
                            authViewModel.resetUiState()
                        }
                    )
                } else {

                    if (showSignup) {
                        SignupScreen(
                            viewModel = authViewModel,
                            onLoginClick = {
                                showSignup = false
                            }
                        )
                    } else {
                        LoginScreen(
                            viewModel = authViewModel,
                            onSignupClick = {
                                showSignup = true
                            }
                        )
                    }
                }
            }
            }
        }
    }
}