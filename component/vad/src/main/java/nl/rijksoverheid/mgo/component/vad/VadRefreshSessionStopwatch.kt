package nl.rijksoverheid.mgo.component.vad

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import nl.rijksoverheid.mgo.component.theme.MgoTheme
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private data class StopwatchColors(
  val ring: Color,
  val hand: Color,
  val indicator: Color,
  val tick: Color,
  val badge: Color,
  val face: Color,
)

private val LightStopwatchColors =
  StopwatchColors(
    ring = Color(0xFF406090),
    hand = Color(0xFF214579),
    indicator = Color(0xFFF090C0),
    tick = Color(0xFFACBFCF),
    badge = Color(0xFFD82B8F),
    face = Color(0xFFFFFFFF),
  )

private val DarkStopwatchColors =
  StopwatchColors(
    ring = Color(0xFF4D6D97),
    hand = Color(0xFF6A87A8),
    indicator = Color(0xFFF098CC),
    tick = Color(0xFFACBFCF),
    badge = Color(0xFFD82B8F),
    face = Color(0xFFFFFFFF),
  )

@Composable
private fun stopwatchColors() = if (isSystemInDarkTheme()) DarkStopwatchColors else LightStopwatchColors

private const val ART_LEFT = 128f
private const val ART_TOP = 100f
private const val ART_WIDTH = 463f
private const val ART_HEIGHT = 523f
private const val CENTER_X = 359.5f
private const val CENTER_Y = 391.5f
private const val OUTER_RADIUS = 231.5f
private const val STROKE_WIDTH = 22f

/**
 * Stopwatch whose indicator shows the remaining fraction of the VAD session warning window.
 *
 * @param progress Remaining time, from 1 (full indicator) to 0 (empty). It is only read while drawing, so a progress
 * that changes every frame redraws the stopwatch without recomposing it.
 */
@Composable
fun VadRefreshSessionStopwatch(
  progress: () -> Float,
  modifier: Modifier = Modifier,
  ringColor: Color = stopwatchColors().ring,
  handColor: Color = stopwatchColors().hand,
  indicatorColor: Color = stopwatchColors().indicator,
) {
  val colors = stopwatchColors()
  Canvas(modifier = modifier) {
    val remaining = progress().coerceIn(0f, 1f)
    val scale = min(size.width / ART_WIDTH, size.height / ART_HEIGHT)
    val origin =
      Offset(
        x = (size.width - ART_WIDTH * scale) / 2f,
        y = (size.height - ART_HEIGHT * scale) / 2f,
      )

    fun px(
      x: Float,
      y: Float,
    ) = origin + Offset((x - ART_LEFT) * scale, (y - ART_TOP) * scale)

    fun scaled(value: Float) = value * scale

    fun pointOnClock(
      distance: Float,
      angleRadians: Double,
    ) = px(
      CENTER_X + cos(angleRadians).toFloat() * distance,
      CENTER_Y + sin(angleRadians).toFloat() * distance,
    )

    val center = px(CENTER_X, CENTER_Y)
    val radius = scaled(OUTER_RADIUS)
    val strokeWidth = scaled(STROKE_WIDTH)
    val innerRadius = radius - strokeWidth / 2f
    val sideButtonCenter = px(167f, 199f)
    val sideAngle = atan2((199f - CENTER_Y).toDouble(), (167f - CENTER_X).toDouble())
    drawLine(
      color = ringColor,
      start = pointOnClock(OUTER_RADIUS - 10f, sideAngle),
      end = pointOnClock(OUTER_RADIUS + 52f, sideAngle),
      strokeWidth = scaled(20f),
      cap = StrokeCap.Butt,
    )
    rotate(degrees = -45f, pivot = sideButtonCenter) {
      drawRoundRect(
        color = handColor,
        topLeft = sideButtonCenter - Offset(scaled(28f), scaled(17f)),
        size = Size(scaled(56f), scaled(34f)),
        cornerRadius = CornerRadius(scaled(17f)),
      )
    }
    drawRoundRect(
      color = handColor,
      topLeft = px(341f, 132f),
      size = Size(scaled(37f), scaled(48f)),
      cornerRadius = CornerRadius(scaled(8f)),
    )
    drawRoundRect(
      color = handColor,
      topLeft = px(302f, 100f),
      size = Size(scaled(115f), scaled(40f)),
      cornerRadius = CornerRadius(scaled(14f)),
    )
    drawCircle(
      color = colors.face,
      radius = innerRadius,
      center = center,
    )
    val elapsed = 1f - remaining
    val indicatorRadius = scaled(INNER_HAND_LENGTH + 8f)
    if (remaining >= 1f) {
      drawCircle(
        color = indicatorColor,
        radius = indicatorRadius,
        center = center,
      )
    } else if (remaining > 0f) {
      drawArc(
        color = indicatorColor,
        startAngle = -90f + 360f * elapsed,
        sweepAngle = 360f * remaining,
        useCenter = true,
        topLeft = center - Offset(indicatorRadius, indicatorRadius),
        size = Size(indicatorRadius * 2f, indicatorRadius * 2f),
      )
    }
    listOf(-90.0, 0.0, 90.0, 180.0).forEach { tickAngle ->
      val radians = Math.toRadians(tickAngle)
      drawLine(
        color = colors.tick,
        start = pointOnClock(165f, radians),
        end = pointOnClock(194f, radians),
        strokeWidth = scaled(10f),
        cap = StrokeCap.Round,
      )
    }
    drawCircle(
      color = ringColor,
      radius = radius,
      center = center,
      style = Stroke(width = strokeWidth),
    )
    val handAngle = Math.toRadians(-90.0 + 360.0 * elapsed)
    drawLine(
      color = handColor,
      start = center,
      end = pointOnClock(INNER_HAND_LENGTH, handAngle),
      strokeWidth = scaled(16f),
      cap = StrokeCap.Round,
    )
    drawCircle(
      color = handColor,
      radius = scaled(18f),
      center = center,
    )
    drawCircle(
      color = colors.face,
      radius = scaled(8f),
      center = center,
    )
    drawRoundRect(
      color = colors.badge,
      topLeft = px(463f, 175f),
      size = Size(scaled(113f), scaled(113f)),
      cornerRadius = CornerRadius(scaled(26f)),
    )
    drawLine(
      color = colors.face,
      start = px(519.5f, 206f),
      end = px(519.5f, 234f),
      strokeWidth = scaled(14f),
      cap = StrokeCap.Round,
    )
    drawCircle(
      color = colors.face,
      radius = scaled(8f),
      center = px(519.5f, 254f),
    )
  }
}

private const val INNER_HAND_LENGTH = 145f

@PreviewLightDark
@Composable
internal fun VadRefreshSessionStopwatchPreview() {
  MgoTheme {
    VadRefreshSessionStopwatch(
      progress = { 0.16f },
      modifier = Modifier.size(width = 96.dp, height = 108.dp),
    )
  }
}
