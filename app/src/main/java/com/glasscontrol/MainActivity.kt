// SPDX-License-Identifier: GPL-3.0-or-later
// Glass Control - centro de control libre para Android
package com.glasscontrol

import android.app.NotificationManager
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

private val Gray = Color(0xFF6C6C70)
private val Chip = Color(0xFFE5E5EA)

/** Pantalla de configuración y personalización. */
class MainActivity : ComponentActivity() {
    private val resumeTick = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Prefs.init(this)
        enableEdgeToEdge()
        setContent { SetupScreen() }
    }

    override fun onResume() {
        super.onResume()
        resumeTick.intValue++
    }

    private fun open(intent: Intent) {
        runCatching { startActivity(intent) }
    }

    private fun refreshTrigger() {
        ControlCenterService.instance?.refreshTrigger()
    }

    @Composable
    private fun SetupScreen() {
        resumeTick.intValue // vuelve a revisar los permisos al regresar a la app
        val serviceOn = ControlCenterService.instance != null
        val canWrite = Settings.System.canWrite(this)
        val dndAccess = getSystemService(NotificationManager::class.java).isNotificationPolicyAccessGranted

        Column(
            Modifier
                .fillMaxSize()
                .background(Color(0xFFF2F2F7))
                .systemBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Text("Glass Control", fontSize = 32.sp, fontWeight = FontWeight.Bold)
            Text(
                "Centro de control estilo iOS. Código abierto (GPL-3.0), sin internet, sin telemetría y sin anuncios.",
                color = Gray
            )
            Button(
                onClick = { ControlCenterService.instance?.show() },
                enabled = serviceOn,
                modifier = Modifier.fillMaxWidth()
            ) { Text("Probar el centro de control") }

            Section("Permisos") {
                PermissionRow(
                    "Servicio (obligatorio)",
                    "Muestra el panel encima de otras apps. Busca \"Glass Control\" en Accesibilidad.",
                    serviceOn
                ) { open(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
                PermissionRow("Brillo y rotación", "Para cambiar el brillo y bloquear la rotación.", canWrite) {
                    open(Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:$packageName")))
                }
                PermissionRow("No molestar y silencio", "Para activar No molestar y el modo silencio.", dndAccess) {
                    open(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
                }
            }

            Section("Gesto para abrir") {
                Label("Esquina desde donde se abre")
                Segmented(listOf("Izquierda", "Derecha"), if (Prefs.triggerRight) 1 else 0) { i ->
                    Prefs.update { triggerRight = i == 1 }
                    refreshTrigger()
                }
                Label("Altura del gesto")
                Segmented(listOf("En la barra de estado", "Debajo de la barra"), if (Prefs.triggerBelow) 1 else 0) { i ->
                    Prefs.update { triggerBelow = i == 1 }
                    refreshTrigger()
                }
                Text(
                    "Si al abrirlo también se abre el panel de tu teléfono, elige \"Debajo de la barra\".",
                    color = Gray, fontSize = 13.sp
                )
                SliderRow(
                    "Ancho de la zona: ${(Prefs.triggerWidth * 100).roundToInt()}% de la pantalla",
                    Prefs.triggerWidth, 0.15f..0.6f
                ) { v ->
                    Prefs.update { triggerWidth = v }
                    refreshTrigger()
                }
            }

            Section("Colores") {
                Label("Color de acento")
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Prefs.ACCENTS.forEachIndexed { i, color ->
                        val selected = Prefs.accent == i
                        Box(
                            Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(color)
                                .clickable { Prefs.update { accent = i } },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                    }
                }
                Label("Tipo de vidrio")
                Segmented(listOf("Claro", "Oscuro", "De color"), Prefs.glassStyle) { i ->
                    Prefs.update { glassStyle = i }
                }
            }

            Section("Liquid glass") {
                GlassPreview()
                SliderRow("Opacidad del vidrio: ${(Prefs.glassAlpha * 100).roundToInt()}%", Prefs.glassAlpha, 0.04f..0.6f) { v ->
                    Prefs.update { glassAlpha = v }
                }
                SliderRow("Brillo de los bordes: ${(Prefs.borderAlpha * 100).roundToInt()}%", Prefs.borderAlpha, 0f..1f) { v ->
                    Prefs.update { borderAlpha = v }
                }
                SliderRow("Redondez: ${(Prefs.roundness * 100).roundToInt()}%", Prefs.roundness, 0.3f..1.6f) { v ->
                    Prefs.update { roundness = v }
                }
                SliderRow("Desenfoque del fondo: ${Prefs.blurRadius} dp", Prefs.blurRadius.toFloat(), 0f..60f) { v ->
                    Prefs.update { blurRadius = v.roundToInt() }
                }
                SliderRow("Oscurecer el fondo: ${(Prefs.dimAlpha * 100).roundToInt()}%", Prefs.dimAlpha, 0f..0.8f) { v ->
                    Prefs.update { dimAlpha = v }
                }
                Text(
                    "El desenfoque necesita Android 12 o superior y que tu teléfono lo soporte.",
                    color = Gray, fontSize = 13.sp
                )
                TextButton(onClick = { Prefs.resetLook() }) { Text("Restablecer apariencia") }
            }

            Section("Botones del centro de control") { TilesEditor() }

            Text(
                "Glass Control · GPL-3.0 · sin internet",
                color = Gray, fontSize = 12.sp, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    /** Muestra cómo se ve el vidrio con los ajustes actuales. */
    @Composable
    private fun GlassPreview() {
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF36D1DC), Color(0xFF5B86E5), Color(0xFFDA22FF), Color(0xFFFF9F0A))
                    )
                )
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                GlassPanel(Modifier.size(64.dp), RoundedCornerShape(19.dp * Prefs.roundness)) {
                    Icon(TileType.TORCH.icon, null, tint = Color.White, modifier = Modifier.align(Alignment.Center).size(28.dp))
                }
                GlassPanel(Modifier.size(64.dp), RoundedCornerShape(19.dp * Prefs.roundness), tint = Prefs.accentColor()) {
                    Icon(TileType.WIFI.icon, null, tint = Color.White, modifier = Modifier.align(Alignment.Center).size(28.dp))
                }
                GlassPanel(Modifier.size(width = 120.dp, height = 64.dp), RoundedCornerShape(32.dp * Prefs.roundness)) {
                    Text(
                        "Vidrio", color = Color.White, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
            }
        }
    }

    @Composable
    private fun TilesEditor() {
        val current = Prefs.tiles
        Text(
            "Aparecen debajo de las barras, en filas de 4. Ordénalos con las flechas.",
            color = Gray, fontSize = 13.sp
        )
        current.forEachIndexed { i, tile ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(tile.icon, null, tint = Prefs.accentColor(), modifier = Modifier.size(22.dp))
                Text(tile.label, Modifier.weight(1f).padding(start = 12.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                IconButton(onClick = { moveTile(i, -1) }, enabled = i > 0) {
                    Icon(Icons.Rounded.KeyboardArrowUp, "Subir")
                }
                IconButton(onClick = { moveTile(i, 1) }, enabled = i < current.lastIndex) {
                    Icon(Icons.Rounded.KeyboardArrowDown, "Bajar")
                }
                IconButton(onClick = { Prefs.update { this.tiles = this.tiles.filterIndexed { j, _ -> j != i } } }) {
                    Icon(Icons.Rounded.Close, "Quitar")
                }
            }
        }

        val available = TileType.entries.filter { it !in current }
        if (available.isNotEmpty()) {
            Label("Agregar botones")
            available.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    pair.forEach { tile ->
                        Row(
                            Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Chip)
                                .clickable { Prefs.update { this.tiles = this.tiles + tile } }
                                .padding(horizontal = 10.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                            Icon(tile.icon, null, modifier = Modifier.padding(start = 4.dp).size(18.dp))
                            Text(
                                tile.label, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(start = 6.dp)
                            )
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
        TextButton(onClick = { Prefs.update { this.tiles = TileType.DEFAULT } }) { Text("Restablecer botones") }
    }

    private fun moveTile(i: Int, d: Int) {
        Prefs.update {
            val list = this.tiles.toMutableList()
            val j = i + d
            if (j in list.indices) {
                val tmp = list[i]
                list[i] = list[j]
                list[j] = tmp
                this.tiles = list
            }
        }
    }

    @Composable
    private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title.uppercase(), color = Gray, fontSize = 13.sp, modifier = Modifier.padding(start = 6.dp))
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(Color.White, RoundedCornerShape(16.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                content = content
            )
        }
    }

    @Composable
    private fun Label(text: String) {
        Text(text, fontWeight = FontWeight.Medium, fontSize = 15.sp)
    }

    @Composable
    private fun SliderRow(
        label: String,
        value: Float,
        range: ClosedFloatingPointRange<Float>,
        onChange: (Float) -> Unit,
    ) {
        Column {
            Text(label, fontSize = 15.sp)
            Slider(
                value = value.coerceIn(range.start, range.endInclusive),
                onValueChange = onChange,
                valueRange = range
            )
        }
    }

    @Composable
    private fun Segmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEachIndexed { i, label ->
                val isSel = i == selected
                Box(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSel) Prefs.accentColor() else Chip)
                        .clickable { onSelect(i) }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(label, color = if (isSel) Color.White else Color.Black, fontWeight = FontWeight.Medium)
                }
            }
        }
    }

    @Composable
    private fun PermissionRow(title: String, detail: String, granted: Boolean, onClick: () -> Unit) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Text(
                    if (granted) "✓ Listo" else "Pendiente",
                    color = if (granted) Color(0xFF34C759) else Color(0xFFFF9500),
                    fontWeight = FontWeight.Medium
                )
            }
            Text(detail, color = Gray, fontSize = 14.sp)
            if (!granted) {
                FilledTonalButton(onClick = onClick) { Text("Conceder") }
            }
        }
    }
}
