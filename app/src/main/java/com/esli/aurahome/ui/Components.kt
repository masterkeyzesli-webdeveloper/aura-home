package com.esli.aurahome.ui

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.telephony.TelephonyManager
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.esli.aurahome.data.BackdropMode
import com.esli.aurahome.data.LauncherApp
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin

/**
 * Continuous-corner square ("squircle"), drawn as a superellipse.
 * It gives app icons the soft Apple-like outline without using any Apple asset.
 */
val SquircleShape: Shape = object : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val path = Path()
        val cx = size.width / 2f
        val cy = size.height / 2f
        val a = size.width / 2f
        val b = size.height / 2f
        val exponent = 2f / 5f
        val steps = 128
        for (i in 0 until steps) {
            val angle = (i.toFloat() / steps) * (2f * PI.toFloat())
            val c = cos(angle)
            val s = sin(angle)
            val x = cx + a * sign(c) * abs(c).pow(exponent)
            val y = cy + b * sign(s) * abs(s).pow(exponent)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return Outline.Generic(path)
    }
}

/* -------------------------------------------------------------------------- */
/* Backdrop                                                                    */
/* -------------------------------------------------------------------------- */

/**
 * System mode keeps the window transparent so the real wallpaper shows through and the
 * window-level blur (set in AuraRoot) can soften it. Aura mode draws an original soft
 * gradient, which is a guaranteed fallback when system blur is unavailable.
 */
@Composable
fun AuraBackdrop(
    mode: BackdropMode,
    dark: Boolean,
    blurActive: Boolean,
    modifier: Modifier = Modifier
) {
    Box(modifier.fillMaxSize()) {
        if (mode == BackdropMode.AURA) {
            Canvas(Modifier.fillMaxSize()) {
                val baseColors = if (dark) {
                    listOf(
                        Color(0xFF070B1F), Color(0xFF172554), Color(0xFF3B1D6E),
                        Color(0xFF7A1F5C), Color(0xFF160D2A)
                    )
                } else {
                    listOf(
                        Color(0xFF8EC5FF), Color(0xFFA5B4FC), Color(0xFFD8B4FE),
                        Color(0xFFFFC6D9), Color(0xFFFFE7B3)
                    )
                }
                drawRect(
                    brush = Brush.linearGradient(
                        colors = baseColors,
                        start = Offset(0f, 0f),
                        end = Offset(size.width * 0.85f, size.height)
                    )
                )

                fun blob(cx: Float, cy: Float, radius: Float, color: Color, alpha: Float) {
                    val center = Offset(cx, cy)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(color.copy(alpha = alpha), Color.Transparent),
                            center = center,
                            radius = radius
                        ),
                        radius = radius,
                        center = center
                    )
                }

                if (dark) {
                    blob(size.width * 0.15f, size.height * 0.18f, size.width * 0.85f, Color(0xFF22D3EE), 0.28f)
                    blob(size.width * 0.92f, size.height * 0.36f, size.width * 0.80f, Color(0xFF8B5CF6), 0.40f)
                    blob(size.width * 0.25f, size.height * 0.72f, size.width * 0.85f, Color(0xFFEC4899), 0.28f)
                    blob(size.width * 0.80f, size.height * 0.94f, size.width * 0.70f, Color(0xFFF59E0B), 0.18f)
                } else {
                    blob(size.width * 0.12f, size.height * 0.14f, size.width * 0.85f, Color.White, 0.45f)
                    blob(size.width * 0.95f, size.height * 0.30f, size.width * 0.80f, Color(0xFF818CF8), 0.36f)
                    blob(size.width * 0.20f, size.height * 0.70f, size.width * 0.85f, Color(0xFFF472B6), 0.34f)
                    blob(size.width * 0.86f, size.height * 0.94f, size.width * 0.70f, Color(0xFFFBBF24), 0.32f)
                }
            }
        }

        // Readability veil. It is stronger at the top and bottom, where white text sits.
        val topAlpha = when {
            mode == BackdropMode.SYSTEM && !blurActive -> if (dark) 0.46f else 0.24f
            mode == BackdropMode.AURA -> if (dark) 0.22f else 0.08f
            else -> if (dark) 0.30f else 0.10f
        }
        val bottomAlpha = if (dark) 0.44f else 0.30f
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.00f to Color.Black.copy(alpha = topAlpha),
                        0.30f to Color.Transparent,
                        0.62f to Color.Transparent,
                        1.00f to Color.Black.copy(alpha = bottomAlpha)
                    )
                )
        )
    }
}

/* -------------------------------------------------------------------------- */
/* iOS-style status bar                                                        */
/* -------------------------------------------------------------------------- */

private data class BatteryInfo(val level: Int, val charging: Boolean)

@Composable
fun IosStatusBar(modifier: Modifier = Modifier, force24Hour: Boolean? = null) {
    val context = LocalContext.current
    val now by rememberNow()
    val battery = rememberBatteryInfo()
    val signal = rememberSignalLevel()

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = formatTime(now, context, force24Hour = force24Hour),
            style = TextStyle(
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                shadow = LabelShadow
            )
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            SignalBars(level = signal, modifier = Modifier.size(width = 19.dp, height = 14.dp))
            Spacer(Modifier.width(6.dp))
            BatteryIcon(
                level = battery.level,
                charging = battery.charging,
                modifier = Modifier.size(width = 29.dp, height = 15.dp)
            )
        }
    }
}

@Composable
private fun SignalBars(level: Int?, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val bars = 4
        val gapRatio = 0.55f
        val barWidth = size.width / (bars + (bars - 1) * gapRatio)
        val gap = barWidth * gapRatio
        val heights = floatArrayOf(0.42f, 0.60f, 0.80f, 1.0f)
        for (i in 0 until bars) {
            val height = size.height * heights[i]
            val left = i * (barWidth + gap)
            val active = level != null && i < level.coerceIn(0, 4)
            val color = when {
                level == null -> Color.White.copy(alpha = 0.32f)
                active -> Color.White
                else -> Color.White.copy(alpha = 0.34f)
            }
            drawRoundRect(
                color = color,
                topLeft = Offset(left, size.height - height),
                size = Size(barWidth, height),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

@Composable
private fun BatteryIcon(level: Int, charging: Boolean, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val strokeWidth = 1.3.dp.toPx()
        val bodyWidth = size.width * 0.88f
        val bodyHeight = size.height * 0.74f
        val top = (size.height - bodyHeight) / 2f
        val radius = CornerRadius(bodyHeight * 0.30f, bodyHeight * 0.30f)

        drawRoundRect(
            color = Color.White.copy(alpha = 0.48f),
            topLeft = Offset(strokeWidth / 2f, top + strokeWidth / 2f),
            size = Size(bodyWidth - strokeWidth, bodyHeight - strokeWidth),
            cornerRadius = radius,
            style = Stroke(width = strokeWidth)
        )

        val inset = strokeWidth + 1.25.dp.toPx()
        val innerHeight = bodyHeight - inset * 2f
        val innerWidth = (bodyWidth - inset * 2f) * (level.coerceIn(0, 100) / 100f)
        if (innerWidth > 0.5f) {
            val fillColor = when {
                level <= 15 -> AuraRed
                charging -> AuraGreen
                else -> Color.White
            }
            drawRoundRect(
                color = fillColor,
                topLeft = Offset(inset, top + inset),
                size = Size(innerWidth, innerHeight),
                cornerRadius = CornerRadius(innerHeight * 0.26f, innerHeight * 0.26f)
            )
        }

        val nubWidth = size.width * 0.055f
        val nubHeight = bodyHeight * 0.36f
        drawRoundRect(
            color = Color.White.copy(alpha = 0.5f),
            topLeft = Offset(bodyWidth + size.width * 0.02f, top + (bodyHeight - nubHeight) / 2f),
            size = Size(nubWidth, nubHeight),
            cornerRadius = CornerRadius(nubWidth / 2f, nubWidth / 2f)
        )

        if (charging) {
            val cx = bodyWidth / 2f
            val cy = top + bodyHeight / 2f
            val s = bodyHeight * 0.72f
            val bolt = Path().apply {
                moveTo(cx + 0.10f * s, cy - 0.55f * s)
                lineTo(cx - 0.28f * s, cy + 0.06f * s)
                lineTo(cx + 0.01f * s, cy + 0.06f * s)
                lineTo(cx - 0.13f * s, cy + 0.55f * s)
                lineTo(cx + 0.30f * s, cy - 0.10f * s)
                lineTo(cx + 0.03f * s, cy - 0.10f * s)
                lineTo(cx + 0.20f * s, cy - 0.55f * s)
                close()
            }
            drawPath(bolt, AuraYellow)
        }
    }
}

@Composable
private fun rememberBatteryInfo(): BatteryInfo {
    val context = LocalContext.current

    fun read(intent: Intent?): BatteryInfo {
        if (intent == null) return BatteryInfo(0, false)
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
        val percent = if (level >= 0 && scale > 0) (level * 100 / scale).coerceIn(0, 100) else 0
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL || plugged != 0
        return BatteryInfo(percent, charging)
    }

    val batteryManager = remember(context) { context.getSystemService(BatteryManager::class.java) }
    var info by remember {
        mutableStateOf(
            BatteryInfo(
                level = runCatching {
                    batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: 0
                }.getOrDefault(0).coerceIn(0, 100),
                charging = runCatching { batteryManager?.isCharging == true }.getOrDefault(false)
            )
        )
    }

    DisposableEffect(Unit) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) {
                info = read(intent)
            }
        }
        ContextCompat.registerReceiver(
            context,
            receiver,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED),
            ContextCompat.RECEIVER_EXPORTED
        )
        onDispose { runCatching { context.unregisterReceiver(receiver) } }
    }

    return info
}

@SuppressLint("MissingPermission")
private fun readSignalLevel(context: Context): Int? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return null
    return try {
        val telephony = context.getSystemService(TelephonyManager::class.java)
        if (telephony != null && context.packageManager.hasSystemFeature(android.content.pm.PackageManager.FEATURE_TELEPHONY)) {
            telephony.signalStrength?.level
        } else {
            null
        }
    } catch (_: Exception) {
        null
    }
}

@Composable
private fun rememberSignalLevel(): Int? {
    val context = LocalContext.current
    var level by remember { mutableStateOf(readSignalLevel(context)) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(4_000L)
            level = readSignalLevel(context)
        }
    }
    return level
}

/* -------------------------------------------------------------------------- */
/* App icons, badges, cells                                                    */
/* -------------------------------------------------------------------------- */

@Composable
fun CountBadge(count: Int, modifier: Modifier = Modifier) {
    if (count <= 0) return
    val text = if (count > 99) "99+" else count.toString()
    val shape = RoundedCornerShape(50)
    Box(
        modifier = modifier
            .shadow(3.dp, shape, clip = false, ambientColor = Color.Black, spotColor = Color.Black)
            .clip(shape)
            .background(AuraRed)
            .defaultMinSize(minWidth = 19.dp, minHeight = 19.dp)
            .padding(horizontal = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 11.sp,
            maxLines = 1
        )
    }
}

private val placeholderPalettes = listOf(
    listOf(Color(0xFFFF8A5B), Color(0xFFFF3D71)),
    listOf(Color(0xFF5AC8FA), Color(0xFF5856D6)),
    listOf(Color(0xFF30D158), Color(0xFF0A84FF)),
    listOf(Color(0xFFBF5AF2), Color(0xFFFF375F)),
    listOf(Color(0xFF64D2FF), Color(0xFF007AFF)),
    listOf(Color(0xFFFFD60A), Color(0xFFFF9F0A))
)

@Composable
fun PlaceholderIcon(label: String) {
    val palette = placeholderPalettes[(label.hashCode() and 0x7fffffff) % placeholderPalettes.size]
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.linearGradient(palette)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label.trim().firstOrNull()?.uppercase() ?: "A",
            color = Color.White,
            fontSize = 27.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun AppIconView(app: LauncherApp, size: Dp, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(size)
            .shadow(
                elevation = 8.dp,
                shape = SquircleShape,
                clip = false,
                ambientColor = Color.Black.copy(alpha = 0.30f),
                spotColor = Color.Black.copy(alpha = 0.34f)
            )
            .clip(SquircleShape)
    ) {
        val bitmap = app.icon
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            PlaceholderIcon(app.label)
        }
    }
}

/**
 * One home grid cell: squircle icon, badge, iOS-style label and a spring press scale.
 * The click target is a full-size transparent layer so the whole cell is easy to tap.
 */
@Composable
fun AppCell(
    app: LauncherApp?,
    modifier: Modifier = Modifier,
    badgeCount: Int = 0,
    iconSizeOverride: Dp? = null,
    onLaunch: (LauncherApp, Rect?) -> Unit
) {
    if (app == null) {
        Box(modifier)
        return
    }

    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.86f else 1f,
        animationSpec = spring(dampingRatio = 0.50f, stiffness = 700f),
        label = "iconPress"
    )
    var iconBounds by remember { mutableStateOf<Rect?>(null) }

    BoxWithConstraints(modifier = modifier, contentAlignment = Alignment.Center) {
        val iconSize = iconSizeOverride
            ?: minOf(maxWidth * 0.66f, maxHeight * 0.58f, 64.dp).coerceAtLeast(40.dp)

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .onGloballyPositioned { iconBounds = it.boundsInWindow() }
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
            ) {
                AppIconView(app = app, size = iconSize)
                if (badgeCount > 0) {
                    CountBadge(
                        count = badgeCount,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 7.dp, y = (-7).dp)
                    )
                }
            }
            Spacer(Modifier.height(5.dp))
            Text(
                text = app.label,
                style = AppLabelStyle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp)
            )
        }

        Box(
            modifier = Modifier
                .matchParentSize()
                .clip(RoundedCornerShape(18.dp))
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    role = Role.Button,
                    onClickLabel = "Open ${app.label}"
                ) {
                    onLaunch(app, iconBounds)
                }
        )
    }
}

/* -------------------------------------------------------------------------- */
/* Page dots, search pill, generic glass                                       */
/* -------------------------------------------------------------------------- */

@Composable
fun PageDots(count: Int, current: Int, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(count) { index ->
            Box(
                Modifier
                    .padding(horizontal = 3.5.dp)
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = if (index == current) 0.96f else 0.36f))
            )
        }
    }
}

@Composable
fun SearchPill(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(50)
    Row(
        modifier = modifier
            .clip(shape)
            .background(Color.Black.copy(alpha = 0.27f))
            .border(0.8.dp, Color.White.copy(alpha = 0.24f), shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Glyph(GlyphKind.SEARCH, Color.White.copy(alpha = 0.9f), Modifier.size(15.dp), strokeWidth = 2.4f)
        Spacer(Modifier.width(6.dp))
        Text(
            text = "Search",
            color = Color.White.copy(alpha = 0.95f),
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            style = TextStyle(shadow = LabelShadow)
        )
    }
}
