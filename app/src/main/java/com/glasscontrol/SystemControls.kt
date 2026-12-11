// SPDX-License-Identifier: GPL-3.0-or-later
// Glass Control - centro de control libre para Android
package com.glasscontrol

import android.app.NotificationManager
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.view.KeyEvent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Lee y cambia ajustes del sistema. Todo ocurre en el teléfono:
 * no hay red, analíticas ni anuncios.
 */
class SystemControls(
    private val ctx: Context,
    private val launch: (Intent) -> Unit,
) {
    var wifi by mutableStateOf(false)
    var bluetooth by mutableStateOf(false)
    var airplane by mutableStateOf(false)
    var rotationLocked by mutableStateOf(false)
    var dnd by mutableStateOf(false)
    var torch by mutableStateOf(false)
    var musicActive by mutableStateOf(false)
    var brightness by mutableFloatStateOf(0.5f)
    var volume by mutableFloatStateOf(0.5f)
    var ringerMode by mutableIntStateOf(AudioManager.RINGER_MODE_NORMAL)

    private val cameraManager = ctx.getSystemService(CameraManager::class.java)
    private val audio = ctx.getSystemService(AudioManager::class.java)
    private val notifications = ctx.getSystemService(NotificationManager::class.java)
    private val wifiManager = ctx.applicationContext.getSystemService(WifiManager::class.java)

    private val torchId: String? = runCatching {
        cameraManager.cameraIdList.firstOrNull {
            cameraManager.getCameraCharacteristics(it)
                .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        }
    }.getOrNull()

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (cameraId == torchId) torch = enabled
        }
    }

    fun start() {
        runCatching { cameraManager.registerTorchCallback(torchCallback, Handler(Looper.getMainLooper())) }
    }

    fun stop() {
        runCatching { cameraManager.unregisterTorchCallback(torchCallback) }
    }

    fun refresh() {
        val cr = ctx.contentResolver
        wifi = runCatching { wifiManager.isWifiEnabled }.getOrDefault(false)
        bluetooth = runCatching {
            ctx.getSystemService(BluetoothManager::class.java)?.adapter?.isEnabled == true
        }.getOrDefault(false)
        airplane = Settings.Global.getInt(cr, Settings.Global.AIRPLANE_MODE_ON, 0) == 1
        rotationLocked = Settings.System.getInt(cr, Settings.System.ACCELEROMETER_ROTATION, 1) == 0
        dnd = notifications.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
        musicActive = audio.isMusicActive
        brightness = Settings.System.getInt(cr, Settings.System.SCREEN_BRIGHTNESS, 128) / 255f
        val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        volume = audio.getStreamVolume(AudioManager.STREAM_MUSIC) / max.toFloat()
        ringerMode = audio.ringerMode
    }

    fun canWriteSettings() = Settings.System.canWrite(ctx)

    private fun askWriteSettings() = launch(
        Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:${ctx.packageName}"))
    )

    // ---- Conectividad ----
    @Suppress("DEPRECATION")
    fun toggleWifi() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            // Android 10+ ya no deja a las apps activar el Wi-Fi directamente.
            launch(Intent(Settings.Panel.ACTION_WIFI))
        } else {
            wifiManager.setWifiEnabled(!wifi)
            wifi = !wifi
        }
    }

    fun openBluetooth() = launch(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
    fun openAirplane() = launch(Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS))
    fun openMobileData() = launch(
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
        else Intent(Settings.ACTION_WIRELESS_SETTINGS)
    )

    // ---- Interruptores ----
    fun toggleTorch() {
        val id = torchId ?: return
        runCatching { cameraManager.setTorchMode(id, !torch) }
    }

    fun toggleRotationLock() {
        if (!canWriteSettings()) return askWriteSettings()
        val newLocked = !rotationLocked
        Settings.System.putInt(
            ctx.contentResolver, Settings.System.ACCELEROMETER_ROTATION, if (newLocked) 0 else 1
        )
        rotationLocked = newLocked
    }

    fun toggleDnd() {
        if (!notifications.isNotificationPolicyAccessGranted) {
            return launch(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
        }
        val newDnd = !dnd
        notifications.setInterruptionFilter(
            if (newDnd) NotificationManager.INTERRUPTION_FILTER_PRIORITY
            else NotificationManager.INTERRUPTION_FILTER_ALL
        )
        dnd = newDnd
    }

    // ---- Deslizadores ----
    fun changeBrightness(value: Float) {
        brightness = value
        if (!canWriteSettings()) return
        val cr = ctx.contentResolver
        Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL)
        Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS, (value * 255).toInt().coerceIn(1, 255))
    }

    fun onBrightnessDenied() {
        if (!canWriteSettings()) askWriteSettings()
    }

    fun changeVolume(value: Float) {
        volume = value
        val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        runCatching { audio.setStreamVolume(AudioManager.STREAM_MUSIC, (value * max).toInt(), 0) }
    }

    // ---- Modo de sonido: silencio / vibrar / sonar ----
    fun applyRinger(mode: Int) {
        try {
            audio.ringerMode = mode
            ringerMode = audio.ringerMode
        } catch (e: SecurityException) {
            // Android pide el permiso de "No molestar" para poner el teléfono en silencio.
            launch(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
        }
    }

    // ---- Música (funciona con cualquier reproductor) ----
    private fun mediaKey(code: Int) {
        val now = SystemClock.uptimeMillis()
        audio.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, code, 0))
        audio.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, code, 0))
    }

    fun playPause() {
        mediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
        Handler(Looper.getMainLooper()).postDelayed({ musicActive = audio.isMusicActive }, 400)
    }

    fun next() = mediaKey(KeyEvent.KEYCODE_MEDIA_NEXT)
    fun previous() = mediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
}
