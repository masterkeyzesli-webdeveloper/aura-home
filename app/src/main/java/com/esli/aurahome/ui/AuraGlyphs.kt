package com.esli.aurahome.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.esli.aurahome.data.DockSlot
import com.esli.aurahome.weather.WeatherKind
import kotlin.math.cos
import kotlin.math.sin

/**
 * All interface glyphs are drawn here with Compose Canvas.
 * No Apple assets and no third-party icon packs are used.
 */
enum class GlyphKind {
    SEARCH, CLOSE, CHECK, PLUS, WIFI, BLUETOOTH, FLASHLIGHT, ROTATE, SUN, SLIDERS, CHEVRON, ARROW_UP_RIGHT, LOCK, GRID
}

@Composable
fun Glyph(
    kind: GlyphKind,
    color: Color,
    modifier: Modifier = Modifier,
    strokeWidth: Float = 2.1f
) {
    Canvas(modifier) { drawGlyph(kind, color, strokeWidth) }
}

private fun DrawScope.drawGlyph(kind: GlyphKind, color: Color, strokeWidth: Float) {
    val unit = size.minDimension / 24f
    val originX = (size.width - 24f * unit) / 2f
    val originY = (size.height - 24f * unit) / 2f
    fun p(x: Float, y: Float) = Offset(originX + x * unit, originY + y * unit)
    fun sz(w: Float, h: Float) = Size(w * unit, h * unit)
    val stroke = Stroke(width = strokeWidth * unit, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val thin = Stroke(width = strokeWidth * 0.9f * unit, cap = StrokeCap.Round, join = StrokeJoin.Round)

    when (kind) {
        GlyphKind.SEARCH -> {
            drawCircle(color, radius = 6.1f * unit, center = p(10.5f, 10.5f), style = stroke)
            drawLine(
                color, p(15.2f, 15.2f), p(20f, 20f),
                strokeWidth = (strokeWidth + 0.4f) * unit, cap = StrokeCap.Round
            )
        }

        GlyphKind.CLOSE -> {
            drawLine(color, p(6.5f, 6.5f), p(17.5f, 17.5f), strokeWidth = (strokeWidth + 0.3f) * unit, cap = StrokeCap.Round)
            drawLine(color, p(17.5f, 6.5f), p(6.5f, 17.5f), strokeWidth = (strokeWidth + 0.3f) * unit, cap = StrokeCap.Round)
        }

        GlyphKind.CHECK -> {
            val path = Path().apply {
                moveTo(originX + 5f * unit, originY + 12.5f * unit)
                lineTo(originX + 10f * unit, originY + 17f * unit)
                lineTo(originX + 19f * unit, originY + 7f * unit)
            }
            drawPath(path, color, style = Stroke(width = (strokeWidth + 0.5f) * unit, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }

        GlyphKind.PLUS -> {
            drawLine(color, p(12f, 5f), p(12f, 19f), strokeWidth = strokeWidth * unit, cap = StrokeCap.Round)
            drawLine(color, p(5f, 12f), p(19f, 12f), strokeWidth = strokeWidth * unit, cap = StrokeCap.Round)
        }

        GlyphKind.WIFI -> {
            drawArc(color, startAngle = -135f, sweepAngle = 90f, useCenter = false, topLeft = p(-1.5f, 5.5f), size = sz(27f, 27f), style = stroke)
            drawArc(color, startAngle = -135f, sweepAngle = 90f, useCenter = false, topLeft = p(2.5f, 9.5f), size = sz(19f, 19f), style = stroke)
            drawArc(color, startAngle = -135f, sweepAngle = 90f, useCenter = false, topLeft = p(6.5f, 13.5f), size = sz(11f, 11f), style = stroke)
            drawCircle(color, radius = 1.55f * unit, center = p(12f, 19.3f))
        }

        GlyphKind.BLUETOOTH -> {
            val path = Path().apply {
                moveTo(originX + 12f * unit, originY + 3f * unit)
                lineTo(originX + 17.2f * unit, originY + 8f * unit)
                lineTo(originX + 6.8f * unit, originY + 16f * unit)
                moveTo(originX + 12f * unit, originY + 3f * unit)
                lineTo(originX + 12f * unit, originY + 21f * unit)
                moveTo(originX + 12f * unit, originY + 21f * unit)
                lineTo(originX + 17.2f * unit, originY + 16f * unit)
                lineTo(originX + 6.8f * unit, originY + 8f * unit)
            }
            drawPath(path, color, style = stroke)
        }

        GlyphKind.FLASHLIGHT -> {
            val path = Path().apply {
                moveTo(originX + 8.2f * unit, originY + 3.2f * unit)
                lineTo(originX + 15.8f * unit, originY + 3.2f * unit)
                lineTo(originX + 15.1f * unit, originY + 6.8f * unit)
                lineTo(originX + 13.6f * unit, originY + 9.3f * unit)
                lineTo(originX + 13.6f * unit, originY + 19.8f * unit)
                lineTo(originX + 10.4f * unit, originY + 19.8f * unit)
                lineTo(originX + 10.4f * unit, originY + 9.3f * unit)
                lineTo(originX + 8.9f * unit, originY + 6.8f * unit)
                close()
            }
            drawPath(path, color)
        }

        GlyphKind.ROTATE -> {
            rotate(degrees = -22f, pivot = Offset(size.width / 2f, size.height / 2f)) {
                drawRoundRect(
                    color = color,
                    topLeft = p(8.4f, 6.2f),
                    size = sz(7.2f, 11.6f),
                    cornerRadius = CornerRadius(1.7f * unit),
                    style = stroke
                )
            }
            drawArc(
                color, startAngle = -68f, sweepAngle = 105f, useCenter = false,
                topLeft = p(3.2f, 3.2f), size = sz(17.6f, 17.6f), style = stroke
            )
            val tip = p(19.05f, 17.3f)
            drawLine(color, tip, p(19.45f, 13.4f), strokeWidth = strokeWidth * unit, cap = StrokeCap.Round)
            drawLine(color, tip, p(15.2f, 17.75f), strokeWidth = strokeWidth * unit, cap = StrokeCap.Round)
        }

        GlyphKind.SUN -> {
            drawCircle(AuraYellow, radius = 4.2f * unit, center = p(12f, 12f))
            for (i in 0 until 8) {
                val angle = Math.toRadians(i * 45.0)
                val dx = cos(angle).toFloat()
                val dy = sin(angle).toFloat()
                drawLine(
                    color, p(12f + dx * 6.8f, 12f + dy * 6.8f), p(12f + dx * 9.6f, 12f + dy * 9.6f),
                    strokeWidth = strokeWidth * 0.95f * unit, cap = StrokeCap.Round
                )
            }
        }

        GlyphKind.SLIDERS -> {
            val rows = listOf(6.6f to 9.0f, 12.0f to 15.5f, 17.4f to 8.0f)
            for ((y, knobX) in rows) {
                drawLine(color, p(4f, y), p(knobX - 2.8f, y), strokeWidth = strokeWidth * unit, cap = StrokeCap.Round)
                drawLine(color, p(knobX + 2.8f, y), p(20f, y), strokeWidth = strokeWidth * unit, cap = StrokeCap.Round)
                drawCircle(color, radius = 2.0f * unit, center = p(knobX, y))
            }
        }

        GlyphKind.CHEVRON -> {
            val path = Path().apply {
                moveTo(originX + 9f * unit, originY + 5f * unit)
                lineTo(originX + 16f * unit, originY + 12f * unit)
                lineTo(originX + 9f * unit, originY + 19f * unit)
            }
            drawPath(path, color, style = thin)
        }

        GlyphKind.ARROW_UP_RIGHT -> {
            drawLine(color, p(7f, 17f), p(17f, 7f), strokeWidth = strokeWidth * unit, cap = StrokeCap.Round)
            val path = Path().apply {
                moveTo(originX + 9f * unit, originY + 7f * unit)
                lineTo(originX + 17f * unit, originY + 7f * unit)
                lineTo(originX + 17f * unit, originY + 15f * unit)
            }
            drawPath(path, color, style = thin)
        }

        GlyphKind.LOCK -> {
            drawRoundRect(
                color = color,
                topLeft = p(6f, 10.5f),
                size = sz(12f, 9.5f),
                cornerRadius = CornerRadius(2.2f * unit)
            )
            drawArc(
                color, startAngle = 180f, sweepAngle = 180f, useCenter = false,
                topLeft = p(8.7f, 7.2f), size = sz(6.6f, 6.6f), style = thin
            )
        }

        GlyphKind.GRID -> {
            val cells = listOf(4f to 4f, 13.4f to 4f, 4f to 13.4f, 13.4f to 13.4f)
            for ((x, y) in cells) {
                drawRoundRect(
                    color = color,
                    topLeft = p(x, y),
                    size = sz(6.6f, 6.6f),
                    cornerRadius = CornerRadius(1.7f * unit)
                )
            }
        }
    }
}

/* -------------------------------------------------------------------------- */
/* Dock icons                                                                  */
/* -------------------------------------------------------------------------- */

@Composable
fun DockIcon(slot: DockSlot, modifier: Modifier = Modifier) {
    val brush = when (slot) {
        DockSlot.PHONE, DockSlot.MESSAGES -> Brush.linearGradient(
            listOf(Color(0xFF6BE675), Color(0xFF22B94A))
        )

        DockSlot.BROWSER -> Brush.linearGradient(
            listOf(Color(0xFF55C8FF), Color(0xFF0A6CFF))
        )

        DockSlot.CAMERA -> Brush.linearGradient(
            listOf(Color(0xFF9A9AA0), Color(0xFF48484D))
        )
    }

    Canvas(modifier = modifier) {
        drawRoundRect(
            brush = brush,
            cornerRadius = CornerRadius(size.minDimension * 0.25f)
        )
        drawDockGlyph(slot)
    }
}

private fun DrawScope.drawDockGlyph(slot: DockSlot) {
    val u = size.minDimension / 24f
    fun p(x: Float, y: Float) = Offset(x * u, y * u)
    fun sz(w: Float, h: Float) = Size(w * u, h * u)

    when (slot) {
        DockSlot.PHONE -> {
            val handset = Path().apply {
                moveTo(6.4f * u, 3.6f * u)
                lineTo(9.8f * u, 6.9f * u)
                cubicTo(9.2f * u, 7.9f * u, 9.1f * u, 8.8f * u, 9.8f * u, 9.9f * u)
                cubicTo(10.6f * u, 11.3f * u, 12.0f * u, 12.8f * u, 13.6f * u, 13.9f * u)
                cubicTo(14.6f * u, 14.5f * u, 15.4f * u, 14.5f * u, 16.5f * u, 13.9f * u)
                lineTo(19.7f * u, 16.9f * u)
                cubicTo(20.0f * u, 18.6f * u, 18.5f * u, 20.2f * u, 16.6f * u, 19.9f * u)
                cubicTo(10.6f * u, 19.0f * u, 5.0f * u, 13.4f * u, 4.1f * u, 7.4f * u)
                cubicTo(3.8f * u, 5.5f * u, 5.0f * u, 4.0f * u, 6.4f * u, 3.8f * u)
                close()
            }
            drawPath(handset, Color.White)
        }

        DockSlot.MESSAGES -> {
            drawRoundRect(
                color = Color.White,
                topLeft = p(4f, 4.6f),
                size = sz(16f, 11.6f),
                cornerRadius = CornerRadius(5.8f * u)
            )
            val tail = Path().apply {
                moveTo(8.1f * u, 15.2f * u)
                lineTo(12.3f * u, 15.2f * u)
                lineTo(8.7f * u, 19.9f * u)
                close()
            }
            drawPath(tail, Color.White)
        }

        DockSlot.BROWSER -> {
            drawCircle(Color.White, radius = 8.3f * u, center = p(12f, 12f), style = Stroke(width = 1.7f * u))
            val needle = Path().apply {
                moveTo(16.4f * u, 7.6f * u)
                lineTo(13.5f * u, 13.0f * u)
                lineTo(7.6f * u, 16.4f * u)
                lineTo(10.5f * u, 11.0f * u)
                close()
            }
            drawPath(needle, Color.White)
            drawCircle(Color(0xFF1E8FFF), radius = 0.9f * u, center = p(12f, 12f))
        }

        DockSlot.CAMERA -> {
            drawRoundRect(
                color = Color.White,
                topLeft = p(3.2f, 7.0f),
                size = sz(17.6f, 11.8f),
                cornerRadius = CornerRadius(3.2f * u)
            )
            val bump = Path().apply {
                moveTo(8.4f * u, 7.2f * u)
                lineTo(9.6f * u, 4.6f * u)
                lineTo(14.4f * u, 4.6f * u)
                lineTo(15.6f * u, 7.2f * u)
                close()
            }
            drawPath(bump, Color.White)
            drawCircle(Color(0xFF3C3C40), radius = 4.1f * u, center = p(12f, 12.9f))
            drawCircle(Color(0xFF8E8E93), radius = 2.5f * u, center = p(12f, 12.9f))
            drawCircle(Color.White.copy(alpha = 0.9f), radius = 0.8f * u, center = p(11.1f, 12.0f))
            drawCircle(Color(0xFF3C3C40), radius = 0.8f * u, center = p(17.2f, 9.6f))
        }
    }
}

/* -------------------------------------------------------------------------- */
/* Weather icons                                                               */
/* -------------------------------------------------------------------------- */

@Composable
fun WeatherGlyph(kind: WeatherKind, modifier: Modifier = Modifier) {
    Canvas(modifier) { drawWeatherGlyph(kind) }
}

private val CloudColor = Color(0xFFEAF1FA)

private fun DrawScope.drawWeatherGlyph(kind: WeatherKind) {
    val u = size.minDimension / 32f

    when (kind) {
        WeatherKind.SUN -> drawWeatherSun(u, centerX = 16f, centerY = 16f, radius = 5.6f, rayIn = 8.8f, rayOut = 13.2f)
        WeatherKind.PARTLY_CLOUDY -> {
            drawWeatherSun(u, centerX = 11.6f, centerY = 11.6f, radius = 4.2f, rayIn = 6.5f, rayOut = 10.0f)
            drawWeatherCloud(u, dx = 3.0f, dy = 3.2f, color = CloudColor, shadow = true)
        }

        WeatherKind.CLOUDY -> {
            drawWeatherCloud(u, dx = -2.0f, dy = -2.9f, color = CloudColor.copy(alpha = 0.55f), shadow = false)
            drawWeatherCloud(u, dx = 2.0f, dy = 2.6f, color = CloudColor, shadow = true)
        }

        WeatherKind.FOG -> {
            drawWeatherCloud(u, dx = 0.5f, dy = -5.6f, color = CloudColor, shadow = true)
            drawPrecipLine(u, 7f, 21.8f, 25f, 21.8f, CloudColor.copy(alpha = 0.9f))
            drawPrecipLine(u, 9f, 24.7f, 26.5f, 24.7f, CloudColor.copy(alpha = 0.7f))
            drawPrecipLine(u, 6.5f, 27.6f, 22f, 27.6f, CloudColor.copy(alpha = 0.5f))
        }

        WeatherKind.RAIN -> {
            drawWeatherCloud(u, dx = 0.5f, dy = -5.4f, color = CloudColor, shadow = true)
            drawPrecipLine(u, 11.2f, 21.8f, 9.6f, 26.4f, AuraTeal)
            drawPrecipLine(u, 16.6f, 21.8f, 15.0f, 26.4f, AuraTeal)
            drawPrecipLine(u, 22.0f, 21.8f, 20.4f, 26.4f, AuraTeal)
        }

        WeatherKind.SNOW -> {
            drawWeatherCloud(u, dx = 0.5f, dy = -5.4f, color = CloudColor, shadow = true)
            drawCircle(Color.White, radius = 1.65f * u, center = Offset(10.5f * u, 23.2f * u))
            drawCircle(Color.White, radius = 1.65f * u, center = Offset(16.2f * u, 25.7f * u))
            drawCircle(Color.White, radius = 1.65f * u, center = Offset(21.8f * u, 23.2f * u))
        }

        WeatherKind.STORM -> {
            drawWeatherCloud(u, dx = 0.5f, dy = -5.4f, color = CloudColor, shadow = true)
            val bolt = Path().apply {
                moveTo(17.6f * u, 19.5f * u)
                lineTo(13.0f * u, 25.2f * u)
                lineTo(16.2f * u, 25.2f * u)
                lineTo(14.2f * u, 30.4f * u)
                lineTo(20.8f * u, 23.4f * u)
                lineTo(17.4f * u, 23.4f * u)
                lineTo(19.2f * u, 19.5f * u)
                close()
            }
            drawPath(bolt, AuraYellow)
        }
    }
}

private fun DrawScope.drawPrecipLine(u: Float, x1: Float, y1: Float, x2: Float, y2: Float, color: Color) {
    drawLine(
        color = color,
        start = Offset(x1 * u, y1 * u),
        end = Offset(x2 * u, y2 * u),
        strokeWidth = 2.2f * u,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawWeatherSun(
    u: Float, centerX: Float, centerY: Float, radius: Float, rayIn: Float, rayOut: Float
) {
    val center = Offset(centerX * u, centerY * u)
    drawCircle(AuraYellow, radius = radius * u, center = center)
    for (i in 0 until 8) {
        val angle = Math.toRadians(i * 45.0)
        val dx = cos(angle).toFloat()
        val dy = sin(angle).toFloat()
        drawLine(
            color = AuraYellow,
            start = Offset((centerX + dx * rayIn) * u, (centerY + dy * rayIn) * u),
            end = Offset((centerX + dx * rayOut) * u, (centerY + dy * rayOut) * u),
            strokeWidth = 2.3f * u,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawWeatherCloud(u: Float, dx: Float, dy: Float, color: Color, shadow: Boolean) {
    if (shadow) {
        drawCloudShape(u, dx, dy + 0.75f, Color.Black.copy(alpha = 0.20f))
    }
    drawCloudShape(u, dx, dy, color)
}

private fun DrawScope.drawCloudShape(u: Float, dx: Float, dy: Float, color: Color) {
    fun p(x: Float, y: Float) = Offset((x + dx) * u, (y + dy) * u)
    drawCircle(color, radius = 5.2f * u, center = p(11.0f, 18.2f))
    drawCircle(color, radius = 6.4f * u, center = p(17.2f, 16.2f))
    drawCircle(color, radius = 4.8f * u, center = p(23.0f, 19.0f))
    drawRoundRect(
        color = color,
        topLeft = p(6.8f, 17.4f),
        size = Size(19.4f * u, 6.2f * u),
        cornerRadius = CornerRadius(3.1f * u)
    )
}
