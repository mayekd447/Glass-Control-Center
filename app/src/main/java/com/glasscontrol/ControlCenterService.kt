// SPDX-License-Identifier: GPL-3.0-or-later
// Glass Control - centro de control libre para Android
package com.glasscontrol

import android.accessibilityservice.AccessibilityService
import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.Toast
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner

/**
 * Se usa un servicio de accesibilidad solo para poder dibujar el panel encima
 * de otras apps y detectar el gesto en la esquina. No lee nada de la pantalla.
 */
class ControlCenterService : AccessibilityService() {

    companion object {
        var instance: ControlCenterService? = null
            private set
    }

    private lateinit var wm: WindowManager
    private lateinit var controls: SystemControls
    private val handler = Handler(Looper.getMainLooper())
    private val visible = MutableTransitionState(false)
    private var trigger: View? = null
    private var panel: ComposeView? = null
    private var owner: OverlayOwner? = null
    private val removeRunnable = Runnable { removePanel() }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        Prefs.init(this)
        wm = getSystemService(WindowManager::class.java)
        controls = SystemControls(this) { intent -> launch(intent) }
        controls.start()
        addTrigger()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    override fun onDestroy() {
        instance = null
        handler.removeCallbacksAndMessages(null)
        removePanel()
        trigger?.let { runCatching { wm.removeView(it) } }
        trigger = null
        if (::controls.isInitialized) controls.stop()
        super.onDestroy()
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    /** Franja invisible en una esquina de arriba: deslizar hacia abajo abre el panel. */
    @SuppressLint("ClickableViewAccessibility")
    private fun addTrigger() {
        val view = View(this)
        var startY = 0f
        view.setOnTouchListener { _, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> startY = e.rawY
                MotionEvent.ACTION_MOVE -> if (e.rawY - startY > dp(30)) show()
            }
            true
        }
        wm.addView(view, triggerParams())
        trigger = view
    }

    private fun triggerParams() = WindowManager.LayoutParams(
        (resources.displayMetrics.widthPixels * Prefs.triggerWidth).toInt().coerceAtLeast(dp(40)),
        if (Prefs.triggerBelow) dp(40) else dp(24),
        WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
        PixelFormat.TRANSLUCENT
    ).apply {
        gravity = Gravity.TOP or (if (Prefs.triggerRight) Gravity.END else Gravity.START)
        // "Debajo de la barra de estado": el sistema no ve el gesto y no abre su propio panel.
        y = if (Prefs.triggerBelow) statusBarPx() else 0
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
    }

    /** Se llama cuando cambias el lado o el ancho en la app, o al girar el teléfono. */
    fun refreshTrigger() {
        val t = trigger ?: return
        runCatching { wm.updateViewLayout(t, triggerParams()) }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        refreshTrigger()
    }

    private fun statusBarPx(): Int {
        val id = resources.getIdentifier("status_bar_height", "dimen", "android")
        return if (id > 0) resources.getDimensionPixelSize(id) else dp(24)
    }

    private fun statusBarTop(): Dp = (statusBarPx() / resources.displayMetrics.density).dp

    /**
     * En Android 12+ el sistema también detecta el deslizamiento desde la barra de estado
     * y abre su propio panel debajo del nuestro. Lo cerramos varias veces mientras se abre.
     */
    private fun closeSystemShade() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        listOf(0L, 150L, 350L, 700L, 1100L).forEach { delay ->
            handler.postDelayed({
                if (panel != null) performGlobalAction(GLOBAL_ACTION_DISMISS_NOTIFICATION_SHADE)
            }, delay)
        }
    }

    fun show() {
        handler.removeCallbacks(removeRunnable)
        if (panel != null) {
            visible.targetState = true
            return
        }
        controls.refresh()

        val blur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            wm.isCrossWindowBlurEnabled && Prefs.blurRadius > 0
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
            if (blur && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                // Desenfoque real de lo que hay detrás (Android 12+)
                flags = flags or WindowManager.LayoutParams.FLAG_BLUR_BEHIND
                blurBehindRadius = dp(Prefs.blurRadius)
            }
        }

        val o = OverlayOwner().also { it.create() }
        val view = ComposeView(this).apply {
            setViewTreeLifecycleOwner(o)
            setViewTreeSavedStateRegistryOwner(o)
            setContent {
                ControlCenter(
                    visibleState = visible,
                    controls = controls,
                    blurBehind = blur,
                    statusTop = statusBarTop(),
                    launch = { launch(it) },
                    global = { performGlobal(it) },
                    onDismiss = { hide() },
                )
            }
        }
        wm.addView(view, params)
        panel = view
        owner = o
        visible.targetState = true
        closeSystemShade()
    }

    fun hide() {
        visible.targetState = false
        handler.removeCallbacks(removeRunnable)
        handler.postDelayed(removeRunnable, 260)
    }

    private fun removePanel() {
        panel?.let { runCatching { wm.removeView(it) } }
        panel = null
        owner?.destroy()
        owner = null
    }

    /** Cierra el panel y luego hace una acción del sistema (captura, bloquear, etc.). */
    private fun performGlobal(action: Int) {
        hide()
        handler.postDelayed({ performGlobalAction(action) }, 450)
    }

    private fun launch(intent: Intent) {
        hide()
        try {
            startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, "No se encontró una app para esto", Toast.LENGTH_SHORT).show()
        } catch (e: SecurityException) {
            Toast.makeText(this, "Android no permitió abrirlo", Toast.LENGTH_SHORT).show()
        }
    }
}

/** Compose necesita un "ciclo de vida" aunque la vista viva en un servicio. */
private class OverlayOwner : LifecycleOwner, SavedStateRegistryOwner {
    private val registry = LifecycleRegistry(this)
    private val savedState = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle get() = registry
    override val savedStateRegistry: SavedStateRegistry get() = savedState.savedStateRegistry

    fun create() {
        savedState.performRestore(null)
        registry.currentState = Lifecycle.State.RESUMED
    }

    fun destroy() {
        registry.currentState = Lifecycle.State.DESTROYED
    }
}
