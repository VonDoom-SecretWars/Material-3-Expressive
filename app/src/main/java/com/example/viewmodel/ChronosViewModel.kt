package com.example.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.ChimeSynthesizer
import com.example.data.ClockPreferencesRepository
import com.example.haptics.HapticController
import com.example.model.AlarmItem
import com.example.model.AodClockPosition
import com.example.model.AodClockStyle
import com.example.model.AodOrientationMode
import com.example.model.AodStyle
import com.example.model.AodWallpaperEffect
import com.example.model.AodWallpaperPreset
import com.example.model.ClockLayout
import com.example.model.ClockTab
import com.example.model.ClockThemeConfig
import com.example.model.CornerStyle
import com.example.model.CuratedPreset
import com.example.model.DialShape
import com.example.model.FontPersonality
import com.example.model.HandStyle
import com.example.model.LockscreenShortcut
import com.example.model.PaletteScheme
import com.example.model.RingingAlert
import com.example.model.StopwatchLap
import com.example.model.SurfaceMode
import com.example.model.SweepMode
import com.example.model.TimeSyncStatus
import com.example.model.WorldCity
import com.example.sync.InternetTimeClient
import com.example.sync.LowPowerTimeZoneResolver
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ChronosUiState(
  val selectedTab: ClockTab = ClockTab.CLOCK,
  val theme: ClockThemeConfig = ClockThemeConfig(),
  val worldCities: List<WorldCity> = emptyList(),
  val alarms: List<AlarmItem> = emptyList(),
  val timerTotalMs: Long = 300_000L,
  val timerPausedRemainMs: Long = 300_000L,
  val timerDeadlineElapsedMs: Long = 0L,
  val timerRunning: Boolean = false,
  val stopwatchAccumulatedMs: Long = 0L,
  val stopwatchStartElapsedMs: Long = 0L,
  val stopwatchRunning: Boolean = false,
  val stopwatchLaps: List<StopwatchLap> = emptyList(),
  val isAmbientMode: Boolean = false,
  val isThemeSheetOpen: Boolean = false,
  val isLockscreenEditorOpen: Boolean = false,
  val isForeground: Boolean = true,
  val ringingAlert: RingingAlert? = null,
  val syncStatus: TimeSyncStatus = TimeSyncStatus(),
  val customAodWallpaperBitmap: Bitmap? = null,
) {
  fun currentTimerRemainMs(elapsedRealtime: Long = SystemClock.elapsedRealtime()): Long {
    return if (timerRunning) {
      (timerDeadlineElapsedMs - elapsedRealtime).coerceAtLeast(0L)
    } else {
      timerPausedRemainMs
    }
  }

  fun currentStopwatchElapsedMs(elapsedRealtime: Long = SystemClock.elapsedRealtime()): Long {
    return if (stopwatchRunning) {
      stopwatchAccumulatedMs + (elapsedRealtime - stopwatchStartElapsedMs).coerceAtLeast(0L)
    } else {
      stopwatchAccumulatedMs
    }
  }
}

class ChronosViewModel(application: Application) : AndroidViewModel(application) {
  private val repository = ClockPreferencesRepository(application.applicationContext)
  private val chimeSynthesizer = ChimeSynthesizer()
  private val hapticController = HapticController(application.applicationContext)
  private val timeZoneResolver = LowPowerTimeZoneResolver(application.applicationContext)

  private val _uiState = MutableStateFlow(
    ChronosUiState(
      syncStatus = TimeSyncStatus(
        activeTimeZoneId = TimeZone.getDefault().id,
        locationPermissionGranted = timeZoneResolver.hasCoarseLocationPermission(),
      ),
    ),
  )
  val uiState: StateFlow<ChronosUiState> = _uiState.asStateFlow()

  // Anchor accurate internet time to monotonic elapsedRealtime so manual clock drift doesn't skew time
  @Volatile
  private var internetSyncedUtcBaseMs: Long? = null

  @Volatile
  private var internetSyncedElapsedBaseMs: Long = 0L

  @Volatile
  private var lastNetworkSyncElapsedMs: Long = 0L

  // Isolated 1-second aligned tick flow carrying accurate internet-adjusted UTC millis
  private val _secondTickMillis = MutableStateFlow(System.currentTimeMillis())
  val secondTickMillis: StateFlow<Long> = _secondTickMillis.asStateFlow()

  // Minute-aligned tick flow so non-second surfaces recompose at most once per minute
  private val _minuteTickMillis = MutableStateFlow(System.currentTimeMillis())
  val minuteTickMillis: StateFlow<Long> = _minuteTickMillis.asStateFlow()

  private var lastCheckedMinuteEpoch: Long = Long.MIN_VALUE
  private var lastCheckedTzId: String = ""
  private var lastCheckedMinuteKey: String = ""
  private var lastEmittedMinuteEpoch: Long = Long.MIN_VALUE
  private var lastEmittedTzId: String = ""
  private var lastSyncAttemptElapsedMs: Long = 0L
  private var editorInitialSnapshot: ClockThemeConfig? = null
  private var pendingThemeToSave: ClockThemeConfig? = null
  private var activeTickerOneHz: Boolean? = null

  private var foregroundClockJob: Job? = null
  private var timerCompletionJob: Job? = null
  private var syncJob: Job? = null
  private var saveThemeJob: Job? = null

  init {
    viewModelScope.launch {
      val initialTheme = repository.themeFlow.first()
      val customBitmap = if (initialTheme.aodHasCustomWallpaper) {
        repository.loadCustomAodWallpaperBitmap()
      } else {
        null
      }
      _uiState.update {
        it.copy(
          theme = initialTheme,
          customAodWallpaperBitmap = customBitmap,
        )
      }
      restartForegroundTickerIfNeeded(forceReset = true)
      syncIfNeeded(force = true)
    }
    viewModelScope.launch {
      repository.worldCitiesFlow.collect { loadedCities ->
        _uiState.update { it.copy(worldCities = loadedCities) }
      }
    }
    viewModelScope.launch {
      repository.alarmsFlow.collect { loadedAlarms ->
        _uiState.update { it.copy(alarms = loadedAlarms) }
      }
    }
    restartForegroundTickerIfNeeded(forceReset = true)
  }

  fun accurateNowMillis(): Long {
    val state = _uiState.value
    val baseUtc = internetSyncedUtcBaseMs
    return if (state.theme.autoInternetTime && baseUtc != null) {
      baseUtc + (SystemClock.elapsedRealtime() - internetSyncedElapsedBaseMs).coerceAtLeast(0L)
    } else {
      System.currentTimeMillis()
    }
  }

  fun setForeground(inForeground: Boolean) {
    val cur = _uiState.value
    if (cur.isForeground == inForeground) return
    _uiState.update {
      it.copy(
        isForeground = inForeground,
        syncStatus = it.syncStatus.copy(
          locationPermissionGranted = timeZoneResolver.hasCoarseLocationPermission(),
        ),
      )
    }

    if (inForeground) {
      val now = accurateNowMillis()
      emitTicks(now, forceMinuteEmit = true)
      restartForegroundTickerIfNeeded(forceReset = true)
      syncIfNeeded(force = false)
      if (cur.timerRunning) {
        val remain = cur.currentTimerRemainMs()
        if (remain == 0L) {
          onTimerFinished()
        } else {
          // Re-anchor delay() to elapsedRealtime in case device slept in background
          scheduleTimerCompletion(remain)
        }
      }
    } else {
      foregroundClockJob?.cancel()
      foregroundClockJob = null
      activeTickerOneHz = null
      flushPendingThemeSave()
    }
  }

  fun syncTimeAndZoneNow() {
    hapticController.click()
    syncIfNeeded(force = true)
  }

  private fun syncIfNeeded(force: Boolean) {
    val nowElapsed = SystemClock.elapsedRealtime()
    val isStale = lastNetworkSyncElapsedMs == 0L || (nowElapsed - lastNetworkSyncElapsedMs) > 3_600_000L
    val inRetryCooldown = lastSyncAttemptElapsedMs != 0L && (nowElapsed - lastSyncAttemptElapsedMs) < 60_000L
    if (!force && (!isStale || inRetryCooldown)) return
    if (!force && syncJob?.isActive == true) return

    val prevJob = if (force) syncJob else null
    prevJob?.cancel()
    lastSyncAttemptElapsedMs = nowElapsed

    syncJob = viewModelScope.launch {
      prevJob?.join()
      val theme = _uiState.value.theme
      val hasLocPerm = timeZoneResolver.hasCoarseLocationPermission()
      if (!theme.autoInternetTime && !(theme.autoTimeZone && hasLocPerm)) {
        return@launch
      }

      _uiState.update {
        it.copy(
          syncStatus = it.syncStatus.copy(
            isSyncing = true,
            locationPermissionGranted = hasLocPerm,
          ),
        )
      }

      try {
        // 1. Internet Accurate Time Sync (SNTP with HTTPS fallback)
        if (theme.autoInternetTime) {
          val ntpRes = InternetTimeClient.syncAccurateTime()
          ntpRes.onSuccess { res ->
            val syncElapsed = SystemClock.elapsedRealtime()
            internetSyncedUtcBaseMs = res.syncedUtcMillis
            internetSyncedElapsedBaseMs = syncElapsed
            lastNetworkSyncElapsedMs = syncElapsed
            emitTicks(res.syncedUtcMillis, forceMinuteEmit = true)

            _uiState.update { cur ->
              cur.copy(
                syncStatus = cur.syncStatus.copy(
                  internetOffsetMs = res.offsetMs,
                  roundTripMs = res.roundTripMs,
                  timeSourceLabel = res.source,
                  lastSyncUtcMillis = res.syncedUtcMillis,
                ),
              )
            }
          }
        }

        // 2. Low-Power Coarse Location Time Zone Detection
        if (theme.autoTimeZone && hasLocPerm) {
          val tzRes = timeZoneResolver.detectTimeZone()
          tzRes.onSuccess { res ->
            lastNetworkSyncElapsedMs = SystemClock.elapsedRealtime()
            _uiState.update { cur ->
              cur.copy(
                syncStatus = cur.syncStatus.copy(
                  activeTimeZoneId = res.timeZoneId,
                  detectedPlaceName = res.placeName,
                  locationSourceLabel = res.locationSource,
                  permissionDeniedNotice = false,
                ),
              )
            }
            emitTicks(accurateNowMillis(), forceMinuteEmit = true)
          }
        }
      } catch (c: CancellationException) {
        throw c
      } finally {
        _uiState.update {
          it.copy(
            syncStatus = it.syncStatus.copy(
              isSyncing = false,
              locationPermissionGranted = timeZoneResolver.hasCoarseLocationPermission(),
            ),
          )
        }
      }
    }
  }

  fun setAutoInternetTime(enabled: Boolean) {
    updateTheme(immediatePersist = true) { it.copy(autoInternetTime = enabled) }
    if (enabled) {
      syncIfNeeded(force = true)
    } else {
      internetSyncedUtcBaseMs = null
      emitTicks(System.currentTimeMillis(), forceMinuteEmit = true)
      _uiState.update {
        it.copy(
          syncStatus = it.syncStatus.copy(
            internetOffsetMs = 0L,
            roundTripMs = null,
            timeSourceLabel = "Device Clock",
          ),
        )
      }
    }
  }

  fun setAutoTimeZone(enabled: Boolean) {
    updateTheme { it.copy(autoTimeZone = enabled) }
    if (enabled) {
      if (timeZoneResolver.hasCoarseLocationPermission()) {
        syncIfNeeded(force = true)
      }
    } else {
      _uiState.update {
        it.copy(
          syncStatus = it.syncStatus.copy(
            activeTimeZoneId = TimeZone.getDefault().id,
            detectedPlaceName = null,
            locationSourceLabel = null,
            permissionDeniedNotice = false,
          ),
        )
      }
    }
  }

  fun onLocationPermissionResult(granted: Boolean) {
    if (granted) {
      hapticController.doubleTick()
      updateTheme { it.copy(autoTimeZone = true) }
      _uiState.update {
        it.copy(
          syncStatus = it.syncStatus.copy(
            locationPermissionGranted = true,
            permissionDeniedNotice = false,
          ),
        )
      }
      syncIfNeeded(force = true)
    } else {
      updateTheme { it.copy(autoTimeZone = false) }
      _uiState.update {
        it.copy(
          syncStatus = it.syncStatus.copy(
            locationPermissionGranted = false,
            permissionDeniedNotice = true,
          ),
        )
      }
    }
  }

  private fun needsOneHzTicker(): Boolean {
    val state = _uiState.value
    if (!state.isForeground) return false
    return if (state.isAmbientMode) {
      state.theme.showSeconds &&
        state.theme.aodClockStyle != AodClockStyle.ANALOG_MINIMAL &&
        state.theme.aodClockStyle != AodClockStyle.STACKED_BOLD &&
        state.theme.aodClockStyle != AodClockStyle.GLOW_OUTLINE
    } else {
      state.selectedTab == ClockTab.CLOCK &&
        state.theme.showSeconds &&
        !state.isThemeSheetOpen &&
        !state.isLockscreenEditorOpen
    }
  }

  private fun emitTicks(now: Long, forceMinuteEmit: Boolean = false) {
    _secondTickMillis.value = now
    val minuteEpoch = now / 60_000L
    val tzId = _uiState.value.syncStatus.activeTimeZoneId
    if (forceMinuteEmit || minuteEpoch != lastEmittedMinuteEpoch || tzId != lastEmittedTzId) {
      lastEmittedMinuteEpoch = minuteEpoch
      lastEmittedTzId = tzId
      _minuteTickMillis.value = now
    }
  }

  /**
   * Adaptive power-optimized ticker: runs at 1Hz only when live seconds are visible,
   * and sleeps directly until the next minute boundary during AOD/non-clock tabs.
   * Stops completely when the app moves to the background.
   */
  private fun restartForegroundTickerIfNeeded(forceReset: Boolean = false) {
    if (!_uiState.value.isForeground) {
      foregroundClockJob?.cancel()
      foregroundClockJob = null
      activeTickerOneHz = null
      return
    }
    val oneHz = needsOneHzTicker()
    if (!forceReset && activeTickerOneHz == oneHz && foregroundClockJob?.isActive == true) {
      return
    }
    activeTickerOneHz = oneHz
    foregroundClockJob?.cancel()
    foregroundClockJob = viewModelScope.launch {
      while (isActive) {
        val now = accurateNowMillis()
        emitTicks(now)
        checkAlarmsAt(now)
        val stepDelayMs = if (oneHz) {
          (1000L - (now % 1000L)).coerceIn(50L, 1000L)
        } else {
          (60_000L - (now % 60_000L)).coerceIn(250L, 60_000L)
        }
        delay(stepDelayMs)
      }
    }
  }

  private fun checkAlarmsAt(nowMillis: Long) {
    val state = _uiState.value
    val tzId = state.syncStatus.activeTimeZoneId
    val minuteEpoch = nowMillis / 60_000L
    if (minuteEpoch == lastCheckedMinuteEpoch && tzId == lastCheckedTzId) return
    lastCheckedMinuteEpoch = minuteEpoch
    lastCheckedTzId = tzId

    val tz = TimeZone.getTimeZone(tzId)
    val cal = Calendar.getInstance(tz).apply { timeInMillis = nowMillis }
    val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK) - 1
    val hr = cal.get(Calendar.HOUR_OF_DAY)
    val min = cal.get(Calendar.MINUTE)
    val minuteKey = "$tzId-${cal.get(Calendar.YEAR)}-${cal.get(Calendar.DAY_OF_YEAR)}-$hr-$min"
    if (minuteKey == lastCheckedMinuteKey) return

    val isInitialCheck = lastCheckedMinuteKey.isEmpty()
    lastCheckedMinuteKey = minuteKey
    if (isInitialCheck) return

    val matching = state.alarms.firstOrNull { alarm ->
      alarm.enabled &&
        alarm.hour == hr &&
        alarm.minute == min &&
        (alarm.days.isEmpty() || dayOfWeek in alarm.days)
    }
    if (matching != null) {
      val timeLabel = if (state.theme.use24h) {
        String.format(Locale.US, "%02d:%02d", hr, min)
      } else {
        val h12 = (hr % 12).let { if (it == 0) 12 else it }
        val amPm = if (hr >= 12) "PM" else "AM"
        String.format(Locale.US, "%d:%02d %s", h12, min, amPm)
      }
      triggerRinging(
        title = matching.label.ifBlank { "Alarm" },
        subtitle = timeLabel,
        tone = state.theme.alarmTone,
      )
    }
  }

  private fun scheduleTimerCompletion(delayMs: Long) {
    timerCompletionJob?.cancel()
    timerCompletionJob = viewModelScope.launch {
      delay(delayMs.coerceAtLeast(0L))
      if (_uiState.value.timerRunning) {
        onTimerFinished()
      }
    }
  }

  private fun onTimerFinished() {
    timerCompletionJob?.cancel()
    timerCompletionJob = null
    val tone = _uiState.value.theme.alarmTone
    _uiState.update {
      it.copy(
        timerRunning = false,
        timerPausedRemainMs = 0L,
        timerDeadlineElapsedMs = 0L,
      )
    }
    triggerRinging(
      title = "Timer Finished",
      subtitle = "Countdown complete",
      tone = tone,
    )
  }

  private fun triggerRinging(title: String, subtitle: String, tone: String) {
    _uiState.update { it.copy(ringingAlert = RingingAlert(title, subtitle)) }
    chimeSynthesizer.playChime(tone = tone, singleBurst = false)
    hapticController.startAlarmPulse()
  }

  fun playTestSound() {
    hapticController.doubleTick()
    chimeSynthesizer.playChime(tone = _uiState.value.theme.alarmTone, singleBurst = true)
  }

  fun dismissRinging() {
    chimeSynthesizer.stop()
    hapticController.stopAlarmPulse()
    hapticController.click()
    _uiState.update { it.copy(ringingAlert = null) }
  }

  // Navigation & Overlays
  fun selectTab(tab: ClockTab) {
    _uiState.update { it.copy(selectedTab = tab) }
    restartForegroundTickerIfNeeded()
  }

  fun setThemeSheetOpen(open: Boolean) {
    _uiState.update { it.copy(isThemeSheetOpen = open) }
    restartForegroundTickerIfNeeded()
  }

  fun setLockscreenEditorOpen(open: Boolean) {
    if (open) {
      editorInitialSnapshot = _uiState.value.theme
    } else {
      editorInitialSnapshot = null
    }
    _uiState.update { it.copy(isLockscreenEditorOpen = open) }
    restartForegroundTickerIfNeeded()
  }

  fun openLockscreenEditorFromStudio() {
    editorInitialSnapshot = _uiState.value.theme
    _uiState.update { it.copy(isThemeSheetOpen = false, isLockscreenEditorOpen = true) }
    restartForegroundTickerIfNeeded()
  }

  fun cancelLockscreenEditor() {
    val snapshot = editorInitialSnapshot
    editorInitialSnapshot = null
    if (snapshot != null) {
      updateTheme(immediatePersist = true) { snapshot }
    }
    _uiState.update { it.copy(isLockscreenEditorOpen = false) }
    restartForegroundTickerIfNeeded()
  }

  fun launchAodFromEditor() {
    editorInitialSnapshot = null
    _uiState.update { it.copy(isLockscreenEditorOpen = false, isAmbientMode = true) }
    restartForegroundTickerIfNeeded()
  }

  fun launchAodFromStudio() {
    _uiState.update { it.copy(isThemeSheetOpen = false, isAmbientMode = true) }
    restartForegroundTickerIfNeeded()
  }

  fun toggleAmbientMode() {
    _uiState.update { it.copy(isAmbientMode = !it.isAmbientMode) }
    restartForegroundTickerIfNeeded()
  }

  fun setAmbientMode(enabled: Boolean) {
    _uiState.update { it.copy(isAmbientMode = enabled) }
    restartForegroundTickerIfNeeded()
  }

  // Theme Studio Actions (debounced disk write prevents DataStore races during 120Hz slider/drag gestures)
  private fun updateTheme(
    immediatePersist: Boolean = false,
    transform: (ClockThemeConfig) -> ClockThemeConfig,
  ) {
    val updated = transform(_uiState.value.theme)
    if (updated == _uiState.value.theme) return
    _uiState.update { it.copy(theme = updated) }
    pendingThemeToSave = updated
    saveThemeJob?.cancel()
    saveThemeJob = viewModelScope.launch {
      if (!immediatePersist) delay(120L)
      withContext(NonCancellable) {
        repository.saveTheme(updated)
        if (pendingThemeToSave == updated) {
          pendingThemeToSave = null
        }
      }
    }
  }

  private fun flushPendingThemeSave() {
    val pending = pendingThemeToSave ?: return
    saveThemeJob?.cancel()
    saveThemeJob = viewModelScope.launch {
      withContext(NonCancellable) {
        repository.saveTheme(pending)
        if (pendingThemeToSave == pending) {
          pendingThemeToSave = null
        }
      }
    }
  }

  fun cycleSurfaceMode() {
    updateTheme(immediatePersist = true) { cur ->
      val order = SurfaceMode.entries
      cur.copy(surface = order[(cur.surface.ordinal + 1) % order.size])
    }
  }

  fun cycleNextShape() {
    updateTheme(immediatePersist = true) { it.copy(shape = it.shape.next()) }
  }

  fun setCustomAppName(name: String) {
    val sanitized = name.trim().take(36).ifBlank { ClockThemeConfig().customAppName }
    hapticController.doubleTick()
    updateTheme(immediatePersist = true) { it.copy(customAppName = sanitized) }
  }

  fun resetCustomAppName() {
    updateTheme(immediatePersist = true) { it.copy(customAppName = ClockThemeConfig().customAppName) }
  }

  fun setSeedColor(hex: String) = updateTheme { it.copy(seedColorHex = hex.uppercase()) }
  fun setPaletteScheme(scheme: PaletteScheme) = updateTheme(immediatePersist = true) { it.copy(scheme = scheme) }
  fun setSurfaceMode(mode: SurfaceMode) = updateTheme(immediatePersist = true) { it.copy(surface = mode) }
  fun setDialShape(shape: DialShape) = updateTheme(immediatePersist = true) { it.copy(shape = shape) }
  fun setClockLayout(layout: ClockLayout) = updateTheme(immediatePersist = true) { it.copy(layout = layout) }
  fun setHandStyle(style: HandStyle) = updateTheme(immediatePersist = true) { it.copy(handStyle = style) }
  fun setSweepMode(mode: SweepMode) = updateTheme(immediatePersist = true) { it.copy(sweepMode = mode) }
  fun setFontPersonality(font: FontPersonality) = updateTheme(immediatePersist = true) { it.copy(font = font) }
  fun setClockWeight(weight: Int) = updateTheme { it.copy(clockWeight = weight.coerceIn(300, 900)) }
  fun setCornerStyle(style: CornerStyle) = updateTheme(immediatePersist = true) { it.copy(roundness = style) }
  fun toggleUse24h() {
    updateTheme(immediatePersist = true) { it.copy(use24h = !it.use24h) }
  }

  fun toggleShowAmPm() {
    updateTheme(immediatePersist = true) { it.copy(showAmPm = !it.showAmPm) }
  }

  fun toggleShowSeconds() {
    updateTheme(immediatePersist = true) { it.copy(showSeconds = !it.showSeconds) }
    restartForegroundTickerIfNeeded()
  }

  fun toggleShowNumbers() {
    updateTheme(immediatePersist = true) { it.copy(showNumbers = !it.showNumbers) }
  }

  fun applyPreset(preset: CuratedPreset) {
    updateTheme(immediatePersist = true) { cur ->
      cur.copy(
        seedColorHex = preset.seedColorHex,
        scheme = preset.scheme,
        surface = preset.surface,
        shape = preset.shape,
        font = preset.font,
      )
    }
  }

  fun setAodOrientation(mode: AodOrientationMode) {
    updateTheme(immediatePersist = true) { it.copy(aodOrientation = mode) }
  }

  fun setAodStyle(style: AodStyle) {
    updateTheme(immediatePersist = true) { cur ->
      if (cur.aodStyle == style) cur else cur.copy(aodStyle = style)
    }
  }

  fun setAodClockStyle(clockStyle: AodClockStyle) {
    updateTheme(immediatePersist = true) { it.copy(aodClockStyle = clockStyle) }
    restartForegroundTickerIfNeeded()
  }

  fun setAodClockPosition(position: AodClockPosition) {
    updateTheme(immediatePersist = true) { it.copy(aodClockPosition = position) }
  }

  fun setAodClockScale(scale: Float) {
    updateTheme { it.copy(aodClockScale = scale.coerceIn(0.72f, 1.35f)) }
  }

  fun setAodClockWeight(weight: Int) {
    updateTheme { it.copy(aodClockWeight = weight.coerceIn(300, 900)) }
  }

  fun setAodClockOffsetY(offsetY: Float) {
    updateTheme { it.copy(aodClockOffsetY = offsetY.coerceIn(-48f, 48f)) }
  }

  fun toggleAodAdaptToWallpaper() {
    updateTheme(immediatePersist = true) {
      val next = !it.aodAdaptToWallpaper
      it.copy(
        aodAdaptToWallpaper = next,
        aodColorPaletteIndex = if (next) -1 else 4,
      )
    }
  }

  fun setAodColorPaletteIndex(index: Int) {
    val clamped = index.coerceIn(-1, 4)
    updateTheme(immediatePersist = true) {
      it.copy(
        aodColorPaletteIndex = clamped,
        aodAdaptToWallpaper = clamped != 4,
      )
    }
  }

  fun setAodWallpaper(preset: AodWallpaperPreset) {
    updateTheme(immediatePersist = true) { it.copy(aodWallpaper = preset) }
  }

  fun setAodWallpaperEffect(effect: AodWallpaperEffect) {
    updateTheme(immediatePersist = true) { it.copy(aodWallpaperEffect = effect) }
  }

  fun setAodWallpaperBrightness(brightness: Float) {
    updateTheme { it.copy(aodWallpaperBrightness = brightness.coerceIn(0.10f, 0.85f)) }
  }

  fun toggleAodNightRedMode() {
    updateTheme(immediatePersist = true) { it.copy(aodNightRedMode = !it.aodNightRedMode) }
  }

  fun toggleAodKeepScreenOn() {
    updateTheme(immediatePersist = true) { it.copy(aodKeepScreenOn = !it.aodKeepScreenOn) }
  }

  fun toggleAodShowNextAlarmWidget() {
    updateTheme(immediatePersist = true) { it.copy(aodShowNextAlarmWidget = !it.aodShowNextAlarmWidget) }
  }

  fun toggleAodShowWorldCityWidget() {
    updateTheme(immediatePersist = true) { it.copy(aodShowWorldCityWidget = !it.aodShowWorldCityWidget) }
  }

  fun setAodLeftShortcut(shortcut: LockscreenShortcut) {
    updateTheme(immediatePersist = true) { it.copy(aodLeftShortcut = shortcut) }
  }

  fun setAodRightShortcut(shortcut: LockscreenShortcut) {
    updateTheme(immediatePersist = true) { it.copy(aodRightShortcut = shortcut) }
  }

  fun restoreThemeSnapshot(snapshot: ClockThemeConfig) {
    updateTheme(immediatePersist = true) { snapshot }
    restartForegroundTickerIfNeeded()
  }

  fun importCustomAodWallpaper(uri: Uri) {
    viewModelScope.launch {
      val saveRes = repository.saveCustomAodWallpaper(uri)
      if (saveRes.isSuccess) {
        val loaded = repository.loadCustomAodWallpaperBitmap()
        if (loaded != null) {
          hapticController.doubleTick()
          _uiState.update { it.copy(customAodWallpaperBitmap = loaded) }
          updateTheme(immediatePersist = true) {
            it.copy(
              aodHasCustomWallpaper = true,
              aodWallpaper = AodWallpaperPreset.CUSTOM_PHOTO,
            )
          }
        }
      }
    }
  }

  fun resetTheme() {
    hapticController.click()
    updateTheme(immediatePersist = true) { ClockThemeConfig() }
    restartForegroundTickerIfNeeded()
  }

  fun exportThemeJson(): String = repository.encodeThemeJson(_uiState.value.theme)

  fun importThemeJson(raw: String): Result<Unit> {
    val parsed = repository.parseThemeJson(raw)
    return parsed.map { config ->
      updateTheme(immediatePersist = true) { config }
      restartForegroundTickerIfNeeded()
    }
  }

  // World Clock Actions
  fun addWorldCity(city: WorldCity) {
    val current = _uiState.value.worldCities
    if (current.any { it.name == city.name && it.timeZoneId == city.timeZoneId }) return
    val updated = current + city
    _uiState.update { it.copy(worldCities = updated) }
    viewModelScope.launch { repository.saveWorldCities(updated) }
  }

  fun removeWorldCity(city: WorldCity) {
    val updated = _uiState.value.worldCities.filterNot {
      it.name == city.name && it.timeZoneId == city.timeZoneId
    }
    _uiState.update { it.copy(worldCities = updated) }
    viewModelScope.launch { repository.saveWorldCities(updated) }
  }

  // Alarm Actions
  fun addAlarm(hour: Int, minute: Int, label: String, days: List<Int>) {
    val current = _uiState.value.alarms
    val nextId = maxOf(
      System.currentTimeMillis(),
      (current.maxOfOrNull { it.id } ?: 0L) + 1L,
    )
    val newAlarm = AlarmItem(
      id = nextId,
      hour = hour.coerceIn(0, 23),
      minute = minute.coerceIn(0, 59),
      label = label.trim().ifEmpty { "Alarm" },
      days = days.sorted(),
      enabled = true,
    )
    val updated = current + newAlarm
    _uiState.update { it.copy(alarms = updated) }
    viewModelScope.launch { repository.saveAlarms(updated) }
  }

  fun toggleAlarm(id: Long) {
    val updated = _uiState.value.alarms.map { alarm ->
      if (alarm.id == id) alarm.copy(enabled = !alarm.enabled) else alarm
    }
    _uiState.update { it.copy(alarms = updated) }
    viewModelScope.launch { repository.saveAlarms(updated) }
  }

  fun deleteAlarm(id: Long) {
    hapticController.click()
    val updated = _uiState.value.alarms.filterNot { it.id == id }
    _uiState.update { it.copy(alarms = updated) }
    viewModelScope.launch { repository.saveAlarms(updated) }
  }

  // Timer Actions
  fun setTimerPreset(seconds: Int) {
    hapticController.tick()
    timerCompletionJob?.cancel()
    timerCompletionJob = null
    val totalMs = seconds * 1000L
    _uiState.update {
      it.copy(
        timerRunning = false,
        timerTotalMs = totalMs,
        timerPausedRemainMs = totalMs,
        timerDeadlineElapsedMs = 0L,
      )
    }
  }

  fun toggleTimer() {
    hapticController.heavyClick()
    val cur = _uiState.value
    val nowElapsed = SystemClock.elapsedRealtime()
    if (cur.timerRunning) {
      val remain = cur.currentTimerRemainMs(nowElapsed)
      timerCompletionJob?.cancel()
      timerCompletionJob = null
      _uiState.update {
        it.copy(
          timerRunning = false,
          timerPausedRemainMs = remain,
          timerDeadlineElapsedMs = 0L,
        )
      }
    } else {
      val startRemain = if (cur.timerPausedRemainMs <= 0L) cur.timerTotalMs else cur.timerPausedRemainMs
      val deadline = nowElapsed + startRemain
      _uiState.update {
        it.copy(
          timerRunning = true,
          timerPausedRemainMs = startRemain,
          timerDeadlineElapsedMs = deadline,
        )
      }
      scheduleTimerCompletion(startRemain)
    }
  }

  fun resetTimer() {
    hapticController.click()
    timerCompletionJob?.cancel()
    timerCompletionJob = null
    _uiState.update {
      it.copy(
        timerRunning = false,
        timerPausedRemainMs = it.timerTotalMs,
        timerDeadlineElapsedMs = 0L,
      )
    }
  }

  fun addTimerMinute() {
    hapticController.tick()
    val cur = _uiState.value
    if (cur.timerRunning) {
      val newDeadline = cur.timerDeadlineElapsedMs + 60_000L
      val remain = (newDeadline - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
      _uiState.update {
        it.copy(
          timerTotalMs = it.timerTotalMs + 60_000L,
          timerDeadlineElapsedMs = newDeadline,
        )
      }
      scheduleTimerCompletion(remain)
    } else {
      _uiState.update {
        it.copy(
          timerTotalMs = it.timerTotalMs + 60_000L,
          timerPausedRemainMs = it.timerPausedRemainMs + 60_000L,
        )
      }
    }
  }

  // Stopwatch Actions
  fun toggleStopwatch() {
    hapticController.heavyClick()
    val cur = _uiState.value
    val nowElapsed = SystemClock.elapsedRealtime()
    if (cur.stopwatchRunning) {
      val total = cur.currentStopwatchElapsedMs(nowElapsed)
      _uiState.update {
        it.copy(
          stopwatchRunning = false,
          stopwatchAccumulatedMs = total,
          stopwatchStartElapsedMs = 0L,
        )
      }
    } else {
      _uiState.update {
        it.copy(
          stopwatchRunning = true,
          stopwatchStartElapsedMs = nowElapsed,
        )
      }
    }
  }

  fun resetStopwatch() {
    hapticController.click()
    _uiState.update {
      it.copy(
        stopwatchRunning = false,
        stopwatchAccumulatedMs = 0L,
        stopwatchStartElapsedMs = 0L,
        stopwatchLaps = emptyList(),
      )
    }
  }

  fun recordLap() {
    val cur = _uiState.value
    val currentTotal = cur.currentStopwatchElapsedMs()
    if (!cur.stopwatchRunning && currentTotal == 0L) return
    hapticController.doubleTick()
    val prevTotal = cur.stopwatchLaps.firstOrNull()?.totalMs ?: 0L
    val newLap = StopwatchLap(
      number = cur.stopwatchLaps.size + 1,
      splitMs = (currentTotal - prevTotal).coerceAtLeast(0L),
      totalMs = currentTotal,
    )
    _uiState.update { it.copy(stopwatchLaps = listOf(newLap) + it.stopwatchLaps) }
  }

  override fun onCleared() {
    super.onCleared()
    foregroundClockJob?.cancel()
    timerCompletionJob?.cancel()
    syncJob?.cancel()
    chimeSynthesizer.release()
    hapticController.stopAlarmPulse()
  }
}
