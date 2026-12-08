package com.example.ui

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.model.ClockTab
import com.example.ui.components.FloatingBottomToolbar
import com.example.ui.components.RingingBannerOverlay
import com.example.ui.screens.AddCityDialog
import com.example.ui.screens.AlarmsTabScreen
import com.example.ui.screens.AppSettingsDialog
import com.example.ui.screens.ClockTabScreen
import com.example.ui.screens.OneUiLockscreenEditorScreen
import com.example.ui.screens.StandByScreen
import com.example.ui.screens.StopwatchTabScreen
import com.example.ui.screens.ThemeStudioSheet
import com.example.ui.screens.TimeSyncSettingsDialog
import com.example.ui.screens.TimerTabScreen
import com.example.ui.theme.ChronosTheme
import com.example.viewmodel.ChronosViewModel
import java.util.Calendar
import java.util.TimeZone

@Composable
fun ChronosApp(viewModel: ChronosViewModel = viewModel()) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val minuteMillis by viewModel.minuteTickMillis.collectAsStateWithLifecycle()
  val lifecycleOwner = LocalLifecycleOwner.current
  var showCityDialog by remember { mutableStateOf(false) }
  var showSyncDialog by remember { mutableStateOf(false) }
  var showSettingsDialog by remember { mutableStateOf(false) }

  val tabsActivelyVisible = uiState.isForeground &&
    !uiState.isAmbientMode &&
    !uiState.isThemeSheetOpen &&
    !uiState.isLockscreenEditorOpen

  val coarseLocationLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    viewModel.onLocationPermissionResult(granted)
  }

  val handleAutoTimeZoneToggle: (Boolean) -> Unit = { enable ->
    if (enable && !uiState.syncStatus.locationPermissionGranted) {
      coarseLocationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
    } else {
      viewModel.setAutoTimeZone(enable)
    }
  }

  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_START -> viewModel.setForeground(true)
        Lifecycle.Event.ON_STOP -> viewModel.setForeground(false)
        else -> Unit
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
    }
  }

  ChronosTheme(
    config = uiState.theme,
    forceDarkSystemBars = uiState.isAmbientMode,
  ) {
    Surface(
      modifier = Modifier.fillMaxSize(),
      color = MaterialTheme.colorScheme.surface,
      contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
      Box(modifier = Modifier.fillMaxSize()) {
        Crossfade(
          targetState = uiState.isAmbientMode,
          animationSpec = tween(durationMillis = 300),
          label = "standby_crossfade",
        ) { ambient ->
          if (ambient) {
            StandByScreen(
              minuteTickMillis = minuteMillis,
              secondTickFlow = viewModel.secondTickMillis,
              theme = uiState.theme,
              syncStatus = uiState.syncStatus,
              customWallpaperBitmap = uiState.customAodWallpaperBitmap,
              onExitStandBy = { viewModel.setAmbientMode(false) },
            )
          } else {
            Box(modifier = Modifier.fillMaxSize()) {
              Column(
                modifier = Modifier
                  .fillMaxSize()
                  .windowInsetsPadding(WindowInsets.safeDrawing)
                  .padding(horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
              ) {
                Column(
                  modifier = Modifier
                    .widthIn(max = 900.dp)
                    .fillMaxSize(),
                  verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                  ChronosTopBar(
                    minuteTickMillis = minuteMillis,
                    activeTimeZoneId = uiState.syncStatus.activeTimeZoneId,
                    appBrandTitle = uiState.theme.customAppName,
                  )

                  AnimatedContent(
                    targetState = uiState.selectedTab,
                    transitionSpec = {
                      (fadeIn() + slideInVertically { it / 24 }) togetherWith fadeOut()
                    },
                    label = "tab_content",
                    modifier = Modifier.weight(1f),
                  ) { tab ->
                    when (tab) {
                      ClockTab.CLOCK -> ClockTabScreen(
                        minuteTickMillis = minuteMillis,
                        secondTickFlow = viewModel.secondTickMillis,
                        accurateMillisProvider = viewModel::accurateNowMillis,
                        isForeground = tabsActivelyVisible,
                        theme = uiState.theme,
                        syncStatus = uiState.syncStatus,
                        worldCities = uiState.worldCities,
                        onOpenAddCity = { showCityDialog = true },
                        onOpenTimeSync = { showSyncDialog = true },
                        onTapDialToMorph = viewModel::cycleNextShape,
                        onRemoveCity = viewModel::removeWorldCity,
                      )

                      ClockTab.ALARMS -> AlarmsTabScreen(
                        alarms = uiState.alarms,
                        use24h = uiState.theme.use24h,
                        onTestSound = viewModel::playTestSound,
                        onAddAlarm = viewModel::addAlarm,
                        onToggleAlarm = viewModel::toggleAlarm,
                        onDeleteAlarm = viewModel::deleteAlarm,
                      )

                      ClockTab.TIMER -> TimerTabScreen(
                        totalMs = uiState.timerTotalMs,
                        pausedRemainMs = uiState.timerPausedRemainMs,
                        deadlineElapsedMs = uiState.timerDeadlineElapsedMs,
                        isRunning = uiState.timerRunning,
                        isForeground = tabsActivelyVisible,
                        onSelectPreset = viewModel::setTimerPreset,
                        onToggle = viewModel::toggleTimer,
                        onReset = viewModel::resetTimer,
                        onAddMinute = viewModel::addTimerMinute,
                      )

                      ClockTab.STOPWATCH -> StopwatchTabScreen(
                        accumulatedMs = uiState.stopwatchAccumulatedMs,
                        startElapsedMs = uiState.stopwatchStartElapsedMs,
                        isRunning = uiState.stopwatchRunning,
                        isForeground = tabsActivelyVisible,
                        laps = uiState.stopwatchLaps,
                        onToggle = viewModel::toggleStopwatch,
                        onReset = viewModel::resetStopwatch,
                        onRecordLap = viewModel::recordLap,
                      )
                    }
                  }
                }
              }

              FloatingBottomToolbar(
                selectedTab = uiState.selectedTab,
                surfaceMode = uiState.theme.surface,
                onSelectTab = viewModel::selectTab,
                onEnterStandBy = viewModel::toggleAmbientMode,
                onCycleSurface = viewModel::cycleSurfaceMode,
                onOpenThemeStudio = { viewModel.setThemeSheetOpen(true) },
                onOpenAddCity = { showCityDialog = true },
                onOpenTimeSync = { showSyncDialog = true },
                onOpenSettings = { showSettingsDialog = true },
                modifier = Modifier.align(Alignment.BottomCenter),
              )
            }
          }
        }

        RingingBannerOverlay(
          alert = uiState.ringingAlert,
          onDismiss = viewModel::dismissRinging,
          modifier = Modifier
            .align(Alignment.BottomCenter)
            .padding(bottom = if (uiState.isAmbientMode) 76.dp else 148.dp),
        )

        if (showCityDialog) {
          AddCityDialog(
            minuteTickMillis = minuteMillis,
            use24h = uiState.theme.use24h,
            showAmPm = uiState.theme.showAmPm,
            existingCities = uiState.worldCities,
            onSelectCity = { city ->
              viewModel.addWorldCity(city)
              showCityDialog = false
            },
            onDismiss = { showCityDialog = false },
          )
        }

        if (showSyncDialog) {
          TimeSyncSettingsDialog(
            theme = uiState.theme,
            syncStatus = uiState.syncStatus,
            onToggleInternetTime = viewModel::setAutoInternetTime,
            onRequestAutoTimeZone = handleAutoTimeZoneToggle,
            onSyncNow = viewModel::syncTimeAndZoneNow,
            onDismiss = { showSyncDialog = false },
          )
        }

        if (uiState.isThemeSheetOpen) {
          ThemeStudioSheet(
            theme = uiState.theme,
            minuteTickMillis = minuteMillis,
            activeTimeZoneId = uiState.syncStatus.activeTimeZoneId,
            customAodWallpaperBitmap = uiState.customAodWallpaperBitmap,
            autoTimeZoneActive = uiState.theme.autoTimeZone && uiState.syncStatus.locationPermissionGranted,
            onDismiss = { viewModel.setThemeSheetOpen(false) },
            onApplyPreset = viewModel::applyPreset,
            onSelectSeedColor = viewModel::setSeedColor,
            onSelectScheme = viewModel::setPaletteScheme,
            onSelectSurface = viewModel::setSurfaceMode,
            onSelectShape = viewModel::setDialShape,
            onSelectLayout = viewModel::setClockLayout,
            onSelectHandStyle = viewModel::setHandStyle,
            onSelectSweepMode = viewModel::setSweepMode,
            onSelectFont = viewModel::setFontPersonality,
            onChangeWeight = viewModel::setClockWeight,
            onSelectRoundness = viewModel::setCornerStyle,
            onSelectAodOrientation = viewModel::setAodOrientation,
            onSelectAodStyle = viewModel::setAodStyle,
            onSelectAodClockStyle = viewModel::setAodClockStyle,
            onSelectAodClockPosition = viewModel::setAodClockPosition,
            onChangeAodClockScale = viewModel::setAodClockScale,
            onChangeAodClockWeight = viewModel::setAodClockWeight,
            onToggleAodAdaptToWallpaper = viewModel::toggleAodAdaptToWallpaper,
            onSelectAodColorPaletteIndex = viewModel::setAodColorPaletteIndex,
            onSelectAodWallpaper = viewModel::setAodWallpaper,
            onSelectAodWallpaperEffect = viewModel::setAodWallpaperEffect,
            onImportCustomAodWallpaper = viewModel::importCustomAodWallpaper,
            onChangeAodWallpaperBrightness = viewModel::setAodWallpaperBrightness,
            onToggleAodNightRed = viewModel::toggleAodNightRedMode,
            onToggleAodKeepScreenOn = viewModel::toggleAodKeepScreenOn,
            onOpenEasyEditor = viewModel::openLockscreenEditorFromStudio,
            onLaunchAod = viewModel::launchAodFromStudio,
            onToggle24h = viewModel::toggleUse24h,
            onToggleShowAmPm = viewModel::toggleShowAmPm,
            onToggleSeconds = viewModel::toggleShowSeconds,
            onToggleNumbers = viewModel::toggleShowNumbers,
            onToggleInternetTime = { viewModel.setAutoInternetTime(!uiState.theme.autoInternetTime) },
            onRequestAutoTimeZone = {
              val next = !(uiState.theme.autoTimeZone && uiState.syncStatus.locationPermissionGranted)
              handleAutoTimeZoneToggle(next)
            },
            onSaveAppName = viewModel::setCustomAppName,
            onExportJson = viewModel::exportThemeJson,
            onImportJson = viewModel::importThemeJson,
            onReset = viewModel::resetTheme,
          )
        }

        if (showSettingsDialog) {
          AppSettingsDialog(
            theme = uiState.theme,
            autoTimeZoneActive = uiState.theme.autoTimeZone && uiState.syncStatus.locationPermissionGranted,
            onSaveAppName = viewModel::setCustomAppName,
            onResetAppName = viewModel::resetCustomAppName,
            onSelectSurface = viewModel::setSurfaceMode,
            onToggle24h = viewModel::toggleUse24h,
            onToggleShowAmPm = viewModel::toggleShowAmPm,
            onToggleSeconds = viewModel::toggleShowSeconds,
            onToggleNumbers = viewModel::toggleShowNumbers,
            onOpenTimeSync = { showSyncDialog = true },
            onOpenThemeStudio = { viewModel.setThemeSheetOpen(true) },
            onDismiss = { showSettingsDialog = false },
          )
        }

        AnimatedVisibility(
          visible = uiState.isLockscreenEditorOpen,
          enter = fadeIn(tween(240)) + slideInVertically(initialOffsetY = { it / 16 }),
          exit = fadeOut(tween(200)) + slideOutVertically(targetOffsetY = { it / 16 }),
        ) {
          OneUiLockscreenEditorScreen(
            theme = uiState.theme,
            minuteTickMillis = minuteMillis,
            activeTimeZoneId = uiState.syncStatus.activeTimeZoneId,
            alarms = uiState.alarms,
            worldCities = uiState.worldCities,
            customWallpaperBitmap = uiState.customAodWallpaperBitmap,
            onSelectAodStyle = viewModel::setAodStyle,
            onSelectAodClockStyle = viewModel::setAodClockStyle,
            onSelectAodClockPosition = viewModel::setAodClockPosition,
            onChangeAodClockScale = viewModel::setAodClockScale,
            onChangeAodClockWeight = viewModel::setAodClockWeight,
            onChangeAodClockOffsetY = viewModel::setAodClockOffsetY,
            onSelectColorPaletteIndex = viewModel::setAodColorPaletteIndex,
            onSelectAodWallpaper = viewModel::setAodWallpaper,
            onSelectWallpaperEffect = viewModel::setAodWallpaperEffect,
            onImportCustomAodWallpaper = viewModel::importCustomAodWallpaper,
            onChangeAodWallpaperBrightness = viewModel::setAodWallpaperBrightness,
            onSelectAodOrientation = viewModel::setAodOrientation,
            onToggleAodNightRed = viewModel::toggleAodNightRedMode,
            onToggleShowNextAlarmWidget = viewModel::toggleAodShowNextAlarmWidget,
            onToggleShowWorldCityWidget = viewModel::toggleAodShowWorldCityWidget,
            onSelectLeftShortcut = viewModel::setAodLeftShortcut,
            onSelectRightShortcut = viewModel::setAodRightShortcut,
            onCancel = viewModel::cancelLockscreenEditor,
            onLaunchAod = viewModel::launchAodFromEditor,
            onClose = { viewModel.setLockscreenEditorOpen(false) },
          )
        }
      }
    }
  }
}

@Composable
private fun ChronosTopBar(
  minuteTickMillis: Long,
  activeTimeZoneId: String,
  appBrandTitle: String,
) {
  val colors = MaterialTheme.colorScheme
  val activeTz = remember(activeTimeZoneId) { TimeZone.getTimeZone(activeTimeZoneId) }
  val hour = remember(minuteTickMillis / 3_600_000L, activeTz) {
    Calendar.getInstance(activeTz).apply { timeInMillis = minuteTickMillis }.get(Calendar.HOUR_OF_DAY)
  }
  val greeting = when {
    hour < 12 -> stringResource(R.string.greeting_morning)
    hour < 17 -> stringResource(R.string.greeting_afternoon)
    else -> stringResource(R.string.greeting_evening)
  }

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .padding(top = 8.dp),
    verticalArrangement = Arrangement.spacedBy(2.dp),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.AutoAwesome,
        contentDescription = null,
        tint = colors.primary,
        modifier = Modifier.size(14.dp),
      )
      Text(
        text = appBrandTitle.ifBlank { stringResource(R.string.brand_eyebrow) }.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = colors.primary,
        maxLines = 1,
      )
    }
    Text(
      text = greeting,
      style = MaterialTheme.typography.headlineLarge,
      color = colors.onSurface,
    )
  }
}
