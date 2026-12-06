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
    private val timeout=Runnable { if(binding) { binding=false; activate=false; status="No se pudo conectar. Comprueba Shizuku y vuelve a intentarlo."; Events.changed() } }
    var status="Inicia Shizuku mediante depuración inalámbrica y autoriza Xperia Shade."
        private set
    fun available()=try { Shizuku.pingBinder() && !Shizuku.isPreV11() && Shizuku.getVersion()>=13 } catch(_: RuntimeException) { false }
    fun granted()=available() && try { Shizuku.checkSelfPermission()==PackageManager.PERMISSION_GRANTED } catch(_: RuntimeException) { false }
    private val connection=object: ServiceConnection {
        override fun onServiceConnected(name: ComponentName, binder: IBinder) {
            binding=false; main.removeCallbacks(timeout)
            try {
                if(!AdbStatusBar.connect(binder,"Shizuku")) error("Bridge rejected")
                if(activate) { Prefs(context).transparentBar=true; activate=false }
                status="Shizuku conectado. Transparencia disponible sin Python."
                ShadeService.instance?.rebuild()
            } catch(_: Exception) { status="No se pudo conectar al servicio de Shizuku."; activate=false }
            Events.changed()
        }
        override fun onServiceDisconnected(name: ComponentName) {
            binding=false; main.removeCallbacks(timeout)
            AdbStatusBar.disconnect("Shizuku")
            status="Shizuku desconectado. Inícialo de nuevo y pulsa Conectar."; Events.changed()
        }
    }
    fun initialize(c: Context) {
        if(initialized) return
        initialized=true; context=c.applicationContext
        args=Shizuku.UserServiceArgs(ComponentName(context,ShizukuStatusBarService::class.java))
            .tag("xperia-status-icons").version(13).daemon(false).processNameSuffix("status_icons")
        Shizuku.addBinderReceivedListenerSticky {
            main.post {
                status=if(granted()) "Shizuku iniciado y autorizado." else "Shizuku iniciado. Pulsa Conectar para autorizar Xperia Shade."
                if(Prefs(context).transparentBar && granted()) connect()
                Events.changed()
            }
        }
        Shizuku.addBinderDeadListener {
            main.post {
                binding=false; main.removeCallbacks(timeout); activate=false
                AdbStatusBar.disconnect("Shizuku")
                status="Shizuku se ha detenido. Inícialo y vuelve a conectar."; Events.changed()
            }
        }
        Shizuku.addRequestPermissionResultListener { code,result ->
            if(code==REQUEST) main.post {
                if(result==PackageManager.PERMISSION_GRANTED) connect()
                else { activate=false; status="Permiso denegado. Puedes autorizar Xperia Shade desde Shizuku."; Events.changed() }
            }
        }
    }
    fun request(c: Context) {
        initialize(c)
        activate=true
        if(!available()) { activate=false; status="Necesitas Shizuku 13 o superior iniciado mediante depuración inalámbrica."; Events.changed(); return }
        try {
            if(granted()) connect()
            else if(Shizuku.shouldShowRequestPermissionRationale()) {
                activate=false; status="Autoriza Xperia Shade en Aplicaciones autorizadas de Shizuku."; Events.changed()
            } else Shizuku.requestPermission(REQUEST)
        } catch(_: RuntimeException) { activate=false; status="No se pudo solicitar la autorización a Shizuku."; Events.changed() }
    }
    fun connect() {
        if(!initialized || !granted() || binding) return
        if(AdbStatusBar.connected && AdbStatusBar.source=="Shizuku") {
            if(activate) { Prefs(context).transparentBar=true; activate=false; ShadeService.instance?.rebuild() }
            status="Shizuku conectado. Transparencia disponible sin Python."; Events.changed(); return
        }
        try {
            binding=true; status="Conectando con Shizuku…"; Events.changed()
            Shizuku.bindUserService(args,connection); main.postDelayed(timeout,12000)
        } catch(_: RuntimeException) { binding=false; activate=false; status="No se pudo iniciar el servicio. Revisa la autorización en Shizuku."; Events.changed() }
    }
}
