package com.tanmay.lumo.data.remote

import android.content.Context
import com.tanmay.lumo.BuildConfig
import com.tanmay.lumo.data.local.SessionManager
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.converter.scalars.ScalarsConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitClient {

    private const val BASE_URL = BuildConfig.BASE_URL

    private lateinit var apiService: ApiService
    private lateinit var sharedOkHttpClient: OkHttpClient

    val api: ApiService
        get() = apiService

    val okHttpClient: OkHttpClient
        get() = sharedOkHttpClient

    fun initialize(context: Context) {

        val sessionManager = SessionManager.getInstance(
            context.applicationContext
        )

        val authInterceptor = AuthInterceptor(
            sessionManager
        )

        val connectionPool = ConnectionPool(
            maxIdleConnections = 5,
            keepAliveDuration = 5,
            timeUnit = TimeUnit.MINUTES
        )

        val okHttpClientBuilder = OkHttpClient.Builder()
            .addInterceptor(authInterceptor)
            .connectionPool(connectionPool)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)

        if (BuildConfig.DEBUG) {
            okHttpClientBuilder.addInterceptor(NetworkDiagnosticsInterceptor())
        }

        val client = okHttpClientBuilder.build()
        sharedOkHttpClient = client

        apiService = Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(client)
            .addConverterFactory(
                ScalarsConverterFactory.create()
            )
            .addConverterFactory(
                GsonConverterFactory.create()
            )
            .build()
            .create(ApiService::class.java)
    }
}