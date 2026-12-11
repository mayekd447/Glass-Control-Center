# Glass Control

Centro de control estilo iOS para Android, con aspecto de vidrio translúcido ("liquid glass").

**Código abierto · sin internet · sin telemetría · sin anuncios**

## Privacidad
- La app **no pide el permiso `INTERNET`**, así que Android le impide conectarse a la red. Puedes comprobarlo en `app/src/main/AndroidManifest.xml`.
- El servicio de accesibilidad se usa solo para dibujar el panel sobre otras apps y detectar el gesto. No lee el contenido de la pantalla (`canRetrieveWindowContent="false"`).
- No usa librerías de analíticas, de anuncios ni de Google Play Services.

## Funciones
- Se abre deslizando hacia abajo desde la esquina superior derecha.
- Fondo desenfocado de verdad en Android 12+ (si el teléfono lo soporta).
- Wi-Fi, Bluetooth, modo avión y datos móviles (en Android 10+ abren el panel rápido del sistema, porque Android ya no deja cambiarlos directamente).
- Linterna, bloqueo de rotación, No molestar y captura de pantalla.
- Deslizadores verticales de brillo y volumen.
- Controles de música: anterior, reproducir/pausar y siguiente, con cualquier reproductor.
- Atajos a la alarma, la calculadora y la cámara.

## Compilar
Cada `push` a GitHub compila el APK con GitHub Actions (`.github/workflows/build.yml`).
El APK queda en la pestaña **Actions**, dentro de la última ejecución, en *Artifacts*.

En un PC: `gradle assembleDebug` (requiere JDK 17 y el SDK de Android).

## Licencia
**GPL-3.0-or-later.** Ver `LICENSE`.

Puedes usar, estudiar, modificar y compartir esta app libremente. Si distribuyes una versión modificada, también debe publicarse con su código fuente y bajo GPL-3.0.
