package dev.retro.xperiashade

import android.content.*
import android.graphics.*
import android.location.LocationManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.PowerManager
import android.provider.Settings
import android.text.format.DateFormat
import android.view.View
import kotlin.math.min
import android.graphics.drawable.Drawable

class StatusStrip(c: Context, private val showIndicators: Boolean = true) : View(c) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private var battery = 0
    private var percentage="0%"
    private var charging = false
    private var safeLeft = 0
    private var safeRight = 0
    private var cutouts=emptyList<Rect>()
    private var time = ""
    private var transport = 0
    private var generation: String?=null
    private var wifiEnabled=false
    private var bluetoothEnabled=false
    private var airplane=false
    private var ringerMode=AudioManager.RINGER_MODE_NORMAL
    private var gpsEnabled=false
    private var batterySaver=false
    private val path=Path()
    private var icons = emptyList<Drawable>()
    private val typeface = Style.font(c)
    init {
        contentDescription = context.getString(R.string.strip_desc)
        setBackgroundColor(Color.BLACK)
        setOnApplyWindowInsetsListener { _, insets ->
            safeLeft = insets.displayCutout?.safeInsetLeft ?: 0
            safeRight = insets.displayCutout?.safeInsetRight ?: 0
            cutouts=insets.displayCutout?.boundingRects.orEmpty().sortedByDescending { it.right }
            invalidate(); insets
        }
    }
    fun transparent(enabled: Boolean) { setBackgroundColor(if(enabled) Color.TRANSPARENT else Color.BLACK) }
    fun applyBackground() {
        val prefs=Prefs(context)
        when {
            // hideStatusBar keeps an opaque background on purpose: covering the
            // system bar is how its icons are hidden.
            prefs.transparent -> setBackgroundColor(Color.TRANSPARENT)
            !prefs.transparentBar -> setBackgroundColor(prefs.transparentBg)
            // With transparentBar, ShadeService.transparent() decides between black
            // and real transparency depending on the Shizuku connection.
        }
    }
    fun refresh() {
        if(!showIndicators) {
            contentDescription=context.getString(R.string.strip_desc_empty)
            invalidate(); return
        }
        val prefs=Prefs(context)
        time=DateFormat.getTimeFormat(context).format(java.util.Date())
        val cm=context.getSystemService(ConnectivityManager::class.java)
        val net=cm.getNetworkCapabilities(cm.activeNetwork)
        transport=when { net?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)==true -> 1; net?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)==true -> 2; else -> 0 }
        generation=if(transport==2) MobileSignal.generation() else null
        wifiEnabled=QuickSettings.active(context,Tile.WIFI)
        bluetoothEnabled=QuickSettings.active(context,Tile.BLUETOOTH)
        // All four states are readable without any extra permission, matching the app's policy.
        airplane=try { Settings.Global.getInt(context.contentResolver,Settings.Global.AIRPLANE_MODE_ON,0)!=0 } catch (_: Exception) { false }
        ringerMode=context.getSystemService(AudioManager::class.java).ringerMode
        gpsEnabled=try { context.getSystemService(LocationManager::class.java).isProviderEnabled(LocationManager.GPS_PROVIDER) } catch (_: Exception) { false }
        batterySaver=context.getSystemService(PowerManager::class.java).isPowerSaveMode
        // One icon per app: repeated notifications from the same package share a single slot.
        icons=Notifications.distinctApps().take(5).mapNotNull { n ->
            try { n.notification.smallIcon?.loadDrawable(context)?.mutate()?.apply { setTint(Color.WHITE) } } catch (_: Exception) { null }
        }
        val b = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        battery = b?.getIntExtra(BatteryManager.EXTRA_LEVEL, 0)?.let { level ->
            level * 100 / (b.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)) } ?: 0
        charging = b?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0
        percentage="$battery%"
        val signal=if(MobileSignal.inService==false) context.getString(R.string.strip_signal_none) else MobileSignal.level?.let { context.getString(R.string.strip_signal_bars,it) } ?: context.getString(R.string.strip_signal_unavailable)
        val red=generation?.let { context.getString(R.string.strip_network,it) } ?: ""
        val extras=buildList<String> {
            if(airplane && prefs.iconAirplane) add(context.getString(R.string.strip_airplane))
            when(ringerMode) {
                AudioManager.RINGER_MODE_SILENT -> if(prefs.iconRinger) add(context.getString(R.string.strip_silent))
                AudioManager.RINGER_MODE_VIBRATE -> if(prefs.iconRinger) add(context.getString(R.string.strip_vibrate))
            }
            if(gpsEnabled && prefs.iconGps) add(context.getString(R.string.strip_gps))
            if(batterySaver && prefs.iconSaver) add(context.getString(R.string.strip_saver))
        }.joinToString(", ")
        val suffix=if(extras.isEmpty()) "" else ", $extras"
        // The accessibility description only mentions the icons the user kept enabled.
        val shown=buildList<String> {
            if(prefs.iconBattery) add(context.resources.getQuantityString(R.plurals.strip_battery,battery,battery))
            if(prefs.iconWifi) add(context.getString(if(wifiEnabled) R.string.strip_wifi_on else R.string.strip_wifi_off))
            if(prefs.iconBluetooth) add(context.getString(if(bluetoothEnabled) R.string.strip_bluetooth_on else R.string.strip_bluetooth_off))
            if(prefs.iconSignal) add(context.getString(R.string.strip_coverage,"$signal$red"))
        }
        contentDescription = buildString {
            append(context.getString(R.string.strip_prefix))
            if(shown.isNotEmpty()) append(", ").append(shown.joinToString(", "))
            if(suffix.isNotEmpty()) append(suffix)
            append(context.getString(R.string.strip_panel_footer))
        }
        invalidate()
    }
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if(!showIndicators) return
        val d = resources.displayMetrics.density
        val prefs=Prefs(context)
        val size=min(18*d,(height-6*d).coerceAtLeast(2*d))
        val top=(height-size)/2
        applyBackground()
        p.typeface = typeface; p.textSize=min(13*d,size); p.color=Color.WHITE; p.style=Paint.Style.FILL
        val baseline = height/2f - (p.ascent()+p.descent())/2
        var x=width-safeRight-5*d
        fun reserve(w: Float): Float? {
            for(cutout in cutouts) {
                if(cutout.top<height && x-w<cutout.right && x>cutout.left) x=cutout.left-4*d
            }
            if(x-w<safeLeft+3*d) return null
            x-=w; val left=x; x-=4*d; return left
        }
        if(prefs.iconTime) reserve(p.measureText(time))?.let { canvas.drawText(time,it,baseline,p) }
        val bw=size*1.25f; val bh=size*.61f
        val pctInside=prefs.batteryPercentInside
        if(prefs.iconBattery) reserve(bw+2*d)?.let { left ->
            val right=left+bw+2*d
            p.style=Paint.Style.STROKE; p.strokeWidth=d; p.color=Color.WHITE
            canvas.drawRect(left+2*d,height/2f-bh/2,right,height/2f+bh/2,p)
            canvas.drawRect(left,height/2f-2*d,left+2*d,height/2f+2*d,p)
            p.style=Paint.Style.FILL
            p.color=when {
                !prefs.batteryLevelColor -> Color.WHITE
                battery<16 -> 0xffed6464.toInt()
                else -> 0xff75b642.toInt()
            }
            canvas.drawRect(left+4*d,height/2f-bh/2+2*d,left+4*d+(bw-4*d)*battery/100,height/2f+bh/2-2*d,p)
            if(charging) {
                p.color=Color.WHITE
                if(pctInside) { p.textSize=min(7.5f*d,size); canvas.drawText("ϟ",left+4.5f*d,height/2f-(p.ascent()+p.descent())/2,p) }
                else { p.textSize=min(10*d,size); canvas.drawText("ϟ",left+8*d,baseline,p) }
            }
            if(pctInside) {
                // Percentage centered inside the icon, shrunk to fit beside the charging bolt.
                p.color=Color.WHITE
                val areaLeft=left+(if(charging) 9.5f*d else 4*d)
                val areaRight=right-2*d
                var ts=min(7f*d,bh*.62f)
                p.textSize=ts
                var tw=p.measureText(percentage)
                if(tw>areaRight-areaLeft) { ts*=(areaRight-areaLeft)/tw; p.textSize=ts; tw=p.measureText(percentage) }
                canvas.drawText(percentage,areaLeft+((areaRight-areaLeft)-tw)/2,height/2f-(p.ascent()+p.descent())/2,p)
            }
        }
        p.style=Paint.Style.FILL; p.color=Color.WHITE; p.textSize=min(13*d,size)
        if(prefs.iconBattery && !pctInside) reserve(p.measureText(percentage))?.let { canvas.drawText(percentage,it,baseline,p) }
        fun symbol(kind: Int) {
            val left=reserve(size) ?: return
            canvas.save(); canvas.translate(left,top); canvas.scale(size/20f,size/20f)
            p.color=if(kind==1 && transport!=1) 0xff929698.toInt() else Color.WHITE
            when(kind) {
                0 -> StatusGlyphs.cellular(canvas,p,MobileSignal.level,MobileSignal.inService)
                1 -> StatusGlyphs.wifi(canvas,p,path)
                2 -> StatusGlyphs.bluetooth(canvas,p,path)
                3 -> StatusGlyphs.airplane(canvas,p,path)
                4 -> StatusGlyphs.silent(canvas,p,path)
                5 -> StatusGlyphs.vibrate(canvas,p,path)
                6 -> StatusGlyphs.gps(canvas,p,path)
                7 -> StatusGlyphs.batterySaver(canvas,p,path)
            }
            p.color=Color.WHITE
            canvas.restore()
        }
        // Active states only, right after the percentage and before the connectivity icons.
        if(airplane && prefs.iconAirplane) symbol(3)
        if(prefs.iconRinger) when(ringerMode) {
            AudioManager.RINGER_MODE_SILENT -> symbol(4)
            AudioManager.RINGER_MODE_VIBRATE -> symbol(5)
        }
        if(gpsEnabled && prefs.iconGps) symbol(6)
        if(batterySaver && prefs.iconSaver) symbol(7)
        if(prefs.iconSignal && MobileSignal.supported) {
            symbol(0)
            // Xperia-style generation label right beside the signal bars, only while on mobile data.
            generation?.let { g ->
                p.style=Paint.Style.FILL; p.color=Color.WHITE; p.textSize=min(8.5f*d,size*.6f)
                reserve(p.measureText(g))?.let { canvas.drawText(g,it,height/2f-(p.ascent()+p.descent())/2,p) }
            }
        }
        if(wifiEnabled && prefs.iconWifi) symbol(1)
        if(bluetoothEnabled && prefs.iconBluetooth) symbol(2)
        p.style=Paint.Style.FILL
        val visibleIcons=if(prefs.iconNotifications) icons.take(min(5,((x-safeLeft)/(22*d)).toInt().coerceAtLeast(0))) else emptyList()
        var left=safeLeft+5*d
        for(icon in visibleIcons) {
            for(cutout in cutouts) {
                if(cutout.top<height && left<cutout.right && left+16*d>cutout.left) left=cutout.right+5*d
            }
            if(left+size>x) break
            icon.setBounds(left.toInt(),top.toInt(),(left+size).toInt(),(top+size).toInt())
            icon.draw(canvas)
            left+=22*d
        }
    }
    override fun performClick(): Boolean { super.performClick(); return true }
}
