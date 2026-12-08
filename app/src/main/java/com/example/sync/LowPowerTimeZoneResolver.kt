package com.example.sync

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.android.gms.tasks.Task
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.TimeZone
import kotlin.coroutines.resume
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject

data class LocationTimeZoneResult(
  val timeZoneId: String,
  val placeName: String?,
  val locationSource: String,
)

/**
 * Resolves the user's current TimeZone using ultra-low-power coarse location
 * (cached lastLocation first, then PRIORITY_LOW_POWER Wi-Fi/Cell fix; zero GPS radio usage).
 */
class LowPowerTimeZoneResolver(private val context: Context) {

  fun hasCoarseLocationPermission(): Boolean {
    return ContextCompat.checkSelfPermission(
      context,
      Manifest.permission.ACCESS_COARSE_LOCATION,
    ) == PackageManager.PERMISSION_GRANTED
  }

  suspend fun detectTimeZone(): Result<LocationTimeZoneResult> {
    if (!hasCoarseLocationPermission()) {
      return Result.failure(SecurityException("Coarse location permission not granted"))
    }

    val (location, sourceLabel) = fetchLowPowerLocation()
      ?: return Result.failure(IllegalStateException("Low-power location unavailable"))

    val tzId = resolveTimeZoneFromCoordinates(location.latitude, location.longitude)
    val placeName = resolveCityName(location.latitude, location.longitude)
      ?: tzId.substringAfterLast('/').replace('_', ' ')

    return Result.success(
      LocationTimeZoneResult(
        timeZoneId = tzId,
        placeName = placeName,
        locationSource = sourceLabel,
      ),
    )
  }

  @SuppressLint("MissingPermission")
  private suspend fun fetchLowPowerLocation(): Pair<Location, String>? {
    val fused = runCatching { LocationServices.getFusedLocationProviderClient(context) }.getOrNull()
    if (fused != null) {
      val cached = withTimeoutOrNull(1500L) { fused.lastLocation.awaitNullable() }
      if (cached != null && isReasonablyFresh(cached)) {
        return cached to "Cached Low-Power"
      }

      val cts = CancellationTokenSource()
      val lowPowerFix = try {
        withTimeoutOrNull(4500L) {
          fused.getCurrentLocation(Priority.PRIORITY_LOW_POWER, cts.token).awaitNullable()
        }
      } finally {
        cts.cancel()
      }
      if (lowPowerFix != null) {
        return lowPowerFix to "Low-Power Wi-Fi/Cell"
      }
    }

    // Fallback to Android LocationManager passive/network providers (no GPS), choosing freshest fix
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
    if (lm != null) {
      val passive = runCatching { lm.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER) }.getOrNull()
      val network = runCatching { lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER) }.getOrNull()
      val best = listOfNotNull(
        passive?.let { it to "Passive Location" },
        network?.let { it to "Network Provider" },
      ).maxByOrNull { it.first.time }
      if (best != null) return best
    }

    return null
  }

  private fun isReasonablyFresh(location: Location): Boolean {
    val ageMs = System.currentTimeMillis() - location.time
    return ageMs in 0L..1_800_000L // 30 minutes
  }

  private suspend fun resolveTimeZoneFromCoordinates(lat: Double, lon: Double): String =
    withContext(Dispatchers.IO) {
      // Query Open-Meteo lightweight timezone lookup (no API key required)
      val remoteTz = runCatching {
        val url = URL(
          String.format(
            Locale.US,
            "https://api.open-meteo.com/v1/forecast?latitude=%.5f&longitude=%.5f&timezone=auto&forecast_days=1",
            lat,
            lon,
          ),
        )
        val conn = (url.openConnection() as HttpURLConnection).apply {
          connectTimeout = 3000
          readTimeout = 3000
        }
        try {
          if (conn.responseCode != HttpURLConnection.HTTP_OK) return@runCatching null
          val body = conn.inputStream.bufferedReader().use { it.readText() }
          val tz = JSONObject(body).optString("timezone", "")
          if (tz.isNotBlank() && AVAILABLE_TZ_IDS.contains(tz)) tz else null
        } finally {
          conn.disconnect()
        }
      }.getOrNull()

      if (remoteTz != null) return@withContext remoteTz

      // Offline longitude solar-offset fallback
      val approxHours = (lon / 15.0).roundToInt().coerceIn(-12, 14)
      val sign = if (approxHours >= 0) "+" else "-"
      val gmtId = String.format(Locale.US, "GMT%s%02d:00", sign, kotlin.math.abs(approxHours))
      gmtId
    }

  @Suppress("DEPRECATION")
  private suspend fun resolveCityName(lat: Double, lon: Double): String? =
    withContext(Dispatchers.IO) {
      if (!Geocoder.isPresent()) return@withContext null
      withTimeoutOrNull(2500L) {
        runCatching {
          val geocoder = Geocoder(context, Locale.getDefault())
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            suspendCancellableCoroutine { cont ->
              geocoder.getFromLocation(
                lat,
                lon,
                1,
                object : Geocoder.GeocodeListener {
                  override fun onGeocode(addresses: MutableList<android.location.Address>) {
                    val addr = addresses.firstOrNull()
                    val name = addr?.locality ?: addr?.subAdminArea ?: addr?.adminArea
                    if (cont.isActive) cont.resume(name)
                  }

                  override fun onError(errorMessage: String?) {
                    if (cont.isActive) cont.resume(null)
                  }
                },
              )
            }
          } else {
            val list = geocoder.getFromLocation(lat, lon, 1)
            val addr = list?.firstOrNull()
            addr?.locality ?: addr?.subAdminArea ?: addr?.adminArea
          }
        }.getOrNull()
      }
    }

  private suspend fun <T> Task<T>.awaitNullable(): T? =
    suspendCancellableCoroutine { cont ->
      addOnSuccessListener { result ->
        if (cont.isActive) cont.resume(result)
      }
      addOnFailureListener {
        if (cont.isActive) cont.resume(null)
      }
      addOnCanceledListener {
        if (cont.isActive) cont.resume(null)
      }
    }

  private companion object {
    val AVAILABLE_TZ_IDS: Set<String> by lazy { TimeZone.getAvailableIDs().toHashSet() }
  }
}
