package com.esli.aurahome.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.esli.aurahome.data.AppCatalog
import com.esli.aurahome.data.ClockMode
import com.esli.aurahome.data.DockApp
import com.esli.aurahome.data.DockSlot
import com.esli.aurahome.data.LauncherApp
import com.esli.aurahome.data.TempUnit
import com.esli.aurahome.util.AppCategories
import com.esli.aurahome.weather.WeatherKind
import com.esli.aurahome.weather.WeatherUiState
import com.esli.aurahome.weather.formatTemp
import com.esli.aurahome.weather.formatTempRange
import com.esli.aurahome.weather.weatherCondition

@Composable
fun HomeScreen(
    catalog: AppCatalog?,
    pages: List<List<LauncherApp>>,
    pagerState: PagerState,
    badges: Map<String, Int>,
    darkTheme: Boolean,
    weather: WeatherUiState,
    tempUnit: TempUnit,
    clockMode: ClockMode,
    showWidget: Boolean,
    topInset: Dp,
    onLaunch: (LauncherApp, Rect?) -> Unit,
    onDockClick: (DockSlot) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenControlCenter: () -> Unit,
    onOpenSettings: () -> Unit,
    onWeatherClick: () -> Unit
) {
    Box(Modifier.fillMaxSize()) {
        if (catalog == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = topInset),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = Color.White, strokeWidth = 3.dp)
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "Loading your apps…",
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        style = TextStyle(shadow = LabelShadow)
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) { page ->
                    when {
                        page < pages.size -> HomePage(
                            apps = pages[page],
                            showWidget = page == 0 && showWidget,
                            topInset = topInset,
                            badges = badges,
                            darkTheme = darkTheme,
                            weather = weather,
                            tempUnit = tempUnit,
                            clockMode = clockMode,
                            onLaunch = onLaunch,
                            onWeatherClick = onWeatherClick
                        )

                        else -> AppLibraryPage(
                            apps = catalog.allApps,
                            badges = badges,
                            topInset = topInset,
                            onLaunch = onLaunch,
                            onOpenSettings = onOpenSettings
                        )
                    }
                }

                PageDots(
                    count = pages.size + 1,
                    current = pagerState.currentPage.coerceAtMost(pages.size),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(20.dp)
                )
                Spacer(Modifier.height(6.dp))
                SearchPill(
                    onClick = onOpenSearch,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(134.dp)
                        .height(36.dp)
                )
                Spacer(Modifier.height(10.dp))
                Dock(
                    dockApps = catalog.dockApps,
                    allApps = catalog.allApps,
                    badges = badges,
                    darkTheme = darkTheme,
                    onDockClick = onDockClick
                )
                Spacer(Modifier.height(8.dp))
            }
        }

        // Swipe down from the top edge to drop Control Center, like iOS.
        var dragDistance by remember { mutableFloatStateOf(0f) }
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(topInset + 28.dp)
                .zIndex(20f)
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragStart = { dragDistance = 0f },
                        onDragCancel = { dragDistance = 0f },
                        onDragEnd = { dragDistance = 0f },
                        onVerticalDrag = { change, dragAmount ->
                            if (dragAmount > 0f) {
                                dragDistance += dragAmount
                                if (dragDistance > 54.dp.toPx()) {
                                    change.consume()
                                    dragDistance = Float.NEGATIVE_INFINITY
                                    onOpenControlCenter()
                                }
                            } else {
                                dragDistance = 0f
                            }
                        }
                    )
                }
        )
    }
}

@Composable
private fun HomePage(
    apps: List<LauncherApp>,
    showWidget: Boolean,
    topInset: Dp,
    badges: Map<String, Int>,
    darkTheme: Boolean,
    weather: WeatherUiState,
    tempUnit: TempUnit,
    clockMode: ClockMode,
    onLaunch: (LauncherApp, Rect?) -> Unit,
    onWeatherClick: () -> Unit
) {
    val rows = remember(apps.size, showWidget) { if (showWidget || apps.size <= 16) 4 else 5 }
    val pageRows = remember(apps, rows) {
        val chunks = apps.chunked(4)
        List(rows) { index -> chunks.getOrNull(index).orEmpty() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = topInset, start = 14.dp, end = 14.dp)
    ) {
        if (showWidget) {
            Spacer(Modifier.height(4.dp))
            ClockWeatherWidget(
                weather = weather,
                darkTheme = darkTheme,
                tempUnit = tempUnit,
                clockMode = clockMode,
                onWeatherClick = onWeatherClick,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
        } else {
            Spacer(Modifier.height(14.dp))
        }

        if (apps.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No apps found",
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 16.sp,
                    style = TextStyle(shadow = LabelShadow)
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                for (rowIndex in 0 until rows) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (column in 0 until 4) {
                            val app = pageRows[rowIndex].getOrNull(column)
                            AppCell(
                                app = app,
                                badgeCount = app?.let { badges[it.packageName] } ?: 0,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                onLaunch = onLaunch
                            )
                        }
                    }
                }
            }
        }
    }
}

/* -------------------------------------------------------------------------- */
/* Clock + Weather widget                                                      */
/* -------------------------------------------------------------------------- */

@Composable
fun ClockWeatherWidget(
    weather: WeatherUiState,
    darkTheme: Boolean,
    tempUnit: TempUnit,
    clockMode: ClockMode,
    onWeatherClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val now by rememberNow(1000L)
    val shape = RoundedCornerShape(30.dp)
    val textColor = if (darkTheme) Color.White else Color(0xFF1B1B1F)
    val textShadow = if (darkTheme) WidgetTextShadow else null

    val data = weather.data
    val condition = data?.let { weatherCondition(it.code) }
    val headline = if (data != null) formatTemp(data.tempC, tempUnit) else "Weather"

    val primary = when {
        data != null -> condition?.label ?: "—"
        weather.loading -> "Updating…"
        weather.needsPermission -> "Tap to allow location"
        weather.error != null -> weather.error
        else -> "—"
    }

    val secondary = when {
        data == null -> when {
            weather.needsPermission -> "Weather needs Location"
            weather.error != null -> "Tap to retry"
            weather.loading -> "Checking the sky"
            else -> ""
        }

        weather.loading -> "Updating…"
        weather.needsPermission -> "Saved forecast"
        weather.error != null -> "Offline • saved"
        else -> formatTempRange(data.highC, data.lowC, tempUnit) ?: "Tap to refresh"
    }

    Row(
        modifier = modifier
            .height(110.dp)
            .glass(darkTheme, shape, strong = true)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = formatTime(now, context, force24Hour = clockMode.force24Hour()),
                color = textColor,
                fontSize = 46.sp,
                lineHeight = 48.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = (-1.2).sp,
                style = TextStyle(shadow = textShadow)
            )
            Text(
                text = formatDate(now),
                color = textColor.copy(alpha = 0.72f),
                fontSize = 14.sp,
                lineHeight = 17.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Box(
            Modifier
                .width(1.dp)
                .height(66.dp)
                .background(textColor.copy(alpha = 0.16f))
        )
        Spacer(Modifier.width(14.dp))

        Column(
            modifier = Modifier
                .width(120.dp)
                .clip(RoundedCornerShape(16.dp))
                .clickable(role = Role.Button, onClickLabel = "Update weather", onClick = onWeatherClick)
                .padding(vertical = 2.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                WeatherGlyph(
                    kind = condition?.kind ?: WeatherKind.PARTLY_CLOUDY,
                    modifier = Modifier.size(34.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = headline,
                    color = textColor,
                    fontSize = if (data != null) 29.sp else 19.sp,
                    lineHeight = 32.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    style = TextStyle(shadow = textShadow)
                )
            }
            Spacer(Modifier.height(1.dp))
            Text(
                text = primary,
                color = textColor.copy(alpha = 0.84f),
                fontSize = 13.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (secondary.isNotEmpty()) {
                Text(
                    text = secondary,
                    color = textColor.copy(alpha = 0.58f),
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/* -------------------------------------------------------------------------- */
/* App Library                                                                 */
/* -------------------------------------------------------------------------- */

@Composable
private fun AppLibraryPage(
    apps: List<LauncherApp>,
    badges: Map<String, Int>,
    topInset: Dp,
    onLaunch: (LauncherApp, Rect?) -> Unit,
    onOpenSettings: () -> Unit
) {
    val sections = remember(apps) { AppCategories.sections(apps) }
    val cardShape = RoundedCornerShape(28.dp)
    val cardBrush = Brush.verticalGradient(
        listOf(
            Color(0xFF131318).copy(alpha = 0.46f),
            Color(0xFF131318).copy(alpha = 0.34f)
        )
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = topInset, start = 14.dp, end = 14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 6.dp, end = 6.dp, bottom = 8.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            Text(
                text = "App Library",
                color = Color.White,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                style = TextStyle(shadow = LabelShadow)
            )
            Spacer(Modifier.weight(1f))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.Black.copy(alpha = 0.27f))
                    .border(0.8.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(50))
                    .clickable(role = Role.Button, onClick = onOpenSettings)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Glyph(
                    kind = GlyphKind.SLIDERS,
                    color = Color.White.copy(alpha = 0.9f),
                    modifier = Modifier.size(14.dp),
                    strokeWidth = 2.2f
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = "Settings",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    style = TextStyle(shadow = LabelShadow)
                )
            }
            Spacer(Modifier.width(10.dp))
            Text(
                text = "${apps.size} apps",
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(bottom = 4.dp),
                style = TextStyle(shadow = LabelShadow)
            )
        }

        if (sections.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No apps installed",
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 16.sp,
                    style = TextStyle(shadow = LabelShadow)
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(sections, key = { it.first.name }) { (category, sectionApps) ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(cardShape)
                            .background(cardBrush, cardShape)
                            .border(0.9.dp, Color.White.copy(alpha = 0.14f), cardShape)
                            .padding(horizontal = 8.dp, vertical = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = category.title,
                                color = Color.White,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                                style = TextStyle(shadow = LabelShadow)
                            )
                            Spacer(Modifier.weight(1f))
                            Text(
                                text = "${sectionApps.size}",
                                color = Color.White.copy(alpha = 0.55f),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        for (row in sectionApps.chunked(4)) {
                            Row(modifier = Modifier.fillMaxWidth()) {
                                for (column in 0 until 4) {
                                    val app = row.getOrNull(column)
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(94.dp)
                                    ) {
                                        if (app != null) {
                                            AppCell(
                                                app = app,
                                                badgeCount = badges[app.packageName] ?: 0,
                                                iconSizeOverride = 53.dp,
                                                modifier = Modifier.fillMaxSize(),
                                                onLaunch = onLaunch
                                            )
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

/* -------------------------------------------------------------------------- */
/* Dock                                                                        */
/* -------------------------------------------------------------------------- */

@Composable
private fun Dock(
    dockApps: Map<DockSlot, DockApp>,
    allApps: List<LauncherApp>,
    badges: Map<String, Int>,
    darkTheme: Boolean,
    onDockClick: (DockSlot) -> Unit
) {
    val shape = RoundedCornerShape(34.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp)
            .height(84.dp)
            .glass(darkTheme, shape, strong = true)
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (slot in DockSlot.entries) {
            val dockApp = dockApps[slot]
            val customApp = if (dockApp?.custom == true) {
                allApps.firstOrNull { it.packageName == dockApp.packageName }
            } else {
                null
            }
            val count = dockApp?.packageName?.let { badges[it] } ?: 0
            val interaction = remember { MutableInteractionSource() }
            val pressed by interaction.collectIsPressedAsState()
            val scale by animateFloatAsState(
                targetValue = if (pressed) 0.86f else 1f,
                animationSpec = spring(dampingRatio = 0.50f, stiffness = 700f),
                label = "dockPress"
            )

            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(66.dp)
                        .clickable(
                            interactionSource = interaction,
                            indication = null,
                            role = Role.Button,
                            onClickLabel = "Open ${slot.title}"
                        ) { onDockClick(slot) },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                            }
                    ) {
                        if (customApp != null) {
                            AppIconView(app = customApp, size = 58.dp)
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .shadow(
                                        elevation = 8.dp,
                                        shape = SquircleShape,
                                        clip = false,
                                        ambientColor = Color.Black.copy(alpha = 0.30f),
                                        spotColor = Color.Black.copy(alpha = 0.34f)
                                    )
                                    .clip(SquircleShape)
                            ) {
                                DockIcon(slot = slot, modifier = Modifier.fillMaxSize())
                            }
                        }
                        if (count > 0) {
                            CountBadge(
                                count = count,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = 7.dp, y = (-7).dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
