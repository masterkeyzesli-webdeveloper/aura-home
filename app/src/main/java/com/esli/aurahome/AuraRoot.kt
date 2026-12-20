package com.esli.aurahome

import android.Manifest
import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.esli.aurahome.data.BackdropMode
import com.esli.aurahome.data.ClockMode
import com.esli.aurahome.data.DockSlot
import com.esli.aurahome.data.LauncherApp
import com.esli.aurahome.data.Prefs
import com.esli.aurahome.data.TempUnit
import com.esli.aurahome.data.ThemeMode
import com.esli.aurahome.notifications.NotificationBadgeService
import com.esli.aurahome.system.DeviceControls
import com.esli.aurahome.system.LauncherActions
import com.esli.aurahome.system.rememberTorchState
import com.esli.aurahome.ui.AuraBackdrop
import com.esli.aurahome.ui.ControlCenterOverlay
import com.esli.aurahome.ui.HomeScreen
import com.esli.aurahome.ui.IosStatusBar
import com.esli.aurahome.ui.SearchOverlay
import com.esli.aurahome.ui.SettingsSheet
import com.esli.aurahome.ui.force24Hour
import com.esli.aurahome.weather.hasLocationPermission
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.function.Consumer

@Composable
fun AuraRoot(activity: Activity) {
    val viewModel: LauncherViewModel = viewModel()
    val catalog by viewModel.catalog.collectAsStateWithLifecycle()
    val usage by viewModel.usage.collectAsStateWithLifecycle()
    val weather by viewModel.weather.collectAsStateWithLifecycle()
    val badges by NotificationBadgeService.badges.collectAsStateWithLifecycle()

    val prefs = remember { Prefs(activity) }
    val systemDark = isSystemInDarkTheme()
    var themeMode by remember { mutableStateOf(prefs.themeMode) }
    var backdropMode by remember { mutableStateOf(prefs.backdropMode) }
    var tempUnit by remember { mutableStateOf(prefs.tempUnit) }
    var clockMode by remember { mutableStateOf(prefs.clockMode) }
    var showWidget by remember { mutableStateOf(prefs.showWidget) }
    var showBadges by remember { mutableStateOf(prefs.showBadges) }
    val force24Hour = clockMode.force24Hour()
    val darkTheme = when (themeMode) {
        ThemeMode.AUTO -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    var searchOpen by remember { mutableStateOf(false) }
    var controlOpen by remember { mutableStateOf(false) }
    var setupOpen by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (!prefs.onboarded) setupOpen = true
    }

    val density = LocalDensity.current
    val cutoutTop = WindowInsets.displayCutout.getTop(density)
    val topInset = maxOf(40.dp, with(density) { cutoutTop.toDp() } + 16.dp)

    // Real wallpaper blur via Android's cross-window blur. Aura gradient is the always-available fallback.
    val blurEnabled = rememberCrossWindowBlurEnabled()
    val blurRadiusPx = with(density) { 30.dp.roundToPx() }
    ApplyLauncherWindow(activity, backdropMode, blurEnabled, blurRadiusPx)

    var resumeTick by remember { mutableIntStateOf(0) }
    var permissionTick by remember { mutableIntStateOf(0) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                resumeTick += 1
                viewModel.onResume()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Pick up newly installed, removed, or updated apps without restarting Aura.
    DisposableEffect(viewModel) {
        val appContext = activity.applicationContext
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                when (intent?.action) {
                    Intent.ACTION_PACKAGE_ADDED,
                    Intent.ACTION_PACKAGE_REMOVED,
                    Intent.ACTION_PACKAGE_REPLACED,
                    Intent.ACTION_PACKAGE_CHANGED -> {
                        val changedPackage = intent.data?.schemeSpecificPart
                        if (changedPackage != null && changedPackage != appContext.packageName) {
                            viewModel.refresh()
                        }
                    }
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }
        ContextCompat.registerReceiver(appContext, receiver, filter, ContextCompat.RECEIVER_EXPORTED)
        onDispose { runCatching { appContext.unregisterReceiver(receiver) } }
    }

    // Subtle spring settle when coming back from an app, like a closing iOS transition.
    val homeScale = remember { Animatable(1f) }
    val homeAlpha = remember { Animatable(1f) }
    LaunchedEffect(resumeTick) {
        if (resumeTick > 1) {
            homeScale.snapTo(0.965f)
            homeAlpha.snapTo(0.84f)
            launch {
                homeScale.animateTo(1f, spring(dampingRatio = 0.74f, stiffness = 260f))
            }
            launch {
                homeAlpha.animateTo(1f, tween(170))
            }
        }
    }

    val isDefaultHome = remember(resumeTick) { LauncherActions.isDefaultHome(activity) }
    val notificationsEnabled = remember(resumeTick) {
        runCatching {
            NotificationManagerCompat.getEnabledListenerPackages(activity).contains(activity.packageName)
        }.getOrDefault(false)
    }
    val hasLocation = remember(resumeTick, permissionTick) { hasLocationPermission(activity) }
    val canWrite = remember(resumeTick) { DeviceControls.canWriteSettings(activity) }

    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        permissionTick += 1
        if (granted) {
            viewModel.refreshWeather(force = true)
        }
    }

    val requestLocation: () -> Unit = {
        if (hasLocationPermission(activity)) {
            viewModel.refreshWeather(force = true)
        } else if (!prefs.askedLocation ||
            ActivityCompat.shouldShowRequestPermissionRationale(
                activity,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
        ) {
            prefs.askedLocation = true
            locationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
        } else {
            Toast.makeText(
                activity,
                "Allow Location for Aura in app settings, then return.",
                Toast.LENGTH_LONG
            ).show()
            LauncherActions.openAppSettings(activity)
        }
    }

    val pages = catalog?.homePages ?: emptyList()
    val pageCount = pages.size + 1
    val pagerState = rememberPagerState(pageCount = { pageCount })
    LaunchedEffect(pages.size) {
        if (pagerState.currentPage > pages.size) pagerState.scrollToPage(0)
    }

    val scope = rememberCoroutineScope()
    val launchApp: (LauncherApp, Rect?) -> Unit = { app, bounds ->
        viewModel.recordLaunch(app.packageName)
        scope.launch {
            delay(70)
            LauncherActions.launchApp(activity, app, bounds)
        }
    }
    val launchFromSearch: (LauncherApp, Rect?) -> Unit = { app, bounds ->
        searchOpen = false
        viewModel.recordLaunch(app.packageName)
        scope.launch {
            delay(110)
            LauncherActions.launchApp(activity, app, bounds)
        }
    }
    val onDockClick: (DockSlot) -> Unit = { slot ->
        val dockApp = catalog?.dockApps?.get(slot)
        dockApp?.packageName?.let { viewModel.recordLaunch(it) }
        LauncherActions.launchDock(activity, slot, dockApp?.takeIf { it.custom })
    }

    val torchState = rememberTorchState(activity)
    val scrimInteraction = remember { MutableInteractionSource() }

    val anyOverlay = searchOpen || controlOpen || setupOpen
    BackHandler(enabled = anyOverlay || isDefaultHome) {
        when {
            setupOpen -> {
                setupOpen = false
                prefs.onboarded = true
            }

            controlOpen -> controlOpen = false
            searchOpen -> searchOpen = false
        }
    }

    Box(Modifier.fillMaxSize()) {
        AuraBackdrop(
            mode = backdropMode,
            dark = darkTheme,
            blurActive = blurEnabled && backdropMode == BackdropMode.SYSTEM
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = homeScale.value
                    scaleY = homeScale.value
                    alpha = homeAlpha.value
                }
        ) {
            HomeScreen(
                catalog = catalog,
                pages = pages,
                pagerState = pagerState,
                badges = if (showBadges) badges else emptyMap(),
                darkTheme = darkTheme,
                weather = weather,
                tempUnit = tempUnit,
                clockMode = clockMode,
                showWidget = showWidget,
                topInset = topInset,
                onLaunch = launchApp,
                onDockClick = onDockClick,
                onOpenSearch = { searchOpen = true },
                onOpenControlCenter = { controlOpen = true },
                onOpenSettings = { setupOpen = true },
                onWeatherClick = requestLocation
            )
        }

        /* ----------------------------- Control Center ----------------------------- */

        AnimatedVisibility(
            visible = controlOpen,
            enter = fadeIn(tween(170)),
            exit = fadeOut(tween(190))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        if (darkTheme) Color.Black.copy(alpha = 0.38f)
                        else Color.Black.copy(alpha = 0.18f)
                    )
                    .clickable(
                        interactionSource = scrimInteraction,
                        indication = null
                    ) { controlOpen = false }
            )
        }

        AnimatedVisibility(
            visible = controlOpen,
            enter = slideInVertically(
                initialOffsetY = { -it / 3 },
                animationSpec = spring(dampingRatio = 0.82f, stiffness = 280f)
            ) + fadeIn(tween(130)),
            exit = slideOutVertically(
                targetOffsetY = { -it / 3 },
                animationSpec = tween(200)
            ) + fadeOut(tween(150)),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            ControlCenterOverlay(
                darkTheme = darkTheme,
                topInset = topInset,
                refreshKey = resumeTick,
                torchState = torchState,
                onOpenSettings = {
                    controlOpen = false
                    setupOpen = true
                },
                onClose = { controlOpen = false }
            )
        }

        /* --------------------------------- Search --------------------------------- */

        AnimatedVisibility(
            visible = searchOpen,
            enter = fadeIn(tween(150)) + slideInVertically(
                initialOffsetY = { it / 16 },
                animationSpec = spring(dampingRatio = 0.88f, stiffness = 320f)
            ),
            exit = fadeOut(tween(140)) + slideOutVertically(
                targetOffsetY = { it / 16 },
                animationSpec = tween(140)
            )
        ) {
            SearchOverlay(
                apps = catalog?.allApps.orEmpty(),
                badges = badges,
                usage = usage,
                topInset = topInset,
                onLaunch = launchFromSearch,
                onClose = { searchOpen = false }
            )
        }

        /* ------------------------------- Aura Setup ------------------------------- */

        AnimatedVisibility(
            visible = setupOpen,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(200))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.42f))
                    .clickable(
                        interactionSource = scrimInteraction,
                        indication = null
                    ) {
                        setupOpen = false
                        prefs.onboarded = true
                    }
            )
        }

        AnimatedVisibility(
            visible = setupOpen,
            enter = slideInVertically(
                initialOffsetY = { it },
                animationSpec = spring(dampingRatio = 0.88f, stiffness = 300f)
            ) + fadeIn(tween(120)),
            exit = slideOutVertically(
                targetOffsetY = { it },
                animationSpec = tween(220)
            ) + fadeOut(tween(160)),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            SettingsSheet(
                darkTheme = darkTheme,
                isDefaultHome = isDefaultHome,
                notificationsEnabled = notificationsEnabled,
                hasLocationPermission = hasLocation,
                canWriteSettings = canWrite,
                backdropMode = backdropMode,
                blurAvailable = blurEnabled,
                themeMode = themeMode,
                tempUnit = tempUnit,
                clockMode = clockMode,
                showWidget = showWidget,
                showBadges = showBadges,
                onThemeModeChange = {
                    themeMode = it
                    prefs.themeMode = it
                },
                onBackdropModeChange = {
                    backdropMode = it
                    prefs.backdropMode = it
                },
                onTempUnitChange = {
                    tempUnit = it
                    prefs.tempUnit = it
                },
                onClockModeChange = {
                    clockMode = it
                    prefs.clockMode = it
                },
                onShowWidgetChange = {
                    showWidget = it
                    prefs.showWidget = it
                },
                onShowBadgesChange = {
                    showBadges = it
                    prefs.showBadges = it
                },
                dockApps = catalog?.dockApps.orEmpty(),
                allApps = catalog?.allApps.orEmpty(),
                onDockAppChange = { slot, app ->
                    prefs.setDockOverride(slot, app?.let { "${it.packageName}/${it.activityName}" })
                    viewModel.refresh()
                },
                onOpenHomeSettings = {
                    if (!LauncherActions.openHomeSettings(activity)) {
                        Toast.makeText(
                            activity,
                            "Open Settings > Apps > Default apps > Home app.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                },
                onOpenNotificationAccess = { LauncherActions.openNotificationAccess(activity) },
                onAllowWeather = requestLocation,
                onOpenWriteSettings = { LauncherActions.openWriteSettings(activity) },
                onClose = {
                    setupOpen = false
                    prefs.onboarded = true
                }
            )
        }

        IosStatusBar(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .zIndex(50f)
                .padding(top = topInset - 28.dp, start = 26.dp, end = 22.dp),
            force24Hour = force24Hour
        )
    }
}

/**
 * Window flags for the real wallpaper and window-level blur.
 * System mode: transparent window + FLAG_SHOW_WALLPAPER (+ blur when supported).
 * Aura mode: opaque gradient drawn by Compose, so wallpaper flags are cleared.
 */
@Composable
private fun ApplyLauncherWindow(
    activity: Activity,
    backdropMode: BackdropMode,
    blurEnabled: Boolean,
    blurRadiusPx: Int
) {
    SideEffect {
        val window = activity.window
        if (backdropMode == BackdropMode.SYSTEM) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val params = window.attributes
            val shouldBlur = backdropMode == BackdropMode.SYSTEM && blurEnabled && blurRadiusPx > 0
            if (shouldBlur) {
                params.flags = params.flags or WindowManager.LayoutParams.FLAG_BLUR_BEHIND
                params.blurBehindRadius = blurRadiusPx
                window.attributes = params
                window.setBackgroundBlurRadius(blurRadiusPx)
            } else {
                params.flags = params.flags and WindowManager.LayoutParams.FLAG_BLUR_BEHIND.inv()
                params.blurBehindRadius = 0
                window.attributes = params
                window.setBackgroundBlurRadius(0)
            }
        }
    }
}

@Composable
private fun rememberCrossWindowBlurEnabled(): Boolean {
    var enabled by remember { mutableStateOf(false) }
    val context = LocalContext.current

    DisposableEffect(context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val windowManager = context.getSystemService(WindowManager::class.java)
            enabled = windowManager.isCrossWindowBlurEnabled
            val listener = Consumer<Boolean> { value -> enabled = value }
            windowManager.addCrossWindowBlurEnabledListener(context.mainExecutor, listener)
            onDispose { windowManager.removeCrossWindowBlurEnabledListener(listener) }
        } else {
            onDispose { }
        }
    }

    return enabled
}
