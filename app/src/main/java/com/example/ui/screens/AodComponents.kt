package com.example.ui.screens

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.BatteryManager
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.AlarmItem
import com.example.model.AodClockPosition
import com.example.model.AodClockStyle
import com.example.model.AodStyle
import com.example.model.AodWallpaperEffect
import com.example.model.AodWallpaperPreset
import com.example.model.BatteryStatus
import com.example.model.ClockThemeConfig
import com.example.model.LockscreenShortcut
import com.example.model.WorldCity
import com.example.ui.theme.InstrumentSerifFamily
import com.example.ui.theme.OutfitFamily
import com.example.ui.theme.RobotoFlexFamily
import com.example.ui.theme.clockFontWeightFor
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext

internal val NightStandByRed = Color(0xFFFF453A)
internal val NightStandByRedMuted = Color(0xFFB8322A)

data class AdaptiveWallpaperPalette(
  val softTintPrimary: Color = Color(0xFFF6FBF8),
  val dominantAccent: Color = Color(0xFF3DDB82),
  val surfaceAura: Color = Color(0xFF0E4A29),
  val swatches: List<Color> = listOf(
    Color(0xFF3DDB82),
    Color(0xFF8CD8FF),
    Color(0xFFFFB685),
    Color(0xFFD5B8FF),
  ),
  val recommendedScrimAlpha: Float = 0.44f,
)

data class AodResolvedColors(
  val primaryText: Color,
  val secondaryText: Color,
  val accent: Color,
  val surfaceAura: Color,
  val scrimAlpha: Float,
)

@Composable
fun rememberBatteryStatus(): BatteryStatus {
  val context = LocalContext.current
  val batteryFilter = remember { IntentFilter(Intent.ACTION_BATTERY_CHANGED) }
  var battery by remember { mutableStateOf(BatteryStatus()) }

  DisposableEffect(context) {
    val receiver = object : BroadcastReceiver() {
      override fun onReceive(ctx: Context?, intent: Intent?) {
        battery = readBatteryIntent(intent)
      }
    }
    val initial = context.registerReceiver(receiver, batteryFilter)
    battery = readBatteryIntent(initial)
    onDispose {
      runCatching { context.unregisterReceiver(receiver) }
    }
  }
  return battery
}

private fun readBatteryIntent(intent: Intent?): BatteryStatus {
  if (intent == null) return BatteryStatus()
  val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
  val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
  val pct = if (level >= 0) ((level * 100f) / scale).roundToInt().coerceIn(0, 100) else 100
  val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
  val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
    status == BatteryManager.BATTERY_STATUS_FULL
  return BatteryStatus(percent = pct, isCharging = charging)
}

@Composable
fun rememberAdaptiveWallpaperPalette(
  preset: AodWallpaperPreset,
  customBitmap: Bitmap?,
  fallbackAccent: Color,
): AdaptiveWallpaperPalette {
  val context = LocalContext.current
  var palette by remember {
    mutableStateOf(
      AdaptiveWallpaperPalette(
        dominantAccent = fallbackAccent,
        surfaceAura = fallbackAccent.copy(alpha = 0.45f),
      ),
    )
  }

  LaunchedEffect(preset, customBitmap, fallbackAccent) {
    if (preset == AodWallpaperPreset.PURE_BLACK) {
      palette = AdaptiveWallpaperPalette(
        softTintPrimary = Color.White.copy(alpha = 0.94f),
        dominantAccent = fallbackAccent,
        surfaceAura = Color.Black,
        swatches = listOf(
          fallbackAccent,
          Color(0xFF7DD3FC),
          Color(0xFFC4B5FD),
          Color(0xFFFDE68A),
        ),
        recommendedScrimAlpha = 0f,
      )
      return@LaunchedEffect
    }

    val extracted = withContext(Dispatchers.Default) {
      val drawableRes = when (preset) {
        AodWallpaperPreset.DOOMSDAY_NEBULA -> R.drawable.img_aod_doomsday_nebula
        AodWallpaperPreset.EMERALD_AURORA -> R.drawable.img_aod_emerald_aurora
        AodWallpaperPreset.OBSIDIAN_RIDGE -> R.drawable.img_aod_obsidian_ridge
        AodWallpaperPreset.CUSTOM_PHOTO, AodWallpaperPreset.PURE_BLACK -> null
      }
      val sourceBitmap = when {
        preset == AodWallpaperPreset.CUSTOM_PHOTO && customBitmap != null -> customBitmap
        drawableRes != null -> BitmapFactory.decodeResource(
          context.resources,
          drawableRes,
          BitmapFactory.Options().apply { inSampleSize = 16 },
        )
        preset == AodWallpaperPreset.CUSTOM_PHOTO -> BitmapFactory.decodeResource(
          context.resources,
          R.drawable.img_aod_doomsday_nebula,
          BitmapFactory.Options().apply { inSampleSize = 16 },
        )
        else -> null
      }

      if (sourceBitmap == null) return@withContext null

      val shouldRecycleSource = !(preset == AodWallpaperPreset.CUSTOM_PHOTO && customBitmap != null)
      val scaled = try {
        Bitmap.createScaledBitmap(sourceBitmap, 24, 24, true)
      } finally {
        if (shouldRecycleSource) sourceBitmap.recycle()
      }

      try {
        extractPaletteFromSampledBitmap(scaled)
      } finally {
        if (scaled !== sourceBitmap) scaled.recycle()
      }
    }

    if (extracted != null) {
      palette = extracted
    }
  }

  return palette
}

private fun extractPaletteFromSampledBitmap(bitmap: Bitmap): AdaptiveWallpaperPalette {
  val width = bitmap.width
  val height = bitmap.height
  val pixels = IntArray(width * height)
  bitmap.getPixels(pixels, 0, width, 0, 0, width, height)

  val hsv = FloatArray(3)
  val hueScores = FloatArray(24)
  val hueSatSum = FloatArray(24)
  val hueCount = IntArray(24)
  var luminanceSum = 0f

  for (pixel in pixels) {
    val r = ((pixel ushr 16) and 0xFF) / 255f
    val g = ((pixel ushr 8) and 0xFF) / 255f
    val b = (pixel and 0xFF) / 255f
    luminanceSum += (0.2126f * r + 0.7152f * g + 0.0722f * b)

    android.graphics.Color.colorToHSV(pixel, hsv)
    val hue = hsv[0]
    val sat = hsv[1]
    val valBright = hsv[2]
    if (valBright >= 0.14f && !(valBright > 0.96f && sat < 0.08f)) {
      val bucket = ((hue / 15f).toInt()).coerceIn(0, 23)
      val weight = (sat * 1.4f + 0.15f) * (0.35f + valBright)
      hueScores[bucket] += weight
      hueSatSum[bucket] += sat
      hueCount[bucket] += 1
    }
  }

  val rankedBuckets = (0 until 24).sortedByDescending { hueScores[it] }
  val bestBucket = rankedBuckets.firstOrNull() ?: 0
  val avgLuminance = (luminanceSum / pixels.size.coerceAtLeast(1)).coerceIn(0f, 1f)
  val bestHue = (bestBucket * 15f) + 7.5f
  val avgSat = if (hueCount[bestBucket] > 0) (hueSatSum[bestBucket] / hueCount[bestBucket]) else 0.45f

  val accentInt = android.graphics.Color.HSVToColor(
    floatArrayOf(bestHue, avgSat.coerceIn(0.55f, 0.92f), 0.95f),
  )
  val primaryInt = android.graphics.Color.HSVToColor(
    floatArrayOf(bestHue, (avgSat * 0.22f).coerceIn(0.05f, 0.22f), 0.98f),
  )
  val auraInt = android.graphics.Color.HSVToColor(
    floatArrayOf(bestHue, avgSat.coerceIn(0.58f, 0.95f), 0.44f),
  )

  val secondBucket = rankedBuckets.firstOrNull { kotlin.math.abs(it - bestBucket) >= 3 && hueScores[it] > 0f }
    ?: ((bestBucket + 3) % 24)
  val secondHue = (secondBucket * 15f) + 7.5f
  val complementHue = (bestHue + 150f) % 360f
  val pastelHue = (bestHue + 35f) % 360f

  val swatches = listOf(
    Color(accentInt),
    Color(android.graphics.Color.HSVToColor(floatArrayOf(secondHue, 0.72f, 0.96f))),
    Color(android.graphics.Color.HSVToColor(floatArrayOf(complementHue, 0.65f, 0.95f))),
    Color(android.graphics.Color.HSVToColor(floatArrayOf(pastelHue, 0.36f, 0.98f))),
  )

  return AdaptiveWallpaperPalette(
    softTintPrimary = Color(primaryInt),
    dominantAccent = Color(accentInt),
    surfaceAura = Color(auraInt),
    swatches = swatches,
    recommendedScrimAlpha = (0.28f + avgLuminance * 0.42f).coerceIn(0.24f, 0.68f),
  )
}

@Composable
fun rememberAodColors(
  theme: ClockThemeConfig,
  wallpaperPalette: AdaptiveWallpaperPalette,
): AodResolvedColors {
  val scheme = MaterialTheme.colorScheme
  val pureOled = theme.aodStyle == AodStyle.OLED_MINIMAL || theme.aodWallpaper == AodWallpaperPreset.PURE_BLACK
  val selectedSwatch = if (theme.aodColorPaletteIndex in wallpaperPalette.swatches.indices) {
    wallpaperPalette.swatches[theme.aodColorPaletteIndex]
  } else {
    wallpaperPalette.dominantAccent
  }
  val forceCrispWhite = theme.aodColorPaletteIndex == 4 || !theme.aodAdaptToWallpaper

  val primaryTarget = when {
    theme.aodNightRedMode -> NightStandByRed
    pureOled -> Color.White.copy(alpha = 0.94f)
    forceCrispWhite -> Color.White.copy(alpha = 0.96f)
    theme.aodColorPaletteIndex in wallpaperPalette.swatches.indices ->
      selectedSwatch.copy(alpha = 0.96f)
    else -> wallpaperPalette.softTintPrimary
  }
  val secondaryTarget = when {
    theme.aodNightRedMode -> NightStandByRedMuted
    pureOled || forceCrispWhite -> Color.White.copy(alpha = 0.78f)
    else -> primaryTarget.copy(alpha = 0.80f)
  }
  val accentTarget = when {
    theme.aodNightRedMode -> NightStandByRed
    !pureOled && theme.aodAdaptToWallpaper -> selectedSwatch
    else -> scheme.primary
  }
  val auraTarget = when {
    theme.aodNightRedMode -> Color(0xFF440A08)
    !pureOled && theme.aodAdaptToWallpaper -> selectedSwatch.copy(alpha = 0.55f)
    else -> scheme.primary
  }

  val animSpec = spring<Color>(stiffness = Spring.StiffnessMediumLow)
  val p by animateColorAsState(primaryTarget, animSpec, label = "aod_p")
  val s by animateColorAsState(secondaryTarget, animSpec, label = "aod_s")
  val a by animateColorAsState(accentTarget, animSpec, label = "aod_a")
  val aura by animateColorAsState(auraTarget, animSpec, label = "aod_aura")

  return AodResolvedColors(
    primaryText = p,
    secondaryText = s,
    accent = a,
    surfaceAura = aura,
    scrimAlpha = wallpaperPalette.recommendedScrimAlpha,
  )
}

@Composable
private fun rememberBlurredWallpaperBitmap(
  enabled: Boolean,
  preset: AodWallpaperPreset,
  customBitmap: Bitmap?,
): ImageBitmap? {
  val context = LocalContext.current
  var blurred by remember(enabled, preset, customBitmap) { mutableStateOf<ImageBitmap?>(null) }

  LaunchedEffect(enabled, preset, customBitmap) {
    if (!enabled || preset == AodWallpaperPreset.PURE_BLACK) {
      blurred = null
      return@LaunchedEffect
    }
    blurred = withContext(Dispatchers.Default) {
      val drawableRes = when (preset) {
        AodWallpaperPreset.DOOMSDAY_NEBULA -> R.drawable.img_aod_doomsday_nebula
        AodWallpaperPreset.EMERALD_AURORA -> R.drawable.img_aod_emerald_aurora
        AodWallpaperPreset.OBSIDIAN_RIDGE -> R.drawable.img_aod_obsidian_ridge
        AodWallpaperPreset.CUSTOM_PHOTO, AodWallpaperPreset.PURE_BLACK -> null
      }
      val src = when {
        preset == AodWallpaperPreset.CUSTOM_PHOTO && customBitmap != null -> customBitmap
        drawableRes != null -> BitmapFactory.decodeResource(
          context.resources,
          drawableRes,
          BitmapFactory.Options().apply { inSampleSize = 8 },
        )
        preset == AodWallpaperPreset.CUSTOM_PHOTO -> BitmapFactory.decodeResource(
          context.resources,
          R.drawable.img_aod_doomsday_nebula,
          BitmapFactory.Options().apply { inSampleSize = 8 },
        )
        else -> null
      } ?: return@withContext null

      val recycleSrc = !(preset == AodWallpaperPreset.CUSTOM_PHOTO && customBitmap != null)
      val targetW = 144
      val targetH = ((src.height.toFloat() / src.width.coerceAtLeast(1)) * targetW)
        .roundToInt()
        .coerceIn(72, 260)
      val downsampled = try {
        Bitmap.createScaledBitmap(src, targetW, targetH, true)
      } finally {
        if (recycleSrc) src.recycle()
      }
      try {
        fastBoxBlurBitmap(downsampled, radius = 6, passes = 2).asImageBitmap()
      } finally {
        if (downsampled !== src) downsampled.recycle()
      }
    }
  }
  return blurred
}

private fun fastBoxBlurBitmap(source: Bitmap, radius: Int, passes: Int): Bitmap {
  val w = source.width
  val h = source.height
  val count = w * h
  var current = IntArray(count)
  var scratch = IntArray(count)
  source.getPixels(current, 0, w, 0, 0, w, h)
  val window = radius * 2 + 1

  repeat(passes) {
    // Horizontal pass
    for (y in 0 until h) {
      val rowOffset = y * w
      var rSum = 0
      var gSum = 0
      var bSum = 0
      for (k in -radius..radius) {
        val px = current[rowOffset + k.coerceIn(0, w - 1)]
        rSum += (px ushr 16) and 0xFF
        gSum += (px ushr 8) and 0xFF
        bSum += px and 0xFF
      }
      for (x in 0 until w) {
        scratch[rowOffset + x] = (0xFF shl 24) or
          ((rSum / window) shl 16) or
          ((gSum / window) shl 8) or
          (bSum / window)
        val removeIdx = (x - radius).coerceIn(0, w - 1)
        val addIdx = (x + radius + 1).coerceIn(0, w - 1)
        val remPx = current[rowOffset + removeIdx]
        val addPx = current[rowOffset + addIdx]
        rSum += ((addPx ushr 16) and 0xFF) - ((remPx ushr 16) and 0xFF)
        gSum += ((addPx ushr 8) and 0xFF) - ((remPx ushr 8) and 0xFF)
        bSum += (addPx and 0xFF) - (remPx and 0xFF)
      }
    }

    // Vertical pass
    for (x in 0 until w) {
      var rSum = 0
      var gSum = 0
      var bSum = 0
      for (k in -radius..radius) {
        val px = scratch[k.coerceIn(0, h - 1) * w + x]
        rSum += (px ushr 16) and 0xFF
        gSum += (px ushr 8) and 0xFF
        bSum += px and 0xFF
      }
      for (y in 0 until h) {
        current[y * w + x] = (0xFF shl 24) or
          ((rSum / window) shl 16) or
          ((gSum / window) shl 8) or
          (bSum / window)
        val removeIdx = (y - radius).coerceIn(0, h - 1) * w + x
        val addIdx = (y + radius + 1).coerceIn(0, h - 1) * w + x
        val remPx = scratch[removeIdx]
        val addPx = scratch[addIdx]
        rSum += ((addPx ushr 16) and 0xFF) - ((remPx ushr 16) and 0xFF)
        gSum += ((addPx ushr 8) and 0xFF) - ((remPx ushr 8) and 0xFF)
        bSum += (addPx and 0xFF) - (remPx and 0xFF)
      }
    }
  }

  return Bitmap.createBitmap(current, w, h, Bitmap.Config.ARGB_8888)
}

@Composable
fun OneUiWallpaperBackdrop(
  preset: AodWallpaperPreset,
  aodType: AodStyle,
  wallpaperEffect: AodWallpaperEffect,
  customBitmap: Bitmap?,
  brightness: Float,
  nightRedMode: Boolean,
  aodColors: AodResolvedColors,
  modifier: Modifier = Modifier,
  isLockscreenPreview: Boolean = false,
) {
  val forcePureBlack = !isLockscreenPreview && aodType == AodStyle.OLED_MINIMAL
  val targetBrightness = if (isLockscreenPreview) {
    (brightness + 0.30f).coerceIn(0.45f, 1.0f)
  } else {
    brightness.coerceIn(0.10f, 0.85f)
  }
  val effectiveAlpha = if (forcePureBlack || preset == AodWallpaperPreset.PURE_BLACK) {
    0f
  } else {
    targetBrightness
  }

  val colorFilter = remember(nightRedMode, wallpaperEffect) {
    when {
      nightRedMode -> ColorFilter.tint(Color(0xFFCC2820), BlendMode.Modulate)
      wallpaperEffect == AodWallpaperEffect.DUOTONE -> ColorFilter.colorMatrix(
        ColorMatrix().apply { setToSaturation(0f) },
      )
      else -> null
    }
  }
  val customImageBitmap = remember(customBitmap) { customBitmap?.asImageBitmap() }
  val blurredBitmap = rememberBlurredWallpaperBitmap(
    enabled = effectiveAlpha > 0f && wallpaperEffect == AodWallpaperEffect.BLUR,
    preset = preset,
    customBitmap = customBitmap,
  )

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(Color.Black),
  ) {
    if (effectiveAlpha > 0f) {
      val drawableRes = when (preset) {
        AodWallpaperPreset.DOOMSDAY_NEBULA -> R.drawable.img_aod_doomsday_nebula
        AodWallpaperPreset.EMERALD_AURORA -> R.drawable.img_aod_emerald_aurora
        AodWallpaperPreset.OBSIDIAN_RIDGE -> R.drawable.img_aod_obsidian_ridge
        AodWallpaperPreset.CUSTOM_PHOTO, AodWallpaperPreset.PURE_BLACK -> null
      }

      val framePadding = if (wallpaperEffect == AodWallpaperEffect.FRAME) 22.dp else 0.dp
      val frameShape = if (wallpaperEffect == AodWallpaperEffect.FRAME) RoundedCornerShape(34.dp) else RoundedCornerShape(0.dp)

      Box(
        modifier = Modifier
          .fillMaxSize()
          .padding(
            horizontal = framePadding,
            vertical = if (wallpaperEffect == AodWallpaperEffect.FRAME) 36.dp else 0.dp,
          )
          .clip(frameShape)
          .then(
            if (wallpaperEffect == AodWallpaperEffect.FRAME) {
              Modifier.border(2.dp, aodColors.accent.copy(alpha = 0.52f), frameShape)
            } else {
              Modifier
            },
          ),
      ) {
        if (blurredBitmap != null) {
          Image(
            bitmap = blurredBitmap,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alpha = effectiveAlpha,
            colorFilter = colorFilter,
            modifier = Modifier.fillMaxSize(),
          )
        } else if (preset == AodWallpaperPreset.CUSTOM_PHOTO && customImageBitmap != null) {
          Image(
            bitmap = customImageBitmap,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alpha = effectiveAlpha,
            colorFilter = colorFilter,
            modifier = Modifier.fillMaxSize(),
          )
        } else if (drawableRes != null || preset == AodWallpaperPreset.CUSTOM_PHOTO) {
          Image(
            painter = painterResource(id = drawableRes ?: R.drawable.img_aod_doomsday_nebula),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alpha = effectiveAlpha,
            colorFilter = colorFilter,
            modifier = Modifier.fillMaxSize(),
          )
        }

        if (wallpaperEffect == AodWallpaperEffect.DUOTONE) {
          Box(
            modifier = Modifier
              .fillMaxSize()
              .background(aodColors.accent.copy(alpha = 0.22f * effectiveAlpha)),
          )
        }
      }

      // One UI 9 AOD Type atmosphere & adaptive contrast scrim + aura cached on hardware draw layer
      val topScrim = when {
        isLockscreenPreview -> (aodColors.scrimAlpha * 0.55f).coerceAtMost(0.45f)
        aodType == AodStyle.MEGA_TYPE -> (aodColors.scrimAlpha + 0.14f).coerceAtMost(0.86f)
        aodType == AodStyle.STANDBY -> (aodColors.scrimAlpha + 0.08f).coerceAtMost(0.78f)
        else -> aodColors.scrimAlpha
      }
      val scrimColors = remember(isLockscreenPreview, aodType, topScrim) {
        if (!isLockscreenPreview && aodType == AodStyle.MEGA_TYPE) {
          listOf(
            Color.Black.copy(alpha = 0.14f),
            Color.Black.copy(alpha = topScrim * 0.62f),
            Color.Black.copy(alpha = 0.95f),
          )
        } else {
          listOf(
            Color.Black.copy(alpha = topScrim),
            Color.Black.copy(alpha = (topScrim * 0.42f).coerceAtLeast(0.14f)),
            Color.Black.copy(alpha = (topScrim + 0.14f).coerceAtMost(0.76f)),
          )
        }
      }
      val auraColors = remember(isLockscreenPreview, aodType, aodColors.surfaceAura, aodColors.accent, effectiveAlpha) {
        if (!isLockscreenPreview && aodType == AodStyle.STANDBY) {
          listOf(
            Color.Transparent,
            aodColors.surfaceAura.copy(alpha = 0.24f * effectiveAlpha),
            aodColors.accent.copy(alpha = 0.36f * effectiveAlpha),
          )
        } else {
          listOf(
            aodColors.surfaceAura.copy(alpha = 0.24f * effectiveAlpha),
            Color.Transparent,
          )
        }
      }
      val scrimColorsState = rememberUpdatedState(scrimColors)
      val auraColorsState = rememberUpdatedState(auraColors)

      Spacer(
        modifier = Modifier
          .fillMaxSize()
          .drawWithCache {
            val scrimBrush = Brush.verticalGradient(colors = scrimColorsState.value)
            val auraBrush = Brush.radialGradient(colors = auraColorsState.value)
            onDrawBehind {
              drawRect(brush = scrimBrush)
              drawRect(brush = auraBrush)
            }
          },
      )
    }
  }
}

@Composable
fun OneUiAodClockFace(
  minuteTickMillis: Long,
  timeZoneId: String,
  theme: ClockThemeConfig,
  battery: BatteryStatus,
  aodColors: AodResolvedColors,
  isHorizontal: Boolean,
  modifier: Modifier = Modifier,
  secondTickFlow: StateFlow<Long>? = null,
  previewScale: Float = 1f,
  showBottomBattery: Boolean = true,
  isClockSelectedInEditor: Boolean = false,
  liveOffsetYProvider: (() -> Float)? = null,
  onClickClock: (() -> Unit)? = null,
  extraClockOverlay: (@Composable () -> Unit)? = null,
) {
  val tz = remember(timeZoneId) { TimeZone.getTimeZone(timeZoneId) }
  val cal = remember(tz) { Calendar.getInstance(tz) }
  val fullDateFormatter = remember(tz) {
    SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault()).apply { timeZone = tz }
  }

  val minuteBucket = minuteTickMillis / 60_000L
  val (hours24, mins) = remember(minuteBucket, tz) {
    cal.timeInMillis = minuteTickMillis
    cal.get(Calendar.HOUR_OF_DAY) to cal.get(Calendar.MINUTE)
  }
  val fullDateText = remember(minuteBucket, fullDateFormatter) {
    fullDateFormatter.format(Date(minuteTickMillis))
  }

  // Always format time in 12-hour format on AOD
  val hour12 = (hours24 % 12).let { if (it == 0) 12 else it }.toString()
  val minStr = String.format(Locale.US, "%02d", mins)
  val amPm = if (hours24 >= 12) "PM" else "AM"

  val textShadow = remember(previewScale) {
    Shadow(
      color = Color.Black.copy(alpha = 0.72f),
      offset = Offset(0f, 4f * previewScale),
      blurRadius = 14f * previewScale,
    )
  }

  val baseSizeSp = if (isHorizontal) 84f else 76f
  val userScale = theme.aodClockScale.coerceIn(0.72f, 1.35f) * previewScale
  val effectiveWeight = when (theme.aodClockStyle) {
    AodClockStyle.MINIMAL_LINE -> FontWeight.Light
    AodClockStyle.STACKED_BOLD -> FontWeight.ExtraBold
    else -> clockFontWeightFor(theme.aodClockWeight)
  }
  val fontFamily = when (theme.aodClockStyle) {
    AodClockStyle.EDITORIAL -> InstrumentSerifFamily
    AodClockStyle.ADAPTIVE_ROUND -> OutfitFamily
    else -> RobotoFlexFamily
  }

  val clockAlignment = when (theme.aodClockPosition) {
    AodClockPosition.TOP -> Alignment.TopCenter
    AodClockPosition.CENTER -> Alignment.Center
    AodClockPosition.BOTTOM -> Alignment.BottomCenter
  }

  val topPad = if (theme.aodClockPosition == AodClockPosition.TOP) (20f * previewScale).dp else 0.dp
  val bottomPad = when (theme.aodClockPosition) {
    AodClockPosition.BOTTOM -> (58f * previewScale).dp
    AodClockPosition.CENTER -> (28f * previewScale).dp
    AodClockPosition.TOP -> 0.dp
  }
  val offsetProviderState by rememberUpdatedState(liveOffsetYProvider)
  val themeOffsetYState by rememberUpdatedState(theme.aodClockOffsetY)
  val previewScaleState by rememberUpdatedState(previewScale)

  Box(modifier = modifier.fillMaxSize()) {
    Column(
      modifier = Modifier
        .align(clockAlignment)
        .fillMaxWidth()
        .padding(top = topPad, bottom = bottomPad)
        .graphicsLayer {
          val offsetDp = (offsetProviderState?.invoke() ?: themeOffsetYState) * previewScaleState
          translationY = offsetDp.dp.toPx()
        }
        .then(
          if (isClockSelectedInEditor) {
            Modifier
              .clip(RoundedCornerShape(22.dp))
              .border(2.dp, aodColors.accent.copy(alpha = 0.92f), RoundedCornerShape(22.dp))
              .background(Color.White.copy(alpha = 0.06f))
              .padding(horizontal = 12.dp, vertical = 10.dp)
          } else {
            Modifier
          },
        )
        .then(
          if (onClickClock != null) Modifier.clickable(onClick = onClickClock) else Modifier,
        ),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      when (theme.aodClockStyle) {
        AodClockStyle.ANALOG_MINIMAL -> {
          val dialDp = (132f * userScale).coerceIn(58f, 178f).dp
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy((8f * previewScale).dp),
          ) {
            OneUiMinimalAnalogDial(
              hours24 = hours24,
              minutes = mins,
              accentColor = aodColors.accent,
              handColor = aodColors.primaryText,
              modifier = Modifier
                .size(dialDp)
                .testTag("aod_time_12h"),
            )
            Text(
              text = if (theme.showAmPm) "$hour12:$minStr $amPm" else "$hour12:$minStr",
              style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = RobotoFlexFamily,
                fontWeight = effectiveWeight,
                fontSize = (18f * previewScale.coerceAtLeast(0.65f)).sp,
                fontFeatureSettings = "tnum",
                shadow = textShadow,
              ),
              color = aodColors.primaryText,
            )
          }
        }

        AodClockStyle.STACKED_BOLD -> {
          val stackedSizeSp = baseSizeSp * (if (isHorizontal) 0.74f else 0.96f) * userScale
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
              text = hour12.padStart(2, '0'),
              style = MaterialTheme.typography.displayLarge.copy(
                fontFamily = fontFamily,
                fontWeight = effectiveWeight,
                fontSize = stackedSizeSp.sp,
                lineHeight = (stackedSizeSp * 0.90f).sp,
                fontFeatureSettings = "tnum",
                shadow = textShadow,
              ),
              color = aodColors.accent,
              modifier = Modifier.testTag("aod_time_12h"),
            )
            Row(
              verticalAlignment = Alignment.Bottom,
              horizontalArrangement = Arrangement.spacedBy((6f * previewScale).dp),
            ) {
              Text(
                text = minStr,
                style = MaterialTheme.typography.displayLarge.copy(
                  fontFamily = fontFamily,
                  fontWeight = effectiveWeight,
                  fontSize = stackedSizeSp.sp,
                  lineHeight = (stackedSizeSp * 0.92f).sp,
                  fontFeatureSettings = "tnum",
                  shadow = textShadow,
                ),
                color = aodColors.primaryText,
              )
              if (theme.showAmPm) {
                Text(
                  text = amPm,
                  style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = fontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = (16f * userScale).sp,
                    shadow = textShadow,
                  ),
                  color = aodColors.accent,
                  modifier = Modifier.padding(bottom = (10f * previewScale).dp),
                )
              }
            }
          }
        }

        AodClockStyle.GLOW_OUTLINE -> {
          val digitSizeSp = baseSizeSp * userScale
          Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy((6f * previewScale).dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Text(
                text = "$hour12:$minStr",
                style = MaterialTheme.typography.displayLarge.copy(
                  fontFamily = fontFamily,
                  fontWeight = effectiveWeight,
                  fontSize = digitSizeSp.sp,
                  lineHeight = (digitSizeSp + 4f).sp,
                  fontFeatureSettings = "tnum",
                ),
                color = aodColors.accent.copy(alpha = 0.24f),
              )
              Text(
                text = "$hour12:$minStr",
                style = MaterialTheme.typography.displayLarge.copy(
                  fontFamily = fontFamily,
                  fontWeight = effectiveWeight,
                  fontSize = digitSizeSp.sp,
                  lineHeight = (digitSizeSp + 4f).sp,
                  fontFeatureSettings = "tnum",
                  drawStyle = Stroke(
                    width = (3.5f * previewScale).coerceAtLeast(1.5f),
                    join = StrokeJoin.Round,
                  ),
                  shadow = textShadow,
                ),
                color = aodColors.primaryText,
                modifier = Modifier.testTag("aod_time_12h"),
              )
            }
            if (theme.showAmPm) {
              Text(
                text = amPm,
                style = MaterialTheme.typography.titleMedium.copy(
                  fontFamily = fontFamily,
                  fontWeight = FontWeight.ExtraBold,
                  fontSize = (16f * userScale).sp,
                  shadow = textShadow,
                ),
                color = aodColors.accent,
                modifier = Modifier.padding(bottom = (12f * userScale).dp),
              )
            }
          }
        }

        else -> {
          val digitSizeSp = when (theme.aodClockStyle) {
            AodClockStyle.EDITORIAL -> baseSizeSp * 1.08f * userScale
            else -> baseSizeSp * userScale
          }
          Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy((7f * previewScale).dp),
          ) {
            Text(
              text = "$hour12:$minStr",
              style = MaterialTheme.typography.displayLarge.copy(
                fontFamily = fontFamily,
                fontWeight = effectiveWeight,
                fontSize = digitSizeSp.sp,
                lineHeight = (digitSizeSp + 4f).sp,
                fontFeatureSettings = "tnum",
                shadow = textShadow,
              ),
              color = aodColors.primaryText,
              modifier = Modifier.testTag("aod_time_12h"),
            )

            if (theme.showSeconds && previewScale >= 0.75f && secondTickFlow != null) {
              AodSecondsText(
                secondTickFlow = secondTickFlow,
                timeZoneId = timeZoneId,
                style = MaterialTheme.typography.headlineMedium.copy(
                  fontFamily = fontFamily,
                  fontWeight = FontWeight.Bold,
                  fontSize = (24f * userScale).sp,
                  fontFeatureSettings = "tnum",
                  shadow = textShadow,
                ),
                color = aodColors.accent,
                modifier = Modifier.padding(bottom = (12f * userScale).dp),
              )
            }

            if (theme.showAmPm) {
              Text(
                text = amPm,
                style = MaterialTheme.typography.titleMedium.copy(
                  fontFamily = fontFamily,
                  fontWeight = FontWeight.ExtraBold,
                  fontSize = (16f * userScale).sp,
                  shadow = textShadow,
                ),
                color = aodColors.accent,
                modifier = Modifier.padding(bottom = (12f * userScale).dp),
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height((10f * previewScale).dp))

      Text(
        text = fullDateText,
        style = MaterialTheme.typography.titleLarge.copy(
          fontSize = ((if (isHorizontal) 20f else 18f) * previewScale.coerceAtLeast(0.62f)).sp,
          fontWeight = FontWeight.Medium,
          shadow = textShadow,
        ),
        color = aodColors.secondaryText,
        textAlign = TextAlign.Center,
        modifier = Modifier.testTag("aod_full_date"),
      )

      if (extraClockOverlay != null) {
        Spacer(modifier = Modifier.height((10f * previewScale).dp))
        extraClockOverlay()
      }
    }

    // Center-Bottom Battery Percentage (always centered at the bottom, zero buttons on Pure AOD)
    if (showBottomBattery) {
      Row(
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .padding(bottom = (6f * previewScale).dp)
          .testTag("aod_battery_percentage"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy((5f * previewScale).dp),
      ) {
        Icon(
          imageVector = if (battery.isCharging) {
            Icons.Rounded.BatteryChargingFull
          } else {
            Icons.Rounded.BatteryFull
          },
          contentDescription = null,
          tint = aodColors.accent,
          modifier = Modifier.size((20f * previewScale.coerceAtLeast(0.65f)).dp),
        )
        Text(
          text = "${battery.percent}%",
          style = MaterialTheme.typography.titleMedium.copy(
            fontFamily = RobotoFlexFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (16f * previewScale.coerceAtLeast(0.68f)).sp,
            fontFeatureSettings = "tnum",
            shadow = textShadow,
          ),
          color = aodColors.primaryText,
        )
      }
    }
  }
}

@Composable
private fun AodSecondsText(
  secondTickFlow: StateFlow<Long>,
  timeZoneId: String,
  style: TextStyle,
  color: Color,
  modifier: Modifier = Modifier,
) {
  val nowMillis by secondTickFlow.collectAsStateWithLifecycle()
  val tz = remember(timeZoneId) { TimeZone.getTimeZone(timeZoneId) }
  val cal = remember(tz) { Calendar.getInstance(tz) }
  val secStr = remember(nowMillis / 1000L, tz) {
    cal.timeInMillis = nowMillis
    String.format(Locale.US, "%02d", cal.get(Calendar.SECOND))
  }
  Text(
    text = secStr,
    style = style,
    color = color,
    modifier = modifier,
  )
}

@Composable
private fun OneUiMinimalAnalogDial(
  hours24: Int,
  minutes: Int,
  accentColor: Color,
  handColor: Color,
  modifier: Modifier = Modifier,
) {
  val minDeg = minutes * 6f
  val hrDeg = ((hours24 % 12) + minutes / 60f) * 30f
  val accentColorState = rememberUpdatedState(accentColor)
  val handColorState = rememberUpdatedState(handColor)

  Box(modifier = modifier) {
    Spacer(
      modifier = Modifier
        .fillMaxSize()
        .drawWithCache {
          val cx = size.width / 2f
          val cy = size.height / 2f
          val radius = size.minDimension * 0.45f
          val ringStroke = Stroke(width = size.minDimension * 0.025f)
          val curHandColor = handColorState.value
          val curAccentColor = accentColorState.value
          val ringColor = curHandColor.copy(alpha = 0.14f)
          val minorColor = curHandColor.copy(alpha = 0.45f)
          val majorWidth = size.minDimension * 0.028f
          val minorWidth = size.minDimension * 0.014f
          val ticks = List(12) { i ->
            val rad = ((i * 30f) - 90f) * (PI / 180.0)
            val major = i % 3 == 0
            val inner = radius * (if (major) 0.78f else 0.86f)
            val outer = radius * 0.94f
            val cosA = cos(rad).toFloat()
            val sinA = sin(rad).toFloat()
            Triple(
              Offset(cx + inner * cosA, cy + inner * sinA),
              Offset(cx + outer * cosA, cy + outer * sinA),
              major,
            )
          }
          onDrawBehind {
            drawCircle(color = ringColor, radius = radius, style = ringStroke)
            for (i in ticks.indices) {
              val (start, end, major) = ticks[i]
              drawLine(
                color = if (major) curAccentColor else minorColor,
                start = start,
                end = end,
                strokeWidth = if (major) majorWidth else minorWidth,
                cap = StrokeCap.Round,
              )
            }
          }
        },
    )

    Spacer(
      modifier = Modifier
        .fillMaxSize()
        .graphicsLayer { rotationZ = hrDeg }
        .drawWithCache {
          val cx = size.width / 2f
          val cy = size.height / 2f
          val radius = size.minDimension * 0.45f
          val start = Offset(cx, cy)
          val end = Offset(cx, cy - radius * 0.52f)
          val strokeW = size.minDimension * 0.048f
          val curHandColor = handColorState.value
          onDrawBehind {
            drawLine(
              color = curHandColor,
              start = start,
              end = end,
              strokeWidth = strokeW,
              cap = StrokeCap.Round,
            )
          }
        },
    )

    Spacer(
      modifier = Modifier
        .fillMaxSize()
        .graphicsLayer { rotationZ = minDeg }
        .drawWithCache {
          val cx = size.width / 2f
          val cy = size.height / 2f
          val radius = size.minDimension * 0.45f
          val start = Offset(cx, cy)
          val end = Offset(cx, cy - radius * 0.74f)
          val strokeW = size.minDimension * 0.032f
          val pinR = size.minDimension * 0.045f
          val curAccentColor = accentColorState.value
          onDrawBehind {
            drawLine(
              color = curAccentColor,
              start = start,
              end = end,
              strokeWidth = strokeW,
              cap = StrokeCap.Round,
            )
            drawCircle(color = curAccentColor, radius = pinR, center = start)
          }
        },
    )
  }
}

@Composable
fun OneUiLockscreenWidgetsStrip(
  alarms: List<AlarmItem>,
  worldCities: List<WorldCity>,
  activeTimeZoneId: String,
  use24h: Boolean,
  showAmPm: Boolean = true,
  nowMillis: Long,
  showNextAlarm: Boolean,
  showWorldCity: Boolean,
  aodColors: AodResolvedColors,
  isSelectedInEditor: Boolean = false,
  onClick: (() -> Unit)? = null,
  previewScale: Float = 1f,
) {
  if (!showNextAlarm && !showWorldCity) return

  val nextAlarmText = remember(alarms, use24h, showAmPm) {
    val active = alarms.firstOrNull { it.enabled }
    if (active == null) {
      "No active alarms"
    } else if (use24h) {
      String.format(Locale.US, "%02d:%02d", active.hour, active.minute)
    } else {
      val h12 = (active.hour % 12).let { if (it == 0) 12 else it }
      if (showAmPm) {
        val amPm = if (active.hour >= 12) "PM" else "AM"
        String.format(Locale.US, "%d:%02d %s", h12, active.minute, amPm)
      } else {
        String.format(Locale.US, "%d:%02d", h12, active.minute)
      }
    }
  }

  val worldCityText = remember(worldCities, activeTimeZoneId, nowMillis / 60_000L, use24h, showAmPm) {
    val city = worldCities.firstOrNull()
    if (city == null) {
      activeTimeZoneId.substringAfterLast('/').replace('_', ' ')
    } else {
      val pattern = when {
        use24h -> "HH:mm"
        showAmPm -> "h:mm a"
        else -> "h:mm"
      }
      val fmt = SimpleDateFormat(pattern, Locale.getDefault()).apply {
        timeZone = TimeZone.getTimeZone(city.timeZoneId)
      }
      "${city.name} ${fmt.format(Date(nowMillis))}"
    }
  }

  Row(
    modifier = Modifier
      .then(
        if (isSelectedInEditor) {
          Modifier
            .clip(CircleShape)
            .border(1.5.dp, aodColors.accent, CircleShape)
            .padding(3.dp)
        } else {
          Modifier
        },
      )
      .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    horizontalArrangement = Arrangement.spacedBy((8f * previewScale).dp, Alignment.CenterHorizontally),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    if (showNextAlarm) {
      LockscreenWidgetChip(
        icon = Icons.Rounded.Alarm,
        label = nextAlarmText,
        aodColors = aodColors,
        previewScale = previewScale,
      )
    }
    if (showWorldCity) {
      LockscreenWidgetChip(
        icon = Icons.Rounded.Public,
        label = worldCityText,
        aodColors = aodColors,
        previewScale = previewScale,
      )
    }
  }
}

@Composable
private fun LockscreenWidgetChip(
  icon: ImageVector,
  label: String,
  aodColors: AodResolvedColors,
  previewScale: Float,
) {
  Surface(
    shape = CircleShape,
    color = Color.Black.copy(alpha = 0.42f),
    border = BorderStroke(1.dp, aodColors.accent.copy(alpha = 0.45f)),
  ) {
    Row(
      modifier = Modifier.padding(
        horizontal = (11f * previewScale.coerceAtLeast(0.65f)).dp,
        vertical = (5f * previewScale.coerceAtLeast(0.65f)).dp,
      ),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy((5f * previewScale.coerceAtLeast(0.65f)).dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = aodColors.accent,
        modifier = Modifier.size((14f * previewScale.coerceAtLeast(0.70f)).dp),
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium.copy(
          fontSize = (12f * previewScale.coerceAtLeast(0.65f)).sp,
          fontFeatureSettings = "tnum",
        ),
        color = aodColors.primaryText,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun OneUiLockscreenShortcutsBar(
  leftShortcut: LockscreenShortcut,
  rightShortcut: LockscreenShortcut,
  battery: BatteryStatus,
  aodColors: AodResolvedColors,
  selectedSide: String? = null,
  onClickLeft: (() -> Unit)? = null,
  onClickRight: (() -> Unit)? = null,
  previewScale: Float = 1f,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    LockscreenShortcutOrb(
      shortcut = leftShortcut,
      aodColors = aodColors,
      selected = selectedSide == "left",
      onClick = onClickLeft,
      previewScale = previewScale,
    )

    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy((4f * previewScale).dp),
    ) {
      Icon(
        imageVector = if (battery.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryFull,
        contentDescription = null,
        tint = aodColors.accent,
        modifier = Modifier.size((17f * previewScale.coerceAtLeast(0.7f)).dp),
      )
      Text(
        text = "${battery.percent}%",
        style = MaterialTheme.typography.labelLarge.copy(
          fontSize = (14f * previewScale.coerceAtLeast(0.7f)).sp,
          fontFeatureSettings = "tnum",
        ),
        color = aodColors.primaryText,
      )
    }

    LockscreenShortcutOrb(
      shortcut = rightShortcut,
      aodColors = aodColors,
      selected = selectedSide == "right",
      onClick = onClickRight,
      previewScale = previewScale,
    )
  }
}

@Composable
private fun LockscreenShortcutOrb(
  shortcut: LockscreenShortcut,
  aodColors: AodResolvedColors,
  selected: Boolean,
  onClick: (() -> Unit)?,
  previewScale: Float,
) {
  val orbSize = (44f * previewScale.coerceAtLeast(0.68f)).dp
  val icon = when (shortcut) {
    LockscreenShortcut.ALARMS -> Icons.Rounded.Alarm
    LockscreenShortcut.TIMER -> Icons.Rounded.HourglassBottom
    LockscreenShortcut.STOPWATCH -> Icons.Rounded.Timer
    LockscreenShortcut.WORLD_CLOCK -> Icons.Rounded.Public
    LockscreenShortcut.AOD -> Icons.Rounded.Bedtime
    LockscreenShortcut.NONE -> null
  }
  if (icon == null) {
    Spacer(modifier = Modifier.size(orbSize))
    return
  }

  Surface(
    onClick = { onClick?.invoke() },
    enabled = onClick != null,
    shape = CircleShape,
    color = Color.Black.copy(alpha = 0.45f),
    border = BorderStroke(
      width = if (selected) 2.dp else 1.dp,
      color = if (selected) aodColors.accent else Color.White.copy(alpha = 0.28f),
    ),
    modifier = Modifier.size(orbSize),
  ) {
    Box(contentAlignment = Alignment.Center) {
      Icon(
        imageVector = icon,
        contentDescription = shortcut.label,
        tint = if (selected) aodColors.accent else aodColors.primaryText,
        modifier = Modifier.size((20f * previewScale.coerceAtLeast(0.7f)).dp),
      )
    }
  }
}
