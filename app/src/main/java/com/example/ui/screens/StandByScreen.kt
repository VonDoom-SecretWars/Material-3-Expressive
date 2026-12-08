package com.example.ui.screens

import android.app.Activity
import android.content.pm.ActivityInfo
import android.graphics.Bitmap
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.model.AodOrientationMode
import com.example.model.ClockThemeConfig
import com.example.model.TimeSyncStatus
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

@Composable
fun StandByScreen(
  minuteTickMillis: Long,
  secondTickFlow: StateFlow<Long>,
  theme: ClockThemeConfig,
  syncStatus: TimeSyncStatus,
  customWallpaperBitmap: Bitmap?,
  onExitStandBy: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onExitStandBy)

  val context = LocalContext.current
  val view = LocalView.current
  val battery = rememberBatteryStatus()
  val fallbackAccent = MaterialTheme.colorScheme.primary

  // Immersive full-screen bars + keep-screen-on + Activity orientation control while AOD is active
  DisposableEffect(view, theme.aodKeepScreenOn, theme.aodOrientation) {
    val activity = context as? Activity
    val window = activity?.window
    if (window != null) {
      WindowCompat.getInsetsController(window, view).apply {
        systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        hide(WindowInsetsCompat.Type.systemBars())
      }
      if (theme.aodKeepScreenOn) {
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
      } else {
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
      }
    }

    if (activity != null) {
      activity.requestedOrientation = when (theme.aodOrientation) {
        AodOrientationMode.AUTO -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        AodOrientationMode.VERTICAL -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        AodOrientationMode.HORIZONTAL -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
      }
    }

    onDispose {
      if (window != null) {
        WindowCompat.getInsetsController(window, view).show(WindowInsetsCompat.Type.systemBars())
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
      }
      if (activity != null) {
        activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
      }
    }
  }

  // Subtle OLED burn-in pixel shift (+/- 3.dp each minute) executed strictly in graphicsLayer
  val minuteStep = ((minuteTickMillis / 60_000L) % 9L).toInt()
  val shiftXDp = remember { Animatable(0f) }
  val shiftYDp = remember { Animatable(0f) }
  LaunchedEffect(minuteStep) {
    launch {
      shiftXDp.animateTo(
        targetValue = 3f * ((minuteStep % 3) - 1),
        animationSpec = tween(durationMillis = 800),
      )
    }
    launch {
      shiftYDp.animateTo(
        targetValue = 3f * ((minuteStep / 3) - 1),
        animationSpec = tween(durationMillis = 800),
      )
    }
  }

  val wallpaperPalette = rememberAdaptiveWallpaperPalette(
    preset = theme.aodWallpaper,
    customBitmap = customWallpaperBitmap,
    fallbackAccent = fallbackAccent,
  )
  val aodColors = rememberAodColors(
    theme = theme,
    wallpaperPalette = wallpaperPalette,
  )

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(Color.Black)
      // Exit AOD cleanly via system Back or double-tap without showing any buttons
      .pointerInput(onExitStandBy) {
        detectTapGestures(onDoubleTap = { onExitStandBy() })
      },
  ) {
    OneUiWallpaperBackdrop(
      preset = theme.aodWallpaper,
      aodType = theme.aodStyle,
      wallpaperEffect = theme.aodWallpaperEffect,
      customBitmap = customWallpaperBitmap,
      brightness = theme.aodWallpaperBrightness,
      nightRedMode = theme.aodNightRedMode,
      aodColors = aodColors,
    )

    BoxWithConstraints(
      modifier = Modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .graphicsLayer {
          translationX = shiftXDp.value.dp.toPx()
          translationY = shiftYDp.value.dp.toPx()
        }
        .padding(horizontal = 24.dp, vertical = 20.dp),
    ) {
      val isHorizontal = when (theme.aodOrientation) {
        AodOrientationMode.HORIZONTAL -> true
        AodOrientationMode.VERTICAL -> false
        AodOrientationMode.AUTO -> maxWidth > maxHeight
      }

      OneUiAodClockFace(
        minuteTickMillis = minuteTickMillis,
        secondTickFlow = secondTickFlow,
        timeZoneId = syncStatus.activeTimeZoneId,
        theme = theme,
        battery = battery,
        aodColors = aodColors,
        isHorizontal = isHorizontal,
      )
    }
  }
}
