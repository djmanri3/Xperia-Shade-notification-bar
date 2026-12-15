package dev.retro.xperiashade

import android.app.*
import android.content.*
import android.content.res.Configuration
import android.database.ContentObserver
import android.graphics.*
import android.net.*
import android.os.*
import android.provider.Settings
import android.view.*
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout

class ShadeService : Service() {
    companion object {
        const val NOTIFICATION_ID=7101
        const val STOP="dev.retro.xperiashade.STOP"
        const val REBUILD="dev.retro.xperiashade.REBUILD"
        private var reference=java.lang.ref.WeakReference<ShadeService>(null)
        var instance: ShadeService?
            get()=reference.get()
            private set(value) { reference=java.lang.ref.WeakReference(value) }
    }
    private lateinit var wm: WindowManager
    private var strip: StatusStrip?=null
    private var panel: PanelView?=null
    private var panelHost: FrameLayout?=null
    private var panelHeader: StatusStrip?=null
    private val handler=Handler(Looper.getMainLooper())
    private var screenOn=true
    private var previewVisible=false
    private var immersive=false
    private var immersiveRevealed=false
    private var insetProbe: View?=null
    private lateinit var cellularMonitor: CellularMonitor
    var coveringSystemBar=false
        private set
    private fun canOverlay()=Settings.canDrawOverlays(this) || (Prefs(this).overSystem && PanelAccessibilityService.instance!=null)
    private fun syncTransparency() {
        val visible=strip?.visibility==View.VISIBLE && strip?.alpha!=0f && screenOn && !previewVisible
        val requested=Prefs(this).transparentBar && coveringSystemBar && visible
        val applied=AdbStatusBar.setHidden(requested)
        strip?.transparent(requested && applied && AdbStatusBar.hidden)
    }
    /** Single source of truth for the strip state: preview/screen-off hide it entirely;
     * the keyguard keeps the strip visible as a status-bar replacement, with gestures
     * falling through to the lock screen (the panel never opens while locked).
     * Immersive mode hides it visually but keeps it touchable so a swipe can reveal it again. */
    private fun updateStripState() {
        val strip=this.strip ?: return
        val hiddenBySystem=!screenOn || previewVisible
        strip.visibility=if(hiddenBySystem) View.GONE else View.VISIBLE
        strip.alpha=if(!hiddenBySystem && immersive && !immersiveRevealed) 0f else 1f
        syncTransparency()
    }
    /** Called by the inset probe whenever the system status bar visibility changes. */
    private fun systemBarsVisible(visible: Boolean) {
        // The 1 × 1 probe can deliver a stale first dispatch right after the overlay window
        // is added — the status bar reported invisible (and zero insets) even though the
        // system bar is clearly visible — which would strand the strip at alpha=0 with no
        // further dispatch to correct it. Cross-check the window manager's authoritative
        // global insets before acting: immersive mode is only entered when both the probe
        // and the global state agree that the system bar is hidden.
        val globalVisible=runCatching {
            wm.currentWindowMetrics.windowInsets.isVisible(WindowInsets.Type.statusBars())
        }.getOrDefault(true)
        val resolved=visible || globalVisible
        if(immersive==!resolved) return
        immersive=!resolved
        immersiveRevealed=false
        updateStripState()
    }
    /** 1 × 1 px probe that fits only the status-bar insets. Its visibility flag is the
     * reliable signal that a fullscreen (immersive) app hid the system bars; the window
     * is untouchable and draws nothing, so it never interferes with the user. */
    private fun attachInsetProbe() {
        val probe=object: View(this) {
            override fun onApplyWindowInsets(insets: WindowInsets): WindowInsets {
                val visible=insets.isVisible(WindowInsets.Type.statusBars())
                systemBarsVisible(visible)
                return insets
            }
        }
        val plp=WindowManager.LayoutParams(1,1,
            if(coveringSystemBar) WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY else WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT).apply {
            gravity=Gravity.TOP or Gravity.START
            setFitInsetsTypes(WindowInsets.Type.statusBars())
        }
        try { wm.addView(probe,plp); insetProbe=probe } catch (_: RuntimeException) { }
    }
    /** Forces a fresh insets evaluation when the screen turns on or the keyguard is
     * dismissed. On some ROMs the probe never receives a new dispatch after the
     * keyguard transition, which would leave immersive mode stuck and the strip
     * invisible at alpha=0 until the user swipes down. Re-attaching the probe makes
     * it receive an initial dispatch; delayed window-metrics checks correct the
     * state even if the ROM keeps swallowing the dispatch. Each check only acts
     * while immersive mode is stuck and the window manager still reports the
     * status bar as visible, so a genuinely fullscreen app is left untouched. */
    private fun refreshSystemBars() {
        val old=insetProbe; insetProbe=null
        if(old!=null && old.isAttachedToWindow) wm.removeViewImmediate(old)
        attachInsetProbe()
        for(delay in longArrayOf(500,1500,3000)) handler.postDelayed({
            val current=strip ?: return@postDelayed
            if(!screenOn || current.visibility!=View.VISIBLE || !immersive) return@postDelayed
            val visible=runCatching {
                wm.currentWindowMetrics.windowInsets.isVisible(WindowInsets.Type.statusBars())
            }.getOrDefault(true)
            if(visible) systemBarsVisible(true)
        },delay)
    }
    private val event: () -> Unit = { if(screenOn) { strip?.refresh(); panelHeader?.refresh(); syncTransparency() } }
    private val receiver=object: BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            when(i.action) {
                Intent.ACTION_SCREEN_OFF -> { screenOn=false; immersiveRevealed=false; closePanel(false); updateStripState() }
                Intent.ACTION_SCREEN_ON, Intent.ACTION_USER_PRESENT -> {
                    screenOn=true; updateStripState(); strip?.refresh(); refreshSystemBars()
                }
                else -> { if(screenOn) { strip?.refresh(); Events.changed() } }
            }
            syncTransparency()
        }
    }
    private val settingsObserver=object: ContentObserver(handler) {
        override fun onChange(selfChange: Boolean) { if(screenOn) Events.changed() }
    }
    private val network=object: ConnectivityManager.NetworkCallback() {
        override fun onCapabilitiesChanged(n: Network, caps: NetworkCapabilities) { Events.changed() }
        override fun onLost(n: Network) { Events.changed() }
    }
    private fun locked()=getSystemService(KeyguardManager::class.java).isKeyguardLocked
    override fun onCreate() {
        super.onCreate(); instance=this; wm=getSystemService(WindowManager::class.java)
        val nm=getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("overlay",getString(R.string.notif_channel_name),NotificationManager.IMPORTANCE_LOW).apply { setShowBadge(false) })
        val open=PendingIntent.getActivity(this,0,Intent(this,MainActivity::class.java),PendingIntent.FLAG_IMMUTABLE)
        val stop=PendingIntent.getService(this,1,Intent(this,ShadeService::class.java).setAction(STOP),PendingIntent.FLAG_IMMUTABLE)
        val notification=Notification.Builder(this,"overlay").setSmallIcon(R.drawable.ic_shade)
            .setContentTitle(getString(R.string.notif_title)).setContentText(getString(R.string.notif_text))
            .setContentIntent(open).setOngoing(true).setOnlyAlertOnce(true)
            .addAction(Notification.Action.Builder(null,getString(R.string.notif_action_stop),stop).build()).build()
        if(Build.VERSION.SDK_INT>=34) startForeground(NOTIFICATION_ID,notification,android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        else startForeground(NOTIFICATION_ID,notification)
        registerReceiver(receiver,IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK); addAction(Intent.ACTION_TIME_CHANGED); addAction(Intent.ACTION_TIMEZONE_CHANGED)
            addAction(Intent.ACTION_BATTERY_CHANGED); addAction(Intent.ACTION_SCREEN_OFF); addAction(Intent.ACTION_SCREEN_ON); addAction(Intent.ACTION_USER_PRESENT)
            addAction(android.media.AudioManager.RINGER_MODE_CHANGED_ACTION); addAction(android.net.wifi.WifiManager.WIFI_STATE_CHANGED_ACTION)
            addAction(android.bluetooth.BluetoothAdapter.ACTION_STATE_CHANGED); addAction(Intent.ACTION_AIRPLANE_MODE_CHANGED)
            addAction(android.location.LocationManager.MODE_CHANGED_ACTION)
            // Best effort: some ROMs do not publish this action; the state still corrects itself
            // on the next refresh (minute tick, screen events, connectivity changes).
            addAction("android.os.action.POWER_SAVE_MODE_CHANGED")
        })
        for(key in listOf(Settings.System.ACCELEROMETER_ROTATION,Settings.System.SCREEN_BRIGHTNESS_MODE))
            contentResolver.registerContentObserver(Settings.System.getUriFor(key),false,settingsObserver)
        getSystemService(ConnectivityManager::class.java).registerDefaultNetworkCallback(network)
        cellularMonitor=CellularMonitor(this); cellularMonitor.start()
        Events.add(event)
    }
    override fun onStartCommand(intent: Intent?, flags: Int, id: Int): Int {
        if(intent?.action==STOP) { Prefs(this).enabled=false; stopSelf(); return START_NOT_STICKY }
        if(!Prefs(this).enabled || !canOverlay()) { stopSelf(); return START_NOT_STICKY }
        if(intent?.action==REBUILD || strip==null) rebuild()
        // Restart only if Android chooses to recreate this already user-started service.
        return START_STICKY
    }
    private fun parameters(height: Int, focus: Boolean): WindowManager.LayoutParams {
        return WindowManager.LayoutParams(-1,height,if(coveringSystemBar) WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY else WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            if(focus) WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN else WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT).apply {
            gravity=Gravity.TOP or Gravity.CENTER_HORIZONTAL
            setFitInsetsTypes(if(coveringSystemBar) WindowInsets.Type.navigationBars() else WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars() or WindowInsets.Type.displayCutout())
            layoutInDisplayCutoutMode=if(coveringSystemBar) WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS else WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_NEVER
            softInputMode=WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
        }
    }
    /** Removes a tracked overlay window. Tolerates views the window manager already
     * dropped, so rebuild() can never leave a stale duplicate strip or probe behind. */
    private fun detachWindow(view: View?) {
        view ?: return
        try { wm.removeViewImmediate(view) } catch (_: RuntimeException) { }
    }
    fun rebuild() {
        AdbStatusBar.setHidden(false)
        immersiveRevealed=false
        closePanel(false)
        detachWindow(insetProbe); insetProbe=null
        detachWindow(strip); strip=null
        if(!canOverlay()) { stopSelf(); return }
        val prefs=Prefs(this)
        val accessibility=PanelAccessibilityService.instance
        coveringSystemBar=prefs.overSystem && accessibility!=null
        wm=if(coveringSystemBar) accessibility!!.getSystemService(WindowManager::class.java) else getSystemService(WindowManager::class.java)
        val bar=StatusStrip(this,prefs.showBar)
        strip=bar
        val nativeHeight=wm.currentWindowMetrics.windowInsets.getInsetsIgnoringVisibility(WindowInsets.Type.statusBars()).top
        // A translucent or shortened mask exposes SystemUI's glyphs underneath.
        // Keep full native height and opacity even when Xperia indicators are hidden.
        val height=if(coveringSystemBar) nativeHeight.coerceAtLeast(Style.dp(this,24))
            else Style.dp(this,if(prefs.showBar) 28 else 8)
        val lp=parameters(height,false)
        // Draw over the keyguard too: without this flag the window manager composes
        // the overlay below the lock screen and the strip stays invisible there.
        // Gestures still fall through to the keyguard while locked (see the touch
        // listener below), so unlocking works as usual.
        lp.flags=lp.flags or WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
        if(prefs.hideStatusBar && !coveringSystemBar) {
            // Hide the system bar by covering it with the strip at the very top.
            // A negative y offset is clipped by the window manager, which used to
            // push the content below the notch; extend the inset fit and height
            // instead. With accessibility the window already spans the system bar.
            lp.setFitInsetsTypes(WindowInsets.Type.navigationBars())
            lp.layoutInDisplayCutoutMode=WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            lp.height=maxOf(lp.height,nativeHeight)
        }
        var downX=0f; var downY=0f; var opened=false; var eligible=false
        val threshold=Style.dp(this,18)
        fun swipe(e: MotionEvent) {
            val dx=kotlin.math.abs(e.rawX-downX)
            val dy=e.rawY-downY
            if(dx>threshold && dx>kotlin.math.abs(dy)) eligible=false
            if(eligible && !opened && dy>threshold && dy>dx) {
                opened=true
                val current=strip
                // A fullscreen app hides the strip; the same downward swipe reveals it again.
                if(current!=null && current.alpha==0f) { immersiveRevealed=true; updateStripState() }
                else openPanel()
            }
        }
        bar.setOnTouchListener { _, e ->
            // Keyguard: the strip is purely informational there — gestures fall through
            // to the lock screen and the panel must not open while locked.
            if(locked()) return@setOnTouchListener false
            when(e.actionMasked) {
                MotionEvent.ACTION_DOWN -> { downX=e.rawX; downY=e.rawY; opened=false; eligible=true; true }
                MotionEvent.ACTION_MOVE -> { swipe(e); true }
                MotionEvent.ACTION_UP -> { swipe(e); eligible=false; true }
                MotionEvent.ACTION_CANCEL -> { eligible=false; true }
                else -> true
            }
        }
        bar.isClickable=false; bar.isFocusable=true
        try { wm.addView(bar,lp); bar.refresh(); updateStripState() }
        catch (_: RuntimeException) { Style.toast(this,getString(R.string.toast_overlay_missing)); stopSelf() }
        attachInsetProbe()
    }
    fun setPreviewVisible(visible: Boolean) {
        previewVisible=visible
        updateStripState()
    }
    fun openPanel(animate: Boolean=true) {
        if(panel!=null || locked() || !canOverlay()) return
        val view=PanelView(this,{ closePanel() }); panel=view
        // The system can also recognise a protected edge gesture. Close only its shade,
        // with bounded retries while this user-initiated Xperia panel remains open.
        if(coveringSystemBar) for(delay in longArrayOf(0,100,300,650)) handler.postDelayed({
            if(panel===view) PanelAccessibilityService.instance?.performGlobalAction(
                android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_DISMISS_NOTIFICATION_SHADE)
        },delay)
        val lp=parameters(-1,true)
        val prefs=Prefs(this)
        val metrics=wm.currentWindowMetrics
        val area=PanelGeometry.area(metrics.bounds.width(),metrics.bounds.height(),metrics.windowInsets,
            coveringSystemBar,resources.displayMetrics.density)
        // Explicit window bounds keep the entire overlay (not only its content) out of system navigation.
        lp.setFitInsetsTypes(0)
        lp.gravity=Gravity.TOP or Gravity.LEFT
        lp.x=area.left; lp.y=area.top; lp.width=area.width(); lp.height=area.height()
        val width=PanelGeometry.contentWidth(area.width(),metrics.bounds,resources.displayMetrics.density,prefs.width)
        // These are physical screen sides chosen explicitly by the user, independent of text direction.
        @Suppress("RtlHardcoded")
        val side=when(prefs.side) { 1 -> Gravity.LEFT; 2 -> Gravity.RIGHT; else -> Gravity.CENTER_HORIZONTAL }
        val host=FrameLayout(this).apply { setOnClickListener { closePanel() } }
        host.addView(view,FrameLayout.LayoutParams(width,-1,Gravity.TOP or side))
        // The transparent strip is below this window. Draw a matching status strip
        // in the cutout gap so its indicators remain visible over an opaque header.
        val header=if(prefs.transparentBar && coveringSystemBar) StatusStrip(this,prefs.showBar).apply {
            setBackgroundColor(Style.quickSettingsBackground)
            visibility=View.GONE
            host.addView(this,FrameLayout.LayoutParams(-1,0,Gravity.TOP))
            refresh()
        } else null
        panelHeader=header
        val fullHeight=lp.height
        host.setOnApplyWindowInsetsListener { v, insets ->
            val cutout=insets.displayCutout
            // Side/bottom safety is already applied to the window; avoid counting those insets twice.
            val cutoutTop=if(coveringSystemBar) cutout?.safeInsetTop ?: 0 else 0
            val solidHeader=header!=null && cutoutTop>0
            val top=if(solidHeader) maxOf(cutoutTop,insets.getInsetsIgnoringVisibility(WindowInsets.Type.statusBars()).top) else cutoutTop
            // Use margins rather than parent padding: the status header occupies the gap.
            val contentParams=view.layoutParams as FrameLayout.LayoutParams
            if(contentParams.topMargin!=top) { contentParams.topMargin=top; view.layoutParams=contentParams }
            header?.let {
                it.visibility=if(solidHeader) View.VISIBLE else View.GONE
                if(it.layoutParams.height!=top) it.layoutParams=it.layoutParams.apply { height=top }
            }
            val ime=insets.getInsets(WindowInsets.Type.ime()).bottom
            val visible=insets.isVisible(WindowInsets.Type.ime())
            val next=if(!visible) fullHeight else if(ime>0) (v.height-ime).coerceIn(1,fullHeight) else lp.height
            if(next!=lp.height) v.post {
                if(panelHost===host && host.isAttachedToWindow) { lp.height=next; wm.updateViewLayout(host,lp) }
            }
            insets
        }
        host.addOnLayoutChangeListener { _, _, _, _, bottom, _, oldTop, _, oldBottom ->
            if(bottom!=oldBottom-oldTop) {
                val editor=view.findFocus()
                val reply=editor?.parent as? InlineReplyView
                if(reply!=null) reply.post { if(reply.isAttachedToWindow) reply.requestRectangleOnScreen(android.graphics.Rect(0,0,reply.width,reply.height),false) }
            }
        }
        panelHost=host
        try {
            wm.addView(host,lp); view.requestFocus()
            view.post { if(animate && view.isAttachedToWindow) { view.translationY=-view.height.toFloat(); view.animate().translationY(0f).setDuration(230).setInterpolator(DecelerateInterpolator()).start() } }
        } catch (_: RuntimeException) { panel=null; panelHost=null; panelHeader=null; Style.toast(this,getString(R.string.toast_overlay_failed)) }
    }
    fun closePanel(animate: Boolean=true) {
        val current=panel ?: return
        val host=panelHost ?: return
        panel=null; panelHost=null; panelHeader=null
        current.animate().cancel()
        getSystemService(android.view.inputmethod.InputMethodManager::class.java).hideSoftInputFromWindow(current.windowToken,0)
        val remove={ if(host.isAttachedToWindow) wm.removeViewImmediate(host) }
        if(animate && current.isAttachedToWindow) current.animate().translationY(-current.height.toFloat()).setDuration(190).withEndAction { remove() }.start()
        else remove()
    }
    override fun onConfigurationChanged(config: Configuration) {
        val reopen=panel!=null
        super.onConfigurationChanged(config); rebuild()
        if(reopen) openPanel(false)
    }
    override fun onBind(intent: Intent?): IBinder?=null
    override fun onDestroy() {
        AdbStatusBar.setHidden(false)
        if(::cellularMonitor.isInitialized) cellularMonitor.stop()
        handler.removeCallbacksAndMessages(null); closePanel(false)
        detachWindow(insetProbe); insetProbe=null
        detachWindow(strip); strip=null
        Events.remove(event); contentResolver.unregisterContentObserver(settingsObserver)
        unregisterReceiver(receiver)
        getSystemService(ConnectivityManager::class.java).unregisterNetworkCallback(network)
        instance=null; Events.changed(); super.onDestroy()
    }
}
