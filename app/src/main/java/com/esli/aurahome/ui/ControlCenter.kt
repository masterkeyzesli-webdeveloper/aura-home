package com.esli.aurahome.ui

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.esli.aurahome.system.DeviceControls
import com.esli.aurahome.system.LauncherActions
import com.esli.aurahome.system.TorchState
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * Swipe-down Control Center.
 * Every tile does real work: system Wi-Fi/Bluetooth panels, torch API, brightness and rotation.
 */
@Composable
fun ControlCenterOverlay(
    darkTheme: Boolean,
    topInset: Dp,
    refreshKey: Int,
    torchState: TorchState,
    onOpenSettings: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var wifiOn by remember { mutableStateOf(DeviceControls.isWifiOn(context)) }
    var canWrite by remember { mutableStateOf(DeviceControls.canWriteSettings(context)) }
    var autoRotate by remember { mutableStateOf(DeviceControls.isAutoRotate(context)) }
    var brightness by remember { mutableFloatStateOf(DeviceControls.currentBrightness(context) / 255f) }
    var dragUp by remember { mutableFloatStateOf(0f) }

    val panelText = if (darkTheme) Color.White else Color(0xFF1C1C1E)
    val secondaryText = panelText.copy(alpha = 0.62f)

    LaunchedEffect(refreshKey) {
        wifiOn = DeviceControls.isWifiOn(context)
        val canWriteNow = DeviceControls.canWriteSettings(context)
        canWrite = canWriteNow
        autoRotate = DeviceControls.isAutoRotate(context)
        brightness = DeviceControls.currentBrightness(context) / 255f
    }

    // Keeps Wi-Fi/rotation in sync while the overlay is open, including after system panels close.
    LaunchedEffect(Unit) {
        while (true) {
            delay(1_600L)
            wifiOn = DeviceControls.isWifiOn(context)
            val canWriteNow = DeviceControls.canWriteSettings(context)
            if (canWriteNow != canWrite) {
                canWrite = canWriteNow
                brightness = DeviceControls.currentBrightness(context) / 255f
                autoRotate = DeviceControls.isAutoRotate(context)
            } else if (canWriteNow) {
                autoRotate = DeviceControls.isAutoRotate(context)
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(top = topInset + 2.dp, start = 12.dp, end = 12.dp)
            .padding(bottom = 12.dp)
    ) {
        // Swipe up here (or tap Done / outside) to close.
        Box(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragStart = { dragUp = 0f },
                        onDragCancel = { dragUp = 0f },
                        onDragEnd = { dragUp = 0f },
                        onVerticalDrag = { change, dragAmount ->
                            dragUp += dragAmount
                            if (dragUp < -60.dp.toPx()) {
                                change.consume()
                                dragUp = Float.POSITIVE_INFINITY
                                onClose()
                            }
                        }
                    )
                }
                .padding(horizontal = 70.dp, vertical = 9.dp)
        ) {
            Box(
                Modifier
                    .width(38.dp)
                    .height(5.dp)
                    .clip(RoundedCornerShape(50))
                    .background(panelText.copy(alpha = 0.30f))
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Control Center",
                color = panelText,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "Done",
                color = panelText,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(panelText.copy(alpha = 0.10f))
                    .clickable(role = Role.Button, onClick = onClose)
                    .padding(horizontal = 15.dp, vertical = 7.dp)
            )
        }

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CcTile(
                icon = GlyphKind.WIFI,
                title = "Wi-Fi",
                subtitle = if (wifiOn) "On" else "Off",
                active = wifiOn,
                darkTheme = darkTheme,
                modifier = Modifier.weight(1f)
            ) { LauncherActions.openWifiPanel(context) }

            CcTile(
                icon = GlyphKind.BLUETOOTH,
                title = "Bluetooth",
                subtitle = "Open settings",
                active = false,
                darkTheme = darkTheme,
                modifier = Modifier.weight(1f)
            ) { LauncherActions.openBluetoothPanel(context) }
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CcTile(
                icon = GlyphKind.FLASHLIGHT,
                title = "Flashlight",
                subtitle = when {
                    !torchState.isAvailable -> "Unavailable"
                    torchState.isOn -> "On"
                    else -> "Off"
                },
                active = torchState.isAvailable && torchState.isOn,
                enabled = torchState.isAvailable,
                darkTheme = darkTheme,
                modifier = Modifier.weight(1f)
            ) {
                if (!torchState.toggle()) {
                    Toast.makeText(context, "Flashlight is not available right now.", Toast.LENGTH_SHORT).show()
                }
            }

            CcTile(
                icon = GlyphKind.ROTATE,
                title = "Auto-rotate",
                subtitle = when {
                    !canWrite -> "Needs access"
                    autoRotate -> "On"
                    else -> "Off"
                },
                active = canWrite && autoRotate,
                darkTheme = darkTheme,
                modifier = Modifier.weight(1f)
            ) {
                if (!canWrite) {
                    Toast.makeText(context, "Allow Aura to change system settings.", Toast.LENGTH_SHORT).show()
                    LauncherActions.openWriteSettings(context)
                } else {
                    val target = !autoRotate
                    if (DeviceControls.setAutoRotate(context, target)) {
                        autoRotate = target
                    } else {
                        Toast.makeText(context, "Could not change rotation.", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CcTile(
                icon = GlyphKind.SLIDERS,
                title = "Settings",
                subtitle = "Home, badges, style",
                active = false,
                darkTheme = darkTheme,
                modifier = Modifier.weight(1f)
            ) { onOpenSettings() }

            CcTile(
                icon = GlyphKind.GRID,
                title = "System Settings",
                subtitle = "Phone settings",
                active = false,
                darkTheme = darkTheme,
                modifier = Modifier.weight(1f)
            ) { LauncherActions.openSystemSettings(context) }
        }

        Spacer(Modifier.height(10.dp))

        val cardShape = RoundedCornerShape(26.dp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(cardShape)
                .background(glassBrush(darkTheme, strong = true), cardShape)
                .border(0.9.dp, glassBorder(darkTheme), cardShape)
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Glyph(GlyphKind.SUN, panelText, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Brightness",
                    color = panelText,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = if (canWrite) "${(brightness * 100).roundToInt()}%" else "Locked",
                    color = secondaryText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Slider(
                value = brightness.coerceIn(0.02f, 1f),
                onValueChange = { if (canWrite) brightness = it },
                onValueChangeFinished = {
                    if (canWrite) {
                        val ok = DeviceControls.setBrightness(context, (brightness * 255).roundToInt())
                        if (!ok) {
                            Toast.makeText(context, "Could not change brightness.", Toast.LENGTH_SHORT).show()
                            canWrite = DeviceControls.canWriteSettings(context)
                        }
                    }
                },
                enabled = canWrite,
                valueRange = 0.02f..1f,
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = panelText,
                    inactiveTrackColor = panelText.copy(alpha = 0.22f),
                    disabledThumbColor = panelText.copy(alpha = 0.35f),
                    disabledActiveTrackColor = panelText.copy(alpha = 0.30f),
                    disabledInactiveTrackColor = panelText.copy(alpha = 0.14f)
                )
            )

            if (!canWrite) {
                Text(
                    text = "Tap to allow Aura to change screen brightness.",
                    color = panelText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(role = Role.Button) {
                            Toast.makeText(context, "Allow Aura to change system settings.", Toast.LENGTH_SHORT).show()
                            LauncherActions.openWriteSettings(context)
                        }
                        .padding(vertical = 4.dp)
                )
            }
        }

        Text(
            text = "Swipe up on the handle or tap outside to close.",
            color = secondaryText,
            fontSize = 12.sp,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(top = 10.dp)
        )
    }
}

@Composable
private fun CcTile(
    icon: GlyphKind,
    title: String,
    subtitle: String,
    active: Boolean,
    darkTheme: Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(26.dp)
    val contentColor = if (active) Color.White else if (darkTheme) Color.White else Color(0xFF1C1C1E)
    val fill = if (active) {
        Brush.verticalGradient(listOf(Color(0xFF2E9BFF), Color(0xFF0A6CFF)))
    } else {
        glassBrush(darkTheme, strong = true)
    }
    val borderColor = if (active) Color.White.copy(alpha = 0.22f) else glassBorder(darkTheme)

    Row(
        modifier = modifier
            .height(78.dp)
            .clip(shape)
            .background(fill, shape)
            .border(0.9.dp, borderColor, shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(
                    if (active) Color.White.copy(alpha = 0.22f)
                    else contentColor.copy(alpha = if (enabled) 0.10f else 0.05f)
                ),
            contentAlignment = Alignment.Center
        ) {
            Glyph(
                kind = icon,
                color = contentColor.copy(alpha = if (enabled) 1f else 0.45f),
                modifier = Modifier.size(21.dp),
                strokeWidth = 2.1f
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = contentColor.copy(alpha = if (enabled) 1f else 0.55f),
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                color = contentColor.copy(alpha = if (enabled) 0.68f else 0.40f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
