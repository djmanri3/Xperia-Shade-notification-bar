package dev.retro.xperiashade

import android.app.Activity
import android.content.*
import android.os.Bundle
import android.view.*

/** Also provides a useful panel without granting overlay permission. */
class PanelActivity : Activity() {
    private val receiver=object: BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) { Events.changed() }
    }
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        window.setDecorFitsSystemWindows(true)
        window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
        window.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT))
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        val root=android.widget.FrameLayout(this)
        root.setOnClickListener { finish() }
        root.setOnApplyWindowInsetsListener { v, insets ->
            val safe=insets.getInsets(WindowInsets.Type.navigationBars() or WindowInsets.Type.displayCutout())
            v.setPadding(safe.left,safe.top,safe.right,PanelGeometry.bottomClearance(insets,resources.displayMetrics.density)); insets
        }
        val p=PanelView(this,{finish()},intent.getBooleanExtra("preview",false))
        val displayBounds=windowManager.currentWindowMetrics.bounds
        root.addView(p,android.widget.FrameLayout.LayoutParams(-1,-1,Gravity.TOP or Gravity.CENTER_HORIZONTAL))
        root.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            val available=root.width-root.paddingLeft-root.paddingRight
            if(available>0) {
                val width=PanelGeometry.contentWidth(available,displayBounds,resources.displayMetrics.density,Prefs(this).width)
                if(p.layoutParams.width!=width) p.layoutParams=p.layoutParams.apply { this.width=width }
            }
        }
        setContentView(root)
        window.insetsController?.hide(WindowInsets.Type.statusBars())
        window.insetsController?.systemBarsBehavior=WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    }
    override fun onStart() {
        super.onStart(); ShadeService.instance?.setPreviewVisible(true)
        registerReceiver(receiver,IntentFilter().apply { addAction(Intent.ACTION_TIME_TICK); addAction(Intent.ACTION_TIME_CHANGED) })
    }
    override fun onStop() { ShadeService.instance?.setPreviewVisible(false); unregisterReceiver(receiver); super.onStop() }
}
