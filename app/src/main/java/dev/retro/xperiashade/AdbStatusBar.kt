package dev.retro.xperiashade

import android.os.*

/** App-side capability, delivered only by our shell-only provider. No reflection or
 * privileged APIs are invoked by the normal application process. */
object AdbStatusBar {
    private val main=Handler(Looper.getMainLooper())
    private val client=Binder()
    @Volatile private var bridge: IStatusBarBridge?=null
    val connected: Boolean get()=bridge?.asBinder()?.isBinderAlive==true
    @Volatile var source: String?=null
        private set
    @Volatile var hidden=false
        private set
    @Synchronized fun connect(binder: IBinder, origin: String="ADB"): Boolean {
        if(bridge?.asBinder()==binder) return true
        val next=IStatusBarBridge.Stub.asInterface(binder) ?: return false
        if(binder.interfaceDescriptor!="dev.retro.xperiashade.IStatusBarBridge") return false
        if(!next.attach(client)) return false
        val previous=bridge
        bridge=next; source=origin; hidden=false
        binder.linkToDeath({
            synchronized(this) { if(bridge?.asBinder()==binder) { bridge=null; hidden=false; source=null } }
            main.post { ShadeService.instance?.rebuild(); Events.changed() }
        },0)
        try { previous?.stop() } catch(_: RemoteException) { }
        main.post { ShadeService.instance?.rebuild(); Events.changed() }
        return true
    }
    @Synchronized fun disconnect(origin: String) {
        if(source!=origin) return
        val previous=bridge
        bridge=null; hidden=false; source=null
        try { previous?.stop() } catch(_: Exception) { }
        main.post { ShadeService.instance?.rebuild(); Events.changed() }
    }
    @Synchronized fun setHidden(value: Boolean): Boolean {
        val remote=bridge ?: return !value
        if(hidden==value && remote.asBinder().isBinderAlive) return true
        return try {
            val success=remote.setHidden(value)
            if(success) hidden=value
            success
        } catch(_: RemoteException) { bridge=null; hidden=false; source=null; false }
    }
}
