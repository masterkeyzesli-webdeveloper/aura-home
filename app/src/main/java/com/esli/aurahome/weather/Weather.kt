package com.esli.aurahome.weather

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import com.esli.aurahome.data.TempUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.roundToInt

enum class WeatherKind { SUN, PARTLY_CLOUDY, CLOUDY, FOG, RAIN, SNOW, STORM }

data class WeatherCondition(val label: String, val kind: WeatherKind)

fun weatherCondition(code: Int): WeatherCondition = when (code) {
    0 -> WeatherCondition("Clear", WeatherKind.SUN)
    1 -> WeatherCondition("Mostly Clear", WeatherKind.PARTLY_CLOUDY)
    2 -> WeatherCondition("Partly Cloudy", WeatherKind.PARTLY_CLOUDY)
    3 -> WeatherCondition("Cloudy", WeatherKind.CLOUDY)
    45, 48 -> WeatherCondition("Fog", WeatherKind.FOG)
    51, 53, 55 -> WeatherCondition("Drizzle", WeatherKind.RAIN)
    56, 57 -> WeatherCondition("Freezing Drizzle", WeatherKind.RAIN)
    61, 63, 65 -> WeatherCondition("Rain", WeatherKind.RAIN)
    66, 67 -> WeatherCondition("Freezing Rain", WeatherKind.RAIN)
    71, 73, 75, 77 -> WeatherCondition("Snow", WeatherKind.SNOW)
    80, 81, 82 -> WeatherCondition("Rain Showers", WeatherKind.RAIN)
    85, 86 -> WeatherCondition("Snow Showers", WeatherKind.SNOW)
    95 -> WeatherCondition("Thunderstorm", WeatherKind.STORM)
    96, 99 -> WeatherCondition("Thunderstorm with Hail", WeatherKind.STORM)
    else -> WeatherCondition("Cloudy", WeatherKind.CLOUDY)
}

data class WeatherData(
    val tempC: Double,
    val feelsLikeC: Double?,
    val code: Int,
    val isDay: Boolean,
    val highC: Double?,
    val lowC: Double?,
    val fetchedAt: Long
)

data class WeatherUiState(
    val data: WeatherData? = null,
    val loading: Boolean = false,
    val needsPermission: Boolean = false,
    val error: String? = null
)

fun convertTemp(celsius: Double, unit: TempUnit): Double =
    if (unit == TempUnit.FAHRENHEIT) celsius * 9.0 / 5.0 + 32.0 else celsius

fun formatTemp(celsius: Double, unit: TempUnit): String =
    "${convertTemp(celsius, unit).roundToInt()}°"

fun formatTempRange(highC: Double?, lowC: Double?, unit: TempUnit): String? {
    val parts = buildList {
        highC?.let { add("H:${formatTemp(it, unit)}") }
        lowC?.let { add("L:${formatTemp(it, unit)}") }
    }
    return parts.takeIf { it.isNotEmpty() }?.joinToString(" ")
}

fun hasLocationPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, android.Manifest.permission.ACCESS_COARSE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED

/** Fetches current conditions from Open-Meteo. No account or API key is needed. */
class WeatherRepository(context: Context) {
    private val appContext = context.applicationContext

    suspend fun fetch(latitude: Double, longitude: Double): WeatherData? = withContext(Dispatchers.IO) {
        val lat = String.format(Locale.US, "%.4f", latitude)
        val lon = String.format(Locale.US, "%.4f", longitude)
        val url = URL(
            "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
                "&current=temperature_2m,apparent_temperature,is_day,weather_code" +
                "&daily=temperature_2m_max,temperature_2m_min&timezone=auto&forecast_days=1"
        )
        val connection = try {
            (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 7_000
                readTimeout = 7_000
                requestMethod = "GET"
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "AuraHome/1.0 (Android)")
            }
        } catch (_: Exception) {
            return@withContext null
        }

        try {
            if (connection.responseCode !in 200..299) return@withContext null
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            parseWeather(body)
        } catch (_: Exception) {
            null
        } finally {
            runCatching { connection.disconnect() }
        }
    }

    private fun parseWeather(body: String): WeatherData? {
        return runCatching {
            val root = JSONObject(body)
            val current = root.getJSONObject("current")
            val daily = root.optJSONObject("daily")
            val high = daily?.optJSONArray("temperature_2m_max")?.optDouble(0, Double.NaN)?.takeIf { !it.isNaN() }
            val low = daily?.optJSONArray("temperature_2m_min")?.optDouble(0, Double.NaN)?.takeIf { !it.isNaN() }
            WeatherData(
                tempC = current.getDouble("temperature_2m"),
                feelsLikeC = current.optDouble("apparent_temperature", Double.NaN).takeIf { !it.isNaN() },
                code = current.optInt("weather_code", 3),
                isDay = current.optInt("is_day", 1) == 1,
                highC = high,
                lowC = low,
                fetchedAt = System.currentTimeMillis()
            )
        }.getOrNull()
    }
}

/** Last successful forecast, kept on the phone so the widget still works offline. */
object WeatherStore {
    private const val KEY = "weather_json"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences("aura_weather", Context.MODE_PRIVATE)

    fun load(context: Context): WeatherData? {
        val raw = prefs(context).getString(KEY, null) ?: return null
        return runCatching {
            val json = JSONObject(raw)
            WeatherData(
                tempC = json.getDouble("tempC"),
                feelsLikeC = json.optDouble("feelsLikeC", Double.NaN).takeIf { !it.isNaN() },
                code = json.optInt("code", 3),
                isDay = json.optBoolean("isDay", true),
                highC = json.optDouble("highC", Double.NaN).takeIf { !it.isNaN() },
                lowC = json.optDouble("lowC", Double.NaN).takeIf { !it.isNaN() },
                fetchedAt = json.optLong("fetchedAt", 0L)
            )
        }.getOrNull()
    }

    fun save(context: Context, data: WeatherData) {
        val json = JSONObject().apply {
            put("tempC", data.tempC)
            data.feelsLikeC?.let { put("feelsLikeC", it) }
            put("code", data.code)
            put("isDay", data.isDay)
            data.highC?.let { put("highC", it) }
            data.lowC?.let { put("lowC", it) }
            put("fetchedAt", data.fetchedAt)
        }
        prefs(context).edit().putString(KEY, json.toString()).apply()
    }
}

/**
 * Gets a coarse location for weather.
 * Uses the freshest last-known fix and, on Android 11+, asks for one fresh fix with a 9 second limit.
 */
@SuppressLint("MissingPermission")
suspend fun currentLocation(context: Context): Location? {
    if (!hasLocationPermission(context)) return null
    val manager = context.applicationContext.getSystemService(LocationManager::class.java) ?: return null

    val providers = listOf(
        LocationManager.NETWORK_PROVIDER,
        LocationManager.GPS_PROVIDER,
        LocationManager.PASSIVE_PROVIDER
    )

    var bestLast: Location? = null
    for (provider in providers) {
        val location = try {
            manager.getLastKnownLocation(provider)
        } catch (_: Exception) {
            null
        }
        if (location != null && (bestLast == null || location.time > bestLast.time)) {
            bestLast = location
        }
    }

    val freshEnough = bestLast != null && System.currentTimeMillis() - bestLast.time < 10 * 60 * 1000
    if (freshEnough) return bestLast

    val enabled = providers.filter { provider ->
        try {
            manager.isProviderEnabled(provider)
        } catch (_: Exception) {
            false
        }
    }
    val provider = enabled.firstOrNull { it == LocationManager.NETWORK_PROVIDER }
        ?: enabled.firstOrNull { it == LocationManager.GPS_PROVIDER }
        ?: return bestLast

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        val fresh = withTimeoutOrNull(9_000) {
            suspendCancellableCoroutine<Location?> { continuation ->
                val cancellation = CancellationSignal()
                continuation.invokeOnCancellation { cancellation.cancel() }
                try {
                    manager.getCurrentLocation(provider, cancellation, context.mainExecutor) { location ->
                        if (continuation.isActive) continuation.resume(location)
                    }
                } catch (_: Exception) {
                    if (continuation.isActive) continuation.resume(null)
                }
            }
        }
        if (fresh != null) return fresh
    }

    return bestLast
}
