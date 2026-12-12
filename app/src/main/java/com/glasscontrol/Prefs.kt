// SPDX-License-Identifier: GPL-3.0-or-later
// Glass Control - centro de control libre para Android
package com.glasscontrol

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

/** Ajustes de personalización, guardados solo en el teléfono. */
object Prefs {
    val ACCENTS = listOf(
        Color(0xFF0A84FF), // azul
        Color(0xFF30D158), // verde
        Color(0xFFFF9F0A), // naranja
        Color(0xFFBF5AF2), // morado
        Color(0xFFFF375F), // rosa
        Color(0xFF64D2FF), // celeste
        Color(0xFFFFD60A), // amarillo
    )

    /** 0 = vidrio claro, 1 = vidrio oscuro, 2 = vidrio del color de acento */
    const val GLASS_LIGHT = 0
    const val GLASS_DARK = 1
    const val GLASS_TINTED = 2

    private var sp: SharedPreferences? = null

    var triggerRight by mutableStateOf(true)
    var triggerWidth by mutableFloatStateOf(0.33f)
    var triggerBelow by mutableStateOf(false)
    var accent by mutableIntStateOf(0)
    var glassStyle by mutableIntStateOf(GLASS_LIGHT)
    var glassAlpha by mutableFloatStateOf(0.18f)
    var borderAlpha by mutableFloatStateOf(0.65f)
    var roundness by mutableFloatStateOf(1f)
    var blurRadius by mutableIntStateOf(28)
    var dimAlpha by mutableFloatStateOf(0.25f)
    var tiles by mutableStateOf(TileType.DEFAULT)

    fun accentColor(): Color = ACCENTS[accent.coerceIn(0, ACCENTS.lastIndex)]

    fun glassBase(): Color = when (glassStyle) {
        GLASS_DARK -> Color(0xFF1C1C1E)
        GLASS_TINTED -> accentColor()
        else -> Color.White
    }

    fun init(ctx: Context) {
        if (sp != null) return
        val p = ctx.applicationContext.getSharedPreferences("glass_control", Context.MODE_PRIVATE)
        sp = p
        triggerRight = p.getBoolean("triggerRight", true)
        triggerWidth = p.getFloat("triggerWidth", 0.33f)
        triggerBelow = p.getBoolean("triggerBelow", false)
        accent = p.getInt("accent", 0)
        glassStyle = p.getInt("glassStyle", GLASS_LIGHT)
        glassAlpha = p.getFloat("glassAlpha", 0.18f)
        borderAlpha = p.getFloat("borderAlpha", 0.65f)
        roundness = p.getFloat("roundness", 1f)
        blurRadius = p.getInt("blurRadius", 28)
        dimAlpha = p.getFloat("dimAlpha", 0.25f)
        tiles = p.getString("tiles", null)?.let { TileType.parse(it) } ?: TileType.DEFAULT
    }

    /** Cambia uno o más ajustes y los guarda. */
    fun update(block: Prefs.() -> Unit) {
        block()
        save()
    }

    fun resetLook() = update {
        accent = 0
        glassStyle = GLASS_LIGHT
        glassAlpha = 0.18f
        borderAlpha = 0.65f
        roundness = 1f
        blurRadius = 28
        dimAlpha = 0.25f
    }

    private fun save() {
        val p = sp ?: return
        p.edit()
            .putBoolean("triggerRight", triggerRight)
            .putFloat("triggerWidth", triggerWidth)
            .putBoolean("triggerBelow", triggerBelow)
            .putInt("accent", accent)
            .putInt("glassStyle", glassStyle)
            .putFloat("glassAlpha", glassAlpha)
            .putFloat("borderAlpha", borderAlpha)
            .putFloat("roundness", roundness)
            .putInt("blurRadius", blurRadius)
            .putFloat("dimAlpha", dimAlpha)
            .putString("tiles", tiles.joinToString(",") { it.name })
            .apply()
    }
}
