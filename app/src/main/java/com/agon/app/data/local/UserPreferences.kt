package com.agon.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

val Context.userDataStore: DataStore<Preferences> by preferencesDataStore(name = "user_prefs")

object PreferencesKeys {
    val USER_NAME            = stringPreferencesKey("user_name")
    val USER_EMAIL           = stringPreferencesKey("user_email")
    val USER_PHONE           = stringPreferencesKey("user_phone")
    val USER_ADDRESS         = stringPreferencesKey("user_address")
    val USER_PASSWORD_HASH   = stringPreferencesKey("user_password_hash")
    val PAYMENT_UPI          = stringPreferencesKey("payment_upi")
    val PAYMENT_CARD_LAST4   = stringPreferencesKey("payment_card_last4")
    val PAYMENT_CARD_NAME    = stringPreferencesKey("payment_card_name")
    val DARK_MODE            = booleanPreferencesKey("dark_mode")
    val NOTIFICATIONS_ENABLED= booleanPreferencesKey("notifications_enabled")
    val LOCATION_ENABLED     = booleanPreferencesKey("location_enabled")
    // Weather — persist chosen city so it never resets on re-login
    val WEATHER_CITY         = stringPreferencesKey("weather_city")          // user-chosen city
    val LAST_WEATHER_CITY    = stringPreferencesKey("last_weather_city")     // resolved city name
    val LAST_WEATHER_TEMP    = floatPreferencesKey("last_weather_temp")
    val LAST_WEATHER_DESC    = stringPreferencesKey("last_weather_desc")
    val WEATHER_USE_GPS      = booleanPreferencesKey("weather_use_gps")      // true = follow GPS
}

class UserPreferencesRepository(private val context: Context) {

    val darkModeFlow: Flow<Boolean> = context.userDataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it[PreferencesKeys.DARK_MODE] ?: false }

    val userNameFlow: Flow<String> = context.userDataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it[PreferencesKeys.USER_NAME] ?: "" }

    val userPhoneFlow: Flow<String> = context.userDataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it[PreferencesKeys.USER_PHONE] ?: "" }

    val userAddressFlow: Flow<String> = context.userDataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it[PreferencesKeys.USER_ADDRESS] ?: "" }

    val paymentUpiFlow: Flow<String> = context.userDataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it[PreferencesKeys.PAYMENT_UPI] ?: "" }

    val paymentCardLast4Flow: Flow<String> = context.userDataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it[PreferencesKeys.PAYMENT_CARD_LAST4] ?: "" }

    val paymentCardNameFlow: Flow<String> = context.userDataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it[PreferencesKeys.PAYMENT_CARD_NAME] ?: "" }

    // Persisted weather city — never resets on logout/login
    val weatherCityFlow: Flow<String> = context.userDataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it[PreferencesKeys.WEATHER_CITY] ?: "" }

    val weatherUseGpsFlow: Flow<Boolean> = context.userDataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it[PreferencesKeys.WEATHER_USE_GPS] ?: false }

    val lastWeatherCityFlow: Flow<String> = context.userDataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it[PreferencesKeys.LAST_WEATHER_CITY] ?: "" }

    val lastWeatherTempFlow: Flow<Float> = context.userDataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it[PreferencesKeys.LAST_WEATHER_TEMP] ?: 0f }

    val lastWeatherDescFlow: Flow<String> = context.userDataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it[PreferencesKeys.LAST_WEATHER_DESC] ?: "" }

    suspend fun saveDarkMode(enabled: Boolean) {
        context.userDataStore.edit { it[PreferencesKeys.DARK_MODE] = enabled }
    }

    suspend fun savePersonalInfo(name: String, phone: String) {
        context.userDataStore.edit { prefs ->
            if (name.isNotBlank()) prefs[PreferencesKeys.USER_NAME] = name.trim()
            if (phone.isNotBlank()) prefs[PreferencesKeys.USER_PHONE] = phone.trim()
        }
    }

    suspend fun saveAddress(address: String) {
        context.userDataStore.edit { it[PreferencesKeys.USER_ADDRESS] = address.trim() }
    }

    suspend fun savePaymentInfo(upiId: String, cardLast4: String, cardName: String) {
        context.userDataStore.edit { prefs ->
            if (upiId.isNotBlank()) prefs[PreferencesKeys.PAYMENT_UPI] = upiId.trim()
            if (cardLast4.isNotBlank()) prefs[PreferencesKeys.PAYMENT_CARD_LAST4] = cardLast4.trim()
            if (cardName.isNotBlank()) prefs[PreferencesKeys.PAYMENT_CARD_NAME] = cardName.trim()
        }
    }

    suspend fun savePasswordHash(newPassword: String) {
        val hash = hashPassword(newPassword)
        context.userDataStore.edit { it[PreferencesKeys.USER_PASSWORD_HASH] = hash }
    }

    /** Save user-chosen city. Pass empty string to switch to GPS mode. */
    suspend fun saveWeatherCity(city: String, useGps: Boolean = false) {
        context.userDataStore.edit { prefs ->
            prefs[PreferencesKeys.WEATHER_CITY] = city.trim()
            prefs[PreferencesKeys.WEATHER_USE_GPS] = useGps
        }
    }

    suspend fun saveWeatherCache(city: String, temp: Float, desc: String) {
        context.userDataStore.edit { prefs ->
            prefs[PreferencesKeys.LAST_WEATHER_CITY] = city
            prefs[PreferencesKeys.LAST_WEATHER_TEMP] = temp
            prefs[PreferencesKeys.LAST_WEATHER_DESC] = desc
        }
    }

    private fun hashPassword(password: String): String {
        val digest = java.security.MessageDigest.getInstance("SHA-256")
        val hashBytes = digest.digest(password.toByteArray(Charsets.UTF_8))
        return hashBytes.joinToString("") { "%02x".format(it) }
    }
}
