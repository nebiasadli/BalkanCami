package com.balkancami.app.core.network

import com.balkancami.app.core.network.dto.PrayerTimeInfoResponse
import retrofit2.http.GET

/**
 * PrayerTime.info static JSON API: HTTPS GET, no key, no account, no authentication.
 *
 * The path is a compile-time constant, so the app can never accidentally request a different city
 * or country based on the device location.
 */
interface PrayerTimeInfoApi {

    @GET(PrayerApiConfig.BRUSSELS_PATH)
    suspend fun brussels(): PrayerTimeInfoResponse
}
