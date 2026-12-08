package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AlarmItem
import com.example.model.AodClockPosition
import com.example.model.AodClockStyle
import com.example.model.AodOrientationMode
import com.example.model.AodStyle
import com.example.model.AodWallpaperEffect
import com.example.model.AodWallpaperPreset
import com.example.model.ClockCatalogs
import com.example.model.ClockLayout
import com.example.model.ClockThemeConfig
import com.example.model.CornerStyle
import com.example.model.DialShape
import com.example.model.FontPersonality
import com.example.model.HandStyle
import com.example.model.LockscreenShortcut
import com.example.model.PaletteScheme
import com.example.model.SurfaceMode
import com.example.model.SweepMode
import com.example.model.WorldCity
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

private val Context.chronosDataStore by preferencesDataStore(name = "chronos_preferences")

class ClockPreferencesRepository(private val context: Context) {

  private object Keys {
    val THEME_JSON = stringPreferencesKey("m3e_clock_theme")
    val CITIES_JSON = stringPreferencesKey("m3e_world_cities")
    val ALARMS_JSON = stringPreferencesKey("m3e_alarms")
  }

  private val customWallpaperFile: File
    get() = File(context.filesDir, "custom_aod_wallpaper.jpg")

  val themeFlow: Flow<ClockThemeConfig> = context.chronosDataStore.data.map { prefs ->
    val raw = prefs[Keys.THEME_JSON]
    if (raw.isNullOrBlank()) ClockThemeConfig()
    else parseThemeJson(raw).getOrDefault(ClockThemeConfig())
  }

  val worldCitiesFlow: Flow<List<WorldCity>> = context.chronosDataStore.data.map { prefs ->
    val raw = prefs[Keys.CITIES_JSON]
    if (raw.isNullOrBlank()) ClockCatalogs.DEFAULT_CITIES
    else parseCitiesJson(raw)
  }

  val alarmsFlow: Flow<List<AlarmItem>> = context.chronosDataStore.data.map { prefs ->
    val raw = prefs[Keys.ALARMS_JSON]
    if (raw.isNullOrBlank()) ClockCatalogs.DEFAULT_ALARMS
    else parseAlarmsJson(raw)
  }

  suspend fun saveTheme(config: ClockThemeConfig) {
    context.chronosDataStore.edit { prefs ->
      prefs[Keys.THEME_JSON] = encodeThemeJson(config)
    }
  }

  suspend fun saveCustomAodWallpaper(uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
    runCatching {
      val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      context.contentResolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, boundsOpts)
      } ?: error("Unable to open image")

      val maxDim = max(boundsOpts.outWidth, boundsOpts.outHeight).coerceAtLeast(1)
      var sampleSize = 1
      while (maxDim / sampleSize > 1920) {
        sampleSize *= 2
      }

      val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
      val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, decodeOpts)
      } ?: error("Unable to decode image")

      val orientation = runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
          ExifInterface(stream).getAttributeInt(
            ExifInterface.TAG_ORIENTATION,
            ExifInterface.ORIENTATION_NORMAL,
          )
        }
      }.getOrNull() ?: ExifInterface.ORIENTATION_NORMAL

      val oriented = applyExifOrientation(decoded, orientation)
      val tempFile = File(context.filesDir, "custom_aod_wallpaper.tmp")
      try {
        FileOutputStream(tempFile).use { out ->
          oriented.compress(Bitmap.CompressFormat.JPEG, 88, out)
        }
        if (customWallpaperFile.exists()) customWallpaperFile.delete()
        if (!tempFile.renameTo(customWallpaperFile)) {
          tempFile.copyTo(customWallpaperFile, overwrite = true)
          tempFile.delete()
        }
      } finally {
        if (oriented !== decoded) oriented.recycle()
        decoded.recycle()
        if (tempFile.exists()) tempFile.delete()
      }
      Unit
    }
  }

  private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
    val matrix = Matrix()
    when (orientation) {
      ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
      ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
      ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
      ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
      ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
      ExifInterface.ORIENTATION_TRANSPOSE -> {
        matrix.postRotate(90f)
        matrix.postScale(-1f, 1f)
      }
      ExifInterface.ORIENTATION_TRANSVERSE -> {
        matrix.postRotate(270f)
        matrix.postScale(-1f, 1f)
      }
      else -> return bitmap
    }
    return runCatching {
      Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }.getOrDefault(bitmap)
  }

  suspend fun loadCustomAodWallpaperBitmap(): Bitmap? = withContext(Dispatchers.IO) {
    val file = customWallpaperFile
    if (!file.exists() || file.length() == 0L) return@withContext null
    runCatching {
      val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      BitmapFactory.decodeFile(file.absolutePath, bounds)
      val maxDim = max(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
      var sampleSize = 1
      while (maxDim / sampleSize > 1920) {
        sampleSize *= 2
      }
      BitmapFactory.decodeFile(
        file.absolutePath,
        BitmapFactory.Options().apply { inSampleSize = sampleSize },
      )
    }.getOrNull()
  }

  suspend fun saveWorldCities(cities: List<WorldCity>) {
    context.chronosDataStore.edit { prefs ->
      val arr = JSONArray()
      cities.forEach { city ->
        arr.put(
          JSONObject().apply {
            put("name", city.name)
            put("tz", city.timeZoneId)
          },
        )
      }
      prefs[Keys.CITIES_JSON] = arr.toString()
    }
  }

  suspend fun saveAlarms(alarms: List<AlarmItem>) {
    context.chronosDataStore.edit { prefs ->
      val arr = JSONArray()
      alarms.forEach { alarm ->
        val daysArr = JSONArray()
        alarm.days.forEach { daysArr.put(it) }
        arr.put(
          JSONObject().apply {
            put("id", alarm.id)
            put("hour", alarm.hour)
            put("minute", alarm.minute)
            put("label", alarm.label)
            put("days", daysArr)
            put("enabled", alarm.enabled)
          },
        )
      }
      prefs[Keys.ALARMS_JSON] = arr.toString()
    }
  }

  fun encodeThemeJson(config: ClockThemeConfig): String {
    return JSONObject()
      .apply {
        put("customAppName", config.customAppName)
        put("seedColor", config.seedColorHex)
        put("scheme", config.scheme.id)
        put("surface", config.surface.id)
        put("shape", config.shape.id)
        put("layout", config.layout.id)
        put("handStyle", config.handStyle.id)
        put("sweepMode", config.sweepMode.id)
        put("font", config.font.id)
        put("weight", config.clockWeight)
        put("roundness", config.roundness.id)
        put("use24h", config.use24h)
        put("showAmPm", config.showAmPm)
        put("showSeconds", config.showSeconds)
        put("showNumbers", config.showNumbers)
        put("alarmTone", config.alarmTone)
        put("autoInternetTime", config.autoInternetTime)
        put("autoTimeZone", config.autoTimeZone)
        put("aodOrientation", config.aodOrientation.id)
        put("aodStyle", config.aodStyle.id)
        put("aodClockStyle", config.aodClockStyle.id)
        put("aodClockPosition", config.aodClockPosition.id)
        put("aodClockScale", config.aodClockScale.toDouble())
        put("aodClockWeight", config.aodClockWeight)
        put("aodClockOffsetY", config.aodClockOffsetY.toDouble())
        put("aodAdaptToWallpaper", config.aodAdaptToWallpaper)
        put("aodColorPaletteIndex", config.aodColorPaletteIndex)
        put("aodWallpaper", config.aodWallpaper.id)
        put("aodWallpaperEffect", config.aodWallpaperEffect.id)
        put("aodHasCustomWallpaper", config.aodHasCustomWallpaper)
        put("aodWallpaperBrightness", config.aodWallpaperBrightness.toDouble())
        put("aodNightRedMode", config.aodNightRedMode)
        put("aodKeepScreenOn", config.aodKeepScreenOn)
        put("aodShowNextAlarmWidget", config.aodShowNextAlarmWidget)
        put("aodShowWorldCityWidget", config.aodShowWorldCityWidget)
        put("aodLeftShortcut", config.aodLeftShortcut.id)
        put("aodRightShortcut", config.aodRightShortcut.id)
      }
      .toString(2)
  }

  fun parseThemeJson(raw: String): Result<ClockThemeConfig> = runCatching {
    val obj = JSONObject(raw)
    val defaults = ClockThemeConfig()
    val seedHex = obj.optNonNullString("seedColor", defaults.seedColorHex).let { hex ->
      if (Regex("^#[0-9A-Fa-f]{6}$").matches(hex)) hex.uppercase() else defaults.seedColorHex
    }
    val parsedAppName = obj.optNonNullString("customAppName", defaults.customAppName)
      .trim()
      .take(36)
      .ifBlank { defaults.customAppName }
    ClockThemeConfig(
      customAppName = parsedAppName,
      seedColorHex = seedHex,
      scheme = PaletteScheme.fromId(obj.optNonNullString("scheme", defaults.scheme.id)),
      surface = SurfaceMode.fromId(obj.optNonNullString("surface", defaults.surface.id)),
      shape = DialShape.fromId(obj.optNonNullString("shape", defaults.shape.id)),
      layout = ClockLayout.fromId(obj.optNonNullString("layout", defaults.layout.id)),
      handStyle = HandStyle.fromId(obj.optNonNullString("handStyle", defaults.handStyle.id)),
      sweepMode = SweepMode.fromId(obj.optNonNullString("sweepMode", defaults.sweepMode.id)),
      font = FontPersonality.fromId(obj.optNonNullString("font", defaults.font.id)),
      clockWeight = obj.optInt("weight", defaults.clockWeight).coerceIn(300, 900),
      roundness = CornerStyle.fromId(obj.optNonNullString("roundness", defaults.roundness.id)),
      use24h = obj.optBoolean("use24h", defaults.use24h),
      showAmPm = obj.optBoolean("showAmPm", defaults.showAmPm),
      showSeconds = obj.optBoolean("showSeconds", defaults.showSeconds),
      showNumbers = obj.optBoolean("showNumbers", defaults.showNumbers),
      alarmTone = obj.optNonNullString("alarmTone", defaults.alarmTone),
      autoInternetTime = obj.optBoolean("autoInternetTime", defaults.autoInternetTime),
      autoTimeZone = obj.optBoolean("autoTimeZone", defaults.autoTimeZone),
      aodOrientation = AodOrientationMode.fromId(obj.optNonNullString("aodOrientation", defaults.aodOrientation.id)),
      aodStyle = AodStyle.fromId(obj.optNonNullString("aodStyle", defaults.aodStyle.id)),
      aodClockStyle = AodClockStyle.fromId(obj.optNonNullString("aodClockStyle", defaults.aodClockStyle.id)),
      aodClockPosition = AodClockPosition.fromId(obj.optNonNullString("aodClockPosition", defaults.aodClockPosition.id)),
      aodClockScale = obj.optDouble("aodClockScale", defaults.aodClockScale.toDouble())
        .toFloat()
        .coerceIn(0.72f, 1.35f),
      aodClockWeight = obj.optInt("aodClockWeight", defaults.aodClockWeight).coerceIn(300, 900),
      aodClockOffsetY = obj.optDouble("aodClockOffsetY", defaults.aodClockOffsetY.toDouble())
        .toFloat()
        .coerceIn(-48f, 48f),
      aodAdaptToWallpaper = obj.optBoolean("aodAdaptToWallpaper", defaults.aodAdaptToWallpaper),
      aodColorPaletteIndex = obj.optInt("aodColorPaletteIndex", defaults.aodColorPaletteIndex).coerceIn(-1, 4),
      aodWallpaper = AodWallpaperPreset.fromId(obj.optNonNullString("aodWallpaper", defaults.aodWallpaper.id)),
      aodWallpaperEffect = AodWallpaperEffect.fromId(obj.optNonNullString("aodWallpaperEffect", defaults.aodWallpaperEffect.id)),
      aodHasCustomWallpaper = obj.optBoolean("aodHasCustomWallpaper", defaults.aodHasCustomWallpaper),
      aodWallpaperBrightness = obj.optDouble("aodWallpaperBrightness", defaults.aodWallpaperBrightness.toDouble())
        .toFloat()
        .coerceIn(0.10f, 0.85f),
      aodNightRedMode = obj.optBoolean("aodNightRedMode", defaults.aodNightRedMode),
      aodKeepScreenOn = obj.optBoolean("aodKeepScreenOn", defaults.aodKeepScreenOn),
      aodShowNextAlarmWidget = obj.optBoolean("aodShowNextAlarmWidget", defaults.aodShowNextAlarmWidget),
      aodShowWorldCityWidget = obj.optBoolean("aodShowWorldCityWidget", defaults.aodShowWorldCityWidget),
      aodLeftShortcut = LockscreenShortcut.fromId(obj.optNonNullString("aodLeftShortcut", defaults.aodLeftShortcut.id)),
      aodRightShortcut = LockscreenShortcut.fromId(obj.optNonNullString("aodRightShortcut", defaults.aodRightShortcut.id)),
    )
  }

  private fun JSONObject.optNonNullString(key: String, fallback: String): String {
    if (!has(key) || isNull(key)) return fallback
    return optString(key, fallback)
  }

  private fun parseCitiesJson(raw: String): List<WorldCity> =
    runCatching {
      val arr = JSONArray(raw)
      buildList {
        for (i in 0 until arr.length()) {
          val o = arr.getJSONObject(i)
          add(WorldCity(name = o.getString("name"), timeZoneId = o.getString("tz")))
        }
      }
    }.getOrDefault(ClockCatalogs.DEFAULT_CITIES)

  private fun parseAlarmsJson(raw: String): List<AlarmItem> =
    runCatching {
      val arr = JSONArray(raw)
      buildList {
        for (i in 0 until arr.length()) {
          val o = arr.getJSONObject(i)
          val daysJson = o.optJSONArray("days") ?: JSONArray()
          val days = buildList {
            for (d in 0 until daysJson.length()) {
              add(daysJson.getInt(d).coerceIn(0, 6))
            }
          }
          add(
            AlarmItem(
              id = o.getLong("id"),
              hour = o.getInt("hour").coerceIn(0, 23),
              minute = o.getInt("minute").coerceIn(0, 59),
              label = o.optNonNullString("label", "Alarm"),
              days = days.distinct().sorted(),
              enabled = o.optBoolean("enabled", true),
            ),
          )
        }
      }
    }.getOrDefault(ClockCatalogs.DEFAULT_ALARMS)
}
