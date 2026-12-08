package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DialShape
import com.example.model.HandStyle
import com.example.model.SweepMode
import com.example.ui.theme.LocalExpressiveTokens
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive

private const val SHAPE_SAMPLES = 180
private const val DAY_MS = 86_400_000L

/**
 * Precomputed flat normalized unit-radius coordinates [x0, y0, x1, y1, ...] for each DialShape.
 * Stored as raw FloatArray to guarantee zero Offset boxing during 120Hz shape morphing frames.
 */
private object MaterialShapeUnitCache {
  private val cache: Map<DialShape, FloatArray> = DialShape.entries.associateWith { shape ->
    val coords = FloatArray(SHAPE_SAMPLES * 2)
    for (i in 0 until SHAPE_SAMPLES) {
      val t = (i.toDouble() / SHAPE_SAMPLES) * PI * 2.0
      if (shape == DialShape.SQUIRCLE) {
        val c = cos(t)
        val s = sin(t)
        // Scale by 0.85 so diagonal corners (max radius ~1.205) fit cleanly inside the unit dial
        coords[i * 2] = sign(c).toFloat() * abs(c).pow(0.46).toFloat() * 0.85f
        coords[i * 2 + 1] = sign(s).toFloat() * abs(s).pow(0.46).toFloat() * 0.85f
      } else {
        val r = when (shape) {
          DialShape.COOKIE_9 -> (0.93 + 0.07 * cos(9.0 * t)).toFloat()
          DialShape.CLOVER_4 -> (0.79 + 0.21 * (0.5 - 0.5 * cos(4.0 * t)).pow(0.72)).toFloat()
          DialShape.FLOWER -> (0.87 + 0.13 * cos(8.0 * t)).toFloat()
          DialShape.SOFT_BURST -> (0.84 + 0.16 * (0.5 + 0.5 * cos(10.0 * t)).pow(1.4)).toFloat()
          DialShape.SUNNY -> (0.85 + 0.15 * cos(12.0 * t)).toFloat()
          DialShape.CIRCLE -> 1f
          DialShape.SQUIRCLE -> 1f
        }
        coords[i * 2] = r * cos(t).toFloat()
        coords[i * 2 + 1] = r * sin(t).toFloat()
      }
    }
    coords
  }

  fun unitCoords(shape: DialShape): FloatArray = cache.getValue(shape)
}

fun computeMaterialShapePoints(
  shape: DialShape,
  cx: Float,
  cy: Float,
  radius: Float,
): List<Offset> {
  val coords = MaterialShapeUnitCache.unitCoords(shape)
  return List(SHAPE_SAMPLES) { i ->
    Offset(cx + coords[i * 2] * radius, cy + coords[i * 2 + 1] * radius)
  }
}

private fun fillPathFromMorphedUnitCoords(
  path: Path,
  fromCoords: FloatArray,
  toCoords: FloatArray,
  t: Float,
  cx: Float,
  cy: Float,
  radius: Float,
) {
  path.reset()
  for (i in 0 until SHAPE_SAMPLES) {
    val idx = i * 2
    val ax = fromCoords[idx]
    val ay = fromCoords[idx + 1]
    val bx = toCoords[idx]
    val by = toCoords[idx + 1]
    val ux = ax + (bx - ax) * t
    val uy = ay + (by - ay) * t
    val px = cx + ux * radius
    val py = cy + uy * radius
    if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
  }
  path.close()
}

private class ShapeMorphHolder(initial: DialShape) {
  var from: DialShape = initial
  var to: DialShape = initial
}

private class DialPathCache {
  var fromShape: DialShape? = null
  var toShape: DialShape? = null
  var t: Float = -1f
  var width: Float = -1f
  var height: Float = -1f
}

private data class DialTickGeometry(
  val start: Offset,
  val end: Offset,
  val strokeWidth: Float,
  val isMajor: Boolean,
)

private data class DialNumberPlacement(
  val layout: TextLayoutResult,
  val topLeft: Offset,
)

@Composable
fun AnalogClockDial(
  secondTickFlow: StateFlow<Long>,
  minuteTickMillis: Long,
  accurateMillisProvider: () -> Long,
  timeZoneId: String,
  dialShape: DialShape,
  handStyle: HandStyle,
  sweepMode: SweepMode,
  showSeconds: Boolean,
  showNumbers: Boolean,
  isAmbient: Boolean,
  isForeground: Boolean,
  onTapDial: () -> Unit,
  dialDescription: String,
  modifier: Modifier = Modifier,
  size: Dp = 240.dp,
  aodAccentColor: Color? = null,
  aodSurfaceColor: Color? = null,
) {
  val tokens = LocalExpressiveTokens.current
  val colors = MaterialTheme.colorScheme
  val textMeasurer = rememberTextMeasurer()
  val view = LocalView.current

  // Non-snapshot holder avoids Compose tree recomposition when initiating shape morphs
  val shapeHolder = remember { ShapeMorphHolder(dialShape) }
  val morphProgress = remember { Animatable(1f) }

  LaunchedEffect(dialShape) {
    if (dialShape != shapeHolder.to) {
      shapeHolder.from = shapeHolder.to
      shapeHolder.to = dialShape
      morphProgress.snapTo(0f)
      morphProgress.animateTo(
        targetValue = 1f,
        animationSpec = spring(
          dampingRatio = 0.58f,
          stiffness = Spring.StiffnessMediumLow,
        ),
      )
    }
  }

  // Single Long state read ONLY inside graphicsLayer { rotationZ = ... } -> zero recompositions per second
  val displayMillisState = remember { mutableLongStateOf(secondTickFlow.value) }
  val useSmoothSweep = sweepMode == SweepMode.SMOOTH && showSeconds && !isAmbient && isForeground

  LaunchedEffect(useSmoothSweep, secondTickFlow, isForeground) {
    if (useSmoothSweep) {
      while (isActive) {
        withFrameNanos {
          displayMillisState.longValue = accurateMillisProvider()
        }
      }
    } else if (isForeground) {
      secondTickFlow.collect { tickMs ->
        displayMillisState.longValue = tickMs
      }
    } else {
      displayMillisState.longValue = secondTickFlow.value
    }
  }

  val accentColor = aodAccentColor ?: colors.primary
  val dialFillColor = aodSurfaceColor ?: colors.surfaceContainerHighest
  val dialBorderColor = aodAccentColor?.copy(alpha = 0.45f) ?: colors.outlineVariant
  val dialTextColor = aodAccentColor ?: colors.onSurface
  val secondHandColor = aodAccentColor ?: colors.tertiary
  val minorTickColor = remember(dialTextColor) { dialTextColor.copy(alpha = 0.45f) }

  val numberStyle = remember(tokens.displayFamily, dialTextColor) {
    TextStyle(
      fontFamily = tokens.displayFamily,
      fontSize = 14.sp,
      fontWeight = FontWeight.Bold,
      color = dialTextColor,
    )
  }

  // Cache measured "12", "3", "6", "9" text layouts once
  val measuredNumbers = remember(numberStyle) {
    listOf(0 to "12", 3 to "3", 6 to "6", 9 to "9").map { (idx, label) ->
      idx to textMeasurer.measure(label, style = numberStyle)
    }
  }

  val dialPath = remember { Path() }
  val pathCache = remember { DialPathCache() }
  val activeTimeZone = remember(timeZoneId) { TimeZone.getTimeZone(timeZoneId) }

  // Cached timezone offset per minute so 120Hz hand rotation avoids Calendar/DST queries
  val minuteBucket = minuteTickMillis / 60_000L
  val tzOffsetMs = remember(minuteBucket, activeTimeZone) {
    activeTimeZone.getOffset(minuteTickMillis).toLong()
  }

  Box(
    modifier = modifier
      .size(size)
      .clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = ripple(bounded = false, radius = size / 2),
        role = Role.Button,
        onClick = {
          view.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
          onTapDial()
        },
      )
      .semantics { contentDescription = dialDescription },
  ) {
    // Layer 1: Morphed dial contour, ticks, and numerals (hardware-accelerated layer + drawWithCache).
    // Never reads secondTickMillis or smoothMillisState, so 120Hz sweep never re-records dial geometry.
    Spacer(
      modifier = Modifier
        .fillMaxSize()
        .graphicsLayer {
          val p = morphProgress.value
          val pulse = 1f + sin(p.coerceIn(0f, 1f) * PI).toFloat() * 0.036f
          scaleX = pulse
          scaleY = pulse
        }
        .drawWithCache {
          val cx = this.size.width / 2f
          val cy = this.size.height / 2f
          val scale = this.size.minDimension / 200f
          val dialRadius = 86f * scale
          val borderStroke = Stroke(width = 2.2f * scale)
          val ticks = List(12) { i ->
            val angleRad = ((i * 30f) - 90f) * (PI / 180.0)
            val isMajor = i % 3 == 0
            val r1 = (if (isMajor) 65f else 69f) * scale
            val r2 = 74f * scale
            val cosA = cos(angleRad).toFloat()
            val sinA = sin(angleRad).toFloat()
            DialTickGeometry(
              start = Offset(cx + r1 * cosA, cy + r1 * sinA),
              end = Offset(cx + r2 * cosA, cy + r2 * sinA),
              strokeWidth = (if (isMajor) 3.5f else 2f) * scale,
              isMajor = isMajor,
            )
          }
          val numbers = if (showNumbers) {
            val numR = 54f * scale
            measuredNumbers.map { (idx, measured) ->
              val angleRad = ((idx * 30f) - 90f) * (PI / 180.0)
              DialNumberPlacement(
                layout = measured,
                topLeft = Offset(
                  x = cx + numR * cos(angleRad).toFloat() - measured.size.width / 2f,
                  y = cy + numR * sin(angleRad).toFloat() - measured.size.height / 2f,
                ),
              )
            }
          } else {
            emptyList()
          }

          onDrawBehind {
            val t = morphProgress.value
            val from = shapeHolder.from
            val to = shapeHolder.to
            if (
              pathCache.fromShape != from ||
              pathCache.toShape != to ||
              pathCache.t != t ||
              pathCache.width != this.size.width ||
              pathCache.height != this.size.height
            ) {
              fillPathFromMorphedUnitCoords(
                path = dialPath,
                fromCoords = MaterialShapeUnitCache.unitCoords(from),
                toCoords = MaterialShapeUnitCache.unitCoords(to),
                t = t,
                cx = cx,
                cy = cy,
                radius = dialRadius,
              )
              pathCache.fromShape = from
              pathCache.toShape = to
              pathCache.t = t
              pathCache.width = this.size.width
              pathCache.height = this.size.height
            }

            drawPath(path = dialPath, color = dialFillColor)
            drawPath(path = dialPath, color = dialBorderColor, style = borderStroke)

            for (i in ticks.indices) {
              val tick = ticks[i]
              drawLine(
                color = if (tick.isMajor) accentColor else minorTickColor,
                start = tick.start,
                end = tick.end,
                strokeWidth = tick.strokeWidth,
                cap = StrokeCap.Round,
              )
            }

            for (i in numbers.indices) {
              val item = numbers[i]
              drawText(textLayoutResult = item.layout, topLeft = item.topLeft)
            }
          }
        },
    )

    // Layer 2: Hour Hand — single cached line rotated strictly on GPU via graphicsLayer
    Spacer(
      modifier = Modifier
        .fillMaxSize()
        .graphicsLayer {
          val drawTimeMs = displayMillisState.longValue
          val localDayMs = ((drawTimeMs + tzOffsetMs) % DAY_MS + DAY_MS) % DAY_MS
          val secVal = if (useSmoothSweep) (localDayMs % 60_000L) / 1000f else ((localDayMs % 60_000L) / 1000L).toFloat()
          val mins = ((localDayMs / 60_000L) % 60L).toInt()
          val hrs12 = ((localDayMs / 3_600_000L) % 12L).toInt()
          val minVal = mins + secVal / 60f
          rotationZ = (hrs12 + minVal / 60f) * 30f
        }
        .drawWithCache {
          val cx = this.size.width / 2f
          val cy = this.size.height / 2f
          val scale = this.size.minDimension / 200f
          val hourWidth = when (handStyle) {
            HandStyle.CHUNKY -> 9f
            HandStyle.NEEDLE -> 4.5f
            HandStyle.ORBIT -> 7.5f
          } * scale
          val start = Offset(cx, cy)
          val end = Offset(cx, cy - 45f * scale)
          onDrawBehind {
            drawLine(
              color = dialTextColor,
              start = start,
              end = end,
              strokeWidth = hourWidth,
              cap = StrokeCap.Round,
            )
          }
        },
    )

    // Layer 3: Minute Hand — single cached line rotated strictly on GPU via graphicsLayer
    Spacer(
      modifier = Modifier
        .fillMaxSize()
        .graphicsLayer {
          val drawTimeMs = displayMillisState.longValue
          val localDayMs = ((drawTimeMs + tzOffsetMs) % DAY_MS + DAY_MS) % DAY_MS
          val secVal = if (useSmoothSweep) (localDayMs % 60_000L) / 1000f else ((localDayMs % 60_000L) / 1000L).toFloat()
          val mins = ((localDayMs / 60_000L) % 60L).toInt()
          rotationZ = (mins + secVal / 60f) * 6f
        }
        .drawWithCache {
          val cx = this.size.width / 2f
          val cy = this.size.height / 2f
          val scale = this.size.minDimension / 200f
          val minuteWidth = when (handStyle) {
            HandStyle.CHUNKY -> 6.5f
            HandStyle.NEEDLE -> 3f
            HandStyle.ORBIT -> 5f
          } * scale
          val start = Offset(cx, cy)
          val end = Offset(cx, cy - 66f * scale)
          onDrawBehind {
            drawLine(
              color = accentColor,
              start = start,
              end = end,
              strokeWidth = minuteWidth,
              cap = StrokeCap.Round,
            )
          }
        },
    )

    // Layer 4: 120Hz VSYNC Second Hand — GPU RenderNode rotation with zero DrawScope re-recording
    if (showSeconds) {
      Spacer(
        modifier = Modifier
          .fillMaxSize()
          .graphicsLayer {
            val drawTimeMs = displayMillisState.longValue
            val localDayMs = ((drawTimeMs + tzOffsetMs) % DAY_MS + DAY_MS) % DAY_MS
            val secVal = if (useSmoothSweep) (localDayMs % 60_000L) / 1000f else ((localDayMs % 60_000L) / 1000L).toFloat()
            rotationZ = secVal * 6f
          }
          .drawWithCache {
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f
            val scale = this.size.minDimension / 200f
            val orbitCenter = Offset(cx, cy - 72f * scale)
            val orbitRadius = 5.5f * scale
            val handStart = Offset(cx, cy + 14f * scale)
            val handEnd = Offset(cx, cy - 74f * scale)
            val handStrokeWidth = 2.4f * scale
            onDrawBehind {
              if (handStyle == HandStyle.ORBIT) {
                drawCircle(
                  color = secondHandColor,
                  radius = orbitRadius,
                  center = orbitCenter,
                )
              } else {
                drawLine(
                  color = secondHandColor,
                  start = handStart,
                  end = handEnd,
                  strokeWidth = handStrokeWidth,
                  cap = StrokeCap.Round,
                )
              }
            }
          },
      )
    }

    // Layer 5: Static Center Pin — cached once per size & palette
    Spacer(
      modifier = Modifier
        .fillMaxSize()
        .drawWithCache {
          val center = Offset(this.size.width / 2f, this.size.height / 2f)
          val scale = this.size.minDimension / 200f
          val outerRadius = 8.5f * scale
          val innerRadius = 5.8f * scale
          onDrawBehind {
            drawCircle(color = dialFillColor, radius = outerRadius, center = center)
            drawCircle(color = secondHandColor, radius = innerRadius, center = center)
          }
        },
    )
  }
}

@Composable
fun ShapePreviewIcon(
  shape: DialShape,
  tint: Color,
  modifier: Modifier = Modifier,
  size: Dp = 32.dp,
) {
  val unitCoords = remember(shape) { MaterialShapeUnitCache.unitCoords(shape) }
  Spacer(
    modifier = modifier
      .size(size)
      .drawWithCache {
        val path = Path()
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val radius = this.size.minDimension * 0.42f
        fillPathFromMorphedUnitCoords(
          path = path,
          fromCoords = unitCoords,
          toCoords = unitCoords,
          t = 1f,
          cx = cx,
          cy = cy,
          radius = radius,
        )
        onDrawBehind {
          drawPath(path = path, color = tint)
        }
      },
  )
}
