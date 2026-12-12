# Glass Control

Centro de control estilo iOS para Android, con aspecto de vidrio translúcido ("liquid glass").

**Código abierto · sin internet · sin telemetría · sin anuncios**

## Privacidad
- La app **no pide el permiso `INTERNET`**, así que Android le impide conectarse a la red. Puedes comprobarlo en `app/src/main/AndroidManifest.xml`.
- El servicio de accesibilidad se usa solo para dibujar el panel sobre otras apps y detectar el gesto. No lee el contenido de la pantalla (`canRetrieveWindowContent="false"`).
- No usa librerías de analíticas, de anuncios ni de Google Play Services.

## Funciones
- Se abre deslizando hacia abajo desde la esquina superior **izquierda o derecha** (configurable).
- Fondo desenfocado de verdad en Android 12+ y paneles de "liquid glass" con reflejo y bordes brillantes.
- Barras horizontales de **volumen** y **brillo**.
- Botones de **Silencio / Vibrar / Sonar**.
- Wi-Fi, Bluetooth, modo avión y datos móviles.
- Controles de música (anterior, reproducir/pausar, siguiente) para cualquier reproductor.
- Botones configurables: linterna, rotación, No molestar, captura, **mini calculadora de vidrio**, alarmas, temporizador, cámara, bloquear pantalla, menú de apagado, apps recientes, notificaciones, ubicación, NFC, batería, ajustes y más.

## Personalización
Desde la app: lado y ancho de la zona del gesto, color de acento, vidrio claro/oscuro/de color, opacidad, brillo de bordes, redondez, desenfoque, oscurecido del fondo, y qué botones aparecen y en qué orden.

## Compilar
Cada `push` a GitHub compila el APK con GitHub Actions (`.github/workflows/build.yml`).
El APK queda en la pestaña **Actions**, dentro de la última ejecución, en *Artifacts*.

En un PC: `gradle assembleDebug` (requiere JDK 17 y el SDK de Android).

## Firma
El APK se firma con `app/glasscontrol.jks` (incluida a propósito) para que cada versión se pueda instalar encima de la anterior. Si publicas tu propia versión, usa tu propia firma.

## Licencia
**GPL-3.0-or-later.** Ver `LICENSE`.

Puedes usar, estudiar, modificar y compartir esta app libremente. Si distribuyes una versión modificada, también debe publicarse con su código fuente y bajo GPL-3.0.

## Novedades 1.3

- Teléfono vertical: barras verticales de brillo y volumen, como en iPhone.
- Teléfono acostado: barras horizontales y botones Silencio / Vibrar / Sonar bajo el volumen.
- La calculadora se arrastra a cualquier parte del centro de control.
- Al deslizar el dedo entre botones aparece una gota de vidrio líquido. En Android 13+ usa
  refracción real con un shader AGSL (lupa, borde que dobla la imagen, aberración cromática).
- Al abrir el centro de control se cierra el panel de ajustes rápidos del sistema.
