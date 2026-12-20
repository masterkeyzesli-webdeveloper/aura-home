package com.esli.aurahome.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.provider.MediaStore
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Reads installed launcher apps and their icons. Runs off the main thread. */
class LauncherRepository(context: Context) {
    private val appContext = context.applicationContext
    private val packageManager = appContext.packageManager
    private val prefs = Prefs(appContext)

    suspend fun loadCatalog(): AppCatalog = withContext(Dispatchers.IO) {
        val apps = loadApps()
        val dock = resolveDock()
        AppCatalog(allApps = apps, dockApps = dock)
    }

    private fun loadApps(): List<LauncherApp> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val activities = try {
            packageManager.queryIntentActivities(intent, 0)
        } catch (_: Exception) {
            emptyList()
        }

        val sorted = activities.mapNotNull { it.activityInfo }.sortedBy { info ->
            val label = runCatching { info.loadLabel(packageManager).toString() }.getOrDefault(info.name)
            "${label.lowercase()}|${info.packageName}|${info.name}"
        }

        val seenPackages = HashSet<String>()
        val result = ArrayList<LauncherApp>()

        for (info in sorted) {
            val packageName = info.packageName ?: continue
            if (packageName == appContext.packageName) continue
            if (!seenPackages.add(packageName)) continue

            val label = runCatching { info.loadLabel(packageManager).toString().trim() }
                .getOrNull()
                ?.takeIf { it.isNotEmpty() }
                ?: packageName

            val icon = runCatching { drawableToImageBitmap(info.loadIcon(packageManager)) }.getOrNull()
            val systemCategory = runCatching { info.applicationInfo?.category ?: 0 }.getOrDefault(0)

            result.add(
                LauncherApp(
                    label = label,
                    packageName = packageName,
                    activityName = info.name,
                    icon = icon,
                    systemCategory = systemCategory
                )
            )
        }

        return result.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })
    }

    private fun drawableToImageBitmap(drawable: Drawable): ImageBitmap? {
        val size = 144
        return runCatching {
            val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            drawable.setBounds(0, 0, size, size)
            drawable.draw(canvas)
            bitmap.asImageBitmap()
        }.getOrNull()
    }

    /**
     * The dock is fixed: Phone, Messages, Browser, Camera.
     * Icons are drawn by Aura; the actual apps come from the phone's defaults.
     */
    private fun resolveDock(): Map<DockSlot, DockApp> {
        val dock = LinkedHashMap<DockSlot, DockApp>()
        dock[DockSlot.PHONE] = resolveOverride(DockSlot.PHONE) ?: resolveSlot(
            DockSlot.PHONE,
            Intent(Intent.ACTION_DIAL, android.net.Uri.parse("tel:"))
        )
        dock[DockSlot.MESSAGES] = resolveOverride(DockSlot.MESSAGES) ?: resolveSlot(
            DockSlot.MESSAGES,
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_MESSAGING),
            Intent(Intent.ACTION_SENDTO, android.net.Uri.parse("smsto:"))
        )
        dock[DockSlot.BROWSER] = resolveOverride(DockSlot.BROWSER) ?: resolveSlot(
            DockSlot.BROWSER,
            Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://www.google.com"))
        )
        dock[DockSlot.CAMERA] = resolveOverride(DockSlot.CAMERA) ?: resolveSlot(
            DockSlot.CAMERA,
            Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
        )
        return dock
    }

    /** Uses the user's chosen dock app if it is still installed; otherwise returns null for the default. */
    private fun resolveOverride(slot: DockSlot): DockApp? {
        val raw = prefs.dockOverride(slot) ?: return null
        val parts = raw.split("/", limit = 2)
        if (parts.size != 2) return null
        val packageName = parts[0]
        val activityName = parts[1]
        if (packageName == appContext.packageName) return null
        val exists = try {
            packageManager.getActivityInfo(ComponentName(packageName, activityName), 0)
            true
        } catch (_: Exception) {
            false
        }
        if (!exists) return null
        return DockApp(slot, packageName, activityName, custom = true)
    }

    private fun resolveSlot(slot: DockSlot, vararg intents: Intent): DockApp {
        for (intent in intents) {
            val resolved = try {
                packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
            } catch (_: Exception) {
                null
            } ?: continue
            val info = resolved.activityInfo ?: continue
            val packageName = info.packageName ?: continue
            // "android" is the chooser/resolver, not a real app.
            if (packageName == "android" || packageName == appContext.packageName) continue
            return DockApp(slot, packageName, info.name)
        }
        return DockApp(slot, null, null)
    }
}
