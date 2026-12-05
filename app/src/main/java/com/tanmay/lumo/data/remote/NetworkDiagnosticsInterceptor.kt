package com.tanmay.lumo.data.remote

import android.util.Log
import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class NetworkDiagnosticsInterceptor : Interceptor {

    companion object {
        private const val TAG = "LumoNetwork"
        private val OBJECT_ID_REGEX = Regex("/[0-9a-fA-F]{24}")
    }

    private fun sanitizePath(path: String): String {
        return path.replace(OBJECT_ID_REGEX, "/{id}")
    }

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val method = request.method
        val path = sanitizePath(request.url.encodedPath)

        val startNano = System.nanoTime()

        try {
            val response = chain.proceed(request)
            val durationMs = (System.nanoTime() - startNano) / 1_000_000
            val statusCode = response.code

            if (response.isSuccessful) {
                Log.d(TAG, "[API] $method $path | $statusCode | $durationMs ms")
            } else {
                Log.w(TAG, "[API] $method $path | HTTP_$statusCode | $durationMs ms")
            }

            return response
        } catch (e: Exception) {
            val durationMs = (System.nanoTime() - startNano) / 1_000_000
            val failureCategory = when (e) {
                is SocketTimeoutException -> "TIMEOUT"
                is UnknownHostException -> "UNKNOWN_HOST"
                is ConnectException -> "CONNECT_FAILED"
                is IOException -> "IO_ERROR"
                else -> "FAILED (${e.javaClass.simpleName})"
            }

            Log.e(TAG, "[API] $method $path | $failureCategory | $durationMs ms")
            throw e
        }
    }
}
