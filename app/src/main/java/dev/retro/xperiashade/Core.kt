package dev.retro.xperiashade

import android.app.*
import android.content.*
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.*
import android.provider.Settings
import android.service.notification.StatusBarNotification
import android.view.*
import android.widget.*

object Style {
    private val fonts=mutableMapOf<String,Typeface>()
    fun font(c: Context, weight: String = "Regular"): Typeface = fonts.getOrPut(weight) {
        Typeface.createFromAsset(c.assets,"fonts/Roboto-$weight.ttf")
    }
    const val quickSettingsBackground = 0xff202020.toInt()
    val accent = Color.rgb(40, 198, 205)
    val main = Color.rgb(27, 29, 30)
    val muted = Color.rgb(181, 185, 186)
    fun dp(c: Context, n: Int) = (n * c.resources.displayMetrics.density + .5f).toInt()
    fun text(c: Context, value: String, size: Float = 16f, color: Int = Color.WHITE) = TextView(c).apply {
        text = value; textSize = size; setTextColor(color); typeface = font(c)
    }
    fun gradient(top: Int = 0xff292b2c.toInt(), bottom: Int = 0xff17191a.toInt()) =
        GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(top, bottom))
    fun line(c: Context, color: Int = 0xff414344.toInt()) = View(c).apply {
        setBackgroundColor(color); layoutParams = LinearLayout.LayoutParams(-1, dp(c, 1))
    }
    /** Dark rounded panel that groups related controls into one visual block. */
    fun card(c: Context) = LinearLayout(c).apply {
        orientation = LinearLayout.VERTICAL
        background = GradientDrawable().apply { setColor(0xff212324.toInt()); cornerRadius = dp(c, 14).toFloat() }
        setPadding(dp(c, 4), dp(c, 4), dp(c, 4), dp(c, 4))
    }
    /** Vertical breathing room between blocks. */
    fun gap(c: Context, height: Int) = Space(c).apply {
        layoutParams = LinearLayout.LayoutParams(1, dp(c, height))
    }
    /** Pressable list row background shared by home-screen rows. */
    fun rowBackground(c: Context) = android.graphics.drawable.StateListDrawable().apply {
        addState(intArrayOf(android.R.attr.state_pressed), android.graphics.drawable.ColorDrawable(0xff2c2e2f.toInt()))
        addState(intArrayOf(), android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
    }
    fun button(c: Context, title: String, action: () -> Unit = {}) = Button(c).apply {
        text = title; isAllCaps = false; setTextColor(Color.WHITE)
        setOnClickListener { action() }; minHeight = dp(c, 48)
    }
    /** Rounded pill with a soft fill, pressed feedback and an accent ripple, for notification actions. */
    private fun chipSurface(c: Context, fill: Int, pressed: Int, ripple: Int): android.graphics.drawable.RippleDrawable {
        fun shape(color: Int)=GradientDrawable().apply { cornerRadius=dp(c,20).toFloat(); setColor(color) }
        val states=android.graphics.drawable.StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_pressed),shape(pressed))
            addState(intArrayOf(),shape(fill))
        }
        return android.graphics.drawable.RippleDrawable(
            android.content.res.ColorStateList.valueOf(Color.argb(56,Color.red(ripple),Color.green(ripple),Color.blue(ripple))), states, null)
    }
    fun actionButton(c: Context, title: String, action: () -> Unit = {}) = button(c,title,action).apply {
        val theme=Prefs(c).theme.color
        typeface=font(c); textSize=14f
        setTextColor(theme)
        background=chipSurface(c,0xff26282a.toInt(),0xff313437.toInt(),theme)
        stateListAnimator=null
        minHeight=dp(c,40); minWidth=dp(c,64)
        setPadding(dp(c,18),0,dp(c,18),0); gravity=Gravity.CENTER
    }
    /** Destructive action button (dismiss a notification), with a red-tinted pill. */
    fun dismissButton(c: Context, title: String, action: () -> Unit = {}) = button(c,title,action).apply {
        typeface=font(c); textSize=14f
        setTextColor(0xffff8a80.toInt())
        background=chipSurface(c,0x33ef5350,0x52ef5350,0xef5350)
        stateListAnimator=null
        minHeight=dp(c,40); minWidth=dp(c,64)
        setPadding(dp(c,18),0,dp(c,18),0); gravity=Gravity.CENTER
    }
    fun toast(c: Context, text: String) = Toast.makeText(c, text, Toast.LENGTH_LONG).show()
}

class Prefs(c: Context) {
    val data = c.getSharedPreferences("xperia", Context.MODE_PRIVATE)
    var enabled: Boolean
        get() = data.getBoolean("enabled", false)
        set(v) { data.edit().putBoolean("enabled", v).apply() }
    var classicGrid: Boolean
        get() = data.getBoolean("grid", true)
        set(v) { data.edit().putBoolean("grid", v).apply() }
    var brightness: Boolean
        get() = data.getBoolean("brightness", false)
        set(v) { data.edit().putBoolean("brightness", v).apply() }
    var showBar: Boolean
        get() = data.getBoolean("bar", true)
        set(v) { data.edit().putBoolean("bar", v).apply() }
    var overSystem: Boolean
        get() = data.getBoolean("overSystem", true)
        set(v) { data.edit().putBoolean("overSystem", v).apply() }
    var transparentBar: Boolean
        get() = data.getBoolean("transparentBar",false)
        set(v) { data.edit().putBoolean("transparentBar",v).apply() }
    var theme: XperiaTheme
        get() = XperiaTheme.fromKey(data.getString("theme",XperiaTheme.SAPPHIRE.key))
        set(v) { data.edit().putString("theme",v.key).apply() }
    var opacity: Int
        get() = data.getInt("opacity", 88)
        set(v) { data.edit().putInt("opacity", v).apply() }
    var transparent: Boolean
        get() = data.getBoolean("transparent", false)
        set(v) { data.edit().putBoolean("transparent", v).apply() }
    var transparentBg: Int
        get() = data.getInt("transparentBg", 0xff1a1c1d.toInt())
        set(v) { data.edit().putInt("transparentBg", v).apply() }
    var hideStatusBar: Boolean
        get() = data.getBoolean("hideStatusBar", false)
        set(v) { data.edit().putBoolean("hideStatusBar", v).apply() }
    // Per-icon visibility of the Xperia strip, configured from IconsActivity.
    // All default to true so existing users keep the classic layout.
    var iconTime: Boolean
        get() = data.getBoolean("iconTime", true)
        set(v) { data.edit().putBoolean("iconTime", v).apply() }
    var iconBattery: Boolean
        get() = data.getBoolean("iconBattery", true)
        set(v) { data.edit().putBoolean("iconBattery", v).apply() }
    var iconSignal: Boolean
        get() = data.getBoolean("iconSignal", true)
        set(v) { data.edit().putBoolean("iconSignal", v).apply() }
    var iconWifi: Boolean
        get() = data.getBoolean("iconWifi", true)
        set(v) { data.edit().putBoolean("iconWifi", v).apply() }
    var iconBluetooth: Boolean
        get() = data.getBoolean("iconBluetooth", true)
        set(v) { data.edit().putBoolean("iconBluetooth", v).apply() }
    var iconAirplane: Boolean
        get() = data.getBoolean("iconAirplane", true)
        set(v) { data.edit().putBoolean("iconAirplane", v).apply() }
    var iconRinger: Boolean
        get() = data.getBoolean("iconRinger", true)
        set(v) { data.edit().putBoolean("iconRinger", v).apply() }
    var iconGps: Boolean
        get() = data.getBoolean("iconGps", true)
        set(v) { data.edit().putBoolean("iconGps", v).apply() }
    var iconSaver: Boolean
        get() = data.getBoolean("iconSaver", true)
        set(v) { data.edit().putBoolean("iconSaver", v).apply() }
    var iconNotifications: Boolean
        get() = data.getBoolean("iconNotifications", true)
        set(v) { data.edit().putBoolean("iconNotifications", v).apply() }
    // Battery display options, configured from IconsActivity.
    // Both keep the classic look by default: percentage outside the icon, fill colored by level.
    var batteryPercentInside: Boolean
        get() = data.getBoolean("batteryPercentInside", false)
        set(v) { data.edit().putBoolean("batteryPercentInside", v).apply() }
    var batteryLevelColor: Boolean
        get() = data.getBoolean("batteryLevelColor", true)
        set(v) { data.edit().putBoolean("batteryLevelColor", v).apply() }
    var side: Int
        get() = data.getInt("side", 0)
        set(v) { data.edit().putInt("side", v).apply() }
    var width: Int
        get() = data.getInt("width", 0)
        set(v) { data.edit().putInt("width", v).apply() }
}

/** Main-thread, process-local only. No notification content is persisted. */
object Events {
    private val handler = Handler(Looper.getMainLooper())
    private val observers = mutableSetOf<() -> Unit>()
    private val dispatch = Runnable { observers.toList().forEach { it() } }
    fun add(fn: () -> Unit) { observers.add(fn) }
    fun remove(fn: () -> Unit) { observers.remove(fn) }
    fun changed() { handler.removeCallbacks(dispatch); handler.postDelayed(dispatch,32) }
}

object Notifications {
    var connected = false
    val entries = linkedMapOf<String, StatusBarNotification>()
    fun visible(): List<StatusBarNotification> = entries.values.filter {
        !(it.packageName == "dev.retro.xperiashade" && it.id == ShadeService.NOTIFICATION_ID) &&
            it.notification.flags and Notification.FLAG_GROUP_SUMMARY == 0
    }.sortedWith(compareByDescending<StatusBarNotification> { MediaSessions.isMedia(it.notification) }.thenByDescending { it.postTime })
    /** Status bar icons: one entry per app, the first notification of each package in display order. */
    fun distinctApps(): List<StatusBarNotification> = visible().distinctBy { it.packageName }
}

object Launch {
    fun settings(c: Context, action: String, data: android.net.Uri? = null) {
        ShadeService.instance?.closePanel(false)
        try { c.startActivity(Intent(action, data).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        catch (_: ActivityNotFoundException) {
            try { c.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            catch (_: Exception) { Style.toast(c, "Este ajuste no está disponible en este dispositivo") }
        } catch (_: SecurityException) { Style.toast(c, "Android ha bloqueado este acceso. Abre Ajustes del sistema.") }
    }
    /** Called only by an explicit notification tap/action, never automatically. */
    fun pending(c: Context, pi: PendingIntent?, fillIn: Intent? = null): Boolean {
        if (pi == null) { Style.toast(c, "Esta notificación no ofrece una acción para abrir"); return false }
        return try {
            val opts = if (Build.VERSION.SDK_INT >= 34) ActivityOptions.makeBasic().apply {
                setPendingIntentBackgroundActivityStartMode(if(Build.VERSION.SDK_INT>=36)
                    ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOW_ALWAYS else ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED)
            }.toBundle() else null
            pi.send(c, 0, fillIn, null, null, null, opts)
            true
        } catch (_: PendingIntent.CanceledException) {
            Style.toast(c, "La acción ya no está disponible"); false
        } catch (_: SecurityException) {
            Style.toast(c, "Android ha bloqueado esta acción; ábrela desde el panel del sistema"); false
        }
    }
    fun panel(c: Context) {
        if (ShadeService.instance != null) ShadeService.instance?.openPanel()
        else c.startActivity(Intent(c, PanelActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
