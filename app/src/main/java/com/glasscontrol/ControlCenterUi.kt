// SPDX-License-Identifier: GPL-3.0-or-later
// Glass Control - centro de control libre para Android
package com.glasscontrol

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ScreenLockRotation
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Blue = Color(0xFF0A84FF)
private val Orange = Color(0xFFFF9F0A)
private val Green = Color(0xFF30D158)
private val Purple = Color(0xFF5E5CE6)

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun ControlCenter(
    visibleState: MutableTransitionState<Boolean>,
    controls: SystemControls,
    blurBehind: Boolean,
    onDismiss: () -> Unit,
    onScreenshot: () -> Unit,
    onShortcut: (Intent) -> Unit,
) {
    val dismiss by rememberUpdatedState(onDismiss)

    AnimatedVisibility(
        visibleState = visibleState,
        enter = fadeIn(tween(180)),
        exit = fadeOut(tween(200)),
    ) {
        // Fondo: oscurece lo de atrás. Tocar o deslizar hacia arriba cierra.
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (blurBehind) 0.25f else 0.6f))
                .pointerInput(Unit) { detectTapGestures { dismiss() } }
                .pointerInput(Unit) {
                    var total = 0f
                    detectVerticalDragGestures(
                        onDragStart = { total = 0f },
                        onDragEnd = { if (total < -60f) dismiss() },
                    ) { _, amount -> total += amount }
                }
                .statusBarsPadding()
                .padding(top = 48.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            Box(
                Modifier.animateEnterExit(
                    enter = scaleIn(spring(dampingRatio = 0.75f, stiffness = 400f), 0.85f, TransformOrigin(1f, 0f)),
                    exit = scaleOut(tween(200), 0.9f, TransformOrigin(1f, 0f)),
                )
            ) {
                ControlGrid(controls, onScreenshot, onShortcut)
            }
        }
    }
}

@Composable
private fun ControlGrid(
    c: SystemControls,
    onScreenshot: () -> Unit,
    onShortcut: (Intent) -> Unit,
) {
    BoxWithConstraints(
        Modifier
            .widthIn(max = 400.dp)
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .pointerInput(Unit) { detectTapGestures { } } // tocar dentro no cierra
    ) {
        val gap = 14.dp
        val u = (maxWidth - gap * 3) / 4   // tamaño de un módulo
        val big = u * 2 + gap

        Column(verticalArrangement = Arrangement.spacedBy(gap)) {
            // Fila 1: conectividad + música
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                GlassPanel(Modifier.size(big), RoundedCornerShape(u * 0.42f)) {
                    Column(
                        Modifier.fillMaxSize().padding(u * 0.14f),
                        verticalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            RoundToggle(Icons.Rounded.AirplanemodeActive, c.airplane, Orange, u * 0.62f) { c.openAirplane() }
                            RoundToggle(Icons.Rounded.SignalCellularAlt, false, Green, u * 0.62f) { c.openMobileData() }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            RoundToggle(Icons.Rounded.Wifi, c.wifi, Blue, u * 0.62f) { c.toggleWifi() }
                            RoundToggle(Icons.Rounded.Bluetooth, c.bluetooth, Blue, u * 0.62f) { c.openBluetooth() }
                        }
                    }
                }
                GlassPanel(Modifier.size(big), RoundedCornerShape(u * 0.42f)) {
                    Column(
                        Modifier.fillMaxSize().padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Reproduciendo", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
                        Text(
                            if (c.musicActive) "Música en curso" else "Sin reproducción",
                            color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            PlainButton(Icons.Rounded.SkipPrevious) { c.previous() }
                            PlainButton(if (c.musicActive) Icons.Rounded.Pause else Icons.Rounded.PlayArrow) { c.playPause() }
                            PlainButton(Icons.Rounded.SkipNext) { c.next() }
                        }
                    }
                }
            }

            // Fila 2: interruptores + brillo/volumen
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                        SquareToggle(Icons.Rounded.ScreenLockRotation, c.rotationLocked, Color.White, u) { c.toggleRotationLock() }
                        SquareToggle(Icons.Rounded.Screenshot, false, Color.White, u) { onScreenshot() }
                    }
                    WideToggle("No molestar", Icons.Rounded.Bedtime, c.dnd, Purple, big, u) { c.toggleDnd() }
                }
                GlassSlider(c.brightness, Icons.Rounded.LightMode, Modifier.width(u).height(big)) {
                    if (c.canWriteSettings()) c.changeBrightness(it) else c.onBrightnessDenied()
                }
                GlassSlider(c.volume, Icons.AutoMirrored.Rounded.VolumeUp, Modifier.width(u).height(big)) {
                    c.changeVolume(it)
                }
            }

            // Fila 3: atajos
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                SquareToggle(Icons.Rounded.FlashlightOn, c.torch, Color.White, u) { c.toggleTorch() }
                SquareToggle(Icons.Rounded.Alarm, false, Color.White, u) { onShortcut(Shortcuts.alarms()) }
                SquareToggle(Icons.Rounded.Calculate, false, Color.White, u) { onShortcut(Shortcuts.calculator()) }
                SquareToggle(Icons.Rounded.PhotoCamera, false, Color.White, u) { onShortcut(Shortcuts.camera()) }
            }
        }
    }
}

/** Superficie de "vidrio": translúcida, con brillo arriba y borde luminoso. */
@Composable
private fun GlassPanel(
    modifier: Modifier,
    shape: Shape,
    tint: Color? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier
            .clip(shape)
            .background(
                if (tint != null) Brush.verticalGradient(listOf(tint, tint))
                else Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.26f), Color.White.copy(alpha = 0.10f))
                )
            )
            .border(
                0.8.dp,
                Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.65f),
                        Color.White.copy(alpha = 0.08f),
                        Color.White.copy(alpha = 0.35f)
                    )
                ),
                shape
            )
    ) { content() }
}

@Composable
private fun Modifier.pressable(onClick: () -> Unit): Modifier {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.9f else 1f, spring(dampingRatio = 0.5f), label = "press")
    return this
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .clickable(interactionSource = interaction, indication = null, onClick = onClick)
}

@Composable
private fun RoundToggle(icon: ImageVector, on: Boolean, color: Color, size: Dp, onClick: () -> Unit) {
    Box(
        Modifier
            .size(size)
            .pressable(onClick)
            .clip(CircleShape)
            .background(if (on) color else Color.White.copy(alpha = 0.18f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(size * 0.5f))
    }
}

@Composable
private fun SquareToggle(icon: ImageVector, on: Boolean, activeColor: Color, u: Dp, onClick: () -> Unit) {
    GlassPanel(
        Modifier.size(u).pressable(onClick),
        RoundedCornerShape(u * 0.3f),
        tint = if (on) activeColor else null
    ) {
        Icon(
            icon, null,
            tint = if (on && activeColor == Color.White) Color(0xFF1C1C1E) else Color.White,
            modifier = Modifier.align(Alignment.Center).size(u * 0.42f)
        )
    }
}

@Composable
private fun WideToggle(label: String, icon: ImageVector, on: Boolean, color: Color, width: Dp, u: Dp, onClick: () -> Unit) {
    GlassPanel(Modifier.width(width).height(u).pressable(onClick), RoundedCornerShape(u * 0.3f)) {
        Row(
            Modifier.fillMaxSize().padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(u * 0.6f)
                    .clip(CircleShape)
                    .background(if (on) Color.White else Color.White.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = if (on) color else Color.White, modifier = Modifier.size(u * 0.32f))
            }
            Text(
                label, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 8.dp)
            )
        }
    }
}

@Composable
private fun PlainButton(icon: ImageVector, onClick: () -> Unit) {
    Box(Modifier.size(40.dp).pressable(onClick), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(30.dp))
    }
}

/** Deslizador vertical estilo iOS: se rellena de blanco desde abajo. */
@Composable
private fun GlassSlider(value: Float, icon: ImageVector, modifier: Modifier, onChange: (Float) -> Unit) {
    val current by rememberUpdatedState(value)
    val change by rememberUpdatedState(onChange)
    val shape = RoundedCornerShape(26.dp)

    GlassPanel(
        modifier.pointerInput(Unit) {
            detectVerticalDragGestures { pointer, dragAmount ->
                pointer.consume()
                change((current - dragAmount / size.height).coerceIn(0f, 1f))
            }
        },
        shape
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .fillMaxHeight(value.coerceIn(0f, 1f))
                .align(Alignment.BottomCenter)
                .background(Color.White)
        )
        Icon(
            icon, null,
            tint = if (value > 0.12f) Color(0xFF8E8E93) else Color.White,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 14.dp).size(26.dp)
        )
    }
}
