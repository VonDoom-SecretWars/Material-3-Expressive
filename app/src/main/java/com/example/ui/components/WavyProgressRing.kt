package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.sin
import kotlinx.coroutines.isActive

/**
 * Material 3 Expressive Wavy Circular Progress Ring.
 * Uses Animatable + graphicsLayer + drawWithCache so neither the 320ms wave amplitude ramp
 * nor the 120Hz VSYNC wave phase triggers Compose recompositions or per-frame allocations.
 */
@Composable
fun WavyProgressRing(
  progressProvider: () -> Float,
  isRunning: Boolean,
  isForeground: Boolean,
  modifier: Modifier = Modifier,
  size: Dp = 264.dp,
  centerContent: @Composable () -> Unit,
) {
  val colors = MaterialTheme.colorScheme
  val trackColor = colors.surfaceContainerHighest
  val primaryColor = colors.primary

  val amplitudeAnim = remember { Animatable(if (isRunning) 4.5f else 0f) }
  LaunchedEffect(isRunning) {
    amplitudeAnim.animateTo(
      targetValue = if (isRunning) 4.5f else 0f,
      animationSpec = tween(durationMillis = 320),
    )
  }

  val wavePhase = remember { mutableFloatStateOf(0f) }
  LaunchedEffect(isRunning, isForeground) {
    if (isRunning && isForeground) {
      var lastFrameNs = 0L
      while (isActive) {
        withFrameNanos { frameNs ->
          if (lastFrameNs != 0L) {
            val dtSec = ((frameNs - lastFrameNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
            wavePhase.floatValue = (wavePhase.floatValue + dtSec * 5.6f) % (PI.toFloat() * 200f)
          }
          lastFrameNs = frameNs
        }
      }
    }
  }

  val wavePath = remember { Path() }

  Box(
    modifier = modifier.size(size),
    contentAlignment = Alignment.Center,
  ) {
    // Static track cached once per size & surface color
    Spacer(
      modifier = Modifier
        .fillMaxSize()
        .drawWithCache {
          val scale = this.size.minDimension / 260f
          val baseRadius = 110f * scale
          val trackStroke = Stroke(width = 10f * scale)
          onDrawBehind {
            drawCircle(
              color = trackColor,
              radius = baseRadius,
              style = trackStroke,
            )
          }
        },
    )

    // Hardware-accelerated wavy progress arc driven solely in layer + draw phases
    Spacer(
      modifier = Modifier
        .fillMaxSize()
        .graphicsLayer {
          val ampFrac = (amplitudeAnim.value / 4.5f).coerceIn(0f, 1f)
          if (ampFrac > 0.001f) {
            val pulse = 1f + sin(wavePhase.floatValue * 0.5f) * 0.006f * ampFrac
            scaleX = pulse
            scaleY = pulse
          }
        }
        .drawWithCache {
          val cx = this.size.width / 2f
          val cy = this.size.height / 2f
          val scale = this.size.minDimension / 260f
          val baseRadius = 110f * scale
          val progressStroke = Stroke(
            width = 8.5f * scale,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
          )
          val glowStroke = Stroke(
            width = 16f * scale,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
          )
          val glowColor = primaryColor.copy(alpha = 0.14f)
          val arcTopLeft = Offset(cx - baseRadius, cy - baseRadius)
          val arcSize = Size(baseRadius * 2f, baseRadius * 2f)

          onDrawBehind {
            val clampedProgress = progressProvider().coerceIn(0f, 1f)
            if (clampedProgress > 0.002f) {
              val amp = amplitudeAnim.value * scale
              if (amp <= 0.05f) {
                drawArc(
                  color = primaryColor,
                  startAngle = -90f,
                  sweepAngle = 360f * clampedProgress,
                  useCenter = false,
                  topLeft = arcTopLeft,
                  size = arcSize,
                  style = progressStroke,
                )
              } else {
                val effectiveProgress = clampedProgress.coerceAtMost(0.9999f)
                val startAngle = -PI.toFloat() / 2f
                val sweepAngle = PI.toFloat() * 2f * effectiveProgress
                val steps = max(16, floor(140.0 * effectiveProgress).toInt())
                val phase = wavePhase.floatValue
                val freq = 18f

                wavePath.reset()
                val stepAngle = sweepAngle / steps
                val stepFrac = PI.toFloat() / steps
                for (i in 0..steps) {
                  val angle = startAngle + stepAngle * i
                  val edgeFade = sin(stepFrac * i)
                  val r = baseRadius + amp * sin(freq * angle + phase) * edgeFade
                  val x = cx + r * cos(angle)
                  val y = cy + r * sin(angle)
                  if (i == 0) wavePath.moveTo(x, y) else wavePath.lineTo(x, y)
                }

                drawPath(
                  path = wavePath,
                  color = glowColor,
                  style = glowStroke,
                )
                drawPath(
                  path = wavePath,
                  color = primaryColor,
                  style = progressStroke,
                )
              }
            }
          }
        },
    )

    centerContent()
  }
}
