package com.esli.aurahome.system

import android.app.Activity
import android.app.ActivityOptions
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.Settings
import android.widget.Toast
import androidx.compose.ui.geometry.Rect
import com.esli.aurahome.data.DockApp
import com.esli.aurahome.data.LauncherApp
import com.esli.aurahome.data.DockSlot

/** Real Android intents used by the launcher. Nothing here needs root. */
object LauncherActions {

    fun launchApp(activity: Activity, app: LauncherApp, bounds: Rect?) {
        val intent = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .setComponent(ComponentName(app.packageName, app.activityName))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)

        val options = bounds?.let {
            runCatching {
                ActivityOptions.makeScaleUpAnimation(
                    activity.window.decorView,
                    it.left.toInt(),
                    it.top.toInt(),
                    it.width.toInt().coerceAtLeast(1),
                    it.height.toInt().coerceAtLeast(1)
                ).toBundle()
            }.getOrNull()
        }

        try {
            if (options != null) activity.startActivity(intent, options) else activity.startActivity(intent)
        } catch (_: Exception) {
            try {
                activity.startActivity(intent)
            } catch (_: Exception) {
                toast(activity, "Could not open ${app.label}")
            }
        }
    }

    /**
     * Dock taps use the phone's current default apps:
     * dialer for Phone, default SMS app for Messages, default browser for Browser, camera for Camera.
     */
    fun launchDock(activity: Activity, slot: DockSlot, customApp: DockApp? = null) {
        if (customApp != null && customApp.packageName != null && customApp.activityName != null) {
            val intent = Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LAUNCHER)
                .setComponent(ComponentName(customApp.packageName, customApp.activityName))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            try {
                activity.startActivity(intent)
            } catch (_: Exception) {
                toast(activity, "Could not open ${slot.title} app")
            }
            return
        }
        val primary = when (slot) {
            DockSlot.PHONE -> Intent(Intent.ACTION_DIAL, Uri.parse("tel:"))
            DockSlot.MESSAGES -> Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_MESSAGING)
            DockSlot.BROWSER -> Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com"))
            DockSlot.CAMERA -> Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
        }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        try {
            activity.startActivity(primary)
        } catch (_: Exception) {
            if (slot == DockSlot.MESSAGES) {
                try {
                    activity.startActivity(
                        Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                } catch (_: Exception) {
                    toast(activity, "No messaging app found")
                }
            } else {
                toast(activity, "No ${slot.title.lowercase()} app found")
            }
        }
    }

    fun isDefaultHome(context: Context): Boolean {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolved = runCatching {
            context.packageManager.resolveActivity(intent, android.content.pm.PackageManager.MATCH_DEFAULT_ONLY)
        }.getOrNull()
        return resolved?.activityInfo?.packageName == context.packageName
    }

    fun openHomeSettings(context: Context): Boolean {
        val candidates = listOf(
            Intent(Settings.ACTION_HOME_SETTINGS),
            Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS)
        )
        for (intent in candidates) {
            if (startSettings(context, intent)) return true
        }
        return false
    }

    fun openNotificationAccess(context: Context) {
        startSettings(context, Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
    }

    fun openWriteSettings(context: Context) {
        startSettings(
            context,
            Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:${context.packageName}"))
        )
    }

    fun openAppSettings(context: Context) {
        startSettings(
            context,
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
        )
    }

    fun openSystemSettings(context: Context) {
        startSettings(context, Intent(Settings.ACTION_SETTINGS))
    }

    fun openWifiPanel(context: Context) {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            Intent(Settings.Panel.ACTION_WIFI)
        } else {
            Intent(Settings.ACTION_WIFI_SETTINGS)
        }
        if (!startSettings(context, intent)) startSettings(context, Intent(Settings.ACTION_WIFI_SETTINGS))
    }

    fun openBluetoothPanel(context: Context) {
        // Android has no public Bluetooth panel intent, so this opens the real Bluetooth settings page.
        startSettings(context, Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
    }

    private fun startSettings(context: Context, intent: Intent): Boolean {
        return try {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun toast(context: Context, message: String) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }
}
