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
        root.addView(Style.text(this,getString(R.string.main_hero_title),27f).apply { letterSpacing=.12f })
        root.addView(Style.text(this,getString(R.string.main_hero_subtitle),14f,Style.accent))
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
        hero.addView(Style.text(this,getString(R.string.main_hero_note),12f,Style.muted).apply {
            gravity=Gravity.CENTER_HORIZONTAL; setPadding(0,Style.dp(this@MainActivity,10),0,0)
        })
        hero.addView(Style.button(this,getString(R.string.main_preview_button)) { startActivity(Intent(this,PanelActivity::class.java).putExtra("preview",true)) })
        hero.addView(Style.button(this,getString(R.string.main_open_notifications)) { Launch.panel(this) })
        root.addView(hero,LinearLayout.LayoutParams(-1,-2))
        // ---- Activación ----
        section(getString(R.string.section_activation))
        val isRunning=ShadeService.instance!=null
        val activation=Style.card(this)
        activation.addView(Style.text(this,if(isRunning) getString(R.string.state_bar_active) else getString(R.string.state_bar_inactive),16f,if(isRunning) Style.accent else Style.muted).apply {
            setPadding(Style.dp(this@MainActivity,12),Style.dp(this@MainActivity,12),Style.dp(this@MainActivity,12),0)
        })
        activation.addView(Style.button(this,if(isRunning) getString(R.string.main_disable_bar) else getString(R.string.main_enable_bar)) {
            if(isRunning) { prefs.enabled=false; stopService(Intent(this,ShadeService::class.java)); root.postDelayed({build()},200) }
            else if(!Settings.canDrawOverlays(this) && !(prefs.overSystem && PanelAccessibilityService.instance!=null)) {
                explain(getString(R.string.explain_overlay_title),getString(R.string.explain_overlay_message)) {
                    Launch.settings(this,Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:$packageName"))
                }
            } else {
                prefs.enabled=true
                try { startForegroundService(Intent(this,ShadeService::class.java)); root.postDelayed({build()},300) }
                catch (_: RuntimeException) { prefs.enabled=false; Style.toast(this,getString(R.string.main_activation_failed)) }
            }
        })
        activation.addView(Style.text(this,if(ShadeService.instance?.coveringSystemBar==true)
            getString(R.string.main_activation_note_covering)
            else getString(R.string.main_activation_note_underbar),13f,Style.muted).apply {
            setPadding(Style.dp(this@MainActivity,12),Style.dp(this@MainActivity,10),Style.dp(this@MainActivity,12),Style.dp(this@MainActivity,12))
        })
        root.addView(activation,LinearLayout.LayoutParams(-1,-2))
        // ---- Permisos ----
        section(getString(R.string.section_permissions))
        val permissions=Style.card(this)
        permissionRow(permissions,getString(R.string.perm_overlay),Settings.canDrawOverlays(this),false) { Launch.settings(this,Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:$packageName")) }
        permissionRow(permissions,getString(R.string.perm_notifications),getSystemService(NotificationManager::class.java).isNotificationListenerAccessGranted(ComponentName(this,NotificationBridge::class.java)),false) {
            explain(getString(R.string.explain_notifications_title),getString(R.string.explain_notifications_message)) { Launch.settings(this,Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS) }
        }
        permissionRow(permissions,getString(R.string.perm_write_settings),Settings.System.canWrite(this),false) { Launch.settings(this,Settings.ACTION_MANAGE_WRITE_SETTINGS,Uri.parse("package:$packageName")) }
        permissionRow(permissions,getString(R.string.perm_bluetooth),checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)==PackageManager.PERMISSION_GRANTED,false) { requestPermissions(arrayOf(Manifest.permission.BLUETOOTH_CONNECT),3) }
        if(Build.VERSION.SDK_INT>=33) permissionRow(permissions,getString(R.string.perm_post_notifications),checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)==PackageManager.PERMISSION_GRANTED,false) { requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS),4) }
        // Chat photos arrive referenced by a locked URI; the photo itself is read from
        // shared storage (MediaStore), which needs media access on this Android version.
        if(Build.VERSION.SDK_INT>=33) permissionRow(permissions,getString(R.string.perm_photos),checkSelfPermission(Manifest.permission.READ_MEDIA_IMAGES)==PackageManager.PERMISSION_GRANTED,false) { requestPermissions(arrayOf(Manifest.permission.READ_MEDIA_IMAGES),5) }
        else permissionRow(permissions,getString(R.string.perm_photos),checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE)==PackageManager.PERMISSION_GRANTED,false) { requestPermissions(arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE),5) }
        permissionRow(permissions,getString(R.string.perm_accessibility),PanelAccessibilityService.instance!=null,true) {
            explain(getString(R.string.explain_accessibility_title),getString(R.string.explain_accessibility_message)) { Launch.settings(this,Settings.ACTION_ACCESSIBILITY_SETTINGS) }
        }
        root.addView(permissions,LinearLayout.LayoutParams(-1,-2))
        // ---- Cortina: diseño y comportamiento del panel ----
        section(getString(R.string.section_curtain))
        val curtain=Style.card(this)
        listRow(curtain,getString(R.string.row_themes),getString(R.string.row_themes_subtitle),prefs.theme.label) {
            startActivity(Intent(this,ThemesActivity::class.java))
        }
        divider(curtain)
        toggleRow(curtain,getString(R.string.row_classic_grid),null,prefs.classicGrid) { prefs.classicGrid=it; rebuildOverlay() }
        divider(curtain)
        curtain.addView(Style.text(this,getString(R.string.curtain_opacity,prefs.opacity),14f,Style.muted).apply {
            setPadding(Style.dp(this@MainActivity,12),Style.dp(this@MainActivity,14),Style.dp(this@MainActivity,12),Style.dp(this@MainActivity,2))
        })
        curtain.addView(SeekBar(this).apply {
            max=30; progress=prefs.opacity-70; contentDescription=getString(R.string.curtain_opacity_desc)
            setOnSeekBarChangeListener(object: SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, p: Int, user: Boolean) { if(user) prefs.opacity=p+70 }
                override fun onStartTrackingTouch(s: SeekBar?) { }
                override fun onStopTrackingTouch(s: SeekBar?) { rebuildOverlay() }
            })
        },LinearLayout.LayoutParams(-1,-2).apply { setMargins(Style.dp(this@MainActivity,8),0,Style.dp(this@MainActivity,8),0) })
        curtain.addView(Style.text(this,getString(R.string.curtain_alignment),14f,Style.muted).apply {
            setPadding(Style.dp(this@MainActivity,12),Style.dp(this@MainActivity,14),Style.dp(this@MainActivity,12),0)
        })
        curtain.addView(select(arrayOf(getString(R.string.align_center),getString(R.string.align_left),getString(R.string.align_right)),prefs.side) { prefs.side=it; rebuildOverlay() })
        curtain.addView(Style.text(this,getString(R.string.curtain_width),14f,Style.muted).apply {
            setPadding(Style.dp(this@MainActivity,12),Style.dp(this@MainActivity,14),Style.dp(this@MainActivity,12),0)
        })
        curtain.addView(select(arrayOf(getString(R.string.width_auto),getString(R.string.width_compact),getString(R.string.width_medium)),when(prefs.width){360->1;480->2;else->0}) {
            prefs.width=when(it){1->360;2->480;else->0}; rebuildOverlay()
        })
        root.addView(curtain,LinearLayout.LayoutParams(-1,-2))
        // ---- Franja: iconos, transparencia y superposición ----
        section(getString(R.string.section_bar))
        val bar=Style.card(this)
        toggleRow(bar,getString(R.string.row_show_icons),null,prefs.showBar) { prefs.showBar=it; rebuildOverlay() }
        divider(bar)
        listRow(bar,getString(R.string.row_icons_visible),getString(R.string.row_icons_visible_subtitle),null) {
            startActivity(Intent(this,IconsActivity::class.java))
        }
        divider(bar)
        toggleRow(bar,getString(R.string.row_transparent_bar),getString(R.string.row_transparent_bar_subtitle),prefs.transparentBar) {
            if(it && (!AdbStatusBar.connected || PanelAccessibilityService.instance==null || !prefs.overSystem)) {
                startActivity(Intent(this,ShizukuActivity::class.java))
                root.post { build() }
            } else { prefs.transparentBar=it; rebuildOverlay() }
        }
        divider(bar)
        listRow(bar,getString(R.string.row_shizuku),getString(R.string.row_shizuku_subtitle),if(AdbStatusBar.connected) getString(R.string.state_connected) else getString(R.string.state_disconnected)) {
            startActivity(Intent(this,ShizukuActivity::class.java))
        }
        divider(bar)
        toggleRow(bar,getString(R.string.row_over_system),getString(R.string.row_over_system_subtitle),prefs.overSystem) { prefs.overSystem=it; rebuildOverlay(); build() }
        divider(bar)
        toggleRow(bar,getString(R.string.row_hide_status_bar),getString(R.string.row_hide_status_bar_subtitle),prefs.hideStatusBar) { prefs.hideStatusBar=it; rebuildOverlay() }
        divider(bar)
        toggleRow(bar,getString(R.string.row_brightness_slider),null,prefs.brightness) { prefs.brightness=it; rebuildOverlay() }
        root.addView(bar,LinearLayout.LayoutParams(-1,-2))
        root.addView(Style.text(this,getString(R.string.main_icons_note),12f,Style.muted).apply {
            setPadding(Style.dp(this@MainActivity,4),Style.dp(this@MainActivity,10),Style.dp(this@MainActivity,4),0)
        })
        // ---- Ayuda ----
        section(getString(R.string.section_help))
        val help=Style.card(this)
        listRow(help,getString(R.string.row_help_title),getString(R.string.row_help_subtitle),null) { showHelp() }
        divider(help)
        listRow(help,getString(R.string.row_test_notification),getString(R.string.row_test_notification_subtitle),null) { testNotification() }
        root.addView(help,LinearLayout.LayoutParams(-1,-2))
        @Suppress("DEPRECATION")
        val version=try { packageManager.getPackageInfo(packageName,0).versionName } catch (_: Exception) { null }
        root.addView(Style.text(this,getString(R.string.main_footer,if(version!=null) getString(R.string.version_suffix,version) else ""),12f,Style.muted).apply {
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
            contentDescription=getString(if(allowed) R.string.perm_granted else R.string.perm_pending,title)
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
        val body=Style.text(this,getString(R.string.help_body),14f,Style.muted).apply {
            setPadding(Style.dp(this@MainActivity,24),Style.dp(this@MainActivity,4),Style.dp(this@MainActivity,24),Style.dp(this@MainActivity,4))
        }
        AlertDialog.Builder(this).setTitle(R.string.row_help_title)
            .setView(ScrollView(this).apply { addView(body) })
            .setPositiveButton(R.string.action_close,null).show()
    }
    private fun rebuildOverlay() { if(ShadeService.instance!=null) startService(Intent(this,ShadeService::class.java).setAction(ShadeService.REBUILD)) }
    private fun explain(title: String, message: String, action: () -> Unit) {
        AlertDialog.Builder(this).setTitle(title).setMessage(message).setNegativeButton(R.string.action_cancel,null).setPositiveButton(R.string.action_continue) { _, _ -> action() }.show()
    }
    private fun testNotification() {
        if(Build.VERSION.SDK_INT>=33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS),4); return
        }
        val nm=getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("test",getString(R.string.test_channel),NotificationManager.IMPORTANCE_DEFAULT))
        val pi=PendingIntent.getActivity(this,2,Intent(this,MainActivity::class.java),PendingIntent.FLAG_IMMUTABLE)
        nm.notify(7102,Notification.Builder(this,"test").setSmallIcon(R.drawable.ic_shade).setContentTitle(getString(R.string.app_name))
            .setContentText(getString(R.string.test_notification_text)).setContentIntent(pi).setAutoCancel(true)
            .addAction(Notification.Action.Builder(null,getString(R.string.test_notification_action),pi).build()).build())
        Style.toast(this,getString(R.string.test_notification_toast))
    }
}
