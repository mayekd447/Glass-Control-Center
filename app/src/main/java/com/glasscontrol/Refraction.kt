// SPDX-License-Identifier: GPL-3.0-or-later
// Glass Control - centro de control libre para Android
package com.glasscontrol

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.math.cos
import kotlin.math.sin

/**
 * Refracción real (Android 13+): un shader AGSL deforma lo que hay bajo la gota.
 * - Lupa suave en el centro (el vidrio es más grueso ahí).
 * - Borde que dobla la imagen hacia afuera, como el canto de una lente.
 * - Aberración cromática: rojo y azul se separan un poco.
 * - Luz en el canto, desde arriba a la izquierda.
 * En Android 8-12 no hay shaders, así que solo se ve el cuerpo de vidrio dibujado.
 */
private const val AGSL = """
uniform shader content;
uniform float2 center;
uniform float2 radii;
uniform float2 rot;
uniform float strength;

half4 main(float2 p) {
    float2 d = p - center;
    float2 q = float2(rot.x * d.x + rot.y * d.y, -rot.y * d.x + rot.x * d.y);
    float2 n = q / radii;
    float r = length(n);
    if (r >= 1.0) {
        return content.eval(p);
    }
    float z = sqrt(max(1.0 - r * r, 0.0));
    float ring = smoothstep(0.60, 0.93, r) * (1.0 - smoothstep(0.93, 1.0, r));
    float f = 1.0 - strength * 0.34 * pow(z, 0.9) + strength * 0.20 * ring;
    float ca = 0.035 * strength * r * r;
    half4 cr = content.eval(center + d * (f * (1.0 + ca)));
    half4 cg = content.eval(center + d * f);
    half4 cb = content.eval(center + d * (f * (1.0 - ca)));
    float a = max(cr.a, max(cg.a, cb.a));
    half4 col = half4(cr.r, cg.g, cb.b, a);
    float2 L = normalize(float2(-0.6, -0.8));
    float rim = ring * (0.35 + 0.65 * max(dot(normalize(n + float2(0.0001)), L), 0.0));
    float w = clamp(rim * 0.30 * strength, 0.0, 1.0);
    col = col * (1.0 - w) + half4(w);
    return col;
}
"""

@RequiresApi(33)
private class Refractor {
    private val shader = RuntimeShader(AGSL)

    fun effect(
        cx: Float, cy: Float, rx: Float, ry: Float, angle: Float, strength: Float
    ): androidx.compose.ui.graphics.RenderEffect {
        shader.setFloatUniform("center", cx, cy)
        shader.setFloatUniform("radii", rx, ry)
        shader.setFloatUniform("rot", cos(angle), sin(angle))
        shader.setFloatUniform("strength", strength)
        return RenderEffect.createRuntimeShaderEffect(shader, "content").asComposeRenderEffect()
    }
}

/** Aplica la refracción sobre todo lo que contiene este elemento (debe ocupar toda la pantalla). */
@Composable
fun Modifier.lensRefraction(motion: LensMotion): Modifier {
    if (Build.VERSION.SDK_INT < 33) return this
    val refractor = remember { Refractor() }
    return this.graphicsLayer {
        val appear = motion.appear
        renderEffect = if (appear < 0.02f) {
            null
        } else {
            val f = motion.follow
            val st = motion.stretch
            refractor.effect(
                f.x, f.y,
                motion.radiusPx * st * appear,
                motion.radiusPx / st * appear,
                motion.angle,
                appear.coerceIn(0f, 1f)
            )
        }
    }
}
