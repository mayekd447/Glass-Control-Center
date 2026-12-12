// SPDX-License-Identifier: GPL-3.0-or-later
// Glass Control - centro de control libre para Android
package com.glasscontrol

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.math.BigDecimal
import java.math.MathContext
import kotlin.math.roundToInt

/** Lógica de una calculadora básica, como la de iPhone. */
class CalcState {
    var display by mutableStateOf("0")
        private set
    private var acc: Double? = null
    private var op: Char? = null
    private var fresh = true

    fun press(key: String) {
        when (key) {
            "C" -> clear()
            "±" -> sign()
            "%" -> percent()
            "+", "−", "×", "÷" -> operator(key[0])
            "=" -> equals()
            else -> digit(key)
        }
    }

    private fun clear() {
        display = "0"; acc = null; op = null; fresh = true
    }

    private fun digit(d: String) {
        if (fresh || display == "Error") {
            display = if (d == ".") "0." else d
            fresh = false
            return
        }
        if (d == "." && display.contains('.')) return
        if (display.replace("-", "").replace(".", "").length >= 9) return
        display = if (display == "0" && d != ".") d else display + d
    }

    private fun sign() {
        if (display == "0" || display == "Error") return
        display = if (display.startsWith("-")) display.drop(1) else "-$display"
    }

    private fun percent() {
        display = format(current() / 100.0)
        fresh = true
    }

    private fun operator(o: Char) {
        val a = acc
        val prev = op
        if (a != null && prev != null && !fresh) {
            val r = calc(a, prev, current())
            acc = r
            display = format(r)
        } else if (a == null || !fresh) {
            acc = current()
        }
        op = o
        fresh = true
    }

    private fun equals() {
        val a = acc ?: return
        val o = op ?: return
        display = format(calc(a, o, current()))
        acc = null
        op = null
        fresh = true
    }

    private fun current(): Double = display.toDoubleOrNull() ?: 0.0

    private fun calc(a: Double, o: Char, b: Double): Double = when (o) {
        '+' -> a + b
        '−' -> a - b
        '×' -> a * b
        '÷' -> if (b == 0.0) Double.NaN else a / b
        else -> b
    }

    private fun format(v: Double): String {
        if (v.isNaN() || v.isInfinite()) return "Error"
        val s = BigDecimal.valueOf(v).round(MathContext(9)).stripTrailingZeros().toPlainString()
        return if (s == "-0") "0" else s
    }
}

private val KEY = 62.dp
private val GAP = 10.dp
private val ROWS = listOf(
    listOf("C", "±", "%", "÷"),
    listOf("7", "8", "9", "×"),
    listOf("4", "5", "6", "−"),
    listOf("1", "2", "3", "+"),
    listOf("0", ".", "="),
)

/** La calculadora recuerda su resultado y su posición mientras el servicio esté activo. */
object CalcMemory {
    val state = CalcState()
    var offset by mutableStateOf(Offset.Zero)
}

/** Mini calculadora de vidrio. Se puede arrastrar a cualquier parte del centro de control. */
@Composable
fun CalculatorOverlay(onClose: () -> Unit) {
    val close by rememberUpdatedState(onClose)
    val calc = CalcMemory.state
    val density = LocalDensity.current
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.3f))
            .pointerInput(Unit) { detectTapGestures { close() } },
        contentAlignment = Alignment.Center
    ) {
        // Límites para que no se salga de la pantalla
        val panelW = KEY * 4 + GAP * 3 + 36.dp
        val panelH = KEY * 5 + GAP * 5 + 100.dp
        val maxX = with(density) { ((maxWidth - panelW) / 2).toPx().coerceAtLeast(0f) }
        val maxY = with(density) { ((maxHeight - panelH) / 2).toPx().coerceAtLeast(0f) }
        val o = CalcMemory.offset

        GlassPanel(
            Modifier
                .offset { IntOffset(o.x.roundToInt(), o.y.roundToInt()) }
                .pointerInput(Unit) { detectTapGestures { } }
                .pointerInput(maxX, maxY) {
                    detectDragGestures { change, drag ->
                        change.consume()
                        val n = CalcMemory.offset + drag
                        CalcMemory.offset = Offset(n.x.coerceIn(-maxX, maxX), n.y.coerceIn(-maxY, maxY))
                    }
                },
            RoundedCornerShape(38.dp * Prefs.roundness)
        ) {
            Column(
                Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(GAP),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Manija para arrastrar
                Box(
                    Modifier
                        .width(44.dp)
                        .height(5.dp)
                        .clip(RoundedCornerShape(percent = 50))
                        .background(Color.White.copy(alpha = 0.5f))
                )
                Text(
                    calc.display,
                    color = Color.White,
                    fontSize = if (calc.display.length > 7) 36.sp else 54.sp,
                    fontWeight = FontWeight.Light,
                    maxLines = 1,
                    textAlign = TextAlign.End,
                    modifier = Modifier.width(KEY * 4 + GAP * 3).padding(end = 8.dp)
                )
                ROWS.forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(GAP)) {
                        row.forEach { key -> CalcKey(key, calc) }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalcKey(key: String, calc: CalcState) {
    val isOperator = key in listOf("÷", "×", "−", "+", "=")
    val isFunction = key in listOf("C", "±", "%")
    val shape = RoundedCornerShape(percent = 50)
    val width = if (key == "0") KEY * 2 + GAP else KEY
    Box(
        Modifier
            .width(width)
            .height(KEY)
            .pressable { calc.press(key) }
            .clip(shape)
            .background(
                when {
                    isOperator -> Prefs.accentColor()
                    isFunction -> Color.White.copy(alpha = 0.55f)
                    else -> Color.White.copy(alpha = 0.16f)
                }
            )
            .border(0.6.dp, Color.White.copy(alpha = 0.3f), shape),
        contentAlignment = if (key == "0") Alignment.CenterStart else Alignment.Center
    ) {
        Text(
            key,
            color = if (isFunction) Color(0xFF1C1C1E) else Color.White,
            fontSize = 26.sp,
            fontWeight = FontWeight.Medium,
            modifier = if (key == "0") Modifier.padding(start = 25.dp) else Modifier
        )
    }
}
