package com.example.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.R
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
import com.example.model.CuratedPreset
import com.example.model.DialShape
import com.example.model.FontPersonality
import com.example.model.HandStyle
import com.example.model.PaletteScheme
import com.example.model.SurfaceMode
import com.example.model.SweepMode
import com.example.ui.components.ConnectedButtonGroup
import com.example.ui.components.ExpressiveSwitch
import com.example.ui.components.ShapePreviewIcon
import com.example.ui.theme.DynamicColorEngine
import com.example.ui.theme.LocalExpressiveTokens
import kotlin.math.roundToInt

private enum class StudioSectionTab(val label: String) {
  APP_THEME("App Theme"),
  ONE_UI_AOD("One UI 9 AOD"),
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ThemeStudioSheet(
  theme: ClockThemeConfig,
  minuteTickMillis: Long,
  activeTimeZoneId: String,
  customAodWallpaperBitmap: Bitmap?,
  autoTimeZoneActive: Boolean,
  onDismiss: () -> Unit,
  onApplyPreset: (CuratedPreset) -> Unit,
  onSelectSeedColor: (String) -> Unit,
  onSelectScheme: (PaletteScheme) -> Unit,
  onSelectSurface: (SurfaceMode) -> Unit,
  onSelectShape: (DialShape) -> Unit,
  onSelectLayout: (ClockLayout) -> Unit,
  onSelectHandStyle: (HandStyle) -> Unit,
  onSelectSweepMode: (SweepMode) -> Unit,
  onSelectFont: (FontPersonality) -> Unit,
  onChangeWeight: (Int) -> Unit,
  onSelectRoundness: (CornerStyle) -> Unit,
  onSelectAodOrientation: (AodOrientationMode) -> Unit,
  onSelectAodStyle: (AodStyle) -> Unit,
  onSelectAodClockStyle: (AodClockStyle) -> Unit,
  onSelectAodClockPosition: (AodClockPosition) -> Unit,
  onChangeAodClockScale: (Float) -> Unit,
  onChangeAodClockWeight: (Int) -> Unit,
  onToggleAodAdaptToWallpaper: () -> Unit,
  onSelectAodColorPaletteIndex: (Int) -> Unit,
  onSelectAodWallpaper: (AodWallpaperPreset) -> Unit,
  onSelectAodWallpaperEffect: (AodWallpaperEffect) -> Unit,
  onImportCustomAodWallpaper: (Uri) -> Unit,
  onChangeAodWallpaperBrightness: (Float) -> Unit,
  onToggleAodNightRed: () -> Unit,
  onToggleAodKeepScreenOn: () -> Unit,
  onOpenEasyEditor: () -> Unit,
  onLaunchAod: () -> Unit,
  onToggle24h: () -> Unit,
  onToggleShowAmPm: () -> Unit,
  onToggleSeconds: () -> Unit,
  onToggleNumbers: () -> Unit,
  onToggleInternetTime: () -> Unit,
  onRequestAutoTimeZone: () -> Unit,
  onSaveAppName: (String) -> Unit,
  onExportJson: () -> String,
  onImportJson: (String) -> Result<Unit>,
  onReset: () -> Unit,
) {
  val colors = MaterialTheme.colorScheme
  val tokens = LocalExpressiveTokens.current
  val view = LocalView.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  var studioTab by remember { mutableStateOf(StudioSectionTab.ONE_UI_AOD) }
  var showColorPicker by remember { mutableStateOf(false) }
  var jsonDialogMode by remember { mutableStateOf<String?>(null) } // "export" | "import"

  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null) {
      onImportCustomAodWallpaper(uri)
    }
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = colors.surfaceContainerLow,
    contentColor = colors.onSurface,
    shape = RoundedCornerShape(topStart = tokens.radii.xl, topEnd = tokens.radii.xl),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .imePadding()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp)
        .padding(bottom = 32.dp),
      verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
      // Header
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = stringResource(R.string.theme_studio_eyebrow).uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = colors.primary,
          )
          Text(
            text = stringResource(R.string.theme_studio_title),
            style = MaterialTheme.typography.headlineMedium,
            color = colors.onSurface,
          )
        }
        IconButton(onClick = onDismiss) {
          Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_close))
        }
      }

      HorizontalDivider(color = colors.outlineVariant)

      ConnectedButtonGroup(
        items = StudioSectionTab.entries,
        selectedItem = studioTab,
        labelFor = { it.label },
        onSelect = { studioTab = it },
        modifier = Modifier
          .fillMaxWidth()
          .testTag("studio_section_switcher"),
      )

      if (studioTab == StudioSectionTab.ONE_UI_AOD) {
        OneUi9AodStudioSection(
          theme = theme,
          minuteTickMillis = minuteTickMillis,
          activeTimeZoneId = activeTimeZoneId,
          customBitmap = customAodWallpaperBitmap,
          onSelectAodStyle = onSelectAodStyle,
          onSelectAodClockStyle = onSelectAodClockStyle,
          onSelectAodClockPosition = onSelectAodClockPosition,
          onChangeAodClockScale = onChangeAodClockScale,
          onChangeAodClockWeight = onChangeAodClockWeight,
          onToggleAodAdaptToWallpaper = onToggleAodAdaptToWallpaper,
          onSelectAodColorPaletteIndex = onSelectAodColorPaletteIndex,
          onSelectAodWallpaper = onSelectAodWallpaper,
          onSelectAodWallpaperEffect = onSelectAodWallpaperEffect,
          onPickGalleryPhoto = {
            photoPickerLauncher.launch(
              PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
            )
          },
          onChangeAodWallpaperBrightness = onChangeAodWallpaperBrightness,
          onSelectAodOrientation = onSelectAodOrientation,
          onToggleAodNightRed = onToggleAodNightRed,
          onToggleAodKeepScreenOn = onToggleAodKeepScreenOn,
          onOpenEasyEditor = onOpenEasyEditor,
          onLaunchAod = onLaunchAod,
        )
      } else {

      // 1. Curated Presets
      StudioSection(title = stringResource(R.string.studio_curated_presets)) {
        val rows = ClockCatalogs.CURATED_PRESETS.chunked(2)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          rows.forEach { pair ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              pair.forEach { preset ->
                Surface(
                  onClick = {
                    view.performHapticFeedback(android.view.HapticFeedbackConstants.CONTEXT_CLICK)
                    onApplyPreset(preset)
                  },
                  shape = RoundedCornerShape(tokens.radii.md),
                  color = colors.surfaceContainer,
                  border = BorderStroke(1.dp, colors.outlineVariant),
                  modifier = Modifier.weight(1f),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                  ) {
                    Box(
                      modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(DynamicColorEngine.parseHexColor(preset.seedColorHex))
                        .border(1.5.dp, colors.onSurface.copy(alpha = 0.25f), CircleShape),
                    )
                    Text(
                      text = preset.name,
                      style = MaterialTheme.typography.labelLarge,
                      maxLines = 1,
                    )
                  }
                }
              }
            }
          }
        }
      }

      // 2. Dynamic Seed Color
      StudioSection(
        title = stringResource(R.string.studio_seed_color),
        trailing = theme.seedColorHex,
      ) {
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          ClockCatalogs.SEED_SWATCHES.forEach { hex ->
            val selected = hex.equals(theme.seedColorHex, ignoreCase = true)
            Box(
              modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(DynamicColorEngine.parseHexColor(hex))
                .border(
                  width = if (selected) 3.dp else 1.dp,
                  color = if (selected) colors.onSurface else colors.outlineVariant,
                  shape = CircleShape,
                )
                .clickable {
                  view.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
                  onSelectSeedColor(hex)
                },
            )
          }

          Surface(
            onClick = { showColorPicker = true },
            shape = CircleShape,
            color = colors.surfaceContainerHighest,
            border = BorderStroke(1.dp, colors.outline),
            modifier = Modifier.size(36.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Rounded.Colorize,
                contentDescription = "Custom seed color",
                tint = colors.onSurface,
                modifier = Modifier.size(18.dp),
              )
            }
          }
        }
      }

      // 3. Palette Scheme
      StudioSection(title = stringResource(R.string.studio_palette_scheme)) {
        ConnectedButtonGroup(
          items = PaletteScheme.entries,
          selectedItem = theme.scheme,
          labelFor = { it.label },
          onSelect = onSelectScheme,
          modifier = Modifier.fillMaxWidth(),
        )
      }

      // 4. Surface Mode
      StudioSection(title = stringResource(R.string.studio_surface_mode)) {
        ConnectedButtonGroup(
          items = SurfaceMode.entries,
          selectedItem = theme.surface,
          labelFor = { it.label },
          onSelect = onSelectSurface,
          modifier = Modifier.fillMaxWidth(),
        )
      }

      // 5. Material Shape Dial
      StudioSection(title = stringResource(R.string.studio_material_shapes)) {
        val shapeRows = DialShape.entries.chunked(4)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          shapeRows.forEach { row ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              row.forEach { shape ->
                val active = shape == theme.shape
                Surface(
                  onClick = {
                    view.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
                    onSelectShape(shape)
                  },
                  shape = RoundedCornerShape(tokens.radii.md),
                  color = if (active) colors.primaryContainer else colors.surfaceContainer,
                  contentColor = if (active) colors.onPrimaryContainer else colors.onSurfaceVariant,
                  border = BorderStroke(1.dp, if (active) colors.primary else colors.outlineVariant),
                  modifier = Modifier.weight(1f),
                ) {
                  Column(
                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    ShapePreviewIcon(
                      shape = shape,
                      tint = if (active) colors.onPrimaryContainer else colors.onSurfaceVariant,
                      size = 30.dp,
                    )
                    Text(
                      text = shape.label,
                      style = MaterialTheme.typography.labelSmall,
                      maxLines = 1,
                    )
                  }
                }
              }
              repeat(4 - row.size) {
                Spacer(modifier = Modifier.weight(1f))
              }
            }
          }
        }
      }

      // 6. Clock Face Layout
      StudioSection(title = stringResource(R.string.studio_clock_layout)) {
        ConnectedButtonGroup(
          items = ClockLayout.entries,
          selectedItem = theme.layout,
          labelFor = { it.label },
          onSelect = onSelectLayout,
          modifier = Modifier.fillMaxWidth(),
        )
      }

      // 7. Hand Style & Motion
      StudioSection(title = stringResource(R.string.studio_hand_motion)) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          ConnectedButtonGroup(
            items = HandStyle.entries,
            selectedItem = theme.handStyle,
            labelFor = { it.label },
            onSelect = onSelectHandStyle,
            modifier = Modifier.fillMaxWidth(),
          )
          ConnectedButtonGroup(
            items = SweepMode.entries,
            selectedItem = theme.sweepMode,
            labelFor = { it.label },
            onSelect = onSelectSweepMode,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      }

      // 8. Typography Personality & Weight
      StudioSection(title = stringResource(R.string.studio_typography)) {
        ConnectedButtonGroup(
          items = FontPersonality.entries,
          selectedItem = theme.font,
          labelFor = { it.label },
          onSelect = onSelectFont,
          modifier = Modifier.fillMaxWidth(),
        )
      }

      StudioSection(
        title = stringResource(R.string.studio_clock_weight),
        trailing = theme.clockWeight.toString(),
      ) {
        Slider(
          value = theme.clockWeight.toFloat().coerceIn(300f, 900f),
          onValueChange = { raw ->
            val snapped = ((raw / 50f).roundToInt() * 50).coerceIn(300, 900)
            onChangeWeight(snapped)
          },
          valueRange = 300f..900f,
          steps = 11,
        )
      }

      // 9. Container Corner Style
      StudioSection(title = stringResource(R.string.studio_corner_style)) {
        ConnectedButtonGroup(
          items = CornerStyle.entries,
          selectedItem = theme.roundness,
          labelFor = { it.label },
          onSelect = onSelectRoundness,
          modifier = Modifier.fillMaxWidth(),
        )
      }

      // 10. Clock Details
      StudioSection(title = stringResource(R.string.studio_clock_details)) {
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          DetailToggleChip(
            label = "24-Hour: ${if (theme.use24h) "On" else "Off"}",
            active = theme.use24h,
            onClick = {
              view.performHapticFeedback(android.view.HapticFeedbackConstants.CONTEXT_CLICK)
              onToggle24h()
            },
          )
          DetailToggleChip(
            label = "AM/PM: ${if (theme.showAmPm) "On" else "Off"}",
            active = theme.showAmPm,
            onClick = {
              view.performHapticFeedback(android.view.HapticFeedbackConstants.CONTEXT_CLICK)
              onToggleShowAmPm()
            },
          )
          DetailToggleChip(
            label = "Seconds: ${if (theme.showSeconds) "On" else "Off"}",
            active = theme.showSeconds,
            onClick = {
              view.performHapticFeedback(android.view.HapticFeedbackConstants.CONTEXT_CLICK)
              onToggleSeconds()
            },
          )
          DetailToggleChip(
            label = "Dial Nums: ${if (theme.showNumbers) "On" else "Off"}",
            active = theme.showNumbers,
            onClick = {
              view.performHapticFeedback(android.view.HapticFeedbackConstants.CONTEXT_CLICK)
              onToggleNumbers()
            },
          )
          DetailToggleChip(
            label = "Internet Time: ${if (theme.autoInternetTime) "On" else "Off"}",
            active = theme.autoInternetTime,
            onClick = {
              view.performHapticFeedback(android.view.HapticFeedbackConstants.CONTEXT_CLICK)
              onToggleInternetTime()
            },
          )
          DetailToggleChip(
            label = "Auto Zone: ${if (autoTimeZoneActive) "On" else "Off"}",
            active = autoTimeZoneActive,
            onClick = {
              view.performHapticFeedback(android.view.HapticFeedbackConstants.CONTEXT_CLICK)
              onRequestAutoTimeZone()
            },
          )
        }
      }

      // 11. App Name Editor
      StudioSection(
        title = stringResource(R.string.app_name_editor_title),
        trailing = "${theme.customAppName.length}/36",
      ) {
        var studioAppName by remember(theme.customAppName) { mutableStateOf(theme.customAppName) }
        val trimmedName = studioAppName.trim().take(36)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = studioAppName,
            onValueChange = { if (it.length <= 36) studioAppName = it },
            placeholder = { Text(stringResource(R.string.app_name_editor_hint)) },
            singleLine = true,
            shape = RoundedCornerShape(tokens.radii.md),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("studio_app_name_input"),
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedButton(
              onClick = {
                val defName = ClockThemeConfig().customAppName
                studioAppName = defName
                onSaveAppName(defName)
              },
              enabled = theme.customAppName != ClockThemeConfig().customAppName,
              shape = CircleShape,
              modifier = Modifier.weight(1f),
            ) {
              Text(stringResource(R.string.reset_default), maxLines = 1)
            }
            Button(
              onClick = { onSaveAppName(trimmedName) },
              enabled = trimmedName.isNotEmpty() && trimmedName != theme.customAppName,
              shape = CircleShape,
              modifier = Modifier
                .weight(1f)
                .testTag("studio_save_app_name_button"),
            ) {
              Text(stringResource(R.string.save_name), maxLines = 1)
            }
          }
        }
      }

      HorizontalDivider(color = colors.outlineVariant)

      // 11. Export / Import / Reset
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Button(
          onClick = { jsonDialogMode = "export" },
          shape = CircleShape,
          colors = ButtonDefaults.buttonColors(
            containerColor = colors.secondaryContainer,
            contentColor = colors.onSecondaryContainer,
          ),
        ) {
          Text(stringResource(R.string.studio_export_json))
        }
        Button(
          onClick = { jsonDialogMode = "import" },
          shape = CircleShape,
          colors = ButtonDefaults.buttonColors(
            containerColor = colors.secondaryContainer,
            contentColor = colors.onSecondaryContainer,
          ),
        ) {
          Text(stringResource(R.string.studio_import_json))
        }
        OutlinedButton(
          onClick = onReset,
          shape = CircleShape,
          modifier = Modifier.testTag("reset_theme_button"),
        ) {
          Text(stringResource(R.string.studio_reset))
        }
      }
      }
    }
  }

  if (showColorPicker) {
    CustomSeedColorDialog(
      initialHex = theme.seedColorHex,
      onApply = { hex ->
        onSelectSeedColor(hex)
        showColorPicker = false
      },
      onDismiss = { showColorPicker = false },
    )
  }

  if (jsonDialogMode != null) {
    ThemeJsonDialog(
      mode = jsonDialogMode!!,
      initialJson = if (jsonDialogMode == "export") onExportJson() else "",
      onImport = onImportJson,
      onDismiss = { jsonDialogMode = null },
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OneUi9AodStudioSection(
  theme: ClockThemeConfig,
  minuteTickMillis: Long,
  activeTimeZoneId: String,
  customBitmap: Bitmap?,
  onSelectAodStyle: (AodStyle) -> Unit,
  onSelectAodClockStyle: (AodClockStyle) -> Unit,
  onSelectAodClockPosition: (AodClockPosition) -> Unit,
  onChangeAodClockScale: (Float) -> Unit,
  onChangeAodClockWeight: (Int) -> Unit,
  onToggleAodAdaptToWallpaper: () -> Unit,
  onSelectAodColorPaletteIndex: (Int) -> Unit,
  onSelectAodWallpaper: (AodWallpaperPreset) -> Unit,
  onSelectAodWallpaperEffect: (AodWallpaperEffect) -> Unit,
  onPickGalleryPhoto: () -> Unit,
  onChangeAodWallpaperBrightness: (Float) -> Unit,
  onSelectAodOrientation: (AodOrientationMode) -> Unit,
  onToggleAodNightRed: () -> Unit,
  onToggleAodKeepScreenOn: () -> Unit,
  onOpenEasyEditor: () -> Unit,
  onLaunchAod: () -> Unit,
) {
  val colors = MaterialTheme.colorScheme
  val tokens = LocalExpressiveTokens.current
  val view = LocalView.current
  val battery = rememberBatteryStatus()
  val customImageBitmap = remember(customBitmap) { customBitmap?.asImageBitmap() }

  val wallpaperPalette = rememberAdaptiveWallpaperPalette(
    preset = theme.aodWallpaper,
    customBitmap = customBitmap,
    fallbackAccent = colors.primary,
  )
  val aodColors = rememberAodColors(
    theme = theme,
    wallpaperPalette = wallpaperPalette,
  )
  val previewHorizontal = theme.aodOrientation == AodOrientationMode.HORIZONTAL

  Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
    // Live One UI 9 AOD Preview Card (tap to launch Interactive Samsung Easy Editing Mode)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "LIVE ONE UI 9 PREVIEW",
          style = MaterialTheme.typography.labelSmall,
          color = colors.primary,
        )
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Box(
            modifier = Modifier
              .size(12.dp)
              .clip(CircleShape)
              .background(aodColors.accent)
              .border(1.dp, colors.outline, CircleShape),
          )
          Text(
            text = if (theme.aodAdaptToWallpaper) "Adaptive Color" else "Classic White",
            style = MaterialTheme.typography.labelSmall,
            color = colors.onSurfaceVariant,
          )
        }
      }

      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(if (previewHorizontal) 186.dp else 240.dp)
          .clip(RoundedCornerShape(tokens.radii.xl))
          .border(1.5.dp, colors.outlineVariant, RoundedCornerShape(tokens.radii.xl))
          .clickable { onOpenEasyEditor() }
          .testTag("live_preview_open_editor"),
      ) {
        OneUiWallpaperBackdrop(
          preset = theme.aodWallpaper,
          aodType = theme.aodStyle,
          wallpaperEffect = theme.aodWallpaperEffect,
          customBitmap = customBitmap,
          brightness = theme.aodWallpaperBrightness,
          nightRedMode = theme.aodNightRedMode,
          aodColors = aodColors,
        )
        OneUiAodClockFace(
          minuteTickMillis = minuteTickMillis,
          timeZoneId = activeTimeZoneId,
          theme = theme,
          battery = battery,
          aodColors = aodColors,
          isHorizontal = previewHorizontal,
          previewScale = if (previewHorizontal) 0.44f else 0.48f,
          modifier = Modifier.padding(14.dp),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Button(
          onClick = {
            view.performHapticFeedback(android.view.HapticFeedbackConstants.CONTEXT_CLICK)
            onOpenEasyEditor()
          },
          shape = CircleShape,
          colors = ButtonDefaults.buttonColors(
            containerColor = colors.secondaryContainer,
            contentColor = colors.onSecondaryContainer,
          ),
          modifier = Modifier
            .weight(1f)
            .testTag("open_easy_editor_button"),
        ) {
          Text("Easy Edit Mode", maxLines = 1)
        }

        Button(
          onClick = {
            view.performHapticFeedback(android.view.HapticFeedbackConstants.CONTEXT_CLICK)
            onLaunchAod()
          },
          shape = CircleShape,
          modifier = Modifier
            .weight(1f)
            .testTag("preview_launch_aod_button"),
        ) {
          Icon(Icons.Rounded.Bedtime, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("Turn On AOD", maxLines = 1)
        }
      }
    }

    // 1. One UI 9 AOD Type & Wallpaper Effect
    StudioSection(title = "One UI 9 AOD Type") {
      ConnectedButtonGroup(
        items = AodStyle.entries,
        selectedItem = theme.aodStyle,
        labelFor = { it.label },
        onSelect = onSelectAodStyle,
        modifier = Modifier.fillMaxWidth(),
      )
    }

    StudioSection(title = "Wallpaper Effect") {
      ConnectedButtonGroup(
        items = AodWallpaperEffect.entries,
        selectedItem = theme.aodWallpaperEffect,
        labelFor = { it.label },
        onSelect = onSelectAodWallpaperEffect,
        modifier = Modifier.fillMaxWidth(),
      )
    }

    // 2. One UI 9 Clock Styles
    StudioSection(title = "One UI 9 Clock Style") {
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        AodClockStyle.entries.forEach { style ->
          DetailToggleChip(
            label = style.label,
            active = theme.aodClockStyle == style,
            onClick = {
              view.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
              onSelectAodClockStyle(style)
            },
          )
        }
      }
    }

    // 3. Adaptive Wallpaper Engine, Harmony Swatches & Placement
    StudioSection(title = "Clock Position & Adaptive Palette") {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ConnectedButtonGroup(
          items = AodClockPosition.entries,
          selectedItem = theme.aodClockPosition,
          labelFor = { it.label },
          onSelect = onSelectAodClockPosition,
          modifier = Modifier.fillMaxWidth(),
        )

        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          DetailToggleChip(
            label = "Auto",
            active = theme.aodColorPaletteIndex == -1,
            onClick = {
              view.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
              onSelectAodColorPaletteIndex(-1)
            },
          )
          wallpaperPalette.swatches.forEachIndexed { idx, swatchColor ->
            val selected = theme.aodColorPaletteIndex == idx
            Box(
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(38.dp)
                .clip(CircleShape)
                .background(swatchColor)
                .border(
                  width = if (selected) 3.dp else 1.dp,
                  color = if (selected) colors.onSurface else colors.outlineVariant,
                  shape = CircleShape,
                )
                .clickable {
                  view.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
                  onSelectAodColorPaletteIndex(idx)
                },
            )
          }
          val whiteSelected = theme.aodColorPaletteIndex == 4
          Box(
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .size(38.dp)
              .clip(CircleShape)
              .background(Color.White)
              .border(
                width = if (whiteSelected) 3.dp else 1.dp,
                color = if (whiteSelected) colors.primary else colors.outlineVariant,
                shape = CircleShape,
              )
              .clickable {
                view.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
                onSelectAodColorPaletteIndex(4)
              },
          )
        }

        Surface(
          shape = RoundedCornerShape(tokens.radii.md),
          color = colors.surfaceContainer,
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
              Text("Adapt Clock to Wallpaper", style = MaterialTheme.typography.titleMedium)
              Text(
                "Extracts palette & contrast scrim from wallpaper",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
              )
            }
            ExpressiveSwitch(
              checked = theme.aodAdaptToWallpaper,
              onCheckedChange = onToggleAodAdaptToWallpaper,
              modifier = Modifier.testTag("switch_aod_adapt_wallpaper"),
            )
          }
        }
      }
    }

    // 4. Adjustable Clock Size & Thickness
    StudioSection(
      title = "Clock Size",
      trailing = "${(theme.aodClockScale * 100f).roundToInt()}%",
    ) {
      Slider(
        value = theme.aodClockScale.coerceIn(0.72f, 1.35f),
        onValueChange = onChangeAodClockScale,
        valueRange = 0.72f..1.35f,
      )
    }

    StudioSection(
      title = "Clock Thickness",
      trailing = theme.aodClockWeight.toString(),
    ) {
      Slider(
        value = theme.aodClockWeight.toFloat().coerceIn(300f, 900f),
        onValueChange = { raw ->
          val snapped = ((raw / 100f).roundToInt() * 100).coerceIn(300, 900)
          onChangeAodClockWeight(snapped)
        },
        valueRange = 300f..900f,
        steps = 5,
      )
    }

    // 5. One UI 9 Wallpaper Presets & Custom Gallery Photo
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "WALLPAPER AOD",
          style = MaterialTheme.typography.labelSmall,
          color = colors.primary,
        )
        Button(
          onClick = {
            view.performHapticFeedback(android.view.HapticFeedbackConstants.CONTEXT_CLICK)
            onPickGalleryPhoto()
          },
          shape = CircleShape,
          colors = ButtonDefaults.buttonColors(
            containerColor = colors.secondaryContainer,
            contentColor = colors.onSecondaryContainer,
          ),
          contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
          modifier = Modifier.testTag("pick_aod_photo_button"),
        ) {
          Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text("Choose Photo")
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        AodWallpaperPreset.entries.forEach { preset ->
          val isSelected = theme.aodWallpaper == preset
          val drawableRes = when (preset) {
            AodWallpaperPreset.DOOMSDAY_NEBULA -> R.drawable.img_aod_doomsday_nebula
            AodWallpaperPreset.EMERALD_AURORA -> R.drawable.img_aod_emerald_aurora
            AodWallpaperPreset.OBSIDIAN_RIDGE -> R.drawable.img_aod_obsidian_ridge
            AodWallpaperPreset.CUSTOM_PHOTO, AodWallpaperPreset.PURE_BLACK -> null
          }
          Column(
            modifier = Modifier
              .weight(1f)
              .clip(RoundedCornerShape(16.dp))
              .clickable {
                view.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
                if (preset == AodWallpaperPreset.CUSTOM_PHOTO && customImageBitmap == null) {
                  onPickGalleryPhoto()
                } else {
                  onSelectAodWallpaper(preset)
                }
              },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.68f)
                .clip(RoundedCornerShape(14.dp))
                .background(Color.Black)
                .border(
                  width = if (isSelected) 2.5.dp else 1.dp,
                  color = if (isSelected) colors.primary else colors.outlineVariant,
                  shape = RoundedCornerShape(14.dp),
                ),
              contentAlignment = Alignment.Center,
            ) {
              if (drawableRes != null) {
                Image(
                  painter = painterResource(id = drawableRes),
                  contentDescription = preset.label,
                  contentScale = ContentScale.Crop,
                  modifier = Modifier.fillMaxSize(),
                )
              } else if (preset == AodWallpaperPreset.CUSTOM_PHOTO && customImageBitmap != null) {
                Image(
                  bitmap = customImageBitmap,
                  contentDescription = preset.label,
                  contentScale = ContentScale.Crop,
                  modifier = Modifier.fillMaxSize(),
                )
              } else {
                Icon(
                  imageVector = if (preset == AodWallpaperPreset.CUSTOM_PHOTO) Icons.Rounded.Image else Icons.Rounded.Wallpaper,
                  contentDescription = preset.label,
                  tint = colors.onSurfaceVariant,
                  modifier = Modifier.size(22.dp),
                )
              }
            }
            Text(
              text = preset.label,
              style = MaterialTheme.typography.labelSmall,
              color = if (isSelected) colors.primary else colors.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }

    StudioSection(
      title = "Wallpaper Ambient Glow",
      trailing = "${(theme.aodWallpaperBrightness * 100f).roundToInt()}%",
    ) {
      Slider(
        value = theme.aodWallpaperBrightness.coerceIn(0.10f, 0.85f),
        onValueChange = onChangeAodWallpaperBrightness,
        valueRange = 0.10f..0.85f,
      )
    }

    // 6. Orientation & Night Vision
    StudioSection(title = "Orientation & Screen") {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ConnectedButtonGroup(
          items = AodOrientationMode.entries,
          selectedItem = theme.aodOrientation,
          labelFor = { it.label },
          onSelect = onSelectAodOrientation,
          modifier = Modifier.fillMaxWidth(),
        )

        Surface(
          shape = RoundedCornerShape(tokens.radii.md),
          color = colors.surfaceContainer,
        ) {
          Column {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text("Apple Night Red Mode", style = MaterialTheme.typography.titleMedium)
                Text(
                  "Low-glare crimson tint for bedside night vision",
                  style = MaterialTheme.typography.bodyMedium,
                  color = colors.onSurfaceVariant,
                )
              }
              ExpressiveSwitch(
                checked = theme.aodNightRedMode,
                onCheckedChange = onToggleAodNightRed,
                modifier = Modifier.testTag("switch_aod_night_red"),
              )
            }

            HorizontalDivider(color = colors.outlineVariant)

            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text("Keep Screen Awake in AOD", style = MaterialTheme.typography.titleMedium)
                Text(
                  "Prevents screen sleep while AOD is open",
                  style = MaterialTheme.typography.bodyMedium,
                  color = colors.onSurfaceVariant,
                )
              }
              ExpressiveSwitch(
                checked = theme.aodKeepScreenOn,
                onCheckedChange = onToggleAodKeepScreenOn,
                modifier = Modifier.testTag("switch_aod_keep_awake"),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun StudioSection(
  title: String,
  trailing: String? = null,
  content: @Composable () -> Unit,
) {
  val colors = MaterialTheme.colorScheme
  val tokens = LocalExpressiveTokens.current
  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = colors.primary,
      )
      if (trailing != null) {
        Text(
          text = trailing,
          style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFamily),
          color = colors.onSurfaceVariant,
        )
      }
    }
    content()
  }
}

@Composable
private fun DetailToggleChip(
  label: String,
  active: Boolean,
  onClick: () -> Unit,
) {
  val colors = MaterialTheme.colorScheme
  Button(
    onClick = onClick,
    shape = CircleShape,
    colors = ButtonDefaults.buttonColors(
      containerColor = if (active) colors.primaryContainer else colors.surfaceContainerHighest,
      contentColor = if (active) colors.onPrimaryContainer else colors.onSurfaceVariant,
    ),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
    modifier = Modifier.minimumInteractiveComponentSize(),
  ) {
    Text(label, style = MaterialTheme.typography.labelLarge)
  }
}

@Composable
private fun CustomSeedColorDialog(
  initialHex: String,
  onApply: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val colors = MaterialTheme.colorScheme
  val tokens = LocalExpressiveTokens.current
  val initialHsl = remember(initialHex) { DynamicColorEngine.hexToHsl(initialHex) }
  var hue by remember { mutableFloatStateOf(initialHsl.h) }
  var sat by remember { mutableFloatStateOf(initialHsl.s.coerceIn(20f, 100f)) }
  var lig by remember { mutableFloatStateOf(initialHsl.l.coerceIn(25f, 80f)) }

  val previewColor = DynamicColorEngine.hslColor(hue, sat, lig)
  val previewHex = DynamicColorEngine.colorToHex(previewColor)

  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(tokens.radii.xl),
      color = colors.surfaceContainerHigh,
      border = BorderStroke(1.dp, colors.outlineVariant),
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
          Text("Custom Seed Color", style = MaterialTheme.typography.titleLarge)
          Box(
            modifier = Modifier
              .size(36.dp)
              .clip(CircleShape)
              .background(previewColor)
              .border(2.dp, colors.onSurface, CircleShape),
          )
        }

        Text("Hue (${hue.roundToInt()}°)", style = MaterialTheme.typography.labelMedium)
        Slider(value = hue, onValueChange = { hue = it }, valueRange = 0f..360f)

        Text("Saturation (${sat.roundToInt()}%)", style = MaterialTheme.typography.labelMedium)
        Slider(value = sat, onValueChange = { sat = it }, valueRange = 0f..100f)

        Text("Lightness (${lig.roundToInt()}%)", style = MaterialTheme.typography.labelMedium)
        Slider(value = lig, onValueChange = { lig = it }, valueRange = 15f..85f)

        Text(
          text = previewHex,
          style = MaterialTheme.typography.titleMedium.copy(
            fontFamily = tokens.monoFamily,
            fontWeight = FontWeight.Bold,
          ),
          color = colors.primary,
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
        ) {
          OutlinedButton(onClick = onDismiss, shape = CircleShape) {
            Text(stringResource(R.string.cancel))
          }
          Button(onClick = { onApply(previewHex) }, shape = CircleShape) {
            Text("Apply")
          }
        }
      }
    }
  }
}

@Composable
private fun ThemeJsonDialog(
  mode: String,
  initialJson: String,
  onImport: (String) -> Result<Unit>,
  onDismiss: () -> Unit,
) {
  val colors = MaterialTheme.colorScheme
  val tokens = LocalExpressiveTokens.current
  val clipboard = LocalClipboardManager.current
  var text by remember { mutableStateOf(initialJson) }
  var errorMsg by remember { mutableStateOf<String?>(null) }

  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(tokens.radii.xl),
      color = colors.surfaceContainerHigh,
      border = BorderStroke(1.dp, colors.outlineVariant),
    ) {
      Column(
        modifier = Modifier.padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Text(
          text = if (mode == "export") "Theme JSON" else "Import Theme JSON",
          style = MaterialTheme.typography.titleLarge,
        )

        OutlinedTextField(
          value = text,
          onValueChange = {
            if (mode == "import") {
              text = it
              errorMsg = null
            }
          },
          readOnly = mode == "export",
          minLines = 6,
          maxLines = 10,
          textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = tokens.monoFamily),
          shape = RoundedCornerShape(tokens.radii.md),
          modifier = Modifier.fillMaxWidth(),
        )

        if (errorMsg != null) {
          Text(
            text = errorMsg!!,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.error,
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
        ) {
          OutlinedButton(onClick = onDismiss, shape = CircleShape) {
            Text(stringResource(R.string.cd_close))
          }
          if (mode == "export") {
            Button(
              onClick = {
                clipboard.setText(AnnotatedString(text))
                onDismiss()
              },
              shape = CircleShape,
            ) {
              Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(6.dp))
              Text("Copy")
            }
          } else {
            Button(
              onClick = {
                val res = onImport(text)
                if (res.isSuccess) {
                  onDismiss()
                } else {
                  errorMsg = "Invalid theme JSON format."
                }
              },
              shape = CircleShape,
            ) {
              Text("Apply")
            }
          }
        }
      }
    }
  }
}
