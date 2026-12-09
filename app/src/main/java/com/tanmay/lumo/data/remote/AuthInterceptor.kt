package com.tanmay.lumo.data.remote

import com.tanmay.lumo.BuildConfig
import com.tanmay.lumo.data.local.SessionManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.Response

class AuthInterceptor(
    private val sessionManager: SessionManager,
    private val scope: CoroutineScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
) : Interceptor {

    private val backendUrl = BuildConfig.BASE_URL.toHttpUrlOrNull()

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val requestUrl = request.url

        val isBackendRequest = backendUrl != null &&
                requestUrl.scheme == backendUrl.scheme &&
                requestUrl.host == backendUrl.host &&
                requestUrl.port == backendUrl.port

        val requestBuilder = request.newBuilder()
        val activeToken = sessionManager.getCachedToken()

        if (isBackendRequest) {
            if (!activeToken.isNullOrBlank()) {
                requestBuilder.header(
                    "Authorization",
                    "Bearer $activeToken"
                )
            } else {
                requestBuilder.removeHeader("Authorization")
            }
        } else {
            requestBuilder.removeHeader("Authorization")
        }

        val response = chain.proceed(
            requestBuilder.build()
        )

        if (response.code == 401 && isBackendRequest) {
            val path = requestUrl.encodedPath
            val isUnauthenticatedAuthEndpoint = path == "/api/auth/login" || path == "/api/auth/signup"

            if (!isUnauthenticatedAuthEndpoint && !activeToken.isNullOrBlank()) {
                scope.launch {
                    try {
                        sessionManager.clearSessionIfTokenMatches(activeToken)
                    } catch (e: Exception) {
                        if (e is CancellationException) throw e
                    }
                }
            }
        }

        return response
    }
}
