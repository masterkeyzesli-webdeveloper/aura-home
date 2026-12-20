package com.esli.aurahome.data

import androidx.compose.ui.graphics.ImageBitmap

enum class DockSlot(val title: String, val key: String) {
    PHONE("Phone", "phone"),
    MESSAGES("Messages", "messages"),
    BROWSER("Browser", "browser"),
    CAMERA("Camera", "camera")
}

data class LauncherApp(
    val label: String,
    val packageName: String,
    val activityName: String,
    val icon: ImageBitmap?,
    val systemCategory: Int = 0
)

data class DockApp(
    val slot: DockSlot,
    val packageName: String?,
    val activityName: String?,
    val custom: Boolean = false
)

data class AppCatalog(
    val allApps: List<LauncherApp>,
    val dockApps: Map<DockSlot, DockApp>
) {
    /** Packages that sit in the dock and should not repeat on the home pages. */
    val dockPackages: Set<String> = dockApps.values.mapNotNull { it.packageName }.toSet()

    /** Every installed app, including the dock apps. Used by App Library and search. */
    val homeApps: List<LauncherApp> = allApps.filter { it.packageName !in dockPackages }

    /**
     * Page 1 holds the Clock + Weather widget and 16 apps (4 rows).
     * Later pages hold 20 apps each (5 rows). App Library is added as an extra page by the UI.
     */
    val homePages: List<List<LauncherApp>> = buildHomePages(homeApps)

    companion object {
        private fun buildHomePages(apps: List<LauncherApp>): List<List<LauncherApp>> {
            if (apps.isEmpty()) return listOf(emptyList())
            val first = apps.take(16)
            val rest = apps.drop(16).chunked(20)
            return listOf(first) + rest
        }
    }
}

enum class ThemeMode { AUTO, LIGHT, DARK }

enum class BackdropMode { SYSTEM, AURA }

enum class TempUnit { CELSIUS, FAHRENHEIT }

enum class ClockMode { SYSTEM, H12, H24 }

enum class AppCategory(val title: String) {
    COMMUNICATION("Communication"),
    SOCIAL("Social"),
    MEDIA("Photos & Media"),
    GAMES("Games"),
    PRODUCTIVITY("Productivity"),
    UTILITIES("Utilities"),
    OTHER("Other")
}
