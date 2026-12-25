package com.example.util

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import android.os.Looper
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

data class ResolvedLocationTimeZone(
    val timeZoneId: String,
    val placeLabel: String,
    val utcOffsetLabel: String,
    val fromGps: Boolean
) {
    fun toTimeZone(): TimeZone = TimeZone.getTimeZone(timeZoneId)
}

/**
 * Resolves the user's real geographic timezone from device GPS / network location so match
 * kickoff times and Yesterday/Today/Tomorrow boundaries are exact to the user's physical location.
 */
object LocationTimeZoneHelper {

    private const val PREFS = "location_tz_prefs"
    private const val KEY_TZ_ID = "tz_id"
    private const val KEY_PLACE = "place_label"

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(7, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    fun hasLocationPermission(context: Context): Boolean {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    fun getCachedLocationTimeZone(context: Context): ResolvedLocationTimeZone? {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val tzId = prefs.getString(KEY_TZ_ID, null)?.takeIf { it.isNotBlank() } ?: return null
        val place = prefs.getString(KEY_PLACE, null)?.takeIf { it.isNotBlank() } ?: shortCityFromTz(tzId)
        val tz = TimeZone.getTimeZone(tzId)
        return ResolvedLocationTimeZone(
            timeZoneId = tzId,
            placeLabel = place,
            utcOffsetLabel = formatUtcOffset(tz),
            fromGps = true
        )
    }

    fun formatUtcOffset(tz: TimeZone, nowMs: Long = System.currentTimeMillis()): String {
        val offsetMs = tz.getOffset(nowMs)
        val sign = if (offsetMs >= 0) "+" else "-"
        val absMin = kotlin.math.abs(offsetMs) / 60_000
        val hours = absMin / 60
        val mins = absMin % 60
        return if (mins == 0) "GMT$sign$hours" else String.format(Locale.US, "GMT%s%d:%02d", sign, hours, mins)
    }

    private fun shortCityFromTz(tzId: String): String {
        return tzId.substringAfterLast('/').replace('_', ' ').ifBlank { tzId }
    }

    suspend fun resolveFromDeviceLocation(context: Context): ResolvedLocationTimeZone? =
        withContext(Dispatchers.IO) {
            if (!hasLocationPermission(context)) return@withContext null
            val location = getBestCurrentLocation(context) ?: return@withContext null

            val tzId = fetchTimeZoneId(location.latitude, location.longitude)
                ?: TimeZone.getDefault().id
            val tz = TimeZone.getTimeZone(tzId)
            val city = resolveCityName(context, location.latitude, location.longitude)
                ?: shortCityFromTz(tzId)

            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_TZ_ID, tzId)
                .putString(KEY_PLACE, city)
                .apply()

            ResolvedLocationTimeZone(
                timeZoneId = tzId,
                placeLabel = city,
                utcOffsetLabel = formatUtcOffset(tz),
                fromGps = true
            )
        }

    @SuppressLint("MissingPermission")
    private suspend fun getBestCurrentLocation(context: Context): Location? {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        )

        var bestLast: Location? = null
        for (p in providers) {
            val loc = try {
                lm.getLastKnownLocation(p)
            } catch (_: SecurityException) {
                null
            } catch (_: Exception) {
                null
            }
            if (loc != null) {
                val isNewer = bestLast == null || loc.time > bestLast.time
                val isRecentEnough = (System.currentTimeMillis() - loc.time) < 30 * 60_000L
                if (isNewer && isRecentEnough) {
                    bestLast = loc
                } else if (bestLast == null) {
                    bestLast = loc
                }
            }
        }

        // If we already have a fresh fix (< 10 min), return it immediately for instant UX
        if (bestLast != null && (System.currentTimeMillis() - bestLast.time) < 10 * 60_000L) {
            return bestLast
        }

        // Otherwise attempt a live single fix with an 8-second timeout
        val liveProvider = when {
            isProviderEnabled(lm, LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
            isProviderEnabled(lm, LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
            else -> null
        } ?: return bestLast

        val fresh = withTimeoutOrNull(8_000L) {
            requestSingleLocation(context, lm, liveProvider)
        }
        return fresh ?: bestLast
    }

    private fun isProviderEnabled(lm: LocationManager, provider: String): Boolean = try {
        lm.isProviderEnabled(provider)
    } catch (_: Exception) {
        false
    }

    @SuppressLint("MissingPermission")
    private suspend fun requestSingleLocation(
        context: Context,
        lm: LocationManager,
        provider: String
    ): Location? = suspendCancellableCoroutine { cont ->
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val signal = CancellationSignal()
            cont.invokeOnCancellation { signal.cancel() }
            try {
                lm.getCurrentLocation(provider, signal, ContextCompat.getMainExecutor(context)) { loc ->
                    if (cont.isActive) cont.resume(loc)
                }
            } catch (_: Exception) {
                if (cont.isActive) cont.resume(null)
            }
        } else {
            val listener = object : LocationListener {
                override fun onLocationChanged(location: Location) {
                    try {
                        lm.removeUpdates(this)
                    } catch (_: Exception) {
                    }
                    if (cont.isActive) cont.resume(location)
                }

                override fun onProviderDisabled(provider: String) {
                    if (cont.isActive) cont.resume(null)
                }
            }
            cont.invokeOnCancellation {
                try {
                    lm.removeUpdates(listener)
                } catch (_: Exception) {
                }
            }
            try {
                @Suppress("DEPRECATION")
                lm.requestSingleUpdate(provider, listener, Looper.getMainLooper())
            } catch (_: Exception) {
                if (cont.isActive) cont.resume(null)
            }
        }
    }

    private fun fetchTimeZoneId(lat: Double, lon: Double): String? {
        val urls = listOf(
            "https://timeapi.io/api/time/current/coordinate?latitude=$lat&longitude=$lon" to "timeZone",
            "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&timezone=auto&current=temperature_2m" to "timezone"
        )
        for ((url, key) in urls) {
            try {
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", "ChannelSINO/1.0")
                    .header("Accept", "application/json")
                    .build()
                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) continue
                    val body = resp.body?.string() ?: continue
                    val tz = JSONObject(body).optString(key, "").trim()
                    if (tz.isNotBlank() && tz != "null") return tz
                }
            } catch (_: Exception) {
            }
        }
        return null
    }

    @Suppress("DEPRECATION")
    private fun resolveCityName(context: Context, lat: Double, lon: Double): String? {
        return try {
            if (!Geocoder.isPresent()) return null
            val geocoder = Geocoder(context, Locale.getDefault())
            val results = geocoder.getFromLocation(lat, lon, 1)
            val addr = results?.firstOrNull() ?: return null
            addr.locality
                ?: addr.subAdminArea
                ?: addr.adminArea
                ?: addr.countryName
        } catch (_: Exception) {
            null
        }
    }
}
