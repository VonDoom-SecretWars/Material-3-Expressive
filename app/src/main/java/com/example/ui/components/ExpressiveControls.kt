package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.HourglassBottom
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.example.R
import com.example.model.ClockTab
import com.example.model.RingingAlert
import com.example.model.SurfaceMode
import com.example.ui.theme.LocalExpressiveTokens
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun FloatingBottomToolbar(
  selectedTab: ClockTab,
  surfaceMode: SurfaceMode,
  onSelectTab: (ClockTab) -> Unit,
  onEnterStandBy: () -> Unit,
  onCycleSurface: () -> Unit,
  onOpenThemeStudio: () -> Unit,
  onOpenAddCity: () -> Unit,
  onOpenTimeSync: () -> Unit,
  onOpenSettings: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = MaterialTheme.colorScheme
  val tokens = LocalExpressiveTokens.current
  val view = LocalView.current
  var menuExpanded by remember { mutableStateOf(false) }
  BackHandler(enabled = menuExpanded) { menuExpanded = false }

  val surfaceIcon = when (surfaceMode) {
    SurfaceMode.LIGHT -> Icons.Rounded.LightMode
    SurfaceMode.AMOLED -> Icons.Rounded.Contrast
    SurfaceMode.DARK -> Icons.Rounded.DarkMode
  }

  Column(
    modifier = modifier
      .fillMaxWidth()
      .windowInsetsPadding(WindowInsets.navigationBars)
      .padding(horizontal = 12.dp, vertical = 10.dp),
    horizontalAlignment = Alignment.End,
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    // Bottom-right Three-Line Expandable Menu (GPU-accelerated scale + fade without layout thrashing)
    Column(
      horizontalAlignment = Alignment.End,
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      AnimatedVisibility(
        visible = menuExpanded,
        enter = fadeIn(spring(stiffness = Spring.StiffnessMedium)) +
          scaleIn(initialScale = 0.88f, transformOrigin = TransformOrigin(1f, 1f)),
        exit = fadeOut(tween(durationMillis = 140)) +
          scaleOut(targetScale = 0.88f, transformOrigin = TransformOrigin(1f, 1f)),
      ) {
        Surface(
          shape = RoundedCornerShape(tokens.radii.lg),
          color = colors.surfaceContainerHigh.copy(alpha = 0.98f),
          border = BorderStroke(1.dp, colors.outlineVariant),
          shadowElevation = 14.dp,
          modifier = Modifier
            .widthIn(min = 176.dp, max = 230.dp)
            .testTag("bottom_expandable_menu_card"),
        ) {
          Column(modifier = Modifier.padding(6.dp)) {
            ExpandableMenuItem(
              icon = Icons.Rounded.Add,
              label = stringResource(R.string.add_city),
              onClick = {
                menuExpanded = false
                onOpenAddCity()
              },
              modifier = Modifier.testTag("add_city_button"),
            )
            HorizontalDivider(
              color = colors.outlineVariant.copy(alpha = 0.5f),
              modifier = Modifier.padding(horizontal = 10.dp),
            )
            ExpandableMenuItem(
              icon = Icons.Rounded.Sync,
              label = stringResource(R.string.action_sync),
              onClick = {
                menuExpanded = false
                onOpenTimeSync()
              },
              modifier = Modifier.testTag("open_sync_settings_button"),
            )
            HorizontalDivider(
              color = colors.outlineVariant.copy(alpha = 0.5f),
              modifier = Modifier.padding(horizontal = 10.dp),
            )
            ExpandableMenuItem(
              icon = surfaceIcon,
              label = surfaceMode.label,
              contentDescription = stringResource(R.string.cd_toggle_surface),
              onClick = onCycleSurface,
              modifier = Modifier.testTag("cycle_surface_button"),
            )
            HorizontalDivider(
              color = colors.outlineVariant.copy(alpha = 0.5f),
              modifier = Modifier.padding(horizontal = 10.dp),
            )
            ExpandableMenuItem(
              icon = Icons.Rounded.Settings,
              label = stringResource(R.string.action_settings),
              onClick = {
                menuExpanded = false
                onOpenSettings()
              },
              modifier = Modifier.testTag("open_app_settings_button"),
            )
          }
        }
      }

      // Three-Line Expandable Menu Trigger Button at Bottom-Right above Theme button
      Surface(
        onClick = {
          view.performHapticFeedback(android.view.HapticFeedbackConstants.CONTEXT_CLICK)
          menuExpanded = !menuExpanded
        },
        shape = CircleShape,
        color = if (menuExpanded) colors.primaryContainer else colors.surfaceContainerHigh.copy(alpha = 0.96f),
        contentColor = if (menuExpanded) colors.onPrimaryContainer else colors.onSurface,
        border = if (menuExpanded) null else BorderStroke(1.dp, colors.outlineVariant),
        shadowElevation = 10.dp,
        modifier = Modifier
          .size(54.dp)
          .testTag("bottom_menu_toggle_button"),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = if (menuExpanded) Icons.Rounded.Close else Icons.Rounded.Menu,
            contentDescription = stringResource(
              if (menuExpanded) R.string.cd_close_quick_menu else R.string.cd_open_quick_menu,
            ),
            modifier = Modifier.size(24.dp),
          )
        }
      }
    }

    // Bottom Row: Navigation Bar Pill (with AOD) + Separate Theme Button on the Right Side
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier.weight(1f),
        contentAlignment = Alignment.Center,
      ) {
        Surface(
          shape = CircleShape,
          color = colors.surfaceContainerHigh.copy(alpha = 0.96f),
          border = BorderStroke(1.dp, colors.outlineVariant),
          shadowElevation = 12.dp,
        ) {
          Row(
            modifier = Modifier
              .horizontalScroll(rememberScrollState())
              .padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            ClockTab.entries.forEach { tab ->
              val active = tab == selectedTab
              val tabAnim = remember { Animatable(if (active) 1f else 0f) }
              LaunchedEffect(active) {
                tabAnim.animateTo(
                  targetValue = if (active) 1f else 0f,
                  animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                )
              }
              val activeBg = colors.primaryContainer
              val activeFg = colors.onPrimaryContainer
              val inactiveFg = colors.onSurfaceVariant
              val icon = when (tab) {
                ClockTab.CLOCK -> if (active) Icons.Rounded.Schedule else Icons.Outlined.Schedule
                ClockTab.ALARMS -> if (active) Icons.Rounded.Alarm else Icons.Outlined.Alarm
                ClockTab.TIMER -> if (active) Icons.Rounded.HourglassBottom else Icons.Outlined.HourglassBottom
                ClockTab.STOPWATCH -> if (active) Icons.Rounded.Timer else Icons.Outlined.Timer
              }

              Row(
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .graphicsLayer {
                    val s = lerp(0.96f, 1f, tabAnim.value.coerceIn(0f, 1f))
                    scaleX = s
                    scaleY = s
                    clip = true
                    shape = CircleShape
                  }
                  .drawBehind {
                    val p = tabAnim.value.coerceIn(0f, 1f)
                    if (p > 0.001f) {
                      drawRect(activeBg.copy(alpha = activeBg.alpha * p))
                    }
                  }
                  .clickable(role = Role.Tab) {
                    view.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
                    menuExpanded = false
                    onSelectTab(tab)
                  }
                  .padding(horizontal = if (active) 10.dp else 7.dp, vertical = 10.dp)
                  .testTag("nav_tab_${tab.name.lowercase()}"),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                  modifier = Modifier
                    .graphicsLayer {
                      compositingStrategy = CompositingStrategy.Offscreen
                    }
                    .drawWithContent {
                      drawContent()
                      drawRect(
                        color = lerp(inactiveFg, activeFg, tabAnim.value.coerceIn(0f, 1f)),
                        blendMode = BlendMode.SrcIn,
                      )
                    },
                ) {
                  Icon(
                    imageVector = icon,
                    contentDescription = tab.label,
                    tint = Color.Black,
                    modifier = Modifier.size(20.dp),
                  )
                  AnimatedVisibility(visible = active) {
                    Text(
                      text = tab.label,
                      style = MaterialTheme.typography.labelLarge,
                      color = Color.Black,
                      maxLines = 1,
                    )
                  }
                }
              }
            }

            // Dedicated Always-On Display (AOD) quick-launch button inside Bottom Navigation Bar
            Row(
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(CircleShape)
                .background(colors.secondaryContainer)
                .clickable(role = Role.Button) {
                  view.performHapticFeedback(android.view.HapticFeedbackConstants.CONTEXT_CLICK)
                  menuExpanded = false
                  onEnterStandBy()
                }
                .padding(horizontal = 10.dp, vertical = 10.dp)
                .testTag("nav_tab_aod"),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Bedtime,
                contentDescription = stringResource(R.string.cd_standby_mode),
                tint = colors.onSecondaryContainer,
                modifier = Modifier.size(19.dp),
              )
              Text(
                text = stringResource(R.string.tab_aod),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.onSecondaryContainer,
                maxLines = 1,
              )
            }
          }
        }
      }

      // Separate Standalone Theme Button on Right Side of the Bottom Bar (not merged into nav pill)
      Surface(
        onClick = {
          view.performHapticFeedback(android.view.HapticFeedbackConstants.CONTEXT_CLICK)
          menuExpanded = false
          onOpenThemeStudio()
        },
        shape = RoundedCornerShape(tokens.radii.md),
        color = colors.tertiaryContainer,
        contentColor = colors.onTertiaryContainer,
        shadowElevation = 12.dp,
        modifier = Modifier
          .size(54.dp)
          .testTag("open_theme_studio_fab"),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Rounded.Brush,
            contentDescription = stringResource(R.string.cd_open_theme_studio),
            modifier = Modifier.size(24.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun ExpandableMenuItem(
  icon: ImageVector,
  label: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  contentDescription: String? = null,
) {
  val colors = MaterialTheme.colorScheme
  val view = LocalView.current

  Row(
    modifier = modifier
      .fillMaxWidth()
      .minimumInteractiveComponentSize()
      .clip(RoundedCornerShape(14.dp))
      .clickable(role = Role.Button) {
        view.performHapticFeedback(android.view.HapticFeedbackConstants.CONTEXT_CLICK)
        onClick()
      }
      .padding(horizontal = 14.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = contentDescription,
      tint = colors.primary,
      modifier = Modifier.size(20.dp),
    )
    Text(
      text = label,
      style = MaterialTheme.typography.labelLarge,
      color = colors.onSurface,
      maxLines = 1,
    )
  }
}

@Composable
fun <T> ConnectedButtonGroup(
  items: List<T>,
  selectedItem: T,
  labelFor: (T) -> String,
  onSelect: (T) -> Unit,
  modifier: Modifier = Modifier,
  scrollable: Boolean = false,
) {
  val colors = MaterialTheme.colorScheme
  val view = LocalView.current
  val rowModifier = modifier
    .clip(CircleShape)
    .background(colors.surfaceContainerHighest)
    .padding(4.dp)

  Row(
    modifier = if (scrollable) rowModifier.horizontalScroll(rememberScrollState()) else rowModifier,
    horizontalArrangement = Arrangement.spacedBy(4.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    items.forEachIndexed { index, item ->
      val isSelected = item == selectedItem
      val selAnim = remember { Animatable(if (isSelected) 1f else 0f) }
      LaunchedEffect(isSelected) {
        selAnim.animateTo(
          targetValue = if (isSelected) 1f else 0f,
          animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow,
          ),
        )
      }

      val activeBg = colors.primaryContainer
      val activeFg = colors.onPrimaryContainer
      val inactiveFg = colors.onSurfaceVariant

      val morphShape = remember(index, items.lastIndex) {
        object : Shape {
          override fun createOutline(
            size: Size,
            layoutDirection: LayoutDirection,
            density: Density,
          ): Outline {
            val p = selAnim.value.coerceIn(0f, 1f)
            val pillRadius = size.minDimension / 2f
            val innerCorner = with(density) { 12.dp.toPx() }
            val startCorner = if (index == 0) pillRadius else lerp(innerCorner, pillRadius, p)
            val endCorner = if (index == items.lastIndex) pillRadius else lerp(innerCorner, pillRadius, p)
            return Outline.Rounded(
              RoundRect(
                left = 0f,
                top = 0f,
                right = size.width,
                bottom = size.height,
                topLeftCornerRadius = CornerRadius(startCorner, startCorner),
                bottomLeftCornerRadius = CornerRadius(startCorner, startCorner),
                topRightCornerRadius = CornerRadius(endCorner, endCorner),
                bottomRightCornerRadius = CornerRadius(endCorner, endCorner),
              ),
            )
          }
        }
      }

      Box(
        modifier = Modifier
          .then(if (!scrollable) Modifier.weight(1f) else Modifier)
          .minimumInteractiveComponentSize()
          .graphicsLayer {
            clip = true
            shape = morphShape
          }
          .drawBehind {
            val p = selAnim.value.coerceIn(0f, 1f)
            if (p > 0.001f) {
              drawRect(activeBg.copy(alpha = activeBg.alpha * p))
            }
          }
          .clickable {
            view.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
            onSelect(item)
          }
          .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
      ) {
        Box(
          modifier = Modifier
            .graphicsLayer {
              compositingStrategy = CompositingStrategy.Offscreen
            }
            .drawWithContent {
              drawContent()
              drawRect(
                color = lerp(inactiveFg, activeFg, selAnim.value.coerceIn(0f, 1f)),
                blendMode = BlendMode.SrcIn,
              )
            },
        ) {
          Text(
            text = labelFor(item),
            style = MaterialTheme.typography.labelLarge,
            color = Color.Black,
            maxLines = 1,
          )
        }
      }
    }
  }
}

@Composable
fun MorphingPlayButton(
  isRunning: Boolean,
  idleLabel: String,
  runningLabel: String = stringResource(R.string.action_pause),
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = MaterialTheme.colorScheme
  val tokens = LocalExpressiveTokens.current

  val morphAnim = remember { Animatable(if (isRunning) 1f else 0f) }
  LaunchedEffect(isRunning) {
    morphAnim.animateTo(
      targetValue = if (isRunning) 1f else 0f,
      animationSpec = spring(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMediumLow,
      ),
    )
  }

  val idleBg = colors.primary
  val runBg = colors.tertiary
  val idleFg = colors.onPrimary
  val runFg = colors.onTertiary
  val targetCornerDp = tokens.radii.md

  val morphShape = remember(targetCornerDp) {
    object : Shape {
      override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
      ): Outline {
        val p = morphAnim.value
        val clamped = p.coerceIn(0f, 1f)
        val idleCornerPx = with(density) { 31.dp.toPx() }
        val runCornerPx = with(density) { targetCornerDp.toPx() }
        val cornerPx = lerp(idleCornerPx, runCornerPx, clamped)
        val insetX = lerp(with(density) { 8.dp.toPx() }, 0f, p).coerceAtLeast(0f)
        return Outline.Rounded(
          RoundRect(
            left = insetX,
            top = 0f,
            right = (size.width - insetX).coerceAtLeast(insetX + 1f),
            bottom = size.height,
            cornerRadius = CornerRadius(cornerPx, cornerPx),
          ),
        )
      }
    }
  }

  Box(
    modifier = modifier
      .height(62.dp)
      .width(164.dp)
      .graphicsLayer {
        val clamped = morphAnim.value.coerceIn(0f, 1f)
        val pulse = sin(clamped * PI).toFloat()
        scaleX = 1f + pulse * 0.028f
        scaleY = 1f - pulse * 0.014f
        clip = true
        shape = morphShape
      }
      .drawBehind {
        drawRect(lerp(idleBg, runBg, morphAnim.value.coerceIn(0f, 1f)))
      }
      .clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = ripple(),
        role = Role.Button,
        onClick = onClick,
      ),
    contentAlignment = Alignment.Center,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
      modifier = Modifier
        .padding(horizontal = 16.dp)
        .graphicsLayer {
          compositingStrategy = CompositingStrategy.Offscreen
        }
        .drawWithContent {
          drawContent()
          drawRect(
            color = lerp(idleFg, runFg, morphAnim.value.coerceIn(0f, 1f)),
            blendMode = BlendMode.SrcIn,
          )
        },
    ) {
      Icon(
        imageVector = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
        contentDescription = null,
        tint = Color.Black,
        modifier = Modifier.size(24.dp),
      )
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = if (isRunning) runningLabel else idleLabel,
        color = Color.Black,
        style = MaterialTheme.typography.titleMedium.copy(
          fontFamily = tokens.displayFamily,
          fontWeight = FontWeight.ExtraBold,
        ),
        maxLines = 1,
      )
    }
  }
}

@Composable
fun ExpressiveSwitch(
  checked: Boolean,
  onCheckedChange: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = MaterialTheme.colorScheme
  val view = LocalView.current

  val progressAnim = remember { Animatable(if (checked) 1f else 0f) }
  LaunchedEffect(checked) {
    progressAnim.animateTo(
      targetValue = if (checked) 1f else 0f,
      animationSpec = spring(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMedium,
      ),
    )
  }

  val uncheckedTrack = colors.surfaceContainerHighest
  val checkedTrack = colors.primary
  val uncheckedOutline = colors.outline
  val checkedThumb = colors.onPrimary

  Box(
    modifier = modifier
      .minimumInteractiveComponentSize()
      .clip(CircleShape)
      .clickable(role = Role.Switch) {
        view.performHapticFeedback(android.view.HapticFeedbackConstants.CONTEXT_CLICK)
        onCheckedChange()
      }
      .padding(horizontal = 2.dp, vertical = 7.dp),
    contentAlignment = Alignment.Center,
  ) {
    Box(
      modifier = Modifier
        .width(54.dp)
        .height(34.dp)
        .drawWithCache {
          val w = this.size.width
          val h = this.size.height
          val corner = CornerRadius(h / 2f, h / 2f)
          val borderStrokePx = 2.dp.toPx()
          val borderStroke = Stroke(width = borderStrokePx)
          val inset = borderStrokePx / 2f
          val innerSize = Size(w - borderStrokePx, h - borderStrokePx)
          val innerTopLeft = Offset(inset, inset)
          val cy = h / 2f
          val startR = 9.dp.toPx()
          val endR = 12.dp.toPx()
          val startCx = 4.dp.toPx() + startR
          val endCx = 24.dp.toPx() + endR

          onDrawBehind {
            val p = progressAnim.value
            val clamped = p.coerceIn(0f, 1f)
            val trackCol = lerp(uncheckedTrack, checkedTrack, clamped)
            val borderCol = lerp(uncheckedOutline, checkedTrack, clamped)
            val thumbCol = lerp(uncheckedOutline, checkedThumb, clamped)

            drawRoundRect(
              color = trackCol,
              cornerRadius = corner,
            )
            drawRoundRect(
              color = borderCol,
              topLeft = innerTopLeft,
              size = innerSize,
              cornerRadius = corner,
              style = borderStroke,
            )
            drawCircle(
              color = thumbCol,
              radius = lerp(startR, endR, clamped),
              center = Offset(lerp(startCx, endCx, p), cy),
            )
          }
        },
      contentAlignment = Alignment.CenterStart,
    ) {
      Box(
        modifier = Modifier
          .size(24.dp)
          .graphicsLayer {
            val p = progressAnim.value
            val clamped = p.coerceIn(0f, 1f)
            val startX = 1.dp.toPx()
            val endX = 24.dp.toPx()
            translationX = lerp(startX, endX, p)
            scaleX = clamped
            scaleY = clamped
            alpha = clamped
          },
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.Check,
          contentDescription = null,
          tint = checkedTrack,
          modifier = Modifier.size(14.dp),
        )
      }
    }
  }
}

@Composable
fun ExpressiveIconButton(
  icon: ImageVector,
  contentDescription: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  tonal: Boolean = false,
) {
  val colors = MaterialTheme.colorScheme
  Surface(
    onClick = onClick,
    shape = CircleShape,
    color = if (tonal) colors.primaryContainer else colors.surfaceContainer,
    contentColor = if (tonal) colors.onPrimaryContainer else colors.onSurface,
    border = if (tonal) null else BorderStroke(1.dp, colors.outlineVariant),
    modifier = modifier.size(48.dp),
  ) {
    Box(contentAlignment = Alignment.Center) {
      Icon(
        imageVector = icon,
        contentDescription = contentDescription,
        modifier = Modifier.size(22.dp),
      )
    }
  }
}

@Composable
fun RingingBannerOverlay(
  alert: RingingAlert?,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = MaterialTheme.colorScheme
  AnimatedVisibility(
    visible = alert != null,
    enter = slideInVertically(initialOffsetY = { it * 2 }) + fadeIn(),
    exit = slideOutVertically(targetOffsetY = { it * 2 }) + fadeOut(),
    modifier = modifier
      .windowInsetsPadding(WindowInsets.navigationBars)
      .padding(horizontal = 16.dp, vertical = 12.dp),
  ) {
    if (alert != null) {
      Surface(
        shape = CircleShape,
        color = colors.tertiaryContainer,
        contentColor = colors.onTertiaryContainer,
        shadowElevation = 16.dp,
        modifier = Modifier
          .widthIn(max = 460.dp)
          .fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.NotificationsActive,
            contentDescription = null,
            modifier = Modifier.size(24.dp),
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = alert.title,
              style = MaterialTheme.typography.titleMedium,
              maxLines = 1,
            )
            Text(
              text = alert.subtitle,
              style = MaterialTheme.typography.bodyMedium,
              color = colors.onTertiaryContainer.copy(alpha = 0.85f),
            )
          }
          Button(
            onClick = onDismiss,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
              containerColor = colors.primary,
              contentColor = colors.onPrimary,
            ),
            modifier = Modifier.testTag("dismiss_ringing_button"),
          ) {
            Text(stringResource(R.string.dismiss))
          }
        }
      }
    }
  }
}
