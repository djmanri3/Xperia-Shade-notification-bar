package dev.retro.xperiashade

import android.accessibilityservice.AccessibilityButtonController
import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent

/** Trusted accessibility overlay and optional shortcut. Cannot read any window content. */
class PanelAccessibilityService : AccessibilityService() {
    companion object {
        private var reference=java.lang.ref.WeakReference<PanelAccessibilityService>(null)
        var instance: PanelAccessibilityService?
            get()=reference.get()
            private set(value) { reference=java.lang.ref.WeakReference(value) }
    }
    private val callback = object : AccessibilityButtonController.AccessibilityButtonCallback() {
        override fun onClicked(controller: AccessibilityButtonController) { Launch.panel(this@PanelAccessibilityService) }
    }
    override fun onServiceConnected() {
        instance=this
        accessibilityButtonController.registerAccessibilityButtonCallback(callback)
        ShadeService.instance?.rebuild(); Events.changed()
    }
    override fun onAccessibilityEvent(event: AccessibilityEvent?) { }
    override fun onInterrupt() { }
    override fun onDestroy() {
        instance=null
        // Remove windows while this service's overlay token is still valid, then fall back.
        ShadeService.instance?.rebuild()
        accessibilityButtonController.unregisterAccessibilityButtonCallback(callback)
        Events.changed(); super.onDestroy()
    }
}
