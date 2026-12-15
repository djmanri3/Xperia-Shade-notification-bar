package dev.retro.xperiashade

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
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
        val content=LinearLayout(this).apply {
            orientation=LinearLayout.VERTICAL
            setPadding(Style.dp(this@IconsActivity,16),Style.dp(this@IconsActivity,4),Style.dp(this@IconsActivity,16),Style.dp(this@IconsActivity,24))
        }
        root.addView(ScrollView(this).apply { addView(content) },LinearLayout.LayoutParams(-1,0,1f))
        content.addView(Style.text(this,"Elige qué iconos se muestran en la franja Xperia. Cada fila muestra una vista previa del icono; el reloj y la batería forman parte del estilo clásico, desactiva lo que no uses.",13f,Style.muted).apply {
            setPadding(Style.dp(this@IconsActivity,4),Style.dp(this@IconsActivity,10),Style.dp(this@IconsActivity,4),Style.dp(this@IconsActivity,14))
        })
        val card=Style.card(this)
        val counter=Style.text(this,"",13f,Style.accent)
        card.addView(counter,LinearLayout.LayoutParams(-1,-2).apply {
            setMargins(Style.dp(this@IconsActivity,14),Style.dp(this@IconsActivity,10),Style.dp(this@IconsActivity,14),0)
        })
        fun visibleCount()=listOf(prefs.iconTime,prefs.iconBattery,prefs.iconSignal,prefs.iconWifi,prefs.iconBluetooth,prefs.iconAirplane,prefs.iconRinger,prefs.iconGps,prefs.iconSaver,prefs.iconNotifications).count { it }
        fun refresh() { counter.text="${visibleCount()} de 10 iconos visibles en la franja" }
        fun icon(title: String, description: String, value: Boolean, last: Boolean, kind: StripPreview.Kind, apply: (Boolean) -> Unit) {
            val row=LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL; gravity=Gravity.CENTER_VERTICAL }
            val preview=StripPreview(this,kind).apply { on=value }
            row.addView(preview,LinearLayout.LayoutParams(Style.dp(this@IconsActivity,44),Style.dp(this@IconsActivity,44)).apply {
                marginStart=Style.dp(this@IconsActivity,10)
            })
            row.addView(Switch(this).apply {
                text="$title\n$description"; textSize=16f; setTextColor(Color.WHITE)
                typeface=Style.font(this@IconsActivity)
                minHeight=Style.dp(this@IconsActivity,68)
                isSingleLine=false
                setPadding(Style.dp(this@IconsActivity,12),Style.dp(this@IconsActivity,8),Style.dp(this@IconsActivity,16),Style.dp(this@IconsActivity,8))
                isChecked=value
                contentDescription="$title, $description"
                setOnCheckedChangeListener { _,checked ->
                    preview.on=checked
                    apply(checked)
                    ShadeService.instance?.let {
                        startService(android.content.Intent(it,ShadeService::class.java).setAction(ShadeService.REBUILD))
                    }
                    Events.changed()
                }
            },LinearLayout.LayoutParams(0,-2,1f))
            card.addView(row,LinearLayout.LayoutParams(-1,-2))
            if(!last) card.addView(Style.line(this),LinearLayout.LayoutParams(-1,Style.dp(this,1)))
        }
        icon("Reloj","Hora actual en la cabecera de la franja.",prefs.iconTime,false,StripPreview.Kind.CLOCK) { prefs.iconTime=it; refresh() }
        icon("Batería y porcentaje","Icono de carga con el nivel y el símbolo ϟ mientras se carga.",prefs.iconBattery,false,StripPreview.Kind.BATTERY) { prefs.iconBattery=it; refresh() }
        icon("Señal móvil","Barras de cobertura y la etiqueta de red (3G, 4G, 5G) al usar datos móviles.",prefs.iconSignal,false,StripPreview.Kind.CELLULAR) { prefs.iconSignal=it; refresh() }
        icon("Wi-Fi","Se muestra cuando la red Wi-Fi está activada.",prefs.iconWifi,false,StripPreview.Kind.WIFI) { prefs.iconWifi=it; refresh() }
        icon("Bluetooth","Se muestra cuando Bluetooth está encendido y tiene permiso.",prefs.iconBluetooth,false,StripPreview.Kind.BLUETOOTH) { prefs.iconBluetooth=it; refresh() }
        icon("Modo avión","Solo aparece mientras el modo avión está activo.",prefs.iconAirplane,false,StripPreview.Kind.AIRPLANE) { prefs.iconAirplane=it; refresh() }
        icon("Silencio y vibración","Indica el estado actual del perfil de sonido del teléfono.",prefs.iconRinger,false,StripPreview.Kind.SILENT) { prefs.iconRinger=it; refresh() }
        icon("GPS","Se muestra cuando el proveedor de ubicación está activado.",prefs.iconGps,false,StripPreview.Kind.GPS) { prefs.iconGps=it; refresh() }
        icon("Ahorro de batería","Se muestra mientras el modo de ahorro de energía está activo.",prefs.iconSaver,false,StripPreview.Kind.SAVER) { prefs.iconSaver=it; refresh() }
        icon("Iconos de aplicaciones","Los iconos de las notificaciones reales en el lado izquierdo.",prefs.iconNotifications,true,StripPreview.Kind.APPS) { prefs.iconNotifications=it; refresh() }
        content.addView(card,LinearLayout.LayoutParams(-1,-2))
        // ---- Opciones de la batería ----
        content.addView(Style.text(this,"Opciones de la batería",14f,Style.muted).apply {
            setPadding(Style.dp(this@IconsActivity,8),Style.dp(this@IconsActivity,18),Style.dp(this@IconsActivity,8),Style.dp(this@IconsActivity,6))
        })
        fun select(options: Array<String>, current: Int, action: (Int) -> Unit): Spinner {
            return Spinner(this).apply {
                adapter=ArrayAdapter(this@IconsActivity,android.R.layout.simple_spinner_dropdown_item,options)
                setSelection(current,false)
                onItemSelectedListener=object: AdapterView.OnItemSelectedListener {
                    var previous=current
                    override fun onNothingSelected(p: AdapterView<*>?) { }
                    override fun onItemSelected(p: AdapterView<*>?, v: View?, position: Int, id: Long) {
                        if(position!=previous) { previous=position; action(position) }
                    }
                }
            }
        }
        fun divider(parent: LinearLayout) {
            parent.addView(Style.line(this),LinearLayout.LayoutParams(-1,Style.dp(this,1)))
        }
        val batteryCard=Style.card(this)
        batteryCard.addView(Style.text(this,"Ubicación del porcentaje",14f,Style.muted).apply {
            setPadding(Style.dp(this@IconsActivity,12),Style.dp(this@IconsActivity,14),Style.dp(this@IconsActivity,12),0)
        })
        batteryCard.addView(select(arrayOf("Fuera del icono","Dentro del icono"),if(prefs.batteryPercentInside) 1 else 0) {
            prefs.batteryPercentInside=it==1; rebuildStrip()
        },LinearLayout.LayoutParams(-1,-2))
        divider(batteryCard)
        batteryCard.addView(Switch(this).apply {
            text="Colorear la carga según el nivel\nRojo por debajo del 16 % y verde por encima."
            textSize=16f; setTextColor(Color.WHITE)
            typeface=Style.font(this@IconsActivity)
            minHeight=Style.dp(this@IconsActivity,68)
            isSingleLine=false
            setPadding(Style.dp(this@IconsActivity,12),Style.dp(this@IconsActivity,8),Style.dp(this@IconsActivity,16),Style.dp(this@IconsActivity,8))
            contentDescription="Colorear la carga según el nivel. Rojo por debajo del 16 % y verde por encima."
            isChecked=prefs.batteryLevelColor
            setOnCheckedChangeListener { _,checked -> prefs.batteryLevelColor=checked; rebuildStrip() }
        },LinearLayout.LayoutParams(-1,-2))
        content.addView(batteryCard,LinearLayout.LayoutParams(-1,-2))
        refresh()
        setContentView(root)
    }
    private fun rebuildStrip() {
        ShadeService.instance?.let {
            startService(android.content.Intent(it,ShadeService::class.java).setAction(ShadeService.REBUILD))
        }
        Events.changed()
    }
}
