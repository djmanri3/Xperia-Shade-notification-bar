package dev.retro.xperiashade

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch

/** Per-icon visibility of the Xperia strip, opened from the home screen. */
class IconsActivity : Activity() {
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        val prefs=Prefs(this)
        val root=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setBackgroundColor(Style.main) }
        root.setOnApplyWindowInsetsListener { v,insets ->
            val safe=insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
            val extra=if(ShadeService.instance?.coveringSystemBar==false) Style.dp(this,if(prefs.showBar) 28 else 8) else 0
            v.setPadding(safe.left,safe.top+extra,safe.right,safe.bottom); insets
        }
        val header=LinearLayout(this).apply { gravity=Gravity.CENTER_VERTICAL; setBackgroundColor(0xff282a2b.toInt()) }
        header.addView(Style.button(this,"‹") { finish() }.apply {
            contentDescription="Volver"; textSize=30f; setBackgroundColor(Color.TRANSPARENT)
        },LinearLayout.LayoutParams(Style.dp(this,56),Style.dp(this,56)))
        header.addView(Style.text(this,"Iconos de la barra",25f))
        root.addView(header,LinearLayout.LayoutParams(-1,-2))
        val content=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL }
        root.addView(ScrollView(this).apply { addView(content) },LinearLayout.LayoutParams(-1,0,1f))
        content.addView(Style.text(this,"Elige qué iconos se muestran en la franja Xperia. El reloj y la batería forman parte del estilo clásico; desactiva lo que no uses.",13f,Style.muted).apply {
            setPadding(Style.dp(this@IconsActivity,18),Style.dp(this@IconsActivity,12),Style.dp(this@IconsActivity,18),Style.dp(this@IconsActivity,8))
        })
        fun icon(title: String, description: String, value: Boolean, apply: (Boolean) -> Unit) {
            content.addView(Switch(this).apply {
                text="$title\n$description"; textSize=16f; setTextColor(Color.WHITE)
                typeface=Style.font(this@IconsActivity)
                minHeight=Style.dp(this@IconsActivity,68)
                isSingleLine=false
                setPadding(Style.dp(this@IconsActivity,18),Style.dp(this@IconsActivity,8),Style.dp(this@IconsActivity,20),Style.dp(this@IconsActivity,8))
                isChecked=value
                contentDescription="$title, $description"
                setOnCheckedChangeListener { _,checked ->
                    apply(checked)
                    ShadeService.instance?.let {
                        startService(android.content.Intent(it,ShadeService::class.java).setAction(ShadeService.REBUILD))
                    }
                    Events.changed()
                }
            },LinearLayout.LayoutParams(-1,-2))
            content.addView(Style.line(this),LinearLayout.LayoutParams(-1,Style.dp(this,1)))
        }
        icon("Reloj","Hora actual en la cabecera de la franja.",prefs.iconTime) { prefs.iconTime=it }
        icon("Batería y porcentaje","Icono de carga con el nivel y el símbolo ϟ mientras se carga.",prefs.iconBattery) { prefs.iconBattery=it }
        icon("Señal móvil","Barras de cobertura y la etiqueta de red (3G, 4G, 5G) al usar datos móviles.",prefs.iconSignal) { prefs.iconSignal=it }
        icon("Wi-Fi","Se muestra cuando la red Wi-Fi está activada.",prefs.iconWifi) { prefs.iconWifi=it }
        icon("Bluetooth","Se muestra cuando Bluetooth está encendido y tiene permiso.",prefs.iconBluetooth) { prefs.iconBluetooth=it }
        icon("Modo avión","Solo aparece mientras el modo avión está activo.",prefs.iconAirplane) { prefs.iconAirplane=it }
        icon("Silencio y vibración","Indica el estado actual del perfil de sonido del teléfono.",prefs.iconRinger) { prefs.iconRinger=it }
        icon("GPS","Se muestra cuando el proveedor de ubicación está activado.",prefs.iconGps) { prefs.iconGps=it }
        icon("Ahorro de batería","Se muestra mientras el modo de ahorro de energía está activo.",prefs.iconSaver) { prefs.iconSaver=it }
        icon("Iconos de aplicaciones","Los iconos de las notificaciones reales en el lado izquierdo.",prefs.iconNotifications) { prefs.iconNotifications=it }
        setContentView(root)
    }
}
