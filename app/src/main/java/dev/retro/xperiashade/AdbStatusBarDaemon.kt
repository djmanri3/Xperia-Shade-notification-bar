package dev.retro.xperiashade

import android.content.Context
import android.os.*

/** Optional shell process, explicitly launched by tools/start-transparent-bar.py.
 * Only controls three status icon flags. Its own Binder token is automatically
 * removed by system_server if this process dies; no persistent shell disable token.
 */
open class AdbStatusBarDaemon(private val appUid: Int) : IStatusBarBridge.Stub() {
    private val token=Binder()
    private val lock=Any()
    private var client: IBinder?=null
    private val statusClass=Class.forName("com.android.internal.statusbar.IStatusBarService")
    private val status=Class.forName("com.android.internal.statusbar.IStatusBarService\$Stub")
        .getMethod("asInterface",IBinder::class.java).invoke(null,
            Class.forName("android.os.ServiceManager").getMethod("getService",String::class.java).invoke(null,"statusbar") as IBinder)
    private val disable=statusClass.getMethod("disable",Int::class.javaPrimitiveType,IBinder::class.java,String::class.java)
    private val flags=Class.forName("android.app.StatusBarManager").let { cls ->
        listOf("DISABLE_CLOCK","DISABLE_NOTIFICATION_ICONS","DISABLE_SYSTEM_INFO")
            .fold(0) { bits,name -> bits or cls.getField(name).getInt(null) }
    }
    private fun authorized() { check(Binder.getCallingUid()==appUid) { "Unexpected bridge caller" } }
    private fun apply(hidden: Boolean): Boolean = synchronized(lock) {
        val identity=Binder.clearCallingIdentity()
        try { disable.invoke(status,if(hidden) flags else 0,token,"dev.retro.xperiashade.adb"); true }
        catch(e: Exception) { android.util.Log.e("XperiaAdbBridge","Status icon operation failed",e); false }
        finally { Binder.restoreCallingIdentity(identity) }
    }
    override fun attach(client: IBinder): Boolean {
        authorized()
        synchronized(lock) {
            if(this.client!=null) return this.client==client
            this.client=client
            client.linkToDeath({ apply(false); Process.killProcess(Process.myPid()) },0)
        }
        return true
    }
    override fun setHidden(hidden: Boolean): Boolean { authorized(); return apply(hidden) }
    override fun stop() { authorized(); apply(false); Process.killProcess(Process.myPid()) }
    override fun destroy() {
        val uid=Binder.getCallingUid()
        check(uid==appUid || uid==2000 || uid==0) { "Unexpected destroy caller" }
        apply(false); Process.killProcess(Process.myPid())
    }
    companion object {
        @JvmStatic fun main(args: Array<String>) {
            check(Process.myUid()==2000) { "Start this helper using adb shell" }
            Looper.prepareMainLooper()
            val activityThread=Class.forName("android.app.ActivityThread")
            val thread=activityThread.getMethod("systemMain").invoke(null)
            val context=activityThread.getMethod("getSystemContext").invoke(thread) as Context
            val uid=context.packageManager.getApplicationInfo("dev.retro.xperiashade",0).uid
            val daemon=AdbStatusBarDaemon(uid)
            val extras=Bundle().apply { putBinder("bridge",daemon) }
            // An adb app_process is not an ActivityThread registered as an installed app.
            // Acquire the provider using the shell's external-provider API and real attribution.
            val am=Class.forName("android.app.ActivityManager").getMethod("getService").invoke(null)
            val amClass=Class.forName("android.app.IActivityManager")
            val providerToken=Binder()
            val holder=amClass.getMethod("getContentProviderExternal",String::class.java,Int::class.javaPrimitiveType,IBinder::class.java,String::class.java)
                .invoke(am,"dev.retro.xperiashade.adb",0,providerToken,"xperia-statusbar") ?: error("Provider unavailable")
            try {
                val provider=holder.javaClass.getField("provider").get(holder)
                val source=android.content.AttributionSource.Builder(Process.myUid()).setPackageName("com.android.shell").build()
                val reply=Class.forName("android.content.IContentProvider").getMethod("call",android.content.AttributionSource::class.java,
                    String::class.java,String::class.java,String::class.java,Bundle::class.java)
                    .invoke(provider,source,"dev.retro.xperiashade.adb","connect",null,extras) as? Bundle
                check(reply?.getBoolean("connected")==true) { "Xperia Shade did not accept the connection" }
            } finally {
                amClass.getMethod("removeContentProviderExternal",String::class.java,IBinder::class.java)
                    .invoke(am,"dev.retro.xperiashade.adb",providerToken)
            }
            println("Xperia status icon bridge connected. No icons changed until transparent mode is enabled.")
            Looper.loop()
        }
    }
}
