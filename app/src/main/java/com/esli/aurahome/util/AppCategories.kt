package com.esli.aurahome.util

import android.content.pm.ApplicationInfo
import com.esli.aurahome.data.AppCategory
import com.esli.aurahome.data.LauncherApp

/** Groups installed apps into App Library sections using system categories and common app names. */
object AppCategories {

    private val socialHints = listOf(
        "instagram", "facebook", "tiktok", "snapchat", "twitter", "reddit", "linkedin",
        "pinterest", "threads", "bereal", "social"
    )
    private val communicationHints = listOf(
        "whatsapp", "telegram", "messenger", "signal", "viber", "discord", "slack", "zoom",
        "teams", "skype", "messages", "messag", "phone", "dialer", "contacts", "gmail", "mail",
        "outlook", "sms", "chat"
    )
    private val mediaHints = listOf(
        "youtube", "netflix", "spotify", "music", "photos", "gallery", "camera", "video",
        "podcast", "sound", "player", "twitch", "disney", "hbo", "prime video"
    )
    private val gameHints = listOf(
        "game", "roblox", "minecraft", "candy crush", "among us", "clash", "pubg",
        "free fire", "subway surf", "brawl", "pokemon"
    )
    private val productivityHints = listOf(
        "calendar", "notes", "drive", "docs", "sheets", "slides", "office", "notion", "keep",
        "files", "my files", "file manager", "reminder", "recorder", "translate", "scan"
    )
    private val utilityHints = listOf(
        "settings", "clock", "calculator", "weather", "compass", "flashlight", "magnifier",
        "battery", "device care", "smart things", "smartthings", "wallet", "store", "tips",
        "help", "update", "security", "antimalware", "measure", "wellbeing", "penup"
    )

    private fun matches(text: String, hints: List<String>): Boolean = hints.any { text.contains(it) }

    fun categoryFor(app: LauncherApp): AppCategory {
        val pkg = app.packageName.lowercase()
        val name = app.label.lowercase()
        val text = "$name $pkg"

        if (app.systemCategory == ApplicationInfo.CATEGORY_GAME || matches(text, gameHints)) {
            return AppCategory.GAMES
        }
        if (app.systemCategory == ApplicationInfo.CATEGORY_SOCIAL || matches(text, socialHints)) {
            return AppCategory.SOCIAL
        }
        if (matches(text, communicationHints)) return AppCategory.COMMUNICATION
        if (matches(text, mediaHints) ||
            app.systemCategory == ApplicationInfo.CATEGORY_AUDIO ||
            app.systemCategory == ApplicationInfo.CATEGORY_VIDEO ||
            app.systemCategory == ApplicationInfo.CATEGORY_IMAGE ||
            app.systemCategory == ApplicationInfo.CATEGORY_NEWS
        ) {
            return AppCategory.MEDIA
        }
        if (app.systemCategory == ApplicationInfo.CATEGORY_PRODUCTIVITY || matches(text, productivityHints)) {
            return AppCategory.PRODUCTIVITY
        }
        if (app.systemCategory == ApplicationInfo.CATEGORY_MAPS ||
            app.systemCategory == ApplicationInfo.CATEGORY_ACCESSIBILITY ||
            matches(text, utilityHints)
        ) {
            return AppCategory.UTILITIES
        }
        return AppCategory.OTHER
    }

    /** Ordered, non-empty sections for App Library. */
    fun sections(apps: List<LauncherApp>): List<Pair<AppCategory, List<LauncherApp>>> {
        val grouped = apps.groupBy { categoryFor(it) }
        return AppCategory.entries.mapNotNull { category ->
            grouped[category]?.takeIf { it.isNotEmpty() }?.let { category to it }
        }
    }
}
