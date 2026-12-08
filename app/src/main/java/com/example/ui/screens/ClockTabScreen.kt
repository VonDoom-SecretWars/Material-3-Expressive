package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocationSearching
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.ClockCatalogs
import com.example.model.ClockLayout
import com.example.model.ClockThemeConfig
import com.example.model.TimeSyncStatus
import com.example.model.WorldCity
import com.example.ui.components.AnalogClockDial
import com.example.ui.components.ExpressiveSwitch
import com.example.ui.theme.LocalExpressiveTokens
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlinx.coroutines.flow.StateFlow

@Composable
fun ClockTabScreen(
  minuteTickMillis: Long,
  secondTickFlow: StateFlow<Long>,
  accurateMillisProvider: () -> Long,
  isForeground: Boolean,
  theme: ClockThemeConfig,
  syncStatus: TimeSyncStatus,
  worldCities: List<WorldCity>,
  onOpenAddCity: () -> Unit,
  onOpenTimeSync: () -> Unit,
  onTapDialToMorph: () -> Unit,
  onRemoveCity: (WorldCity) -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(bottom = 160.dp),
    verticalArrangement = Arrangement.spacedBy(20.dp),
  ) {
    HeroClockCard(
      minuteTickMillis = minuteTickMillis,
      secondTickFlow = secondTickFlow,
      accurateMillisProvider = accurateMillisProvider,
      isForeground = isForeground,
      theme = theme,
      syncStatus = syncStatus,
      onTapDialToMorph = onTapDialToMorph,
      onClickTimeZoneChip = onOpenTimeSync,
    )

    WorldClockSection(
      minuteBucket = minuteTickMillis / 60_000L,
      minuteTickMillis = minuteTickMillis,
      activeTimeZoneId = syncStatus.activeTimeZoneId,
      use24h = theme.use24h,
      showAmPm = theme.showAmPm,
      cities = worldCities,
      onOpenAddCity = onOpenAddCity,
      onRemoveCity = onRemoveCity,
    )
  }
}

@Composable
fun HeroClockCard(
  minuteTickMillis: Long,
  secondTickFlow: StateFlow<Long>,
  accurateMillisProvider: () -> Long,
  isForeground: Boolean,
  theme: ClockThemeConfig,
  syncStatus: TimeSyncStatus,
  onTapDialToMorph: () -> Unit,
  onClickTimeZoneChip: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
  isAmbient: Boolean = false,
) {
  val colors = MaterialTheme.colorScheme
  val tokens = LocalExpressiveTokens.current
  val glowColorState = rememberUpdatedState(
    if (isAmbient) Color.Transparent else colors.primaryContainer.copy(alpha = 0.35f),
  )
  val isAmbientState = rememberUpdatedState(isAmbient)

  Surface(
    shape = RoundedCornerShape(tokens.radii.xl),
    color = if (isAmbient) Color.Transparent else colors.surfaceContainerLow,
    border = if (isAmbient) null else BorderStroke(1.dp, colors.outlineVariant),
    modifier = modifier.fillMaxWidth(),
  ) {
    BoxWithConstraints(
      modifier = Modifier
        .fillMaxWidth()
        .drawWithCache {
          val glowBrush = if (!isAmbientState.value) {
            Brush.radialGradient(
              colors = listOf(glowColorState.value, Color.Transparent),
              center = Offset(size.width * 0.85f, size.height * 0.15f),
              radius = size.maxDimension * 0.55f,
            )
          } else {
            null
          }
          onDrawBehind {
            if (glowBrush != null) {
              drawRect(brush = glowBrush)
            }
          }
        }
        .padding(horizontal = 24.dp, vertical = if (isAmbient) 32.dp else 28.dp),
    ) {
      val useSideBySide = maxWidth >= 600.dp && theme.layout == ClockLayout.HYBRID

      if (useSideBySide) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(36.dp, Alignment.CenterHorizontally),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          AnalogClockDial(
            secondTickFlow = secondTickFlow,
            minuteTickMillis = minuteTickMillis,
            accurateMillisProvider = accurateMillisProvider,
            timeZoneId = syncStatus.activeTimeZoneId,
            dialShape = theme.shape,
            handStyle = theme.handStyle,
            sweepMode = theme.sweepMode,
            showSeconds = theme.showSeconds,
            showNumbers = theme.showNumbers,
            isAmbient = isAmbient,
            isForeground = isForeground,
            onTapDial = onTapDialToMorph,
            dialDescription = stringResource(R.string.cd_morph_dial),
            size = if (isAmbient) 280.dp else 248.dp,
            modifier = Modifier.testTag("hero_analog_dial"),
          )

          DigitalReadoutBlock(
            minuteTickMillis = minuteTickMillis,
            secondTickFlow = secondTickFlow,
            theme = theme,
            syncStatus = syncStatus,
            centered = false,
            showDigits = true,
            isAmbient = isAmbient,
            onClickTimeZoneChip = onClickTimeZoneChip,
            modifier = Modifier.weight(1f),
          )
        }
      } else {
        Column(
          modifier = Modifier.fillMaxWidth(),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
          if (theme.layout != ClockLayout.DIGITAL) {
            AnalogClockDial(
              secondTickFlow = secondTickFlow,
              minuteTickMillis = minuteTickMillis,
              accurateMillisProvider = accurateMillisProvider,
              timeZoneId = syncStatus.activeTimeZoneId,
              dialShape = theme.shape,
              handStyle = theme.handStyle,
              sweepMode = theme.sweepMode,
              showSeconds = theme.showSeconds,
              showNumbers = theme.showNumbers,
              isAmbient = isAmbient,
              isForeground = isForeground,
              onTapDial = onTapDialToMorph,
              dialDescription = stringResource(R.string.cd_morph_dial),
              size = if (isAmbient || theme.layout == ClockLayout.ANALOG) 268.dp else 232.dp,
              modifier = Modifier.testTag("hero_analog_dial"),
            )
          }

          DigitalReadoutBlock(
            minuteTickMillis = minuteTickMillis,
            secondTickFlow = secondTickFlow,
            theme = theme,
            syncStatus = syncStatus,
            centered = true,
            showDigits = theme.layout != ClockLayout.ANALOG,
            isAmbient = isAmbient,
            onClickTimeZoneChip = onClickTimeZoneChip,
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DigitalReadoutBlock(
  minuteTickMillis: Long,
  secondTickFlow: StateFlow<Long>,
  theme: ClockThemeConfig,
  syncStatus: TimeSyncStatus,
  centered: Boolean,
  showDigits: Boolean,
  isAmbient: Boolean,
  onClickTimeZoneChip: (() -> Unit)?,
  modifier: Modifier = Modifier,
) {
  val colors = MaterialTheme.colorScheme
  val tokens = LocalExpressiveTokens.current

  val activeTz = remember(syncStatus.activeTimeZoneId) {
    TimeZone.getTimeZone(syncStatus.activeTimeZoneId)
  }
  val cal = remember(activeTz) { Calendar.getInstance(activeTz) }
  val minuteBucket = minuteTickMillis / 60_000L
  val (hrs, mins) = remember(minuteBucket, activeTz) {
    cal.timeInMillis = minuteTickMillis
    cal.get(Calendar.HOUR_OF_DAY) to cal.get(Calendar.MINUTE)
  }

  val hourStr = if (theme.use24h) {
    String.format(Locale.US, "%02d", hrs)
  } else {
    val h12 = hrs % 12
    (if (h12 == 0) 12 else h12).toString()
  }
  val minStr = String.format(Locale.US, "%02d", mins)
  val amPmStr = if (hrs >= 12) "PM" else "AM"

  val dateFormatter = remember(activeTz) {
    SimpleDateFormat("EEEE, MMM d", Locale.getDefault()).apply { timeZone = activeTz }
  }
  val dateText = remember(minuteBucket, dateFormatter) {
    dateFormatter.format(Date(minuteTickMillis))
  }
  val tzLabel = remember(syncStatus.activeTimeZoneId, syncStatus.detectedPlaceName, theme.autoTimeZone, theme.autoInternetTime, syncStatus.lastSyncUtcMillis) {
    val city = syncStatus.detectedPlaceName
      ?: syncStatus.activeTimeZoneId.substringAfterLast('/').replace('_', ' ')
    val suffix = when {
      theme.autoTimeZone && theme.autoInternetTime && syncStatus.lastSyncUtcMillis != null -> " · Auto TZ · Net"
      theme.autoTimeZone -> " · Auto TZ"
      theme.autoInternetTime && syncStatus.lastSyncUtcMillis != null -> " · Net Sync"
      else -> ""
    }
    "$city$suffix"
  }

  Column(
    modifier = modifier.fillMaxWidth(),
    horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    if (showDigits) {
      Row(
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = "$hourStr:$minStr",
          style = MaterialTheme.typography.displayLarge.copy(
            fontFamily = tokens.displayFamily,
            fontWeight = tokens.clockFontWeight,
            fontSize = if (isAmbient) 68.sp else 58.sp,
            lineHeight = if (isAmbient) 72.sp else 60.sp,
            fontFeatureSettings = "tnum",
          ),
          color = colors.onSurface,
        )

        if (theme.showSeconds) {
          DigitalTimeSeconds(
            secondTickFlow = secondTickFlow,
            timeZoneId = syncStatus.activeTimeZoneId,
            style = MaterialTheme.typography.headlineMedium.copy(
              fontFamily = tokens.displayFamily,
              fontWeight = FontWeight.SemiBold,
              fontFeatureSettings = "tnum",
            ),
            color = colors.primary,
            modifier = Modifier.padding(bottom = 8.dp),
          )
        }

        if (!theme.use24h && theme.showAmPm) {
          Surface(
            shape = CircleShape,
            color = colors.tertiaryContainer,
            contentColor = colors.onTertiaryContainer,
            modifier = Modifier
              .padding(bottom = 10.dp)
              .testTag("clock_ampm_badge"),
          ) {
            Text(
              text = amPmStr,
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            )
          }
        }
      }
    }

    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(10.dp, if (centered) Alignment.CenterHorizontally else Alignment.Start),
      verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
    ) {
      Text(
        text = dateText,
        style = MaterialTheme.typography.titleMedium,
        color = colors.onSurfaceVariant,
        modifier = Modifier.align(Alignment.CenterVertically),
      )

      val chipIcon = when {
        theme.autoTimeZone && syncStatus.locationPermissionGranted -> Icons.Rounded.MyLocation
        theme.autoTimeZone -> Icons.Rounded.LocationSearching
        else -> Icons.Rounded.Public
      }

      if (onClickTimeZoneChip != null && !isAmbient) {
        Surface(
          onClick = onClickTimeZoneChip,
          shape = CircleShape,
          color = colors.surfaceContainerHigh,
          contentColor = colors.onSurfaceVariant,
          border = BorderStroke(1.dp, colors.outlineVariant),
          modifier = Modifier.testTag("timezone_sync_chip"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            if (syncStatus.isSyncing) {
              CircularProgressIndicator(
                strokeWidth = 2.dp,
                modifier = Modifier.size(13.dp),
                color = colors.primary,
              )
            } else {
              Icon(
                imageVector = chipIcon,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(14.dp),
              )
            }
            Text(
              text = tzLabel,
              style = MaterialTheme.typography.labelMedium,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      } else {
        Surface(
          shape = CircleShape,
          color = colors.surfaceContainerHigh,
          contentColor = colors.onSurfaceVariant,
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            Icon(
              imageVector = chipIcon,
              contentDescription = null,
              modifier = Modifier.size(14.dp),
            )
            Text(
              text = tzLabel,
              style = MaterialTheme.typography.labelMedium,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun DigitalTimeSeconds(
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
internal fun TimeSyncSettingsDialog(
  theme: ClockThemeConfig,
  syncStatus: TimeSyncStatus,
  onToggleInternetTime: (Boolean) -> Unit,
  onRequestAutoTimeZone: (Boolean) -> Unit,
  onSyncNow: () -> Unit,
  onDismiss: () -> Unit,
) {
  val colors = MaterialTheme.colorScheme
  val tokens = LocalExpressiveTokens.current

  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(tokens.radii.xl),
      color = colors.surfaceContainerHigh,
      border = BorderStroke(1.dp, colors.outlineVariant),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column {
            Text(
              text = "TIME & TIME ZONE SYNC",
              style = MaterialTheme.typography.labelSmall,
              color = colors.primary,
            )
            Text(
              text = "Network & Low-Power Zone",
              style = MaterialTheme.typography.titleLarge,
              color = colors.onSurface,
            )
          }
          IconButton(onClick = onDismiss) {
            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_close))
          }
        }

        // Toggle 1: Internet Accurate Time
        Surface(
          shape = RoundedCornerShape(tokens.radii.md),
          color = colors.surfaceContainer,
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
              Text(
                text = "Internet Accurate Time",
                style = MaterialTheme.typography.titleMedium,
                color = colors.onSurface,
              )
              Text(
                text = "SNTP atomic sync with HTTPS fallback",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
              )
            }
            ExpressiveSwitch(
              checked = theme.autoInternetTime,
              onCheckedChange = { onToggleInternetTime(!theme.autoInternetTime) },
              modifier = Modifier.testTag("switch_internet_time"),
            )
          }
        }

        // Toggle 2: Auto Time Zone (Low-Power Coarse Location)
        Surface(
          shape = RoundedCornerShape(tokens.radii.md),
          color = colors.surfaceContainer,
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
              Text(
                text = "Auto Time Zone (Low Power)",
                style = MaterialTheme.typography.titleMedium,
                color = colors.onSurface,
              )
              Text(
                text = "Uses coarse Wi-Fi/Cell location only (no GPS)",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
              )
            }
            ExpressiveSwitch(
              checked = theme.autoTimeZone && syncStatus.locationPermissionGranted,
              onCheckedChange = {
                val next = !(theme.autoTimeZone && syncStatus.locationPermissionGranted)
                onRequestAutoTimeZone(next)
              },
              modifier = Modifier.testTag("switch_auto_timezone"),
            )
          }
        }

        if (syncStatus.permissionDeniedNotice) {
          Text(
            text = "Coarse location permission was denied. Enable it when prompted to auto-adjust your time zone.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.error,
          )
        }

        HorizontalDivider(color = colors.outlineVariant)

        // Diagnostics readout
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          SyncInfoRow(
            label = "Active Time Zone",
            value = buildString {
              append(syncStatus.activeTimeZoneId)
              if (!syncStatus.detectedPlaceName.isNullOrBlank()) {
                append(" (${syncStatus.detectedPlaceName})")
              }
            },
          )
          SyncInfoRow(
            label = "Time Source",
            value = syncStatus.timeSourceLabel,
          )
          SyncInfoRow(
            label = "Clock Offset",
            value = if (syncStatus.lastSyncUtcMillis != null && theme.autoInternetTime) {
              val sign = if (syncStatus.internetOffsetMs >= 0) "+" else ""
              val rtt = syncStatus.roundTripMs?.let { " · RTT ${it}ms" } ?: ""
              "$sign${syncStatus.internetOffsetMs}ms$rtt"
            } else {
              "Not synced"
            },
          )
          if (syncStatus.locationSourceLabel != null) {
            SyncInfoRow(
              label = "Location Mode",
              value = syncStatus.locationSourceLabel,
            )
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
        ) {
          OutlinedButton(onClick = onDismiss, shape = CircleShape) {
            Text(stringResource(R.string.cd_close))
          }
          Button(
            onClick = onSyncNow,
            enabled = !syncStatus.isSyncing,
            shape = CircleShape,
            modifier = Modifier.testTag("sync_now_button"),
          ) {
            Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(if (syncStatus.isSyncing) "Syncing…" else "Sync Now")
          }
        }
      }
    }
  }
}

@Composable
private fun SyncInfoRow(label: String, value: String) {
  val colors = MaterialTheme.colorScheme
  val tokens = LocalExpressiveTokens.current
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      color = colors.onSurfaceVariant,
    )
    Text(
      text = value,
      style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.monoFamily),
      color = colors.onSurface,
      textAlign = TextAlign.End,
      maxLines = 1,
      overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
      modifier = Modifier.weight(1f),
    )
  }
}

@Composable
private fun WorldClockSection(
  minuteBucket: Long,
  minuteTickMillis: Long,
  activeTimeZoneId: String,
  use24h: Boolean,
  showAmPm: Boolean,
  cities: List<WorldCity>,
  onOpenAddCity: () -> Unit,
  onRemoveCity: (WorldCity) -> Unit,
) {
  val colors = MaterialTheme.colorScheme
  val tokens = LocalExpressiveTokens.current

  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = stringResource(R.string.world_clock_title),
        style = MaterialTheme.typography.titleLarge,
        color = colors.onSurface,
      )
      Surface(
        shape = CircleShape,
        color = colors.surfaceContainerHigh,
        border = BorderStroke(1.dp, colors.outlineVariant),
      ) {
        Text(
          text = if (cities.size == 1) "1 city" else "${cities.size} cities",
          style = MaterialTheme.typography.labelMedium,
          color = colors.onSurfaceVariant,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
        )
      }
    }

    if (cities.isEmpty()) {
      Surface(
        onClick = onOpenAddCity,
        shape = RoundedCornerShape(tokens.radii.lg),
        color = colors.surfaceContainer,
        border = BorderStroke(1.dp, colors.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(24.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Public,
            contentDescription = null,
            tint = colors.primary,
            modifier = Modifier.size(32.dp),
          )
          Text(
            text = stringResource(R.string.empty_world_cities),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
          )
        }
      }
    } else {
      BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val columns = if (maxWidth >= 600.dp) 2 else 1
        val rows = cities.chunked(columns)
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          rows.forEach { rowCities ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              rowCities.forEach { city ->
                WorldCityCard(
                  city = city,
                  minuteBucket = minuteBucket,
                  minuteTickMillis = minuteTickMillis,
                  activeTimeZoneId = activeTimeZoneId,
                  use24h = use24h,
                  showAmPm = showAmPm,
                  onRemove = { onRemoveCity(city) },
                  modifier = Modifier.weight(1f),
                )
              }
              if (rowCities.size < columns) {
                Spacer(modifier = Modifier.weight(1f))
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun WorldCityCard(
  city: WorldCity,
  minuteBucket: Long,
  minuteTickMillis: Long,
  activeTimeZoneId: String,
  use24h: Boolean,
  showAmPm: Boolean,
  onRemove: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = MaterialTheme.colorScheme
  val tokens = LocalExpressiveTokens.current

  val cityTz = remember(city.timeZoneId) { TimeZone.getTimeZone(city.timeZoneId) }
  val activeTz = remember(activeTimeZoneId) { TimeZone.getTimeZone(activeTimeZoneId) }
  val timeFormatter = remember(use24h, showAmPm, cityTz) {
    val pattern = when {
      use24h -> "HH:mm"
      showAmPm -> "h:mm a"
      else -> "h:mm"
    }
    SimpleDateFormat(pattern, Locale.getDefault()).apply { timeZone = cityTz }
  }
  val timeFormatted = remember(minuteBucket, timeFormatter) {
    timeFormatter.format(Date(minuteTickMillis))
  }

  val cityCal = remember(cityTz) { Calendar.getInstance(cityTz) }
  val localCal = remember(activeTz) { Calendar.getInstance(activeTz) }
  val (cityHour, dayDiffText) = remember(minuteBucket, cityTz, activeTz) {
    cityCal.timeInMillis = minuteTickMillis
    localCal.timeInMillis = minuteTickMillis
    val hr = cityCal.get(Calendar.HOUR_OF_DAY)
    val cityDays = cityCal.get(Calendar.YEAR) * 400 + cityCal.get(Calendar.DAY_OF_YEAR)
    val localDays = localCal.get(Calendar.YEAR) * 400 + localCal.get(Calendar.DAY_OF_YEAR)
    val dayWord = when {
      cityDays == localDays -> "Today"
      cityDays > localDays -> "Tomorrow"
      else -> "Yesterday"
    }
    val diffMinutes = (cityTz.getOffset(minuteTickMillis) - activeTz.getOffset(minuteTickMillis)) / 60_000
    val offsetText = if (diffMinutes == 0) {
      "Same time"
    } else {
      val sign = if (diffMinutes > 0) "+" else "-"
      val absMins = kotlin.math.abs(diffMinutes)
      val h = absMins / 60
      val m = absMins % 60
      if (m == 0) "$sign${h}h" else "$sign${h}h${m}m"
    }
    hr to "$dayWord · $offsetText"
  }
  val isDaytime = cityHour in 6..17

  Surface(
    shape = RoundedCornerShape(tokens.radii.lg),
    color = colors.surfaceContainer,
    border = BorderStroke(1.dp, colors.outlineVariant),
    modifier = modifier,
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 18.dp, vertical = 16.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(
        modifier = Modifier
          .weight(1f)
          .padding(end = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Text(
          text = city.name,
          style = MaterialTheme.typography.titleMedium,
          color = colors.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = if (isDaytime) Icons.Rounded.WbSunny else Icons.Rounded.Bedtime,
            contentDescription = null,
            tint = colors.primary,
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = dayDiffText,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Text(
          text = timeFormatted,
          style = MaterialTheme.typography.headlineMedium.copy(
            fontFamily = tokens.displayFamily,
            fontFeatureSettings = "tnum",
          ),
          color = colors.onSurface,
        )
        IconButton(onClick = onRemove) {
          Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = stringResource(R.string.cd_remove_city),
            tint = colors.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
          )
        }
      }
    }
  }
}

@Composable
internal fun AddCityDialog(
  minuteTickMillis: Long,
  use24h: Boolean,
  showAmPm: Boolean = true,
  existingCities: List<WorldCity>,
  onSelectCity: (WorldCity) -> Unit,
  onDismiss: () -> Unit,
) {
  val colors = MaterialTheme.colorScheme
  val tokens = LocalExpressiveTokens.current
  var query by remember { mutableStateOf("") }

  val filtered = remember(query, existingCities) {
    val q = query.trim().lowercase()
    ClockCatalogs.CITY_CATALOG.filter { city ->
      (q.isEmpty() || city.name.lowercase().contains(q) || city.timeZoneId.lowercase().contains(q))
    }
  }

  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(tokens.radii.xl),
      color = colors.surfaceContainerHigh,
      border = BorderStroke(1.dp, colors.outlineVariant),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = stringResource(R.string.add_city),
            style = MaterialTheme.typography.titleLarge,
            color = colors.onSurface,
          )
          IconButton(onClick = onDismiss) {
            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_close))
          }
        }

        OutlinedTextField(
          value = query,
          onValueChange = { query = it },
          placeholder = { Text(stringResource(R.string.search_city_hint)) },
          leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
          singleLine = true,
          shape = RoundedCornerShape(tokens.radii.md),
          modifier = Modifier.fillMaxWidth(),
        )

        LazyColumn(
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 320.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items(filtered, key = { "${it.name}_${it.timeZoneId}" }) { city ->
            val timeFormatter = remember(use24h, showAmPm, city.timeZoneId) {
              val pattern = when {
                use24h -> "HH:mm"
                showAmPm -> "h:mm a"
                else -> "h:mm"
              }
              SimpleDateFormat(pattern, Locale.getDefault()).apply {
                timeZone = TimeZone.getTimeZone(city.timeZoneId)
              }
            }
            val timeStr = remember(minuteTickMillis / 60_000L, timeFormatter) {
              timeFormatter.format(Date(minuteTickMillis))
            }
            val alreadyAdded = existingCities.any {
              it.name == city.name && it.timeZoneId == city.timeZoneId
            }
            Surface(
              onClick = { onSelectCity(city) },
              enabled = !alreadyAdded,
              shape = RoundedCornerShape(tokens.radii.md),
              color = if (alreadyAdded) colors.surfaceContainerLowest else colors.surfaceContainer,
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(
                  modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
                ) {
                  Text(
                    text = city.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (alreadyAdded) colors.onSurfaceVariant else colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = city.timeZoneId,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                Text(
                  text = if (alreadyAdded) "Added" else timeStr,
                  style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                  color = if (alreadyAdded) colors.onSurfaceVariant else colors.primary,
                )
              }
            }
          }
        }
      }
    }
  }
}
