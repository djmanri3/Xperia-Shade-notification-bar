package dev.retro.xperiashade

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.WindowInsets
import android.widget.*

class ShizukuActivity : Activity() {
    private lateinit var status: TextView
    private val changed: () -> Unit = { if(::status.isInitialized) status.text=ShizukuAccess.status }
    override fun onCreate(state: Bundle?) {
        super.onCreate(state); ShizukuAccess.initialize(this)
        val content=LinearLayout(this).apply {
            orientation=LinearLayout.VERTICAL; setBackgroundColor(Style.main)
            setPadding(Style.dp(this@ShizukuActivity,16),Style.dp(this@ShizukuActivity,16),Style.dp(this@ShizukuActivity,16),Style.dp(this@ShizukuActivity,24))
        }
        content.addView(Style.text(this,"SHIZUKU",26f,Prefs(this).theme.color))
        content.addView(Style.text(this,"Transparencia real sin Python ni ordenador",17f))
        content.addView(Style.line(this))
        status=Style.text(this,ShizukuAccess.status,15f); content.addView(status)
        content.addView(Style.text(this,"1. Instala Shizuku desde su web oficial.\n\n2. En Shizuku, sigue Iniciar mediante depuración inalámbrica. No requiere root.\n\n3. Vuelve aquí, pulsa Conectar y acepta la autorización de Xperia Shade.\n\n4. Activa accesibilidad y Superponer barra original en la configuración de Xperia Shade.\n\nTras reiniciar el teléfono tendrás que iniciar Shizuku de nuevo. Si Shizuku sigue funcionando, la app reconecta automáticamente cuando la transparencia está activada.",15f,Style.muted))
        content.addView(Style.button(this,"Conectar y activar transparencia") {
            if(PanelAccessibilityService.instance==null || !Prefs(this).overSystem) {
                Style.toast(this,"Activa Accesibilidad y Superponer barra original en Xperia Shade antes de conectar")
            } else ShizukuAccess.request(this)
        })
        content.addView(Style.button(this,"Abrir Shizuku") {
            val launch=packageManager.getLaunchIntentForPackage("moe.shizuku.privileged.api")
            if(launch!=null) startActivity(launch) else startActivity(Intent(Intent.ACTION_VIEW,Uri.parse("https://shizuku.rikka.app/download/")))
        })
        content.addView(Style.button(this,"Instalar Shizuku · web oficial") { startActivity(Intent(Intent.ACTION_VIEW,Uri.parse("https://shizuku.rikka.app/download/"))) })
        content.addView(Style.text(this,"La autorización permite a Xperia Shade ejecutar su auxiliar de control de los iconos de SystemUI con la identidad de Shizuku. No solicita ejecutar comandos libres ni leer mensajes. Puedes revocarla desde Shizuku; entonces se recupera el fondo negro. La conexión ADB anterior sigue disponible como alternativa.",13f,Color.LTGRAY))
        val scroll=ScrollView(this).apply { addView(content) }
        scroll.setOnApplyWindowInsetsListener { view,insets ->
            val safe=insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
            view.setPadding(safe.left,safe.top,safe.right,safe.bottom); insets
        }
        setContentView(scroll)
    }
    override fun onStart() { super.onStart(); Events.add(changed); changed() }
    override fun onResume() { super.onResume(); if(Prefs(this).transparentBar && ShizukuAccess.granted()) ShizukuAccess.connect(); changed() }
    override fun onStop() { Events.remove(changed); super.onStop() }
}
