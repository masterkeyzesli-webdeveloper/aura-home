package com.esli.aurahome.data

import android.content.Context

/** All small user settings and launch statistics live in one private SharedPreferences file. */
class Prefs(context: Context) {
    private val sp = context.applicationContext
        .getSharedPreferences("aura_prefs", Context.MODE_PRIVATE)

    var themeMode: ThemeMode
        get() = enumValue(sp.getString("theme_mode", ThemeMode.AUTO.name), ThemeMode.AUTO)
        set(value) = sp.edit().putString("theme_mode", value.name).apply()

    var backdropMode: BackdropMode
        get() = enumValue(sp.getString("backdrop_mode", BackdropMode.SYSTEM.name), BackdropMode.SYSTEM)
        set(value) = sp.edit().putString("backdrop_mode", value.name).apply()

    var tempUnit: TempUnit
        get() = enumValue(sp.getString("temp_unit", TempUnit.CELSIUS.name), TempUnit.CELSIUS)
        set(value) = sp.edit().putString("temp_unit", value.name).apply()

    var clockMode: ClockMode
        get() = enumValue(sp.getString("clock_mode", ClockMode.SYSTEM.name), ClockMode.SYSTEM)
        set(value) = sp.edit().putString("clock_mode", value.name).apply()

    var showWidget: Boolean
        get() = sp.getBoolean("show_widget", true)
        set(value) = sp.edit().putBoolean("show_widget", value).apply()

    var showBadges: Boolean
        get() = sp.getBoolean("show_badges", true)
        set(value) = sp.edit().putBoolean("show_badges", value).apply()

    /** Custom dock app as "package/activity", or null to use the phone's default app. */
    fun dockOverride(slot: DockSlot): String? =
        sp.getString("dock_${slot.key}", null)?.takeIf { it.isNotBlank() }

    fun setDockOverride(slot: DockSlot, component: String?) {
        val editor = sp.edit()
        if (component.isNullOrBlank()) {
            editor.remove("dock_${slot.key}")
        } else {
            editor.putString("dock_${slot.key}", component)
        }
        editor.apply()
    }

    var onboarded: Boolean
        get() = sp.getBoolean("onboarded", false)
        set(value) = sp.edit().putBoolean("onboarded", value).apply()

    var askedLocation: Boolean
        get() = sp.getBoolean("asked_location", false)
        set(value) = sp.edit().putBoolean("asked_location", value).apply()

    /** Higher counts mean the app appears earlier in search suggestions. */
    fun launchCounts(): Map<String, Int> {
        val stored = sp.getStringSet("launch_counts", emptySet()).orEmpty()
        val counts = LinkedHashMap<String, Int>()
        for (entry in stored) {
            val parts = entry.split("|", limit = 2)
            if (parts.size != 2) continue
            val count = parts[0].toIntOrNull() ?: continue
            counts[parts[1]] = count
        }
        return counts
    }

    fun recordLaunch(packageName: String) {
        val counts = launchCounts().toMutableMap()
        counts[packageName] = ((counts[packageName] ?: 0) + 1).coerceAtMost(9999)
        val compact = counts.entries
            .sortedByDescending { it.value }
            .take(40)
            .map { "${it.value}|${it.key}" }
            .toSet()
        sp.edit().putStringSet("launch_counts", compact).apply()
    }

    private inline fun <reified T : Enum<T>> enumValue(raw: String?, fallback: T): T =
        runCatching { enumValueOf<T>(raw ?: "") }.getOrDefault(fallback)
}
