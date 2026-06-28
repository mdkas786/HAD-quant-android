package com.example.di

import android.content.Context
import com.example.data.api.CoinCapApi
import com.example.data.local.AlertDataStore
import com.example.data.repository.CryptoRepository
import com.example.notification.AlertNotificationManager
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

class DependencyContainer(private val context: Context) {

    val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    val okHttpClient: OkHttpClient by lazy {
        val loggingInterceptor = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }
        
        OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .addHeader("Authorization", "Bearer f4577307549a47c784eee10522988fa8")
                    .build()
                chain.proceed(request)
            }
            .addInterceptor(loggingInterceptor)
            .build()
    }

    val coinCapApi: CoinCapApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.coincap.io/v2/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(CoinCapApi::class.java)
    }

    val alertDataStore: AlertDataStore by lazy {
        AlertDataStore(context)
    }

    val cryptoRepository: CryptoRepository by lazy {
        CryptoRepository(coinCapApi)
    }

    val notificationManager: AlertNotificationManager by lazy {
        AlertNotificationManager(context)
    }
}
