// SPDX-License-Identifier: GPL-3.0-or-later
// Glass Control - centro de control libre para Android
package com.glasscontrol

import android.content.Intent
import android.media.AudioManager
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
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Dark = Color(0xFF1C1C1E)

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun ControlCenter(
    visibleState: MutableTransitionState<Boolean>,
    controls: SystemControls,
    blurBehind: Boolean,
    statusTop: Dp,
    launch: (Intent) -> Unit,
    global: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val dismiss by rememberUpdatedState(onDismiss)
    var showCalc by remember { mutableStateOf(false) }
    val lens = remember { LensState() }
    lens.enabled = !showCalc
    val motion = rememberLensMotion(lens)
    val host = TileHost(controls, launch, global) { showCalc = true }
    val origin = TransformOrigin(if (Prefs.triggerRight) 1f else 0f, 0f)
    val dim = if (blurBehind) Prefs.dimAlpha else maxOf(Prefs.dimAlpha, 0.55f)

    CompositionLocalProvider(LocalLens provides lens) {
        AnimatedVisibility(
            visibleState = visibleState,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(200)),
        ) {
            // Fondo: oscurece lo de atrás. Tocar o deslizar hacia arriba cierra.
            BoxWithConstraints(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = dim))
                    .lensTracker(lens)
                    .pointerInput(Unit) { detectTapGestures { if (showCalc) showCalc = false else dismiss() } }
                    .pointerInput(Unit) {
                        var total = 0f
                        detectVerticalDragGestures(
                            onDragStart = { total = 0f },
                            onDragEnd = { if (total < -60f) dismiss() },
                        ) { _, amount -> total += amount }
                    }
            ) {
                // Acostado = teléfono en horizontal
                val landscape = maxWidth > maxHeight
                Box(
                    Modifier
                        .fillMaxSize()
                        .lensRefraction(motion)
                        .padding(top = statusTop + if (landscape) 8.dp else 28.dp, bottom = 12.dp),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(
                        Modifier.animateEnterExit(
                            enter = scaleIn(spring(dampingRatio = 0.75f, stiffness = 400f), 0.85f, origin),
                            exit = scaleOut(tween(200), 0.9f, origin),
                        )
                    ) {
                        if (landscape) LandscapeGrid(controls, host) else PortraitGrid(controls, host)
                    }
                }
                LiquidLens(motion)
                androidx.compose.animation.AnimatedVisibility(
                    visible = showCalc,
                    enter = fadeIn(tween(150)) + scaleIn(initialScale = 0.9f),
                    exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.9f),
                ) {
                    CalculatorOverlay { showCalc = false }
                }
            }
        }
    }
}

/** Diseño con el teléfono vertical: como el de iPhone, con barras verticales. */
@Composable
private fun PortraitGrid(c: SystemControls, host: TileHost) {
    BoxWithConstraints(
        Modifier
            .widthIn(max = 420.dp)
            .fillMaxWidth()
            .padding(horizontal = 22.dp)
    ) {
        val gap = 14.dp
        val u = (maxWidth - gap * 3) / 4   // tamaño de un módulo
        val big = u * 2 + gap
        val r = Prefs.roundness

        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .pointerInput(Unit) { detectTapGestures { } }, // tocar dentro no cierra
            verticalArrangement = Arrangement.spacedBy(gap)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                ConnectivityBlock(c, host, big, u)
                MusicBlock(c, big, u)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                    RingerCompact(c, big, u)
                    DndWide(c, host, big, u)
                }
                GlassVSlider(c.brightness, Icons.Rounded.LightMode, u, big) {
                    if (c.canWriteSettings()) c.changeBrightness(it) else c.onBrightnessDenied()
                }
                GlassVSlider(c.volume, Icons.AutoMirrored.Rounded.VolumeUp, u, big) {
                    c.changeVolume(it)
                }
            }
            TileRows(c, host, u, gap)
        }
    }
}

/** Diseño con el teléfono acostado: barras horizontales y Silencio/Vibrar/Sonar. */
@Composable
private fun LandscapeGrid(c: SystemControls, host: TileHost) {
    val gap = 12.dp
    Row(
        Modifier
            .widthIn(max = 860.dp)
            .fillMaxWidth()
            .padding(horizontal = 28.dp)
            .verticalScroll(rememberScrollState())
            .pointerInput(Unit) { detectTapGestures { } },
        horizontalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        BoxWithConstraints(Modifier.weight(1f)) {
            val u = minOf((maxWidth - gap * 3) / 4, 76.dp)
            val big = u * 2 + gap
            Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    ConnectivityBlock(c, host, big, u)
                    MusicBlock(c, big, u)
                }
                TileRows(c, host, u, gap)
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(gap)) {
            GlassHSlider("Volumen", c.volume, Icons.AutoMirrored.Rounded.VolumeUp, 58.dp) {
                c.changeVolume(it)
            }
            RingerRow(c, 46.dp)
            GlassHSlider("Brillo", c.brightness, Icons.Rounded.LightMode, 58.dp) {
                if (c.canWriteSettings()) c.changeBrightness(it) else c.onBrightnessDenied()
            }
        }
    }
}

@Composable
private fun TileRows(c: SystemControls, host: TileHost, u: Dp, gap: Dp) {
    Prefs.tiles.chunked(4).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
            row.forEach { SquareTile(it, c, host, u) }
        }
    }
}

@Composable
private fun ConnectivityBlock(c: SystemControls, host: TileHost, big: Dp, u: Dp) {
    GlassPanel(Modifier.size(big), RoundedCornerShape(u * 0.42f * Prefs.roundness)) {
        Column(
            Modifier.fillMaxSize().padding(u * 0.14f),
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                RoundTile(TileType.AIRPLANE, c, host, u * 0.62f)
                RoundTile(TileType.DATA, c, host, u * 0.62f)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                RoundTile(TileType.WIFI, c, host, u * 0.62f)
                RoundTile(TileType.BLUETOOTH, c, host, u * 0.62f)
            }
        }
    }
}

private val RINGER_OPTIONS = listOf(
    Triple(AudioManager.RINGER_MODE_SILENT, "Silencio", Icons.Rounded.NotificationsOff),
    Triple(AudioManager.RINGER_MODE_VIBRATE, "Vibrar", Icons.Rounded.Vibration),
    Triple(AudioManager.RINGER_MODE_NORMAL, "Sonar", Icons.Rounded.NotificationsActive),
)

/** Silencio / Vibrar / Sonar en un solo panel (diseño vertical). */
@Composable
private fun RingerCompact(c: SystemControls, width: Dp, u: Dp) {
    GlassPanel(Modifier.width(width).height(u), RoundedCornerShape(u * 0.3f * Prefs.roundness)) {
        Row(
            Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            RINGER_OPTIONS.forEach { (mode, label, icon) ->
                val selected = c.ringerMode == mode
                Box(
                    Modifier
                        .lensHover()
                        .size(u * 0.56f)
                        .pressable { c.applyRinger(mode) }
                        .clip(CircleShape)
                        .background(if (selected) Prefs.accentColor() else Color.White.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, label, tint = Color.White, modifier = Modifier.size(u * 0.3f))
                }
            }
        }
    }
}

@Composable
private fun DndWide(c: SystemControls, host: TileHost, width: Dp, u: Dp) {
    GlassPanel(
        Modifier.width(width).height(u).lensHover().pressable { TileType.DND.perform(host) },
        RoundedCornerShape(u * 0.3f * Prefs.roundness)
    ) {
        Row(
            Modifier.fillMaxSize().padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(u * 0.6f)
                    .clip(CircleShape)
                    .background(if (c.dnd) Color.White else Color.White.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    TileType.DND.icon, null,
                    tint = if (c.dnd) Color(0xFF5E5CE6) else Color.White,
                    modifier = Modifier.size(u * 0.32f)
                )
            }
            Text(
                "No molestar", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                maxLines = 1, modifier = Modifier.padding(start = 8.dp)
            )
        }
    }
}

/** Barra vertical estilo iOS: se rellena de blanco desde abajo. */
@Composable
private fun GlassVSlider(value: Float, icon: ImageVector, width: Dp, height: Dp, onChange: (Float) -> Unit) {
    val current by rememberUpdatedState(value)
    val change by rememberUpdatedState(onChange)
    val lens = LocalLens.current
    val v = value.coerceIn(0f, 1f)
    GlassPanel(
        Modifier
            .width(width)
            .height(height)
            .suppressLens(lens)
            .pointerInput(Unit) {
                detectVerticalDragGestures { pointer, dragAmount ->
                    pointer.consume()
                    change((current - dragAmount / size.height).coerceIn(0f, 1f))
                }
            },
        RoundedCornerShape(26.dp * Prefs.roundness)
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .fillMaxHeight(v)
                .align(Alignment.BottomCenter)
                .background(Color.White)
        )
        Icon(
            icon, null,
            tint = if (v > 0.12f) Color(0xFF8E8E93) else Color.White,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 14.dp).size(26.dp)
        )
    }
}

@Composable
private fun MusicBlock(c: SystemControls, big: Dp, u: Dp) {
    GlassPanel(Modifier.size(big), RoundedCornerShape(u * 0.42f * Prefs.roundness)) {
        Column(
            Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Música", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
            Text(
                if (c.musicActive) "Reproduciendo" else "Sin reproducción",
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

/** Tres botones para el modo de sonido (diseño acostado). */
@Composable
private fun RingerRow(c: SystemControls, height: Dp) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        RINGER_OPTIONS.forEach { (mode, label, icon) ->
            val selected = c.ringerMode == mode
            val shape = RoundedCornerShape(height * 0.5f * Prefs.roundness)
            GlassPanel(
                Modifier.weight(1f).height(height).lensHover().pressable { c.applyRinger(mode) },
                shape,
                tint = if (selected) Prefs.accentColor() else null
            ) {
                Row(
                    Modifier.align(Alignment.Center),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(icon, null, tint = Color.White, modifier = Modifier.size(20.dp))
                    Text(
                        label, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(start = 6.dp), maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Superficie de vidrio: capa translúcida, reflejo de luz arriba,
 * brillo diagonal y borde luminoso. Todo se ajusta desde la app.
 */
@Composable
internal fun GlassPanel(
    modifier: Modifier,
    shape: Shape,
    tint: Color? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val base = Prefs.glassBase()
    val a = Prefs.glassAlpha
    val edge = Prefs.borderAlpha
    val fill = if (tint != null) {
        Brush.verticalGradient(listOf(tint, tint.copy(alpha = 0.85f)))
    } else {
        Brush.verticalGradient(
            listOf(
                base.copy(alpha = (a + 0.10f).coerceAtMost(1f)),
                base.copy(alpha = a),
                base.copy(alpha = (a - 0.05f).coerceAtLeast(0.03f)),
            )
        )
    }
    Box(
        modifier
            .clip(shape)
            .background(fill)
            .drawBehind {
                // Reflejo suave en la parte de arriba
                drawRect(
                    Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.22f * edge), Color.Transparent),
                        startY = 0f,
                        endY = size.height * 0.5f
                    )
                )
                // Brillo de luz en la esquina superior izquierda
                drawCircle(
                    Brush.radialGradient(
                        listOf(Color.White.copy(alpha = 0.16f * edge), Color.Transparent),
                        center = Offset(size.width * 0.15f, 0f),
                        radius = size.maxDimension * 0.7f
                    ),
                    radius = size.maxDimension * 0.7f,
                    center = Offset(size.width * 0.15f, 0f)
                )
            }
            .border(
                1.dp,
                Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = edge),
                        Color.White.copy(alpha = edge * 0.12f),
                        Color.White.copy(alpha = edge * 0.55f)
                    )
                ),
                shape
            ),
        content = content
    )
}

@Composable
internal fun Modifier.pressable(onClick: () -> Unit): Modifier {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.9f else 1f, spring(dampingRatio = 0.5f), label = "press")
    return this
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .clickable(interactionSource = interaction, indication = null, onClick = onClick)
}

@Composable
private fun RoundTile(tile: TileType, c: SystemControls, host: TileHost, size: Dp) {
    val on = tile.isOn(c)
    Box(
        Modifier
            .lensHover()
            .size(size)
            .pressable { tile.perform(host) }
            .clip(CircleShape)
            .background(if (on) tile.activeColor() else Color.White.copy(alpha = 0.18f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(tile.icon, tile.label, tint = Color.White, modifier = Modifier.size(size * 0.5f))
    }
}

@Composable
private fun SquareTile(tile: TileType, c: SystemControls, host: TileHost, u: Dp) {
    val on = tile.isOn(c)
    val color = tile.activeColor()
    GlassPanel(
        Modifier.lensHover().size(u).pressable { tile.perform(host) },
        RoundedCornerShape(u * 0.3f * Prefs.roundness),
        tint = if (on) color else null
    ) {
        Icon(
            tile.icon, tile.label,
            tint = if (on && color == Color.White) Dark else Color.White,
            modifier = Modifier.align(Alignment.Center).size(u * 0.42f)
        )
    }
}

@Composable
private fun PlainButton(icon: ImageVector, onClick: () -> Unit) {
    Box(Modifier.lensHover().size(40.dp).pressable(onClick), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(30.dp))
    }
}

/** Barra horizontal estilo iOS: se rellena de blanco desde la izquierda. */
@Composable
private fun GlassHSlider(
    label: String,
    value: Float,
    icon: ImageVector,
    height: Dp,
    onChange: (Float) -> Unit,
) {
    val current by rememberUpdatedState(value)
    val change by rememberUpdatedState(onChange)
    val v = value.coerceIn(0f, 1f)
    val lens = LocalLens.current

    GlassPanel(
        Modifier
            .fillMaxWidth()
            .height(height)
            .suppressLens(lens)
            .pointerInput(Unit) {
                detectTapGestures { pos -> change((pos.x / size.width).coerceIn(0f, 1f)) }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { pointer, dragAmount ->
                    pointer.consume()
                    change((current + dragAmount / size.width).coerceIn(0f, 1f))
                }
            },
        RoundedCornerShape(height * 0.5f * Prefs.roundness)
    ) {
        Box(
            Modifier
                .fillMaxHeight()
                .fillMaxWidth(v)
                .background(Color.White)
        )
        Row(
            Modifier.fillMaxSize().padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                icon, null,
                tint = if (v > 0.08f) Color(0xFF8E8E93) else Color.White,
                modifier = Modifier.size(24.dp)
            )
            Text(
                label,
                color = if (v > 0.3f) Dark else Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 10.dp).weight(1f)
            )
            Text(
                "${(v * 100).toInt()}%",
                color = if (v > 0.9f) Dark else Color.White.copy(alpha = 0.85f),
                fontSize = 13.sp
            )
        }
    }
}
