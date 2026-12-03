package com.balkancami.app.core.network

import com.balkancami.app.BuildConfig
import com.balkancami.app.core.push.MosqueHistoryApi
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.util.concurrent.TimeUnit
import javax.inject.Singleton
import javax.inject.Qualifier
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import okhttp3.OkHttpClient as OkHttp

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class NotificationClient

@Retention(AnnotationRetention.BINARY)
@Qualifier
annotation class PrayerClient

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
        explicitNulls = false
        encodeDefaults = false
    }

    /**
     * Shared HTTP client for the prayer time provider: HTTPS only, bounded timeouts and one
     * connection-level retry. No API key and no Authorization header are ever added.
     */
    @Provides
    @Singleton
    @PrayerClient
    fun providePrayerOkHttpClient(): OkHttp = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .callTimeout(45, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .addInterceptor { chain ->
            chain.proceed(
                chain.request().newBuilder()
                    .header("Accept", "application/json")
                    .header("User-Agent", "BalkanCami/${BuildConfig.VERSION_NAME} (Android)")
                    .build()
            )
        }
        .addInterceptor(
            HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
            }
        )
        .build()

    @Provides
    @Singleton
    fun providePrayerTimeInfoApi(
        @PrayerClient client: OkHttpClient,
        json: Json,
    ): PrayerTimeInfoApi = Retrofit.Builder()
        .baseUrl(PrayerApiConfig.BASE_URL)
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(PrayerTimeInfoApi::class.java)

    /**
     * The Cloudflare Worker client is deliberately separate from the prayer time client:
     * different host, different timeouts, and a failure of the notification backend can never
     * delay or break the prayer times.
     */
    @Provides
    @Singleton
    @NotificationClient
    fun provideNotificationOkHttpClient(): OkHttp = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .callTimeout(30, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .addInterceptor { chain ->
            chain.proceed(
                chain.request().newBuilder()
                    .header("Accept", "application/json")
                    .header("User-Agent", "BalkanCami/1.2 (Android)")
                    .build()
            )
        }
        .build()

    @Provides
    @Singleton
    fun provideMosqueHistoryApi(
        @NotificationClient client: OkHttp,
        json: Json,
    ): MosqueHistoryApi = Retrofit.Builder()
        .baseUrl(BuildConfig.NOTIFICATIONS_BASE_URL)
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(MosqueHistoryApi::class.java)
}
