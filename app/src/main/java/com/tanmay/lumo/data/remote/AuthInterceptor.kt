package com.tanmay.lumo.data.remote

import com.tanmay.lumo.BuildConfig
import com.tanmay.lumo.data.local.SessionManager
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.Response

class AuthInterceptor(
    private val sessionManager: SessionManager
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

        if (isBackendRequest) {
            val token = sessionManager.getCachedToken()
            if (!token.isNullOrBlank()) {
                requestBuilder.header(
                    "Authorization",
                    "Bearer $token"
                )
            } else {
                requestBuilder.removeHeader("Authorization")
            }
        } else {
            requestBuilder.removeHeader("Authorization")
        }

        return chain.proceed(
            requestBuilder.build()
        )
    }
}