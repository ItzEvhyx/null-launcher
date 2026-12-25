package com.nullos.launcher.core.system.weather

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import androidx.core.content.ContextCompat
import com.nullos.launcher.core.domain.model.WeatherCondition
import com.nullos.launcher.core.domain.model.WeatherSnapshot
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Optional zero-API-key Open-Meteo weather fetcher.
 * Activates only when coarse location is granted via Just-In-Time Permissions; gracefully shows "—°" otherwise.
 */
@Singleton
class WeatherRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val _weather = MutableStateFlow(WeatherSnapshot())
    val weather: StateFlow<WeatherSnapshot> = _weather.asStateFlow()

    @SuppressLint("MissingPermission")
    suspend fun refreshIfPermitted() = withContext(Dispatchers.IO) {
        val granted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) return@withContext

        val lm = context.getSystemService(LocationManager::class.java) ?: return@withContext
        val loc = runCatching {
            lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                ?: lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
        }.getOrNull() ?: return@withContext

        runCatching {
            val url = URL(
                "https://api.open-meteo.com/v1/forecast?latitude=${loc.latitude}&longitude=${loc.longitude}&current=temperature_2m,weather_code"
            )
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 4500
                readTimeout = 4500
                requestMethod = "GET"
            }
            if (conn.responseCode == 200) {
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val cur = JSONObject(body).getJSONObject("current")
                val temp = cur.getDouble("temperature_2m").toInt()
                val code = cur.optInt("weather_code", 2)
                _weather.value = WeatherSnapshot(
                    temperatureC = temp,
                    condition = mapWmoCode(code),
                )
            }
            conn.disconnect()
        }
    }

    private fun mapWmoCode(code: Int): WeatherCondition = when (code) {
        0 -> WeatherCondition.CLEAR
        1, 2 -> WeatherCondition.PARTLY_CLOUDY
        3, 45, 48 -> WeatherCondition.CLOUDY
        in 51..67, in 80..82 -> WeatherCondition.RAIN
        in 95..99 -> WeatherCondition.STORM
        else -> WeatherCondition.PARTLY_CLOUDY
    }
}
