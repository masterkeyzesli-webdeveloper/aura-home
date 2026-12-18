package com.esli.aurahome.system

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

/** Brightness and rotation need the "Modify system settings" special access. */
object DeviceControls {

    fun canWriteSettings(context: Context): Boolean =
        runCatching { Settings.System.canWrite(context) }.getOrDefault(false)

    fun currentBrightness(context: Context): Int = runCatching {
        Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 128)
    }.getOrDefault(128).coerceIn(0, 255)

    fun setBrightness(context: Context, value: Int): Boolean {
        if (!canWriteSettings(context)) return false
        return runCatching {
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
            )
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS,
                value.coerceIn(1, 255)
            )
        }.getOrDefault(false)
    }

    fun isAutoRotate(context: Context): Boolean = runCatching {
        Settings.System.getInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION, 0) == 1
    }.getOrDefault(false)

    fun setAutoRotate(context: Context, enabled: Boolean): Boolean {
        if (!canWriteSettings(context)) return false
        return runCatching {
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.ACCELEROMETER_ROTATION,
                if (enabled) 1 else 0
            )
        }.getOrDefault(false)
    }

    fun isWifiOn(context: Context): Boolean = runCatching {
        val manager = context.getSystemService(ConnectivityManager::class.java) ?: return false
        val network = manager.activeNetwork ?: return false
        val capabilities = manager.getNetworkCapabilities(network) ?: return false
        capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
    }.getOrDefault(false)
}

/**
 * Flashlight control through the system torch API. This needs no CAMERA permission.
 * The callback keeps the tile in sync with the real torch state.
 */
@Stable
class TorchState internal constructor(
    private val cameraManager: CameraManager?,
    private val cameraId: String?
) {
    var isOn by mutableStateOf(false)
        private set

    var isAvailable by mutableStateOf(cameraId != null)
        private set

    fun toggle(): Boolean {
        val manager = cameraManager
        val id = cameraId
        if (manager == null || id == null) {
            isAvailable = false
            return false
        }
        return try {
            manager.setTorchMode(id, !isOn)
            true
        } catch (_: Exception) {
            false
        }
    }

    internal fun onModeChanged(changedCameraId: String, enabled: Boolean) {
        if (changedCameraId == cameraId) {
            isOn = enabled
            isAvailable = true
        }
    }

    internal fun onModeUnavailable(changedCameraId: String) {
        if (changedCameraId == cameraId) {
            isOn = false
            isAvailable = false
        }
    }
}

@Composable
fun rememberTorchState(context: Context): TorchState {
    val appContext = context.applicationContext
    val cameraManager = remember { appContext.getSystemService(CameraManager::class.java) }
    val flashCameraId = remember(cameraManager) { findFlashCamera(cameraManager) }
    val state = remember(cameraManager, flashCameraId) { TorchState(cameraManager, flashCameraId) }

    DisposableEffect(cameraManager, flashCameraId) {
        val callback = if (cameraManager != null && flashCameraId != null) {
            object : CameraManager.TorchCallback() {
                override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
                    state.onModeChanged(cameraId, enabled)
                }

                override fun onTorchModeUnavailable(cameraId: String) {
                    state.onModeUnavailable(cameraId)
                }
            }
        } else {
            null
        }

        if (cameraManager != null && callback != null) {
            runCatching {
                cameraManager.registerTorchCallback(callback, Handler(Looper.getMainLooper()))
            }
        }

        onDispose {
            if (cameraManager != null && callback != null) {
                runCatching { cameraManager.unregisterTorchCallback(callback) }
            }
        }
    }

    return state
}

private fun findFlashCamera(cameraManager: CameraManager?): String? {
    if (cameraManager == null) return null
    return runCatching {
        val candidates = cameraManager.cameraIdList.filter { id ->
            cameraManager.getCameraCharacteristics(id)
                .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        }
        candidates.firstOrNull { id ->
            cameraManager.getCameraCharacteristics(id)
                .get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
        } ?: candidates.firstOrNull()
    }.getOrNull()
}
