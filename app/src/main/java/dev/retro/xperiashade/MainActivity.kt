package dev.retro.xperiashade

import android.Manifest
import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.*
import android.provider.Settings
import android.view.*
import android.widget.*

class MainActivity : Activity() {
    private lateinit var root: LinearLayout
    private lateinit var prefs: Prefs
    private var building=false
    override fun onCreate(state: Bundle?) { super.onCreate(state); prefs=Prefs(this); window.setDecorFitsSystemWindows(true); build() }
    override fun onResume() {
        super.onResume()
        val component=ComponentName(this,NotificationBridge::class.java)
        if(!Notifications.connected && getSystemService(NotificationManager::class.java).isNotificationListenerAccessGranted(component))
            android.service.notification.NotificationListenerService.requestRebind(component)
        if(::prefs.isInitialized) build()
    }
    override fun onConfigurationChanged(config: Configuration) { super.onConfigurationChanged(config); build() }
    private fun build() {
        building=true
        val scroll=ScrollView(this).apply { setBackgroundColor(Style.main) }
        root=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(Style.dp(this@MainActivity,16),Style.dp(this@MainActivity,16),Style.dp(this@MainActivity,16),Style.dp(this@MainActivity,24)) }
        scroll.addView(root,FrameLayout.LayoutParams(-1,-2))
        val frame=FrameLayout(this)
        frame.setOnApplyWindowInsetsListener { v, insets ->
            val safe=insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
            val ownBar=if(ShadeService.instance?.coveringSystemBar==false) Style.dp(this@MainActivity,if(prefs.showBar) 28 else 8) else 0
            v.setPadding(safe.left,safe.top+ownBar,safe.right,safe.bottom); insets
        }
        frame.addView(scroll,FrameLayout.LayoutParams(resources.displayMetrics.widthPixels.coerceAtMost(Style.dp(this@MainActivity,680)),-1,Gravity.CENTER_HORIZONTAL))
        setContentView(frame)
        // ---- Encabezado y vista previa ----
        root.addView(Style.text(this,"XPERIA SHADE",27f).apply { letterSpacing=.12f })
        root.addView(Style.text(this,"El panel de 2013, en tu Android",14f,Style.accent))
        root.addView(Style.gap(this,14))
        val hero=Style.card(this)
        val miniature=LinearLayout(this).apply {
            orientation=LinearLayout.HORIZONTAL; gravity=Gravity.CENTER_VERTICAL
            background=GradientDrawable().apply { setColor(Color.BLACK); cornerRadius=Style.dp(this@MainActivity,10).toFloat() }
            setPadding(Style.dp(this@MainActivity,12),0,Style.dp(this@MainActivity,12),0)
        }
        miniature.addView(Style.text(this,"11:46",29f,prefs.theme.color))
        miniature.addView(Style.text(this,"  Monday\n  August 12, 2013",11f))
        hero.addView(miniature,LinearLayout.LayoutParams(-1,Style.dp(this@MainActivity,58)))
        hero.addView(Style.text(this,"Referencia Xperia Z · Jelly Bean 4.2",12f,Style.muted).apply {
            gravity=Gravity.CENTER_HORIZONTAL; setPadding(0,Style.dp(this@MainActivity,10),0,0)
        })
        hero.addView(Style.button(this,"Vista previa del diseño") { startActivity(Intent(this,PanelActivity::class.java).putExtra("preview",true)) })
        hero.addView(Style.button(this,"Abrir mis notificaciones") { Launch.panel(this) })
        root.addView(hero,LinearLayout.LayoutParams(-1,-2))
        // ---- Activación ----
        section("Activación")
        val isRunning=ShadeService.instance!=null
        val activation=Style.card(this)
        activation.addView(Style.text(this,if(isRunning) "● Barra activa" else "○ Barra desactivada",16f,if(isRunning) Style.accent else Style.muted).apply {
            setPadding(Style.dp(this@MainActivity,12),Style.dp(this@MainActivity,12),Style.dp(this@MainActivity,12),0)
        })
        activation.addView(Style.button(this,if(isRunning) "Desactivar barra Xperia" else "Activar barra Xperia") {
            if(isRunning) { prefs.enabled=false; stopService(Intent(this,ShadeService::class.java)); root.postDelayed({build()},200) }
            else if(!Settings.canDrawOverlays(this) && !(prefs.overSystem && PanelAccessibilityService.instance!=null)) {
                explain("Mostrar sobre otras aplicaciones","Permite dibujar la barra Xperia y el panel encima de otras apps. Android conservará su barra y sus protecciones. Puedes revocarlo cuando quieras.") {
                    Launch.settings(this,Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:$packageName"))
                }
            } else {
                prefs.enabled=true
                try { startForegroundService(Intent(this,ShadeService::class.java)); root.postDelayed({build()},300) }
                catch (_: RuntimeException) { prefs.enabled=false; Style.toast(this,"No se pudo iniciar. Vuelve a abrir la app y comprueba el permiso de superposición.") }
            }
        })
        activation.addView(Style.text(this,if(ShadeService.instance?.coveringSystemBar==true)
            "La barra Xperia se muestra sobre la barra original. Desliza desde ella para abrir la cortina. También se ve sobre la pantalla de bloqueo sin abrir el panel."
            else "Desliza desde la franja Xperia situada debajo de la barra del sistema. Activa accesibilidad y ‘Superponer barra original’ para mostrarla sobre la barra nativa.",13f,Style.muted).apply {
            setPadding(Style.dp(this@MainActivity,12),Style.dp(this@MainActivity,10),Style.dp(this@MainActivity,12),Style.dp(this@MainActivity,12))
        })
        root.addView(activation,LinearLayout.LayoutParams(-1,-2))
        // ---- Permisos ----
        section("Permisos bajo tu control")
        val permissions=Style.card(this)
        permissionRow(permissions,"Superposición",Settings.canDrawOverlays(this),false) { Launch.settings(this,Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:$packageName")) }
        permissionRow(permissions,"Notificaciones reales",getSystemService(NotificationManager::class.java).isNotificationListenerAccessGranted(ComponentName(this,NotificationBridge::class.java)),false) {
            explain("Acceso a notificaciones","Xperia Shade podrá ver el texto y las acciones que Android comparta de tus notificaciones. Se procesan solo en memoria; no se guardan ni se transmiten. Puedes retirar el acceso en Ajustes.") { Launch.settings(this,Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS) }
        }
        permissionRow(permissions,"Modificar brillo y rotación",Settings.System.canWrite(this),false) { Launch.settings(this,Settings.ACTION_MANAGE_WRITE_SETTINGS,Uri.parse("package:$packageName")) }
        permissionRow(permissions,"Estado de Bluetooth",checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)==PackageManager.PERMISSION_GRANTED,false) { requestPermissions(arrayOf(Manifest.permission.BLUETOOTH_CONNECT),3) }
        if(Build.VERSION.SDK_INT>=33) permissionRow(permissions,"Aviso de barra activa",checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)==PackageManager.PERMISSION_GRANTED,false) { requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS),4) }
        permissionRow(permissions,"Accesibilidad · superponer barra original",PanelAccessibilityService.instance!=null,true) {
            explain("Barra sobre la original","Permite dibujar la barra Xperia y la cortina por encima de la barra nativa mediante una superposición de accesibilidad. También habilita el atajo de accesibilidad. No lee la pantalla, no pulsa controles ni cambia permisos. Puedes desactivarlo en Ajustes cuando quieras.") { Launch.settings(this,Settings.ACTION_ACCESSIBILITY_SETTINGS) }
        }
        root.addView(permissions,LinearLayout.LayoutParams(-1,-2))
        // ---- Cortina: diseño y comportamiento del panel ----
        section("Cortina Xperia")
        val curtain=Style.card(this)
        listRow(curtain,"Temas","Color de los botones activos y del reloj",prefs.theme.label) {
            startActivity(Intent(this,ThemesActivity::class.java))
        }
        divider(curtain)
        toggleRow(curtain,"Cuadrícula 4.2 · dos filas de cinco",null,prefs.classicGrid) { prefs.classicGrid=it; rebuildOverlay() }
        divider(curtain)
        curtain.addView(Style.text(this,"Fondo del panel · ${prefs.opacity}% de opacidad",14f,Style.muted).apply {
            setPadding(Style.dp(this@MainActivity,12),Style.dp(this@MainActivity,14),Style.dp(this@MainActivity,12),Style.dp(this@MainActivity,2))
        })
        curtain.addView(SeekBar(this).apply {
            max=30; progress=prefs.opacity-70; contentDescription="Opacidad del fondo, de 70 a 100 por ciento"
            setOnSeekBarChangeListener(object: SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, p: Int, user: Boolean) { if(user) prefs.opacity=p+70 }
                override fun onStartTrackingTouch(s: SeekBar?) { }
                override fun onStopTrackingTouch(s: SeekBar?) { rebuildOverlay() }
            })
        },LinearLayout.LayoutParams(-1,-2).apply { setMargins(Style.dp(this@MainActivity,8),0,Style.dp(this@MainActivity,8),0) })
        curtain.addView(Style.text(this,"Alineación para pantallas grandes o plegables",14f,Style.muted).apply {
            setPadding(Style.dp(this@MainActivity,12),Style.dp(this@MainActivity,14),Style.dp(this@MainActivity,12),0)
        })
        curtain.addView(select(arrayOf("Centro","Izquierda","Derecha"),prefs.side) { prefs.side=it; rebuildOverlay() })
        curtain.addView(Style.text(this,"Ancho en pantallas grandes · pantalla plegada a ancho completo",14f,Style.muted).apply {
            setPadding(Style.dp(this@MainActivity,12),Style.dp(this@MainActivity,14),Style.dp(this@MainActivity,12),0)
        })
        curtain.addView(select(arrayOf("Automático · hasta 540 dp","Compacto · 360 dp","Mediano · 480 dp"),when(prefs.width){360->1;480->2;else->0}) {
            prefs.width=when(it){1->360;2->480;else->0}; rebuildOverlay()
        })
        root.addView(curtain,LinearLayout.LayoutParams(-1,-2))
        // ---- Franja: iconos, transparencia y superposición ----
        section("Franja Xperia")
        val bar=Style.card(this)
        toggleRow(bar,"Mostrar iconos de la barra Xperia",null,prefs.showBar) { prefs.showBar=it; rebuildOverlay() }
        divider(bar)
        listRow(bar,"Iconos visibles en la barra","Elige qué iconos se muestran en la franja",null) {
            startActivity(Intent(this,IconsActivity::class.java))
        }
        divider(bar)
        toggleRow(bar,"Barra Xperia transparente","Requiere Shizuku para la transparencia real",prefs.transparentBar) {
            if(it && (!AdbStatusBar.connected || PanelAccessibilityService.instance==null || !prefs.overSystem)) {
                startActivity(Intent(this,ShizukuActivity::class.java))
                root.post { build() }
            } else { prefs.transparentBar=it; rebuildOverlay() }
        }
        divider(bar)
        listRow(bar,"Shizuku · conectar sin Python","Transparencia real sobre la barra nativa",if(AdbStatusBar.connected) "Conectado" else "Desconectado") {
            startActivity(Intent(this,ShizukuActivity::class.java))
        }
        divider(bar)
        toggleRow(bar,"Superponer barra original","Requiere el servicio de accesibilidad",prefs.overSystem) { prefs.overSystem=it; rebuildOverlay(); build() }
        divider(bar)
        toggleRow(bar,"Ocultar barra de estado del sistema","Coloca la franja arriba y cubre los iconos del sistema",prefs.hideStatusBar) { prefs.hideStatusBar=it; rebuildOverlay() }
        divider(bar)
        toggleRow(bar,"Mostrar deslizador de brillo al abrir",null,prefs.brightness) { prefs.brightness=it; rebuildOverlay() }
        root.addView(bar,LinearLayout.LayoutParams(-1,-2))
        root.addView(Style.text(this,"Al ocultar los iconos, se conserva una franja negra y el gesto de apertura. Con accesibilidad cubre toda la barra original. Accesibilidad sola no puede ocultar los iconos de SystemUI.",12f,Style.muted).apply {
            setPadding(Style.dp(this@MainActivity,4),Style.dp(this@MainActivity,10),Style.dp(this@MainActivity,4),0)
        })
        // ---- Ayuda ----
        section("Ayuda")
        val help=Style.card(this)
        listRow(help,"Ayuda y límites de Android","Gestos, atajos y restricciones del sistema",null) { showHelp() }
        divider(help)
        listRow(help,"Crear notificación de prueba","Envía un aviso de prueba al panel",null) { testNotification() }
        root.addView(help,LinearLayout.LayoutParams(-1,-2))
        @Suppress("DEPRECATION")
        val version=try { packageManager.getPackageInfo(packageName,0).versionName } catch (_: Exception) { null }
        root.addView(Style.text(this,"Sin Internet, publicidad ni analítica. Recreación independiente: no es una aplicación oficial de Sony."+(if(version!=null) " Versión $version" else "")+" · Android 12+ · target Android 17 (API 37).",12f,Style.muted).apply {
            setPadding(Style.dp(this@MainActivity,4),Style.dp(this@MainActivity,16),Style.dp(this@MainActivity,4),0)
        })
        building=false
    }
    private fun section(title: String) {
        root.addView(Style.gap(this,22))
        root.addView(Style.text(this,title.uppercase(),13f,Style.accent).apply { letterSpacing=.08f })
        root.addView(Style.line(this).apply { layoutParams=(layoutParams as LinearLayout.LayoutParams).apply { topMargin=Style.dp(this@MainActivity,8) } })
    }
    /** Clickable two-line row inside a card, with an optional value on the right. */
    private fun listRow(parent: LinearLayout, title: String, subtitle: String?, value: String?, action: () -> Unit) {
        val row=LinearLayout(this).apply {
            orientation=LinearLayout.HORIZONTAL; gravity=Gravity.CENTER_VERTICAL; isClickable=true
            minimumHeight=Style.dp(this@MainActivity,56)
            setPadding(Style.dp(this@MainActivity,12),Style.dp(this@MainActivity,10),Style.dp(this@MainActivity,12),Style.dp(this@MainActivity,10))
            background=Style.rowBackground(this@MainActivity)
        }
        val texts=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; layoutParams=LinearLayout.LayoutParams(0,-2,1f) }
        texts.addView(Style.text(this,title,15f))
        if(subtitle!=null) texts.addView(Style.text(this,subtitle,12f,Style.muted).apply { setPadding(0,Style.dp(this@MainActivity,2),0,0) })
        row.addView(texts)
        if(value!=null) row.addView(Style.text(this,value,13f,Style.accent).apply { setPadding(Style.dp(this@MainActivity,8),0,0,0) })
        row.setOnClickListener { action() }
        parent.addView(row,LinearLayout.LayoutParams(-1,-2))
    }
    private fun permissionRow(parent: LinearLayout, title: String, allowed: Boolean, last: Boolean, action: () -> Unit) {
        val row=LinearLayout(this).apply {
            orientation=LinearLayout.HORIZONTAL; gravity=Gravity.CENTER_VERTICAL; isClickable=true
            minimumHeight=Style.dp(this@MainActivity,56)
            setPadding(Style.dp(this@MainActivity,12),Style.dp(this@MainActivity,10),Style.dp(this@MainActivity,12),Style.dp(this@MainActivity,10))
            background=Style.rowBackground(this@MainActivity)
        }
        row.addView(Style.text(this,title,15f).apply { layoutParams=LinearLayout.LayoutParams(0,-2,1f) })
        row.addView(Style.text(this,if(allowed) "✓" else "○",16f,if(allowed) Style.accent else Style.muted).apply {
            layoutParams=LinearLayout.LayoutParams(-2,-2)
            setPadding(Style.dp(this@MainActivity,8),0,0,0)
            contentDescription=if(allowed) "$title, concedido" else "$title, pendiente"
        })
        row.setOnClickListener { ShadeService.instance?.closePanel(false); action() }
        parent.addView(row,LinearLayout.LayoutParams(-1,-2))
        if(!last) divider(parent)
    }
    private fun toggleRow(parent: LinearLayout, title: String, subtitle: String?, value: Boolean, action: (Boolean) -> Unit) {
        parent.addView(Switch(this).apply {
            text=if(subtitle!=null) "$title\n$subtitle" else title
            textSize=15f; setTextColor(Color.WHITE); isSingleLine=false
            typeface=Style.font(this@MainActivity)
            minHeight=Style.dp(this@MainActivity,56)
            setPadding(Style.dp(this@MainActivity,12),Style.dp(this@MainActivity,10),Style.dp(this@MainActivity,12),Style.dp(this@MainActivity,10))
            isChecked=value; setOnCheckedChangeListener { _, v -> if(!building) action(v) }
        },LinearLayout.LayoutParams(-1,-2))
    }
    private fun divider(parent: LinearLayout) {
        parent.addView(Style.line(this),LinearLayout.LayoutParams(-1,Style.dp(this@MainActivity,1)))
    }
    private fun select(options: Array<String>, current: Int, action: (Int) -> Unit): View {
        return Spinner(this).apply {
            adapter=ArrayAdapter(this@MainActivity,android.R.layout.simple_spinner_dropdown_item,options)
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
    private fun showHelp() {
        val body=Style.text(this,"• Toca Wi-Fi para usar su interruptor del sistema. Android moderno impide cambiarlo silenciosamente.\n• Toca Bluetooth para alternarlo en Android 12; en Android 13+ se pide confirmación del sistema, si el fabricante la admite. Si no, se abren sus ajustes.\n• Mantén pulsado un ajuste rápido para abrir sus ajustes completos.\n• La cobertura muestra la intensidad real de la suscripción predeterminada. Una cruz indica ausencia de servicio o información no disponible. Bluetooth solo aparece cuando está encendido y tiene permiso.\n• Backlight abre el brillo. A alterna el modo automático. Brillo y rotación requieren modificar ajustes.\n• Sound alterna sonido y vibración. Si Android o el fabricante lo impiden, se abre Ajustes.\n• Los avisos de una misma aplicación se agrupan en una fila desplegable. Toca su cabecera para verlos.\n• Desliza una notificación a un lado para descartarla; Responder aparece directamente si la aplicación admite respuestas; ⋯ muestra acciones y descarte. Las permanentes no se borran.\n• El botón Settings abre los ajustes del teléfono; mantenlo pulsado para volver a esta aplicación.\n• Android puede ocultar contenido sensible o bloquear superposiciones en pantallas protegidas.\n• Algunos fabricantes requieren permitir actividad en segundo plano. Tras reiniciar, abre la aplicación y activa la barra.\n• En APK descargados, Android puede exigir habilitar ‘Permitir ajustes restringidos’ en la información de la app para activar los servicios.",14f,Style.muted).apply {
            setPadding(Style.dp(this@MainActivity,24),Style.dp(this@MainActivity,4),Style.dp(this@MainActivity,24),Style.dp(this@MainActivity,4))
        }
        AlertDialog.Builder(this).setTitle("Ayuda y límites de Android")
            .setView(ScrollView(this).apply { addView(body) })
            .setPositiveButton("Cerrar",null).show()
    }
    private fun rebuildOverlay() { if(ShadeService.instance!=null) startService(Intent(this,ShadeService::class.java).setAction(ShadeService.REBUILD)) }
    private fun explain(title: String, message: String, action: () -> Unit) {
        AlertDialog.Builder(this).setTitle(title).setMessage(message).setNegativeButton("Cancelar",null).setPositiveButton("Continuar") { _, _ -> action() }.show()
    }
    private fun testNotification() {
        if(Build.VERSION.SDK_INT>=33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS),4); return
        }
        val nm=getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("test","Pruebas del panel",NotificationManager.IMPORTANCE_DEFAULT))
        val pi=PendingIntent.getActivity(this,2,Intent(this,MainActivity::class.java),PendingIntent.FLAG_IMMUTABLE)
        nm.notify(7102,Notification.Builder(this,"test").setSmallIcon(R.drawable.ic_shade).setContentTitle("Xperia Shade")
            .setContentText("Notificación real de prueba. Toca para abrir o desliza para descartarla.").setContentIntent(pi).setAutoCancel(true)
            .addAction(Notification.Action.Builder(null,"Abrir ajustes de la app",pi).build()).build())
        Style.toast(this,"Notificación enviada. Abre el panel con acceso a notificaciones activo.")
    }
}
