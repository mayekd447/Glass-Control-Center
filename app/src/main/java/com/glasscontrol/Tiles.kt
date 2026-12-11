// SPDX-License-Identifier: GPL-3.0-or-later
// Glass Control - centro de control libre para Android
package com.glasscontrol

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Build
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Nfc
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.ScreenLockRotation
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

/** Todos los botones que se pueden poner en el centro de control. */
enum class TileType(val label: String, val icon: ImageVector) {
    TORCH("Linterna", Icons.Rounded.FlashlightOn),
    ROTATION("Bloqueo de rotación", Icons.Rounded.ScreenLockRotation),
    DND("No molestar", Icons.Rounded.Bedtime),
    SCREENSHOT("Captura de pantalla", Icons.Rounded.Screenshot),
    CALCULATOR("Mini calculadora", Icons.Rounded.Calculate),
    CALC_APP("App calculadora", Icons.Rounded.Functions),
    ALARM("Alarmas", Icons.Rounded.Alarm),
    TIMER("Temporizador", Icons.Rounded.Timer),
    CAMERA("Cámara", Icons.Rounded.PhotoCamera),
    LOCK("Bloquear pantalla", Icons.Rounded.Lock),
    POWER("Menú de apagado", Icons.Rounded.PowerSettingsNew),
    RECENTS("Apps recientes", Icons.Rounded.Apps),
    NOTIFICATIONS("Notificaciones", Icons.Rounded.Notifications),
    WIFI("Wi-Fi", Icons.Rounded.Wifi),
    BLUETOOTH("Bluetooth", Icons.Rounded.Bluetooth),
    AIRPLANE("Modo avión", Icons.Rounded.AirplanemodeActive),
    DATA("Datos móviles", Icons.Rounded.SignalCellularAlt),
    HOTSPOT("Punto de acceso", Icons.Rounded.WifiTethering),
    LOCATION("Ubicación", Icons.Rounded.LocationOn),
    NFC("NFC", Icons.Rounded.Nfc),
    DISPLAY("Pantalla y modo oscuro", Icons.Rounded.DarkMode),
    BATTERY("Batería", Icons.Rounded.BatteryChargingFull),
    SETTINGS("Ajustes", Icons.Rounded.Settings);

    companion object {
        val DEFAULT = listOf(TORCH, ROTATION, DND, SCREENSHOT, CALCULATOR, ALARM, CAMERA, LOCK)

        fun parse(s: String): List<TileType> =
            s.split(',').mapNotNull { name -> entries.firstOrNull { it.name == name } }
    }
}

/** Lo que el centro de control le da a cada botón para funcionar. */
class TileHost(
    val controls: SystemControls,
    val launch: (Intent) -> Unit,
    val global: (Int) -> Unit,
    val openCalculator: () -> Unit,
)

fun TileType.isOn(c: SystemControls): Boolean = when (this) {
    TileType.WIFI -> c.wifi
    TileType.BLUETOOTH -> c.bluetooth
    TileType.AIRPLANE -> c.airplane
    TileType.TORCH -> c.torch
    TileType.ROTATION -> c.rotationLocked
    TileType.DND -> c.dnd
    else -> false
}

/** Color del botón cuando está activado. */
fun TileType.activeColor(): Color = when (this) {
    TileType.WIFI, TileType.BLUETOOTH -> Prefs.accentColor()
    TileType.AIRPLANE -> Color(0xFFFF9F0A)
    TileType.DATA -> Color(0xFF30D158)
    TileType.DND -> Color(0xFF5E5CE6)
    else -> Color.White
}

fun TileType.perform(h: TileHost) {
    val c = h.controls
    val sdk = Build.VERSION.SDK_INT
    when (this) {
        TileType.TORCH -> c.toggleTorch()
        TileType.ROTATION -> c.toggleRotationLock()
        TileType.DND -> c.toggleDnd()
        TileType.SCREENSHOT -> if (sdk >= Build.VERSION_CODES.P) h.global(AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT)
        TileType.CALCULATOR -> h.openCalculator()
        TileType.CALC_APP -> h.launch(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALCULATOR))
        TileType.ALARM -> h.launch(Intent(AlarmClock.ACTION_SHOW_ALARMS))
        TileType.TIMER -> h.launch(
            if (sdk >= Build.VERSION_CODES.O) Intent(AlarmClock.ACTION_SHOW_TIMERS) else Intent(AlarmClock.ACTION_SET_TIMER)
        )
        TileType.CAMERA -> h.launch(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))
        TileType.LOCK -> if (sdk >= Build.VERSION_CODES.P) h.global(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN)
        TileType.POWER -> h.global(AccessibilityService.GLOBAL_ACTION_POWER_DIALOG)
        TileType.RECENTS -> h.global(AccessibilityService.GLOBAL_ACTION_RECENTS)
        TileType.NOTIFICATIONS -> h.global(AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS)
        TileType.WIFI -> c.toggleWifi()
        TileType.BLUETOOTH -> c.openBluetooth()
        TileType.AIRPLANE -> c.openAirplane()
        TileType.DATA -> c.openMobileData()
        TileType.HOTSPOT -> h.launch(Intent(Settings.ACTION_WIRELESS_SETTINGS))
        TileType.LOCATION -> h.launch(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
        TileType.NFC -> h.launch(
            if (sdk >= Build.VERSION_CODES.Q) Intent(Settings.Panel.ACTION_NFC) else Intent(Settings.ACTION_NFC_SETTINGS)
        )
        TileType.DISPLAY -> h.launch(Intent(Settings.ACTION_DISPLAY_SETTINGS))
        TileType.BATTERY -> h.launch(Intent(Intent.ACTION_POWER_USAGE_SUMMARY))
        TileType.SETTINGS -> h.launch(Intent(Settings.ACTION_SETTINGS))
    }
}
