// SPDX-License-Identifier: GPL-3.0-or-later
// Glass Control - centro de control libre para Android
package com.glasscontrol

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector2D
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import android.os.Build
import kotlinx.coroutines.flow.collectLatest
import kotlin.math.atan2
import kotlin.math.min
import kotlin.math.roundToInt

/** Estado de la "gota" de vidrio que sigue al dedo al deslizar entre botones. */
class LensState {
    var active by mutableStateOf(false)
    var pos by mutableStateOf(Offset.Zero)
    /** Lo activan las barras deslizables para que la gota no aparezca sobre ellas. */
    var suppress = false
    var enabled = true
}

val LocalLens = compositionLocalOf { LensState() }

/** Observa el dedo sin quitarle los toques a los botones. Solo se activa al deslizar. */
fun Modifier.lensTracker(lens: LensState): Modifier = pointerInput(lens) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        lens.suppress = false
        val start = down.position
        var dragging = false
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            val change = event.changes.firstOrNull { it.id == down.id } ?: break
            if (!change.pressed) break
            if (!dragging && !lens.suppress && lens.enabled &&
                (change.position - start).getDistance() > viewConfiguration.touchSlop
            ) {
                dragging = true
            }
            if (dragging && !lens.suppress) {
                lens.pos = change.position
                lens.active = true
            }
        }
        lens.active = false
    }
}

/** Para barras deslizables: avisa que el gesto empezó sobre ellas. */
fun Modifier.suppressLens(lens: LensState): Modifier = pointerInput(lens) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        lens.suppress = true
    }
}

/**
 * Hace que un botón reaccione cuando la gota pasa por encima:
 * se agranda con rebote y vibra suavemente.
 */
@Composable
fun Modifier.lensHover(): Modifier {
    val lens = LocalLens.current
    var bounds by remember { mutableStateOf(Rect.Zero) }
    val hovered = lens.active && bounds.contains(lens.pos)
    val scale by animateFloatAsState(
        if (hovered) 1.14f else 1f,
        spring(dampingRatio = 0.45f, stiffness = 500f),
        label = "hover"
    )
    val haptic = LocalHapticFeedback.current
    LaunchedEffect(hovered) {
        if (hovered) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }
    return this
        .onGloballyPositioned { bounds = it.boundsInRoot() }
        .graphicsLayer { scaleX = scale; scaleY = scale }
}

val LENS_DIAMETER = 96.dp

/**
 * Movimiento de la gota: sigue al dedo con un retraso elástico.
 * Los valores se leen al dibujar, así que no hace falta recomponer en cada cuadro.
 */
class LensMotion(
    val lens: LensState,
    private val followAnim: Animatable<Offset, AnimationVector2D>,
    private val appearState: State<Float>,
    val radiusPx: Float,
) {
    val follow: Offset get() = followAnim.value
    val appear: Float get() = appearState.value.coerceIn(0f, 1.2f)
    private val delta: Offset get() = lens.pos - follow
    /** Se estira en la dirección del movimiento, como gelatina. */
    val stretch: Float get() = 1f + min(delta.getDistance() / 260f, 0.45f)
    val angle: Float get() = atan2(delta.y, delta.x)
}

@Composable
fun rememberLensMotion(lens: LensState): LensMotion {
    val radiusPx = with(LocalDensity.current) { LENS_DIAMETER.toPx() / 2f }
    val follow = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    LaunchedEffect(lens) {
        var wasActive = false
        snapshotFlow { Pair(lens.active, lens.pos) }.collectLatest { (active, pos) ->
            if (active) {
                // Al empezar, la gota aparece justo bajo el dedo (no vuela desde una esquina).
                if (!wasActive) follow.snapTo(pos)
                else follow.animateTo(pos, spring<Offset>(dampingRatio = 0.62f, stiffness = 520f))
            }
            wasActive = active
        }
    }
    val appear = animateFloatAsState(
        if (lens.active) 1f else 0f,
        spring(dampingRatio = 0.5f, stiffness = 380f),
        label = "appear"
    )
    return remember(lens, radiusPx) { LensMotion(lens, follow, appear, radiusPx) }
}

/** El cuerpo visible de la gota: brillos, prisma y borde. La refracción real va en Refraction.kt. */
@Composable
fun LiquidLens(motion: LensMotion) {
    val appear = motion.appear
    if (appear < 0.01f) return
    val radiusPx = motion.radiusPx
    val stretch = motion.stretch
    val angleDeg = Math.toDegrees(motion.angle.toDouble()).toFloat()
    val follow = motion.follow
    // Con refracción real el relleno es más tenue, para no tapar lo que se deforma.
    val body = if (Build.VERSION.SDK_INT >= 33) 0.4f else 1f

    Box(
        Modifier
            .offset {
                IntOffset(
                    (follow.x - radiusPx).roundToInt(),
                    (follow.y - radiusPx).roundToInt()
                )
            }
            .size(LENS_DIAMETER)
            .graphicsLayer {
                rotationZ = angleDeg
                scaleX = stretch * appear
                scaleY = (1f / stretch) * appear
                alpha = appear.coerceIn(0f, 1f)
            }
            .drawBehind {
                val r = size.minDimension / 2f
                val c = Offset(size.width / 2f, size.height / 2f)
                // Cuerpo de vidrio
                drawCircle(
                    Brush.radialGradient(
                        listOf(
                            Color.White.copy(alpha = 0.10f * body),
                            Color.White.copy(alpha = 0.18f * body),
                            Color.White.copy(alpha = 0.42f * body)
                        ),
                        center = c,
                        radius = r
                    ),
                    radius = r,
                    center = c
                )
                // Bordes con reflejo de colores (como un prisma)
                drawCircle(
                    Color(0xFF64D2FF).copy(alpha = 0.45f),
                    radius = r - 2f,
                    center = c + Offset(-2.5f, -1.5f),
                    style = Stroke(width = 3f)
                )
                drawCircle(
                    Color(0xFFFF6FD8).copy(alpha = 0.40f),
                    radius = r - 2f,
                    center = c + Offset(2.5f, 1.5f),
                    style = Stroke(width = 3f)
                )
                drawCircle(
                    Brush.linearGradient(
                        listOf(Color.White.copy(alpha = 0.95f), Color.White.copy(alpha = 0.15f)),
                        start = Offset.Zero,
                        end = Offset(size.width, size.height)
                    ),
                    radius = r - 1f,
                    center = c,
                    style = Stroke(width = 2.5f)
                )
                // Brillo de luz arriba a la izquierda
                drawArc(
                    Color.White.copy(alpha = 0.75f),
                    startAngle = 200f,
                    sweepAngle = 70f,
                    useCenter = false,
                    topLeft = Offset(r * 0.28f, r * 0.28f),
                    size = Size(r * 1.44f, r * 1.44f),
                    style = Stroke(width = 5f)
                )
            }
    )
}
