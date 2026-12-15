package dev.retro.xperiashade

import android.content.*
import android.content.pm.PackageManager
import android.os.*
import rikka.shizuku.Shizuku

/** No polling or automatic permission prompts. A user service owns the temporary icon token. */
object ShizukuAccess {
    private const val REQUEST=812
    private val main=Handler(Looper.getMainLooper())
    private lateinit var context: Context
    private lateinit var args: Shizuku.UserServiceArgs
    private var initialized=false
    private var binding=false
    private var activate=false
    private val timeout=Runnable { if(binding) { binding=false; activate=false; status=context.getString(R.string.shizuku_status_timeout); Events.changed() } }
    var status=""
        private set
    fun available()=try { Shizuku.pingBinder() && !Shizuku.isPreV11() && Shizuku.getVersion()>=13 } catch(_: RuntimeException) { false }
    fun granted()=available() && try { Shizuku.checkSelfPermission()==PackageManager.PERMISSION_GRANTED } catch(_: RuntimeException) { false }
    private val connection=object: ServiceConnection {
        override fun onServiceConnected(name: ComponentName, binder: IBinder) {
            binding=false; main.removeCallbacks(timeout)
            try {
                if(!AdbStatusBar.connect(binder,"Shizuku")) error("Bridge rejected")
                if(activate) { Prefs(context).transparentBar=true; activate=false }
                status=context.getString(R.string.shizuku_status_connected)
                ShadeService.instance?.rebuild()
            } catch(_: Exception) { status=context.getString(R.string.shizuku_status_connect_failed); activate=false }
            Events.changed()
        }
        override fun onServiceDisconnected(name: ComponentName) {
            binding=false; main.removeCallbacks(timeout)
            AdbStatusBar.disconnect("Shizuku")
            status=context.getString(R.string.shizuku_status_disconnected); Events.changed()
        }
    }
    fun initialize(c: Context) {
        if(initialized) return
        initialized=true; context=c.applicationContext
        status=c.getString(R.string.shizuku_status_initial)
        args=Shizuku.UserServiceArgs(ComponentName(context,ShizukuStatusBarService::class.java))
            .tag("xperia-status-icons").version(13).daemon(false).processNameSuffix("status_icons")
        Shizuku.addBinderReceivedListenerSticky {
            main.post {
                status=if(granted()) context.getString(R.string.shizuku_status_ready) else context.getString(R.string.shizuku_status_started)
                if(Prefs(context).transparentBar && granted()) connect()
                Events.changed()
            }
        }
        Shizuku.addBinderDeadListener {
            main.post {
                binding=false; main.removeCallbacks(timeout); activate=false
                AdbStatusBar.disconnect("Shizuku")
                status=context.getString(R.string.shizuku_status_stopped); Events.changed()
            }
        }
        Shizuku.addRequestPermissionResultListener { code,result ->
            if(code==REQUEST) main.post {
                if(result==PackageManager.PERMISSION_GRANTED) connect()
                else { activate=false; status=context.getString(R.string.shizuku_status_denied); Events.changed() }
            }
        }
    }
    fun request(c: Context) {
        initialize(c)
        activate=true
        if(!available()) { activate=false; status=context.getString(R.string.shizuku_status_need_version); Events.changed(); return }
        try {
            if(granted()) connect()
            else if(Shizuku.shouldShowRequestPermissionRationale()) {
                activate=false; status=context.getString(R.string.shizuku_status_authorize); Events.changed()
            } else Shizuku.requestPermission(REQUEST)
        } catch(_: RuntimeException) { activate=false; status=context.getString(R.string.shizuku_status_request_failed); Events.changed() }
    }
    fun connect() {
        if(!initialized || !granted() || binding) return
        if(AdbStatusBar.connected && AdbStatusBar.source=="Shizuku") {
            if(activate) { Prefs(context).transparentBar=true; activate=false; ShadeService.instance?.rebuild() }
            status=context.getString(R.string.shizuku_status_connected); Events.changed(); return
        }
        try {
            binding=true; status=context.getString(R.string.shizuku_status_connecting); Events.changed()
            Shizuku.bindUserService(args,connection); main.postDelayed(timeout,12000)
        } catch(_: RuntimeException) { binding=false; activate=false; status=context.getString(R.string.shizuku_status_start_failed); Events.changed() }
    }
}
