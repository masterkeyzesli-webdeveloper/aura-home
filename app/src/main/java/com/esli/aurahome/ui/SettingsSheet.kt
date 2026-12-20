package com.esli.aurahome.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.esli.aurahome.data.BackdropMode
import com.esli.aurahome.data.ClockMode
import com.esli.aurahome.data.DockApp
import com.esli.aurahome.data.DockSlot
import com.esli.aurahome.data.LauncherApp
import com.esli.aurahome.data.TempUnit
import com.esli.aurahome.data.ThemeMode

/**
 * A glass Settings sheet that controls every real Aura feature:
 * setup permissions, appearance, clock, widget, badges, and tips.
 * Each permission row shows its real status; buttons open the proper Android settings screen.
 */
@Composable
fun SettingsSheet(
    darkTheme: Boolean,
    isDefaultHome: Boolean,
    notificationsEnabled: Boolean,
    hasLocationPermission: Boolean,
    canWriteSettings: Boolean,
    backdropMode: BackdropMode,
    blurAvailable: Boolean,
    themeMode: ThemeMode,
    tempUnit: TempUnit,
    clockMode: ClockMode,
    showWidget: Boolean,
    showBadges: Boolean,
    dockApps: Map<DockSlot, DockApp>,
    allApps: List<LauncherApp>,
    onThemeModeChange: (ThemeMode) -> Unit,
    onBackdropModeChange: (BackdropMode) -> Unit,
    onTempUnitChange: (TempUnit) -> Unit,
    onClockModeChange: (ClockMode) -> Unit,
    onShowWidgetChange: (Boolean) -> Unit,
    onShowBadgesChange: (Boolean) -> Unit,
    onDockAppChange: (DockSlot, LauncherApp?) -> Unit,
    onOpenHomeSettings: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onAllowWeather: () -> Unit,
    onOpenWriteSettings: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sheetShape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    val sheetBg = if (darkTheme) Color(0xFF1B1B1F).copy(alpha = 0.97f) else Color(0xFFF2F2F7).copy(alpha = 0.985f)
    val sheetBorder = if (darkTheme) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.06f)
    val text = if (darkTheme) Color.White else Color(0xFF1B1B1F)
    val muted = text.copy(alpha = 0.62f)
    var pickerSlot by remember { mutableStateOf<DockSlot?>(null) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .fillMaxHeight(0.92f)
            .clip(sheetShape)
            .background(sheetBg, sheetShape)
            .border(0.8.dp, sheetBorder, sheetShape)
            .navigationBarsPadding()
    ) {
        Box(
            modifier = Modifier
                .padding(top = 10.dp)
                .align(Alignment.CenterHorizontally)
                .width(40.dp)
                .height(5.dp)
                .clip(RoundedCornerShape(50))
                .background(text.copy(alpha = 0.22f))
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 22.dp, end = 16.dp, top = 10.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (pickerSlot == null) "Settings" else "Choose ${pickerSlot!!.title} app",
                color = text,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = if (pickerSlot == null) "Done" else "Back",
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(AuraBlue)
                    .clickable(role = Role.Button) {
                        if (pickerSlot == null) onClose() else pickerSlot = null
                    }
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }

        val activeSlot = pickerSlot
        if (activeSlot != null) {
            DockAppPicker(
                slot = activeSlot,
                apps = allApps,
                current = dockApps[activeSlot],
                darkTheme = darkTheme,
                onPick = { app ->
                    onDockAppChange(activeSlot, app)
                    pickerSlot = null
                },
                modifier = Modifier.weight(1f)
            )
        } else Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = "Set up Aura and change how your home screen looks and works. Only the Home app step is required; everything else makes Aura more useful.",
                color = muted,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)
            )

            Spacer(Modifier.height(10.dp))
            SectionLabel("Setup", text)
            SetupCard(darkTheme) {
                SetupRow(
                    title = "Default Home app",
                    subtitle = if (isDefaultHome) {
                        "Aura is your Home app. Press Home from any app to return here."
                    } else {
                        "Set Aura as Home so it opens when you press the Home button."
                    },
                    ok = isDefaultHome,
                    actionLabel = if (isDefaultHome) "Open" else "Choose",
                    onAction = onOpenHomeSettings,
                    darkTheme = darkTheme
                )
                SetupDivider(darkTheme)
                SetupRow(
                    title = "Notification badges",
                    subtitle = if (notificationsEnabled) {
                        "On. Active notifications are counted per app."
                    } else {
                        "Off. Allow Notification access so app icons can show unread badges."
                    },
                    ok = notificationsEnabled,
                    actionLabel = if (notificationsEnabled) "Open" else "Allow",
                    onAction = onOpenNotificationAccess,
                    darkTheme = darkTheme
                )
                SetupDivider(darkTheme)
                SetupRow(
                    title = "Weather",
                    subtitle = if (hasLocationPermission) {
                        "On. Location is allowed. Live conditions come from Open-Meteo."
                    } else {
                        "Off. Allow Location so the clock widget can show local weather."
                    },
                    ok = hasLocationPermission,
                    actionLabel = if (hasLocationPermission) "Refresh" else "Allow",
                    onAction = onAllowWeather,
                    darkTheme = darkTheme
                )
                SetupDivider(darkTheme)
                SetupRow(
                    title = "Display controls",
                    subtitle = if (canWriteSettings) {
                        "On. Brightness and auto-rotate work in Control Center."
                    } else {
                        "Off. Allow Modify system settings for brightness and auto-rotate."
                    },
                    ok = canWriteSettings,
                    actionLabel = if (canWriteSettings) null else "Allow",
                    onAction = if (canWriteSettings) null else onOpenWriteSettings,
                    darkTheme = darkTheme
                )
            }

            Spacer(Modifier.height(18.dp))
            SectionLabel("Appearance", text)
            SetupCard(darkTheme) {
                SegmentedSetting(
                    title = "Theme",
                    subtitle = when (themeMode) {
                        ThemeMode.AUTO -> "Follows your phone's dark or light mode automatically."
                        ThemeMode.LIGHT -> "Always use the light glass look."
                        ThemeMode.DARK -> "Always use the dark glass look."
                    },
                    options = listOf(
                        ThemeMode.AUTO to "Auto",
                        ThemeMode.LIGHT to "Light",
                        ThemeMode.DARK to "Dark"
                    ),
                    selected = themeMode,
                    darkTheme = darkTheme,
                    onSelect = onThemeModeChange
                )
                SetupDivider(darkTheme)
                SegmentedSetting(
                    title = "Backdrop",
                    subtitle = when {
                        backdropMode == BackdropMode.AURA ->
                            "Original soft gradient backdrop. Always works, even when system blur is off."

                        blurAvailable ->
                            "Your system wallpaper with live window blur."

                        else ->
                            "Tinted system wallpaper. Blur is off (battery saver or phone does not support it). Choose Aura for a soft gradient."
                    },
                    options = listOf(
                        BackdropMode.SYSTEM to "System",
                        BackdropMode.AURA to "Aura"
                    ),
                    selected = backdropMode,
                    darkTheme = darkTheme,
                    onSelect = onBackdropModeChange
                )
                SetupDivider(darkTheme)
                SegmentedSetting(
                    title = "Temperature",
                    subtitle = "Used by the weather widget. Weather data by Open-Meteo.com.",
                    options = listOf(
                        TempUnit.CELSIUS to "°C",
                        TempUnit.FAHRENHEIT to "°F"
                    ),
                    selected = tempUnit,
                    darkTheme = darkTheme,
                    onSelect = onTempUnitChange
                )
                SetupDivider(darkTheme)
                SegmentedSetting(
                    title = "Clock",
                    subtitle = when (clockMode) {
                        ClockMode.SYSTEM -> "Uses your phone's 12-hour or 24-hour setting."
                        ClockMode.H12 -> "Always show 12-hour time, like 1:30."
                        ClockMode.H24 -> "Always show 24-hour time, like 13:30."
                    },
                    options = listOf(
                        ClockMode.SYSTEM to "Auto",
                        ClockMode.H12 to "12h",
                        ClockMode.H24 to "24h"
                    ),
                    selected = clockMode,
                    darkTheme = darkTheme,
                    onSelect = onClockModeChange
                )
            }

            Spacer(Modifier.height(18.dp))
            SectionLabel("Home screen", text)
            SetupCard(darkTheme) {
                ToggleSetting(
                    title = "Clock + Weather widget",
                    subtitle = if (showWidget) {
                        "Shown at the top of the first page."
                    } else {
                        "Hidden. The app grid uses the full first page."
                    },
                    checked = showWidget,
                    darkTheme = darkTheme,
                    onCheckedChange = onShowWidgetChange
                )
                SetupDivider(darkTheme)
                ToggleSetting(
                    title = "Show badges on icons",
                    subtitle = if (showBadges) {
                        if (notificationsEnabled) {
                            "On. Unread counts show on app icons and the dock."
                        } else {
                            "On, but Notification access is off. Allow it in Setup above."
                        }
                    } else {
                        "Off. Icons and the dock hide unread counts."
                    },
                    checked = showBadges,
                    darkTheme = darkTheme,
                    onCheckedChange = onShowBadgesChange
                )
            }

            Spacer(Modifier.height(18.dp))
            SectionLabel("Dock", text)
            SetupCard(darkTheme) {
                val slots = DockSlot.entries
                slots.forEachIndexed { index, slot ->
                    val dockApp = dockApps[slot]
                    val label = dockApp?.packageName
                        ?.let { pkg -> allApps.firstOrNull { it.packageName == pkg }?.label }
                        ?: slot.title
                    DockSlotRow(
                        title = slot.title,
                        subtitle = if (dockApp?.custom == true) "Opens $label" else "Default • $label",
                        darkTheme = darkTheme,
                        onClick = { pickerSlot = slot }
                    )
                    if (index != slots.lastIndex) SetupDivider(darkTheme)
                }
            }

            Spacer(Modifier.height(18.dp))
            SectionLabel("Tips", text)
            SetupCard(darkTheme) {
                TipLine("Swipe down from the top edge of the Home screen to open Control Center.", darkTheme)
                SetupDivider(darkTheme)
                TipLine("Swipe left or right for more apps. App Library is the last page and has a Settings button.", darkTheme)
                SetupDivider(darkTheme)
                TipLine("In Settings → Dock, you can pick any app for Phone, Messages, Browser and Camera. Pick Default to go back.", darkTheme)
                SetupDivider(darkTheme)
                TipLine("Tap Search to find apps by part of a name, initials, or a few letters in order.", darkTheme)
                SetupDivider(darkTheme)
                TipLine("Wi-Fi and Bluetooth open Android's own panels. Brightness, auto-rotate and the flashlight work directly.", darkTheme)
                SetupDivider(darkTheme)
                TipLine("Notification badges need Notification access. Weather needs Location and internet.", darkTheme)
                SetupDivider(darkTheme)
                TipLine("If Home is not set yet, tap Choose, pick Aura Home, then press Home.", darkTheme)
            }

            Spacer(Modifier.height(16.dp))
            Text(
                text = "Aura Home 1.2  •  Interface and icons drawn for Aura.\nWeather data by Open-Meteo.com (CC BY 4.0).",
                color = text.copy(alpha = 0.45f),
                fontSize = 12.sp,
                lineHeight = 17.sp,
                modifier = Modifier.padding(horizontal = 6.dp)
            )
        }
    }
}

@Composable
private fun SectionLabel(text: String, color: Color) {
    Text(
        text = text.uppercase(),
        color = color.copy(alpha = 0.48f),
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.8.sp,
        modifier = Modifier.padding(start = 8.dp, bottom = 6.dp)
    )
}

@Composable
private fun SetupCard(
    darkTheme: Boolean,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(22.dp)
    val bg = if (darkTheme) Color.White.copy(alpha = 0.07f) else Color.White.copy(alpha = 0.74f)
    val border = if (darkTheme) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.05f)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bg, shape)
            .border(0.8.dp, border, shape),
        content = content
    )
}

@Composable
private fun SetupDivider(darkTheme: Boolean) {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(1.dp)
            .background(if (darkTheme) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f))
    )
}

@Composable
private fun SetupRow(
    title: String,
    subtitle: String,
    ok: Boolean,
    actionLabel: String?,
    onAction: (() -> Unit)?,
    darkTheme: Boolean
) {
    val text = if (darkTheme) Color.White else Color(0xFF1B1B1F)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (ok) AuraGreen else AuraOrange)
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    text = title,
                    color = text,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(Modifier.height(3.dp))
            Text(
                text = subtitle,
                color = text.copy(alpha = 0.62f),
                fontSize = 13.sp,
                lineHeight = 18.sp,
                modifier = Modifier.padding(start = 14.dp)
            )
        }
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.width(10.dp))
            ActionChip(label = actionLabel, primary = !ok, darkTheme = darkTheme, onClick = onAction)
        }
    }
}

@Composable
private fun ActionChip(
    label: String,
    primary: Boolean,
    darkTheme: Boolean,
    onClick: () -> Unit
) {
    val text = if (darkTheme) Color.White else Color(0xFF1B1B1F)
    val shape = RoundedCornerShape(50)
    val bg = if (primary) AuraBlue else text.copy(alpha = 0.09f)
    Text(
        text = label,
        color = if (primary) Color.White else text,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        modifier = Modifier
            .clip(shape)
            .background(bg, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    )
}

@Composable
private fun <T> SegmentedSetting(
    title: String,
    subtitle: String,
    options: List<Pair<T, String>>,
    selected: T,
    darkTheme: Boolean,
    onSelect: (T) -> Unit
) {
    val text = if (darkTheme) Color.White else Color(0xFF1B1B1F)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = title,
                color = text,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (darkTheme) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.07f))
                    .padding(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for ((value, label) in options) {
                    val isSelected = value == selected
                    Text(
                        text = label,
                        color = if (isSelected) Color.White else text.copy(alpha = 0.76f),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (isSelected) AuraBlue else Color.Transparent)
                            .clickable(role = Role.RadioButton) { onSelect(value) }
                            .padding(horizontal = 11.dp, vertical = 8.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(5.dp))
        Text(
            text = subtitle,
            color = text.copy(alpha = 0.60f),
            fontSize = 13.sp,
            lineHeight = 18.sp
        )
    }
}

@Composable
private fun ToggleSetting(
    title: String,
    subtitle: String,
    checked: Boolean,
    darkTheme: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val text = if (darkTheme) Color.White else Color(0xFF1B1B1F)
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 20.dp else 0.dp,
        label = "toggleThumb"
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = text,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                color = text.copy(alpha = 0.60f),
                fontSize = 13.sp,
                lineHeight = 18.sp
            )
        }
        Spacer(Modifier.width(12.dp))
        Box(
            modifier = Modifier
                .width(50.dp)
                .height(30.dp)
                .clip(RoundedCornerShape(50))
                .background(
                    if (checked) AuraGreen
                    else if (darkTheme) Color.White.copy(alpha = 0.18f)
                    else Color.Black.copy(alpha = 0.16f)
                )
                .clickable(role = Role.Switch) { onCheckedChange(!checked) }
                .padding(3.dp)
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(Color.White)
            )
        }
    }
}

@Composable
private fun DockSlotRow(
    title: String,
    subtitle: String,
    darkTheme: Boolean,
    onClick: () -> Unit
) {
    val text = if (darkTheme) Color.White else Color(0xFF1B1B1F)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = text,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = text.copy(alpha = 0.60f),
                fontSize = 13.sp
            )
        }
        Spacer(Modifier.width(8.dp))
        Glyph(
            kind = GlyphKind.CHEVRON,
            color = text.copy(alpha = 0.45f),
            modifier = Modifier.size(18.dp),
            strokeWidth = 2.2f
        )
    }
}

@Composable
private fun DockAppPicker(
    slot: DockSlot,
    apps: List<LauncherApp>,
    current: DockApp?,
    darkTheme: Boolean,
    onPick: (LauncherApp?) -> Unit,
    modifier: Modifier = Modifier
) {
    val text = if (darkTheme) Color.White else Color(0xFF1B1B1F)
    val muted = text.copy(alpha = 0.62f)
    val isCustom = current?.custom == true

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = "Pick the app that opens from the ${slot.title} spot in the dock. Pick Default to use the phone's own ${slot.title.lowercase()} app.",
            color = muted,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            modifier = Modifier.padding(horizontal = 22.dp, vertical = 6.dp)
        )
        Spacer(Modifier.height(8.dp))
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item(key = "default") {
                PickerRow(
                    label = "Default",
                    sub = "Phone's own ${slot.title.lowercase()} app",
                    selected = !isCustom,
                    darkTheme = darkTheme,
                    onClick = { onPick(null) }
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(text.copy(alpha = 0.08f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Glyph(
                            kind = GlyphKind.ARROW_UP_RIGHT,
                            color = text.copy(alpha = 0.70f),
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.1f
                        )
                    }
                }
            }
            items(apps, key = { it.packageName }) { app ->
                val selected = isCustom && current?.packageName == app.packageName
                PickerRow(
                    label = app.label,
                    sub = null,
                    selected = selected,
                    darkTheme = darkTheme,
                    onClick = { onPick(app) }
                ) {
                    AppIconView(app = app, size = 34.dp)
                }
            }
        }
    }
}

@Composable
private fun PickerRow(
    label: String,
    sub: String?,
    selected: Boolean,
    darkTheme: Boolean,
    onClick: () -> Unit,
    icon: @Composable () -> Unit
) {
    val text = if (darkTheme) Color.White else Color(0xFF1B1B1F)
    val shape = RoundedCornerShape(18.dp)
    val bg = if (darkTheme) Color.White.copy(alpha = 0.07f) else Color.White.copy(alpha = 0.74f)
    val border = if (darkTheme) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.05f)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bg, shape)
            .border(0.8.dp, border, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        icon()
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                color = text,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
            if (sub != null) {
                Text(
                    text = sub,
                    color = text.copy(alpha = 0.58f),
                    fontSize = 12.sp,
                    maxLines = 1
                )
            }
        }
        if (selected) {
            Spacer(Modifier.width(8.dp))
            Glyph(
                kind = GlyphKind.CHECK,
                color = AuraBlue,
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.8f
            )
        }
    }
}

@Composable
private fun TipLine(text: String, darkTheme: Boolean) {
    val color = if (darkTheme) Color.White else Color(0xFF1B1B1F)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 9.dp)
    ) {
        Box(
            modifier = Modifier
                .padding(top = 2.dp)
                .size(17.dp)
                .clip(CircleShape)
                .background(AuraGreen.copy(alpha = 0.22f)),
            contentAlignment = Alignment.Center
        ) {
            Glyph(
                kind = GlyphKind.CHECK,
                color = AuraGreen,
                modifier = Modifier.size(10.dp),
                strokeWidth = 3.2f
            )
        }
        Spacer(Modifier.width(9.dp))
        Text(
            text = text,
            color = color.copy(alpha = 0.80f),
            fontSize = 13.5.sp,
            lineHeight = 19.sp,
            modifier = Modifier.weight(1f)
        )
    }
}
