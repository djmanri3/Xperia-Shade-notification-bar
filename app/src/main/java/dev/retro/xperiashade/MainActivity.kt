package dev.retro.xperiashade

import android.Manifest
import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.content.res.Configuration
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
            val ownBar=if(ShadeService.instance?.coveringSystemBar==false) Style.dp(this,if(prefs.showBar) 28 else 8) else 0
            v.setPadding(safe.left,safe.top+ownBar,safe.right,safe.bottom); insets
        }
        frame.addView(scroll,FrameLayout.LayoutParams(resources.displayMetrics.widthPixels.coerceAtMost(Style.dp(this,680)),-1,Gravity.CENTER_HORIZONTAL))
        setContentView(frame)
        root.addView(Style.text(this,"XPERIA SHADE",27f).apply { letterSpacing=.12f })
        root.addView(Style.text(this,"El panel de 2013, en tu Android",14f,Style.accent))
        root.addView(Space(this),LinearLayout.LayoutParams(1,Style.dp(this,18)))
        val miniature=LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL; setBackgroundColor(android.graphics.Color.BLACK); gravity=Gravity.CENTER_VERTICAL; setPadding(Style.dp(this@MainActivity,8),0,Style.dp(this@MainActivity,8),0) }
        miniature.addView(Style.text(this,"11:46",29f,prefs.theme.color))
        miniature.addView(Style.text(this,"  Monday\n  August 12, 2013",11f))
        root.addView(miniature,LinearLayout.LayoutParams(-1,Style.dp(this,58)))
        root.addView(Style.text(this,"Referencia Xperia Z · Jelly Bean 4.2",12f,Style.muted))
        root.addView(Style.button(this,"Vista previa del diseño") { startActivity(Intent(this,PanelActivity::class.java).putExtra("preview",true)) })
        root.addView(Style.button(this,"Abrir mis notificaciones") { Launch.panel(this) })
        section("Activación")
        val isRunning=ShadeService.instance!=null
        root.addView(Style.text(this,if(isRunning) "● Barra activa" else "○ Barra desactivada",16f,if(isRunning) Style.accent else Style.muted))
        root.addView(Style.button(this,if(isRunning) "Desactivar barra Xperia" else "Activar barra Xperia") {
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
        root.addView(Style.text(this,if(ShadeService.instance?.coveringSystemBar==true)
            "La barra Xperia se muestra sobre la barra original. Desliza desde ella para abrir la cortina. Se oculta al bloquear el teléfono."
            else "Desliza desde la franja Xperia situada debajo de la barra del sistema. Activa accesibilidad y ‘Superponer barra original’ para mostrarla sobre la barra nativa.",13f,Style.muted))
        section("Permisos bajo tu control")
        permission("Superposición",Settings.canDrawOverlays(this)) { Launch.settings(this,Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:$packageName")) }
        permission("Notificaciones reales",getSystemService(NotificationManager::class.java).isNotificationListenerAccessGranted(ComponentName(this,NotificationBridge::class.java))) {
            explain("Acceso a notificaciones","Xperia Shade podrá ver el texto y las acciones que Android comparta de tus notificaciones. Se procesan solo en memoria; no se guardan ni se transmiten. Puedes retirar el acceso en Ajustes.") { Launch.settings(this,Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS) }
        }
        permission("Modificar brillo y rotación",Settings.System.canWrite(this)) { Launch.settings(this,Settings.ACTION_MANAGE_WRITE_SETTINGS,Uri.parse("package:$packageName")) }
        permission("Estado de Bluetooth",checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)==PackageManager.PERMISSION_GRANTED) { requestPermissions(arrayOf(Manifest.permission.BLUETOOTH_CONNECT),3) }
        if(Build.VERSION.SDK_INT>=33) permission("Aviso de barra activa",checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)==PackageManager.PERMISSION_GRANTED) { requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS),4) }
        root.addView(Style.button(this,"${if(PanelAccessibilityService.instance!=null) "✓" else "○"} Accesibilidad · superponer barra original") {
            explain("Barra sobre la original","Permite dibujar la barra Xperia y la cortina por encima de la barra nativa mediante una superposición de accesibilidad. También habilita el atajo de accesibilidad. No lee la pantalla, no pulsa controles ni cambia permisos. Puedes desactivarlo en Ajustes cuando quieras.") { Launch.settings(this,Settings.ACTION_ACCESSIBILITY_SETTINGS) }
        })
        section("Aspecto clásico")
        root.addView(Style.button(this,"Temas · ${prefs.theme.label}") {
            startActivity(Intent(this,ThemesActivity::class.java))
        })
        toggle("Cuadrícula 4.2 · dos filas de cinco",prefs.classicGrid) { prefs.classicGrid=it; rebuildOverlay() }
        root.addView(Style.button(this,"Shizuku · conectar sin Python") { startActivity(Intent(this,ShizukuActivity::class.java)) })
        toggle("Barra Xperia transparente",prefs.transparentBar) {
            if(it && (!AdbStatusBar.connected || PanelAccessibilityService.instance==null || !prefs.overSystem)) {
                startActivity(Intent(this,ShizukuActivity::class.java))
                root.post { build() }
            } else { prefs.transparentBar=it; rebuildOverlay() }
        }
        root.addView(Style.text(this,if(AdbStatusBar.connected) "${AdbStatusBar.source} conectado · transparencia real sin root" else "Conecta con Shizuku para activar la transparencia real",12f,Style.muted))
        toggle("Mostrar iconos de la barra Xperia",prefs.showBar) { prefs.showBar=it; rebuildOverlay() }
        root.addView(Style.button(this,"Iconos visibles en la barra") {
            startActivity(Intent(this,IconsActivity::class.java))
        })
        root.addView(Style.text(this,"Al ocultar los iconos, se conserva una franja negra y el gesto de apertura. Con accesibilidad cubre toda la barra original. Para un fondo realmente transparente, conecta con Shizuku. Accesibilidad sola no puede ocultar los iconos de SystemUI.",12f,Style.muted))
        toggle("Ocultar barra de estado del sistema",prefs.hideStatusBar) { prefs.hideStatusBar=it; rebuildOverlay() }
        root.addView(Style.text(this,"Coloca la franja Xperia en la parte superior de la pantalla, alrededor del notch, y cubre los iconos del sistema. Con la superposición por accesibilidad la zona ya queda cubierta; sin ella, la máscara se extiende hasta el borde superior.",12f,Style.muted))
        toggle("Superponer barra original · requiere accesibilidad",prefs.overSystem) { prefs.overSystem=it; rebuildOverlay(); build() }
        toggle("Mostrar deslizador de brillo al abrir",prefs.brightness) { prefs.brightness=it; rebuildOverlay() }
        root.addView(Style.text(this,"Fondo del panel · ${prefs.opacity}% de opacidad",14f,Style.muted))
        root.addView(SeekBar(this).apply {
            max=30; progress=prefs.opacity-70; contentDescription="Opacidad del fondo, de 70 a 100 por ciento"
            setOnSeekBarChangeListener(object: SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, p: Int, user: Boolean) { if(user) prefs.opacity=p+70 }
                override fun onStartTrackingTouch(s: SeekBar?) { }
                override fun onStopTrackingTouch(s: SeekBar?) { rebuildOverlay() }
            })
        })
        root.addView(Style.text(this,"Alineación para pantallas grandes o plegables",14f,Style.muted))
        select(arrayOf("Centro","Izquierda","Derecha"),prefs.side) { prefs.side=it; rebuildOverlay() }
        root.addView(Style.text(this,"Ancho en pantallas grandes · pantalla plegada a ancho completo",14f,Style.muted))
        select(arrayOf("Automático · hasta 540 dp","Compacto · 360 dp","Mediano · 480 dp"),when(prefs.width){360->1;480->2;else->0}) {
            prefs.width=when(it){1->360;2->480;else->0}; rebuildOverlay()
        }
        section("Ayuda y límites de Android")
        root.addView(Style.text(this,"• Toca Wi-Fi para usar su interruptor del sistema. Android moderno impide cambiarlo silenciosamente.\n• Toca Bluetooth para alternarlo en Android 12; en Android 13+ se pide confirmación del sistema, si el fabricante la admite. Si no, se abren sus ajustes.\n• Mantén pulsado un ajuste rápido para abrir sus ajustes completos.\n• La cobertura muestra la intensidad real de la suscripción predeterminada. Una cruz indica ausencia de servicio o información no disponible. Bluetooth solo aparece cuando está encendido y tiene permiso.\n• Backlight abre el brillo. A alterna el modo automático. Brillo y rotación requieren modificar ajustes.\n• Sound alterna sonido y vibración. Si Android o el fabricante lo impiden, se abre Ajustes.\n• Los avisos de una misma aplicación se agrupan en una fila desplegable. Toca su cabecera para verlos.\n• Desliza una notificación a un lado para descartarla; Responder aparece directamente si la aplicación admite respuestas; ⋯ muestra acciones y descarte. Las permanentes no se borran.\n• El botón Settings abre los ajustes del teléfono; mantenlo pulsado para volver a esta aplicación.\n• Android puede ocultar contenido sensible o bloquear superposiciones en pantallas protegidas.\n• Algunos fabricantes requieren permitir actividad en segundo plano. Tras reiniciar, abre la aplicación y activa la barra.\n• En APK descargados, Android puede exigir habilitar ‘Permitir ajustes restringidos’ en la información de la app para activar los servicios.",14f,Style.muted))
        root.addView(Style.button(this,"Crear notificación de prueba") { testNotification() })
        root.addView(Style.text(this,"Sin Internet, publicidad ni analítica. Recreación independiente: no es una aplicación oficial de Sony. Versión 1.0.18 · Android 12+ · target Android 17 (API 37).",12f,Style.muted))
        building=false
    }
    private fun section(title: String) {
        root.addView(Space(this),LinearLayout.LayoutParams(1,Style.dp(this,20)))
        root.addView(Style.text(this,title.uppercase(),13f,Style.accent))
        root.addView(Style.line(this))
    }
    private fun permission(title: String, allowed: Boolean, action: () -> Unit) {
        root.addView(Style.button(this,"${if(allowed) "✓" else "○"} $title") { ShadeService.instance?.closePanel(false); action() })
    }
    private fun toggle(title: String, value: Boolean, action: (Boolean) -> Unit) {
        root.addView(Switch(this).apply {
            text=title; textSize=14f; setTextColor(android.graphics.Color.WHITE); minHeight=Style.dp(this@MainActivity,52)
            isChecked=value; setOnCheckedChangeListener { _, v -> if(!building) action(v) }
        })
    }
    private fun select(options: Array<String>, current: Int, action: (Int) -> Unit) {
        root.addView(Spinner(this).apply {
            adapter=ArrayAdapter(this@MainActivity,android.R.layout.simple_spinner_dropdown_item,options)
            setSelection(current,false)
            onItemSelectedListener=object: AdapterView.OnItemSelectedListener {
                var previous=current
                override fun onNothingSelected(p: AdapterView<*>?) { }
                override fun onItemSelected(p: AdapterView<*>?, v: View?, position: Int, id: Long) {
                    if(position!=previous) { previous=position; action(position) }
                }
            }
        },LinearLayout.LayoutParams(-1,Style.dp(this,48)))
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
