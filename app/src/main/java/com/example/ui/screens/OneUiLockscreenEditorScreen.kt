package com.example.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AlarmItem
import com.example.model.AodClockPosition
import com.example.model.AodClockStyle
import com.example.model.AodOrientationMode
import com.example.model.AodStyle
import com.example.model.AodWallpaperEffect
import com.example.model.AodWallpaperPreset
import com.example.model.ClockThemeConfig
import com.example.model.LockscreenShortcut
import com.example.model.WorldCity
import com.example.ui.components.ConnectedButtonGroup
import com.example.ui.components.ExpressiveSwitch
import com.example.ui.theme.LocalExpressiveTokens
import kotlin.math.roundToInt

private enum class EditorPreviewMode(val label: String) {
  LOCKSCREEN("Lockscreen"),
  AOD("AOD"),
}

private enum class EditorFocusTarget {
  CLOCK,
  WIDGETS,
  LEFT_SHORTCUT,
  RIGHT_SHORTCUT,
}

private enum class EditorDockCategory(val label: String, val icon: ImageVector) {
  CLOCK_STYLE("Clock", Icons.Rounded.Schedule),
  COLOR("Color", Icons.Rounded.Palette),
  AOD_EFFECTS("Type & FX", Icons.Rounded.Tune),
  WALLPAPER("Wallpaper", Icons.Rounded.Wallpaper),
  WIDGETS("Widgets", Icons.Rounded.Widgets),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OneUiLockscreenEditorScreen(
  theme: ClockThemeConfig,
  minuteTickMillis: Long,
  activeTimeZoneId: String,
  alarms: List<AlarmItem>,
  worldCities: List<WorldCity>,
  customWallpaperBitmap: Bitmap?,
  onSelectAodStyle: (AodStyle) -> Unit,
  onSelectAodClockStyle: (AodClockStyle) -> Unit,
  onSelectAodClockPosition: (AodClockPosition) -> Unit,
  onChangeAodClockScale: (Float) -> Unit,
  onChangeAodClockWeight: (Int) -> Unit,
  onChangeAodClockOffsetY: (Float) -> Unit,
  onSelectColorPaletteIndex: (Int) -> Unit,
  onSelectAodWallpaper: (AodWallpaperPreset) -> Unit,
  onSelectWallpaperEffect: (AodWallpaperEffect) -> Unit,
  onImportCustomAodWallpaper: (Uri) -> Unit,
  onChangeAodWallpaperBrightness: (Float) -> Unit,
  onSelectAodOrientation: (AodOrientationMode) -> Unit,
  onToggleAodNightRed: () -> Unit,
  onToggleShowNextAlarmWidget: () -> Unit,
  onToggleShowWorldCityWidget: () -> Unit,
  onSelectLeftShortcut: (LockscreenShortcut) -> Unit,
  onSelectRightShortcut: (LockscreenShortcut) -> Unit,
  onCancel: () -> Unit,
  onLaunchAod: () -> Unit,
  onClose: () -> Unit,
) {
  val colors = MaterialTheme.colorScheme
  val tokens = LocalExpressiveTokens.current
  val view = LocalView.current
  val density = LocalDensity.current
  val battery = rememberBatteryStatus()

  var previewMode by remember { mutableStateOf(EditorPreviewMode.LOCKSCREEN) }
  var focusTarget by remember { mutableStateOf(EditorFocusTarget.CLOCK) }
  var activeCategory by remember { mutableStateOf(EditorDockCategory.CLOCK_STYLE) }
  var liveOffsetY by remember(theme.aodClockOffsetY) { mutableFloatStateOf(theme.aodClockOffsetY) }

  BackHandler(onBack = onCancel)

  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null) {
      onImportCustomAodWallpaper(uri)
    }
  }

  val wallpaperPalette = rememberAdaptiveWallpaperPalette(
    preset = theme.aodWallpaper,
    customBitmap = customWallpaperBitmap,
    fallbackAccent = colors.primary,
  )
  val aodColors = rememberAodColors(
    theme = theme,
    wallpaperPalette = wallpaperPalette,
  )

  Surface(
    modifier = Modifier
      .fillMaxSize()
      .testTag("oneui_easy_editor_screen"),
    color = Color(0xFF0A0A0D),
    contentColor = Color.White,
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .padding(horizontal = 14.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Top Samsung Easy Editing Bar: Cancel | Lockscreen / AOD Switcher | Done
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        OutlinedButton(
          onClick = {
            view.performHapticFeedback(android.view.HapticFeedbackConstants.CONTEXT_CLICK)
            onCancel()
          },
          shape = CircleShape,
          border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
          colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
          contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
          modifier = Modifier.testTag("editor_cancel_button"),
        ) {
          Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text("Cancel", style = MaterialTheme.typography.labelLarge)
        }

        ConnectedButtonGroup(
          items = EditorPreviewMode.entries,
          selectedItem = previewMode,
          labelFor = { it.label },
          onSelect = { previewMode = it },
          modifier = Modifier
            .width(190.dp)
            .testTag("editor_mode_switcher"),
        )

        Button(
          onClick = {
            view.performHapticFeedback(android.view.HapticFeedbackConstants.CONTEXT_CLICK)
            onClose()
          },
          shape = CircleShape,
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
          modifier = Modifier.testTag("editor_done_button"),
        ) {
          Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text("Done", style = MaterialTheme.typography.labelLarge)
        }
      }

      // Live Interactive One UI 9 Phone Frame Canvas (Tap elements + Drag vertical clock position)
      Box(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth(),
        contentAlignment = Alignment.Center,
      ) {
        val isHorizontal = theme.aodOrientation == AodOrientationMode.HORIZONTAL
        val previewScale = if (isHorizontal) 0.56f else 0.72f
        val curPreviewScale by rememberUpdatedState(previewScale)
        val curOnCommitOffsetY by rememberUpdatedState(onChangeAodClockOffsetY)
        Box(
          modifier = Modifier
            .then(
              if (isHorizontal) {
                Modifier
                  .fillMaxWidth()
                  .height(230.dp)
              } else {
                Modifier
                  .fillMaxSize()
              },
            )
            .clip(RoundedCornerShape(32.dp))
            .border(2.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(32.dp))
            .pointerInput(Unit) {
              detectDragGestures(
                onDrag = { change, dragAmount ->
                  change.consume()
                  val deltaDp = with(density) { dragAmount.y.toDp().value } /
                    curPreviewScale.coerceAtLeast(0.5f)
                  liveOffsetY = (liveOffsetY + deltaDp).coerceIn(-48f, 48f)
                },
                onDragEnd = { curOnCommitOffsetY(liveOffsetY) },
                onDragCancel = { curOnCommitOffsetY(liveOffsetY) },
              )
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
            isLockscreenPreview = previewMode == EditorPreviewMode.LOCKSCREEN,
          )

          Box(
            modifier = Modifier
              .fillMaxSize()
              .padding(horizontal = 18.dp, vertical = 16.dp),
          ) {
            OneUiAodClockFace(
              minuteTickMillis = minuteTickMillis,
              timeZoneId = activeTimeZoneId,
              theme = theme,
              battery = battery,
              aodColors = aodColors,
              isHorizontal = isHorizontal,
              previewScale = previewScale,
              showBottomBattery = previewMode == EditorPreviewMode.AOD,
              isClockSelectedInEditor = focusTarget == EditorFocusTarget.CLOCK,
              liveOffsetYProvider = { liveOffsetY },
              onClickClock = {
                view.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
                focusTarget = EditorFocusTarget.CLOCK
                activeCategory = EditorDockCategory.CLOCK_STYLE
              },
              extraClockOverlay = if (previewMode == EditorPreviewMode.LOCKSCREEN) {
                {
                  OneUiLockscreenWidgetsStrip(
                    alarms = alarms,
                    worldCities = worldCities,
                    activeTimeZoneId = activeTimeZoneId,
                    use24h = theme.use24h,
                    showAmPm = theme.showAmPm,
                    nowMillis = minuteTickMillis,
                    showNextAlarm = theme.aodShowNextAlarmWidget,
                    showWorldCity = theme.aodShowWorldCityWidget,
                    aodColors = aodColors,
                    isSelectedInEditor = focusTarget == EditorFocusTarget.WIDGETS,
                    onClick = {
                      view.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
                      focusTarget = EditorFocusTarget.WIDGETS
                      activeCategory = EditorDockCategory.WIDGETS
                    },
                    previewScale = previewScale.coerceAtLeast(0.76f),
                  )
                }
              } else {
                null
              },
            )

            androidx.compose.animation.AnimatedVisibility(
              visible = previewMode == EditorPreviewMode.LOCKSCREEN,
              enter = fadeIn(spring(stiffness = Spring.StiffnessMediumLow)),
              exit = fadeOut(spring(stiffness = Spring.StiffnessMediumLow)),
              modifier = Modifier.align(Alignment.BottomCenter),
            ) {
              OneUiLockscreenShortcutsBar(
                leftShortcut = theme.aodLeftShortcut,
                rightShortcut = theme.aodRightShortcut,
                battery = battery,
                aodColors = aodColors,
                selectedSide = when (focusTarget) {
                  EditorFocusTarget.LEFT_SHORTCUT -> "left"
                  EditorFocusTarget.RIGHT_SHORTCUT -> "right"
                  else -> null
                },
                onClickLeft = {
                  view.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
                  focusTarget = EditorFocusTarget.LEFT_SHORTCUT
                  activeCategory = EditorDockCategory.WIDGETS
                },
                onClickRight = {
                  view.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
                  focusTarget = EditorFocusTarget.RIGHT_SHORTCUT
                  activeCategory = EditorDockCategory.WIDGETS
                },
                previewScale = 0.90f,
              )
            }

            // Live Drag Hint & AOD Preview Pill at Top-Left / Top-Right of Canvas
            Surface(
              onClick = {
                view.performHapticFeedback(android.view.HapticFeedbackConstants.CONTEXT_CLICK)
                onLaunchAod()
              },
              shape = CircleShape,
              color = Color.Black.copy(alpha = 0.50f),
              border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
              modifier = Modifier
                .align(Alignment.TopStart)
                .minimumInteractiveComponentSize(),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
              ) {
                Icon(Icons.Rounded.Bedtime, contentDescription = null, tint = aodColors.accent, modifier = Modifier.size(14.dp))
                Text("Test AOD", style = MaterialTheme.typography.labelSmall, color = Color.White)
              }
            }

            Surface(
              shape = CircleShape,
              color = Color.Black.copy(alpha = 0.45f),
              modifier = Modifier.align(Alignment.TopEnd),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Icon(Icons.Rounded.DragHandle, contentDescription = null, tint = Color.White.copy(alpha = 0.78f), modifier = Modifier.size(14.dp))
                Text("Drag clock", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f))
              }
            }
          }
        }
      }

      // Bottom Samsung Easy Editing Dock
      Surface(
        shape = RoundedCornerShape(tokens.radii.xl),
        color = colors.surfaceContainerLow,
        contentColor = colors.onSurface,
        border = BorderStroke(1.dp, colors.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          // Category Tabs
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            EditorDockCategory.entries.forEach { category ->
              val selected = activeCategory == category
              Surface(
                onClick = {
                  view.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
                  activeCategory = category
                },
                shape = CircleShape,
                color = if (selected) colors.primaryContainer else colors.surfaceContainerHigh,
                contentColor = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant,
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Icon(category.icon, contentDescription = null, modifier = Modifier.size(16.dp))
                  Text(category.label, style = MaterialTheme.typography.labelLarge)
                }
              }
            }
          }

          AnimatedContent(
            targetState = activeCategory,
            transitionSpec = {
              fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) togetherWith
                fadeOut(spring(stiffness = Spring.StiffnessMediumLow))
            },
            label = "editor_dock_content",
          ) { category ->
            when (category) {
              EditorDockCategory.CLOCK_STYLE -> {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    AodClockStyle.entries.forEach { style ->
                      val active = theme.aodClockStyle == style
                      Button(
                        onClick = {
                          view.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
                          onSelectAodClockStyle(style)
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                          containerColor = if (active) colors.primaryContainer else colors.surfaceContainerHighest,
                          contentColor = if (active) colors.onPrimaryContainer else colors.onSurfaceVariant,
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                      ) {
                        Text(style.label, style = MaterialTheme.typography.labelLarge)
                      }
                    }
                  }

                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        "Size (${(theme.aodClockScale * 100f).roundToInt()}%)",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.primary,
                      )
                      Slider(
                        value = theme.aodClockScale.coerceIn(0.72f, 1.35f),
                        onValueChange = onChangeAodClockScale,
                        valueRange = 0.72f..1.35f,
                      )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        "Thickness (${theme.aodClockWeight})",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.primary,
                      )
                      Slider(
                        value = theme.aodClockWeight.toFloat().coerceIn(300f, 900f),
                        onValueChange = { raw ->
                          onChangeAodClockWeight(((raw / 100f).roundToInt() * 100).coerceIn(300, 900))
                        },
                        valueRange = 300f..900f,
                        steps = 5,
                      )
                    }
                  }

                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    ConnectedButtonGroup(
                      items = AodClockPosition.entries,
                      selectedItem = theme.aodClockPosition,
                      labelFor = { it.label },
                      onSelect = { pos ->
                        liveOffsetY = 0f
                        onSelectAodClockPosition(pos)
                        onChangeAodClockOffsetY(0f)
                      },
                      modifier = Modifier.weight(1f),
                    )
                  }
                }
              }

              EditorDockCategory.COLOR -> {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                  Text(
                    "ADAPTIVE WALLPAPER PALETTE",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.primary,
                  )
                  FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    val isAuto = theme.aodColorPaletteIndex == -1
                    Surface(
                      onClick = {
                        view.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
                        onSelectColorPaletteIndex(-1)
                      },
                      shape = CircleShape,
                      color = if (isAuto) colors.primaryContainer else colors.surfaceContainerHighest,
                      border = BorderStroke(if (isAuto) 2.dp else 1.dp, if (isAuto) colors.primary else colors.outlineVariant),
                      modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                      Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                      ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp))
                        Text("Auto", style = MaterialTheme.typography.labelLarge)
                      }
                    }

                    wallpaperPalette.swatches.forEachIndexed { idx, swatchColor ->
                      val selected = theme.aodColorPaletteIndex == idx
                      Box(
                        modifier = Modifier
                          .minimumInteractiveComponentSize()
                          .size(40.dp)
                          .clip(CircleShape)
                          .background(swatchColor)
                          .border(
                            width = if (selected) 3.dp else 1.dp,
                            color = if (selected) colors.onSurface else colors.outlineVariant,
                            shape = CircleShape,
                          )
                          .clickable {
                            view.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
                            onSelectColorPaletteIndex(idx)
                          },
                      )
                    }

                    val whiteSelected = theme.aodColorPaletteIndex == 4
                    Box(
                      modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .border(
                          width = if (whiteSelected) 3.dp else 1.dp,
                          color = if (whiteSelected) colors.primary else colors.outlineVariant,
                          shape = CircleShape,
                        )
                        .clickable {
                          view.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
                          onSelectColorPaletteIndex(4)
                        },
                    )
                  }

                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                      Text("Night Red Vision Tint", style = MaterialTheme.typography.titleMedium)
                      Text(
                        "Crimson low-glare bedside filter",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                      )
                    }
                    ExpressiveSwitch(
                      checked = theme.aodNightRedMode,
                      onCheckedChange = onToggleAodNightRed,
                    )
                  }
                }
              }

              EditorDockCategory.AOD_EFFECTS -> {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                  Text("ONE UI 9 AOD TYPE", style = MaterialTheme.typography.labelSmall, color = colors.primary)
                  ConnectedButtonGroup(
                    items = AodStyle.entries,
                    selectedItem = theme.aodStyle,
                    labelFor = { it.label },
                    onSelect = onSelectAodStyle,
                    modifier = Modifier.fillMaxWidth(),
                  )

                  Text("WALLPAPER EFFECT", style = MaterialTheme.typography.labelSmall, color = colors.primary)
                  ConnectedButtonGroup(
                    items = AodWallpaperEffect.entries,
                    selectedItem = theme.aodWallpaperEffect,
                    labelFor = { it.label },
                    onSelect = onSelectWallpaperEffect,
                    modifier = Modifier.fillMaxWidth(),
                  )

                  ConnectedButtonGroup(
                    items = AodOrientationMode.entries,
                    selectedItem = theme.aodOrientation,
                    labelFor = { it.label },
                    onSelect = onSelectAodOrientation,
                    modifier = Modifier.fillMaxWidth(),
                  )
                }
              }

              EditorDockCategory.WALLPAPER -> {
                val customImageBitmap = remember(customWallpaperBitmap) { customWallpaperBitmap?.asImageBitmap() }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(
                      "Ambient Glow ${(theme.aodWallpaperBrightness * 100f).roundToInt()}%",
                      style = MaterialTheme.typography.labelSmall,
                      color = colors.primary,
                    )
                    Button(
                      onClick = {
                        photoPickerLauncher.launch(
                          PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                        )
                      },
                      shape = CircleShape,
                      colors = ButtonDefaults.buttonColors(
                        containerColor = colors.secondaryContainer,
                        contentColor = colors.onSecondaryContainer,
                      ),
                      contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                      Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(Modifier.width(5.dp))
                      Text("Gallery Photo", style = MaterialTheme.typography.labelLarge)
                    }
                  }

                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    AodWallpaperPreset.entries.forEach { preset ->
                      val selected = theme.aodWallpaper == preset
                      val drawableRes = when (preset) {
                        AodWallpaperPreset.DOOMSDAY_NEBULA -> R.drawable.img_aod_doomsday_nebula
                        AodWallpaperPreset.EMERALD_AURORA -> R.drawable.img_aod_emerald_aurora
                        AodWallpaperPreset.OBSIDIAN_RIDGE -> R.drawable.img_aod_obsidian_ridge
                        AodWallpaperPreset.CUSTOM_PHOTO, AodWallpaperPreset.PURE_BLACK -> null
                      }
                      Box(
                        modifier = Modifier
                          .weight(1f)
                          .height(54.dp)
                          .clip(RoundedCornerShape(14.dp))
                          .background(Color.Black)
                          .border(
                            width = if (selected) 2.5.dp else 1.dp,
                            color = if (selected) colors.primary else colors.outlineVariant,
                            shape = RoundedCornerShape(14.dp),
                          )
                          .clickable {
                            if (preset == AodWallpaperPreset.CUSTOM_PHOTO && customImageBitmap == null) {
                              photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                              )
                            } else {
                              onSelectAodWallpaper(preset)
                            }
                          },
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
                            modifier = Modifier.size(20.dp),
                          )
                        }
                      }
                    }
                  }

                  Slider(
                    value = theme.aodWallpaperBrightness,
                    onValueChange = onChangeAodWallpaperBrightness,
                    valueRange = 0.10f..0.85f,
                  )
                }
              }

              EditorDockCategory.WIDGETS -> {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    val alarmActive = theme.aodShowNextAlarmWidget
                    Button(
                      onClick = onToggleShowNextAlarmWidget,
                      shape = CircleShape,
                      colors = ButtonDefaults.buttonColors(
                        containerColor = if (alarmActive) colors.primaryContainer else colors.surfaceContainerHighest,
                        contentColor = if (alarmActive) colors.onPrimaryContainer else colors.onSurfaceVariant,
                      ),
                      modifier = Modifier.weight(1f),
                    ) {
                      Text("Next Alarm: ${if (alarmActive) "On" else "Off"}", maxLines = 1)
                    }

                    val cityActive = theme.aodShowWorldCityWidget
                    Button(
                      onClick = onToggleShowWorldCityWidget,
                      shape = CircleShape,
                      colors = ButtonDefaults.buttonColors(
                        containerColor = if (cityActive) colors.primaryContainer else colors.surfaceContainerHighest,
                        contentColor = if (cityActive) colors.onPrimaryContainer else colors.onSurfaceVariant,
                      ),
                      modifier = Modifier.weight(1f),
                    ) {
                      Text("City / TZ: ${if (cityActive) "On" else "Off"}", maxLines = 1)
                    }
                  }

                  val editingRight = focusTarget == EditorFocusTarget.RIGHT_SHORTCUT
                  Text(
                    if (editingRight) "RIGHT LOCKSCREEN SHORTCUT" else "LEFT LOCKSCREEN SHORTCUT",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.primary,
                  )
                  FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    LockscreenShortcut.entries.forEach { shortcut ->
                      val current = if (editingRight) theme.aodRightShortcut else theme.aodLeftShortcut
                      val active = current == shortcut
                      Button(
                        onClick = {
                          if (editingRight) onSelectRightShortcut(shortcut) else onSelectLeftShortcut(shortcut)
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                          containerColor = if (active) colors.primaryContainer else colors.surfaceContainerHighest,
                          contentColor = if (active) colors.onPrimaryContainer else colors.onSurfaceVariant,
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                      ) {
                        Text(shortcut.label, style = MaterialTheme.typography.labelMedium)
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}
