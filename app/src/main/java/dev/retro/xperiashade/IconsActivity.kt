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
            contentDescription=getString(R.string.action_back); textSize=30f; setBackgroundColor(Color.TRANSPARENT)
        },LinearLayout.LayoutParams(Style.dp(this,56),Style.dp(this,56)))
        header.addView(Style.text(this,getString(R.string.icons_title),25f))
        root.addView(header,LinearLayout.LayoutParams(-1,-2))
        val content=LinearLayout(this).apply {
            orientation=LinearLayout.VERTICAL
            setPadding(Style.dp(this@IconsActivity,16),Style.dp(this@IconsActivity,4),Style.dp(this@IconsActivity,16),Style.dp(this@IconsActivity,24))
        }
        root.addView(ScrollView(this).apply { addView(content) },LinearLayout.LayoutParams(-1,0,1f))
        content.addView(Style.text(this,getString(R.string.icons_intro),13f,Style.muted).apply {
            setPadding(Style.dp(this@IconsActivity,4),Style.dp(this@IconsActivity,10),Style.dp(this@IconsActivity,4),Style.dp(this@IconsActivity,14))
        })
        val card=Style.card(this)
        val counter=Style.text(this,"",13f,Style.accent)
        card.addView(counter,LinearLayout.LayoutParams(-1,-2).apply {
            setMargins(Style.dp(this@IconsActivity,14),Style.dp(this@IconsActivity,10),Style.dp(this@IconsActivity,14),0)
        })
        fun visibleCount()=listOf(prefs.iconTime,prefs.iconBattery,prefs.iconSignal,prefs.iconWifi,prefs.iconBluetooth,prefs.iconAirplane,prefs.iconRinger,prefs.iconGps,prefs.iconSaver,prefs.iconNotifications).count { it }
        fun refresh() { counter.text=getString(R.string.icons_counter,visibleCount()) }
        fun icon(title: String, description: String, value: Boolean, last: Boolean, kind: StripPreview.Kind, apply: (Boolean) -> Unit) {
            val row=LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL; gravity=Gravity.CENTER_VERTICAL }
            val preview=StripPreview(this,kind).apply { on=value }
            row.addView(preview,LinearLayout.LayoutParams(Style.dp(this@IconsActivity,44),Style.dp(this@IconsActivity,44)).apply {
                marginStart=Style.dp(this@IconsActivity,10)
            })
            row.addView(Switch(this).apply {
                text=getString(R.string.icon_row_label,title,description); textSize=16f; setTextColor(Color.WHITE)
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
        icon(getString(R.string.icon_clock),getString(R.string.icon_clock_desc),prefs.iconTime,false,StripPreview.Kind.CLOCK) { prefs.iconTime=it; refresh() }
        icon(getString(R.string.icon_battery),getString(R.string.icon_battery_desc),prefs.iconBattery,false,StripPreview.Kind.BATTERY) { prefs.iconBattery=it; refresh() }
        icon(getString(R.string.icon_signal),getString(R.string.icon_signal_desc),prefs.iconSignal,false,StripPreview.Kind.CELLULAR) { prefs.iconSignal=it; refresh() }
        icon(getString(R.string.icon_wifi),getString(R.string.icon_wifi_desc),prefs.iconWifi,false,StripPreview.Kind.WIFI) { prefs.iconWifi=it; refresh() }
        icon(getString(R.string.icon_bluetooth),getString(R.string.icon_bluetooth_desc),prefs.iconBluetooth,false,StripPreview.Kind.BLUETOOTH) { prefs.iconBluetooth=it; refresh() }
        icon(getString(R.string.icon_airplane),getString(R.string.icon_airplane_desc),prefs.iconAirplane,false,StripPreview.Kind.AIRPLANE) { prefs.iconAirplane=it; refresh() }
        icon(getString(R.string.icon_ringer),getString(R.string.icon_ringer_desc),prefs.iconRinger,false,StripPreview.Kind.SILENT) { prefs.iconRinger=it; refresh() }
        icon(getString(R.string.icon_gps),getString(R.string.icon_gps_desc),prefs.iconGps,false,StripPreview.Kind.GPS) { prefs.iconGps=it; refresh() }
        icon(getString(R.string.icon_saver),getString(R.string.icon_saver_desc),prefs.iconSaver,false,StripPreview.Kind.SAVER) { prefs.iconSaver=it; refresh() }
        icon(getString(R.string.icon_apps),getString(R.string.icon_apps_desc),prefs.iconNotifications,true,StripPreview.Kind.APPS) { prefs.iconNotifications=it; refresh() }
        content.addView(card,LinearLayout.LayoutParams(-1,-2))
        // ---- Opciones de la batería ----
        content.addView(Style.text(this,getString(R.string.icons_battery_options),14f,Style.muted).apply {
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
        batteryCard.addView(Style.text(this,getString(R.string.icons_percent_location),14f,Style.muted).apply {
            setPadding(Style.dp(this@IconsActivity,12),Style.dp(this@IconsActivity,14),Style.dp(this@IconsActivity,12),0)
        })
        batteryCard.addView(select(arrayOf(getString(R.string.percent_outside),getString(R.string.percent_inside)),if(prefs.batteryPercentInside) 1 else 0) {
            prefs.batteryPercentInside=it==1; rebuildStrip()
        },LinearLayout.LayoutParams(-1,-2))
        divider(batteryCard)
        batteryCard.addView(Switch(this).apply {
            text=getString(R.string.battery_color_text)
            textSize=16f; setTextColor(Color.WHITE)
            typeface=Style.font(this@IconsActivity)
            minHeight=Style.dp(this@IconsActivity,68)
            isSingleLine=false
            setPadding(Style.dp(this@IconsActivity,12),Style.dp(this@IconsActivity,8),Style.dp(this@IconsActivity,16),Style.dp(this@IconsActivity,8))
            contentDescription=getString(R.string.battery_color_desc)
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
