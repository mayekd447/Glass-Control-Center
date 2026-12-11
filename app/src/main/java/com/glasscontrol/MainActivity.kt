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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Pantalla de configuración: pide los permisos necesarios, uno por uno. */
class MainActivity : ComponentActivity() {
    private val resumeTick = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Glass Control", fontSize = 32.sp, fontWeight = FontWeight.Bold)
            Text(
                "Centro de control estilo iOS. Código abierto, sin internet, sin telemetría y sin anuncios.",
                color = Color(0xFF6C6C70)
            )

            PermissionRow(
                title = "1. Activar el servicio",
                detail = "Necesario para mostrar el panel encima de otras apps. Busca \"Glass Control\" en Accesibilidad.",
                granted = serviceOn
            ) { open(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }

            PermissionRow(
                title = "2. Brillo y rotación",
                detail = "Permite cambiar el brillo y bloquear la rotación.",
                granted = canWrite
            ) { open(Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:$packageName"))) }

            PermissionRow(
                title = "3. No molestar",
                detail = "Permite activar y desactivar el modo No molestar.",
                granted = dndAccess
            ) { open(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)) }

            Text(
                "Cómo usarlo: desliza hacia abajo desde la esquina superior derecha de la pantalla. " +
                    "Para cerrarlo, toca fuera de los controles o desliza hacia arriba.",
                color = Color(0xFF3A3A3C)
            )

            Button(
                onClick = { ControlCenterService.instance?.show() },
                enabled = serviceOn,
                modifier = Modifier.fillMaxWidth()
            ) { Text("Probar el centro de control") }
        }
    }

    @Composable
    private fun PermissionRow(title: String, detail: String, granted: Boolean, onClick: () -> Unit) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(Color.White, RoundedCornerShape(16.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Text(
                    if (granted) "✓ Listo" else "Pendiente",
                    color = if (granted) Color(0xFF34C759) else Color(0xFFFF9500),
                    fontWeight = FontWeight.Medium
                )
            }
            Text(detail, color = Color(0xFF6C6C70), fontSize = 14.sp)
            if (!granted) {
                FilledTonalButton(onClick = onClick) { Text("Conceder") }
            }
        }
    }
}
