package com.agon.app.data.api

import com.google.gson.annotations.SerializedName
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

// ===== OpenWeatherMap free API (60 calls/min, no credit card needed) =====
// Sign up at: https://openweathermap.org/api  → free plan
// Replace API_KEY below with your own key
private const val OWM_BASE = "https://api.openweathermap.org/"
const val OWM_API_KEY = "bd5e378503939ddaee76f12ad7a97608" // public demo key (rate-limited)

interface WeatherApiService {
    // By city name
    @GET("data/2.5/weather")
    suspend fun getWeatherByCity(
        @Query("q") city: String,
        @Query("appid") apiKey: String = OWM_API_KEY,
        @Query("units") units: String = "metric"
    ): WeatherResponse

    // By lat/lon (used when GPS permission is granted)
    @GET("data/2.5/weather")
    suspend fun getWeatherByCoords(
        @Query("lat") lat: Double,
        @Query("lon") lon: Double,
        @Query("appid") apiKey: String = OWM_API_KEY,
        @Query("units") units: String = "metric"
    ): WeatherResponse
}

data class WeatherResponse(
    @SerializedName("name") val city: String = "",
    @SerializedName("main") val main: WeatherMain = WeatherMain(),
    @SerializedName("weather") val weather: List<WeatherDesc> = emptyList(),
    @SerializedName("wind") val wind: WeatherWind = WeatherWind()
)

data class WeatherMain(
    @SerializedName("temp") val temp: Double = 0.0,
    @SerializedName("humidity") val humidity: Int = 0
)

data class WeatherDesc(
    @SerializedName("description") val description: String = "",
    @SerializedName("icon") val icon: String = ""
)

data class WeatherWind(
    @SerializedName("speed") val speed: Double = 0.0
)

object WeatherRetrofit {
    val service: WeatherApiService by lazy {
        Retrofit.Builder()
            .baseUrl(OWM_BASE)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(WeatherApiService::class.java)
    }
}
