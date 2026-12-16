package dev.retro.xperiashade

import android.app.*
import android.content.*
import android.graphics.*
import android.os.*
import android.provider.Settings
import android.service.notification.StatusBarNotification
import android.text.TextUtils
import android.text.format.DateFormat
import android.view.*
import android.widget.*
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.abs
import android.annotation.SuppressLint

@SuppressLint("ViewConstructor") // Constructed only in code with an explicit close callback.
class PanelView(c: Context, private val close: () -> Unit, private val preview: Boolean = false) :
    LinearLayout(c) {
    private val prefs = Prefs(c)
    private val accent=prefs.theme.color
    private val clock = Style.text(c, "", 34f, Style.accent)
    private val date = Style.text(c, "", 11f)
    private val list = LinearLayout(c).apply { orientation = VERTICAL }
    private val tiles = mutableMapOf<Tile, Pair<GlyphView, TextView>>()
    private val brightness = LinearLayout(c).apply { orientation = HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
    private val observer: () -> Unit = { refresh() }
    private val handler = Handler(Looper.getMainLooper())
    private var updateQueued = false
    private var renderedSignature: String? = null
    private val expandedGroups=mutableSetOf<NotificationGroupKey>()
    private val openDetails=mutableSetOf<String>()
    private var touchActive=false
    private val render: Runnable = Runnable {
        if(!isAttachedToWindow) { updateQueued=false; return@Runnable }
        // Rebuilding detaches every row mid-gesture and silently drops in-flight taps.
        // Keep the queue open and retry until the current touch has finished.
        if(touchActive) { handler.postDelayed(render,80); return@Runnable }
        updateQueued=false
        renderNotifications()
    }
    private val dismissAll: Button
    private val lock = c.getSystemService(KeyguardManager::class.java)
    private lateinit var notificationScroll: ScrollView
    private var dragStartX=0f
    private var dragStartY=0f
    private var dragBase=0f
    private var canCollapse=false
    private var dragging=false
    private var velocity: VelocityTracker?=null
    private var backRegistration: Any?=null
    @android.annotation.TargetApi(33)
    private class BackRegistration(view: View, close: () -> Unit) {
        val callback=android.window.OnBackInvokedCallback { close() }
        val dispatcher=view.findOnBackInvokedDispatcher()
        init { dispatcher?.registerOnBackInvokedCallback(android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT,callback) }
        fun remove() { dispatcher?.unregisterOnBackInvokedCallback(callback) }
    }
    init {
        orientation = VERTICAL; isFocusableInTouchMode = true
        setBackgroundColor(Color.argb(prefs.opacity * 255 / 100, 0, 0, 0))
        val controls = LinearLayout(c).apply { orientation = VERTICAL; setBackgroundColor(Style.quickSettingsBackground) }
        val rows = if(prefs.classicGrid) listOf(Tile.entries.take(5), Tile.entries.drop(5))
            else listOf(listOf(Tile.SOUND, Tile.BLUETOOTH, Tile.WIFI, Tile.DATA, Tile.SETTINGS))
        for(row in rows) {
            val line = LinearLayout(c).apply { orientation = HORIZONTAL }
            row.forEach { tile ->
                val cell = LinearLayout(c).apply {
                    orientation = VERTICAL; gravity = Gravity.CENTER
                    minimumHeight = Style.dp(c, 56); isFocusable = true
                    contentDescription = tile.label
                    background = android.graphics.drawable.StateListDrawable().apply {
                        addState(intArrayOf(android.R.attr.state_pressed), android.graphics.drawable.ColorDrawable(0xff404648.toInt()))
                        addState(intArrayOf(), android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
                    }
                }
                val icon = GlyphView(c, tile).apply { this.accent=this@PanelView.accent }
                val label = Style.text(c, tile.label, 10f).apply { gravity=Gravity.CENTER; maxLines=1 }
                cell.addView(icon, LayoutParams(Style.dp(c,if(prefs.classicGrid) 25 else 24),Style.dp(c,27)))
                if(prefs.classicGrid) cell.addView(label, LayoutParams(-1,Style.dp(c,22)))
                cell.setOnClickListener { QuickSettings.tap(c,tile) { toggleBrightness() }; refreshTiles() }
                cell.setOnLongClickListener {
                    if(tile==Tile.SETTINGS) { close(); c.startActivity(Intent(c,MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                    else QuickSettings.hold(c,tile)
                    true
                }
                tiles[tile] = icon to label
                line.addView(cell, LayoutParams(0,-2,1f))
            }
            controls.addView(line, LayoutParams(-1,-2))
        }
        addView(controls,LayoutParams(-1,-2))
        addView(Style.line(c,0xffc7c7c7.toInt()))
        val header = LinearLayout(c).apply {
            gravity=Gravity.CENTER_VERTICAL; background=Style.gradient(Color.BLACK,0xff141414.toInt())
            setPadding(Style.dp(c,8),0,Style.dp(c,4),0)
        }
        clock.typeface=Style.font(c,"Light")
        clock.setTextColor(accent)
        header.addView(clock,LayoutParams(-2,-2))
        header.addView(date,LayoutParams(0,-2,1f).apply { marginStart=Style.dp(c,8) })
        dismissAll=Style.button(c,context.getString(R.string.dismiss_all)) { NotificationBridge.instance?.dismissAll() }.apply {
            contentDescription=context.getString(R.string.dismiss_all_desc)
            minWidth=0; minimumWidth=0; setPadding(Style.dp(c,10),0,Style.dp(c,10),0); textSize=14f
            setBackgroundColor(Color.TRANSPARENT)
        }
        header.addView(dismissAll,LayoutParams(-2,Style.dp(c,48)))
        addView(header,LayoutParams(-1,Style.dp(c,54)))
        brightness.setPadding(Style.dp(c,12),0,Style.dp(c,12),0)
        brightness.setBackgroundColor(0xff252729.toInt())
        brightness.addView(GlyphView(c,Tile.BRIGHTNESS).apply { lit=true; this.accent=this@PanelView.accent },LayoutParams(Style.dp(c,24),Style.dp(c,24)))
        val slider=SeekBar(c).apply {
            max=245; progress=Settings.System.getInt(c.contentResolver,Settings.System.SCREEN_BRIGHTNESS,128).coerceIn(10,255)-10
            contentDescription=c.getString(R.string.brightness_desc)
            setOnSeekBarChangeListener(object: SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, p: Int, user: Boolean) { if(user && Settings.System.canWrite(c)) QuickSettings.brightness(c,p+10) }
                override fun onStartTrackingTouch(s: SeekBar?) { if(!Settings.System.canWrite(c)) QuickSettings.brightness(c,progress+10) }
                override fun onStopTrackingTouch(s: SeekBar?) { }
            })
        }
        brightness.addView(slider,LayoutParams(0,Style.dp(c,48),1f))
        val auto=Style.button(c,"A") {
            if(Settings.System.canWrite(c)) {
                val mode=Settings.System.getInt(c.contentResolver,Settings.System.SCREEN_BRIGHTNESS_MODE,0)
                Settings.System.putInt(c.contentResolver,Settings.System.SCREEN_BRIGHTNESS_MODE,1-mode); Events.changed()
            } else QuickSettings.brightness(c,128)
        }.apply { contentDescription=c.getString(R.string.auto_brightness_desc) }
        brightness.addView(auto,LayoutParams(Style.dp(c,48),Style.dp(c,48)))
        brightness.visibility=if(prefs.brightness) View.VISIBLE else View.GONE
        addView(brightness,LayoutParams(-1,-2))
        val scroll=ScrollView(c).apply { isFillViewport=false; addView(list); isVerticalScrollBarEnabled=true }
        notificationScroll=scroll
        addView(scroll,LayoutParams(-1,0,1f))
        if(!prefs.classicGrid) {
            val carrier=try { c.getSystemService(android.telephony.TelephonyManager::class.java)?.networkOperatorName.orEmpty() } catch (_: Exception) { "" }
            if(carrier.isNotBlank()) addView(Style.text(c,carrier,12f,Style.muted).apply { gravity=Gravity.CENTER },LayoutParams(-1,Style.dp(c,24)))
        }
        val grip=object: FrameLayout(c) { override fun performClick(): Boolean { super.performClick(); return true } }.apply { setBackgroundColor(0xe8000000.toInt()); contentDescription=c.getString(R.string.close_panel_desc); isFocusable=true }
        grip.addView(object: View(c) {
            val p=Paint(Paint.ANTI_ALIAS_FLAG).apply { color=0xff858585.toInt(); strokeWidth=resources.displayMetrics.density }
            override fun onDraw(canvas: Canvas) {
                val x=width/2f; val y=height/2f
                for(i in -1..1) canvas.drawLine(x-Style.dp(c,12),y+i*Style.dp(c,4),x+Style.dp(c,12),y+i*Style.dp(c,4),p)
            }
        },FrameLayout.LayoutParams(-1,-1))
        grip.setOnClickListener { close() }
        addView(grip,LayoutParams(-1,Style.dp(c,48)))
        isClickable=true
        refresh()
    }
    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        if(event.actionMasked==MotionEvent.ACTION_DOWN) {
            touchActive=true
            velocity?.recycle(); velocity=VelocityTracker.obtain()
        }
        velocity?.addMovement(event)
        val handled=super.dispatchTouchEvent(event)
        if(event.actionMasked==MotionEvent.ACTION_UP || event.actionMasked==MotionEvent.ACTION_CANCEL) {
            touchActive=false
            velocity?.recycle(); velocity=null
        }
        return handled
    }
    private fun containsTouch(view: View, x: Float, y: Float): Boolean {
        val position=IntArray(2); view.getLocationOnScreen(position)
        return view.visibility==View.VISIBLE && x>=position[0] && x<position[0]+view.width &&
            y>=position[1] && y<position[1]+view.height
    }
    private fun touchesEditor(view: View, x: Float, y: Float): Boolean {
        if(!containsTouch(view,x,y)) return false
        if(view is SeekBar || view is EditText) return true
        if(view is ViewGroup) for(i in 0 until view.childCount) if(touchesEditor(view.getChildAt(i),x,y)) return true
        return false
    }
    override fun onInterceptTouchEvent(event: MotionEvent): Boolean {
        when(event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                dragStartX=event.rawX; dragStartY=event.rawY; dragging=false
                // A long list scrolls normally first. At its bottom, an upward drag collapses the shade.
                canCollapse=!touchesEditor(this,event.rawX,event.rawY) &&
                    (!containsTouch(notificationScroll,event.rawX,event.rawY) || !notificationScroll.canScrollVertically(1))
            }
            MotionEvent.ACTION_MOVE -> {
                val dy=event.rawY-dragStartY
                if(canCollapse && dy < -Style.dp(context,12) && -dy>abs(event.rawX-dragStartX)*1.2f) {
                    dragging=true; animate().cancel(); dragBase=translationY
                    parent?.requestDisallowInterceptTouchEvent(true)
                    return true
                }
            }
        }
        return dragging || super.onInterceptTouchEvent(event)
    }
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if(!dragging) return super.onTouchEvent(event)
        val dy=event.rawY-dragStartY
        when(event.actionMasked) {
            MotionEvent.ACTION_MOVE -> translationY=(dragBase+dy).coerceIn(-height.toFloat(),0f)
            MotionEvent.ACTION_UP -> {
                velocity?.computeCurrentVelocity(1000)
                val fling=dy < -Style.dp(context,16) && (velocity?.yVelocity ?: 0f) < -Style.dp(context,600)
                dragging=false; canCollapse=false
                if(dy < -Style.dp(context,48) || fling) close()
                else animate().translationY(0f).setDuration(160).start()
            }
            MotionEvent.ACTION_CANCEL -> {
                dragging=false; canCollapse=false; animate().translationY(0f).setDuration(160).start()
            }
        }
        return true
    }
    fun toggleBrightness() { brightness.visibility=if(brightness.visibility==View.VISIBLE) View.GONE else View.VISIBLE }
    override fun onAttachedToWindow() {
        super.onAttachedToWindow(); touchActive=false; Events.add(observer); refresh()
        if(Build.VERSION.SDK_INT>=33) backRegistration=BackRegistration(this,close)
    }
    override fun onDetachedFromWindow() {
        if(Build.VERSION.SDK_INT>=33) { (backRegistration as? BackRegistration)?.remove(); backRegistration=null }
        Events.remove(observer); handler.removeCallbacksAndMessages(null); updateQueued=false; touchActive=false; super.onDetachedFromWindow()
        velocity?.recycle(); velocity=null
    }
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if(event.keyCode==KeyEvent.KEYCODE_BACK && event.action==KeyEvent.ACTION_UP) { close(); return true }
        return super.dispatchKeyEvent(event)
    }
    fun refresh() {
        clock.text=DateFormat.getTimeFormat(context).format(Date())
        date.text=SimpleDateFormat("EEEE\nd MMMM, yyyy",Locale.getDefault()).format(Date())
        refreshTiles()
        if(!updateQueued) { updateQueued=true; handler.postDelayed(render,80) }
    }
    private fun refreshTiles() {
        tiles.forEach { (tile, pair) ->
            val active=QuickSettings.active(context,tile)
            pair.first.lit=active
            pair.second.setTextColor(if(active) accent else if(tile==Tile.SETTINGS) Color.WHITE else Style.muted)
            if(tile==Tile.SETTINGS) pair.first.accent=Color.WHITE.also { pair.first.lit=true }
            val state=if(tile==Tile.HOTSPOT) context.getString(R.string.tile_hotspot_state) else if(active) context.getString(R.string.tile_state_on) else context.getString(R.string.tile_state_off)
            (pair.first.parent as View).contentDescription=context.getString(R.string.tile_desc,tile.label,state)
        }
    }
    private fun renderNotifications() {
        if(findFocus() is EditText) return
        val signature="${preview}:${Notifications.connected}:${lock.isKeyguardLocked}:${MediaSessions.revision}:" + Notifications.visible().joinToString { "${it.key}:${it.postTime}:${it.notification.hashCode()}" }
        if(signature==renderedSignature) return
        renderedSignature=signature
        // Only currently-visible notifications can have an open detail; drop stale keys.
        openDetails.retainAll(Notifications.visible().map { it.key }.toSet())
        val scrollY=(list.parent as? ScrollView)?.scrollY ?: 0
        list.removeAllViews()
        if(lock.isKeyguardLocked && !preview) { empty(context.getString(R.string.empty_locked)); return }
        if(preview) {
            list.addView(MediaCardView(context,null,close))
            val note=LinearLayout(context).apply {
                orientation=VERTICAL; setPadding(Style.dp(context,18),Style.dp(context,12),Style.dp(context,18),Style.dp(context,12)); setBackgroundColor(Color.BLACK)
            }
            note.addView(Style.text(context,context.getString(R.string.preview_title),18f).apply { typeface=Style.font(context,"Bold") })
            note.addView(Style.text(context,context.getString(R.string.preview_note),14f))
            list.addView(note); empty(context.getString(R.string.preview_empty))
        } else if(!Notifications.connected) {
            empty(context.getString(R.string.need_notifications))
            list.addView(Style.actionButton(context,context.getString(R.string.grant_notifications)) { Launch.settings(context,Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS) })
        } else {
            val media=MediaSessions.current(context)
            if(media!=null) list.addView(MediaCardView(context,media,close))
            val groups=NotificationGroups.from(Notifications.visible().filterNot { media?.matches(it)==true })
            expandedGroups.retainAll(groups.filter { it.items.size>1 }.map { it.key }.toSet())
            groups.forEach { group ->
                if(group.items.size==1) list.addView(notification(group.items.first()))
                else list.addView(NotificationGroupView(context,group,group.key in expandedGroups,
                    { expanded -> if(expanded) expandedGroups.add(group.key) else expandedGroups.remove(group.key) },
                    { notification(it) }))
            }
            if(list.childCount==0) empty(context.getString(R.string.empty_notifications))
        }
        dismissAll.visibility=if(!preview && Notifications.visible().any { it.isClearable }) View.VISIBLE else View.GONE
        if(scrollY>0) (list.parent as? ScrollView)?.post { (list.parent as? ScrollView)?.scrollTo(0,scrollY) }
    }
    private fun empty(message: String) {
        list.addView(Style.text(context,message,13f,0xffb5b5b5.toInt()).apply {
            gravity=Gravity.CENTER; setPadding(Style.dp(context,20),Style.dp(context,25),Style.dp(context,20),Style.dp(context,25))
        })
    }
    internal fun notification(sbn: StatusBarNotification): View {
        val c=context; val n=sbn.notification
        var detail: View?=null
        // openDetails is the source of truth, so a rebuild restores an open detail instead
        // of discarding it (which would undo the tap that opened it).
        fun toggleDetail() {
            val d=detail ?: return
            val show=d.visibility!=View.VISIBLE
            d.visibility=if(show) View.VISIBLE else View.GONE
            if(show) openDetails.add(sbn.key) else openDetails.remove(sbn.key)
        }
        val row=SwipeNotificationLayout(c,sbn.isClearable,
            { NotificationBridge.instance?.dismiss(sbn)==true }, { !Notifications.entries.containsKey(sbn.key) },
            { toggleDetail() }).apply { setBackgroundColor(Color.BLACK) }
        val main=object: LinearLayout(c) { override fun performClick(): Boolean { super.performClick(); return true } }.apply {
            gravity=Gravity.CENTER_VERTICAL; minimumHeight=Style.dp(c,64)
            setPadding(Style.dp(c,14),Style.dp(c,8),Style.dp(c,4),Style.dp(c,8)); isFocusable=true
        }
        val icon=ImageView(c)
        try { icon.setImageDrawable((n.getLargeIcon() ?: n.smallIcon)?.loadDrawable(c)) } catch (_: Exception) { icon.setImageResource(android.R.drawable.ic_dialog_info) }
        main.addView(icon,LayoutParams(Style.dp(c,32),Style.dp(c,32)).apply { marginEnd=Style.dp(c,16) })
        val content=LinearLayout(c).apply { orientation=VERTICAL }
        val appName=try { c.packageManager.getApplicationLabel(c.packageManager.getApplicationInfo(sbn.packageName,0)).toString() } catch (_: Exception) { sbn.packageName }
        val title=n.extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.take(512) ?: appName
        val body=(n.extras.getCharSequence(Notification.EXTRA_TEXT) ?: n.extras.getCharSequence(Notification.EXTRA_BIG_TEXT))?.toString()?.take(4000) ?: ""
        // Chat apps collapse several messages into one notification; summarize how many
        // more stay hidden until the details are opened.
        val extraCount=Conversations.messages(n).size-1
        val more=if(extraCount>0) c.resources.getQuantityString(R.plurals.more_messages,extraCount,extraCount) else null
        content.addView(Style.text(c,title,17f).apply { typeface=Style.font(c,"Bold"); maxLines=2; ellipsize=TextUtils.TruncateAt.END })
        content.addView(Style.text(c,body,13f).apply { maxLines=3; ellipsize=TextUtils.TruncateAt.END })
        if(more!=null) content.addView(Style.text(c,more,12f,Style.muted).apply { maxLines=1; ellipsize=TextUtils.TruncateAt.END })
        main.addView(content,LayoutParams(0,-2,1f))
        main.contentDescription="$appName. $title. $body${if(more!=null) ". $more" else ""}"
        main.setOnClickListener { if(Launch.pending(c,n.contentIntent)) close() }
        row.addView(main,LayoutParams(-1,-2))
        val actions=n.actions.orEmpty()
        val replies=actions.filter { NotificationReply.inputs(it).isNotEmpty() }.associateWith { InlineReplyView(c,it).apply { visibility=View.GONE } }
        replies.forEach { (action,editor) ->
            row.addView(Style.actionButton(c,if(replies.size==1) c.getString(R.string.reply) else action.title?.toString() ?: c.getString(R.string.reply)) { editor.open() })
            row.addView(editor)
        }
        if(actions.isNotEmpty() || sbn.isClearable) {
            val expand=Style.button(c,"⋯").apply { contentDescription=c.getString(R.string.expand_desc,title); setBackgroundColor(Color.TRANSPARENT); minimumHeight=0; minHeight=0; setPadding(0,0,0,0) }
            main.addView(expand,LayoutParams(Style.dp(c,48),Style.dp(c,48)))
            detail=LinearLayout(c).apply { orientation=VERTICAL; visibility=View.GONE; setPadding(Style.dp(c,14),0,Style.dp(c,8),Style.dp(c,4)) }
            if(sbn.key in openDetails) detail.visibility=View.VISIBLE
            // Chat photos arrive either embedded in the notification's extras or, as
            // WhatsApp does, referenced by a locked content URI; for those fall back
            // to the photo the app saved into shared storage (MediaStore), located
            // by package and post time. Render the best available image on top.
            BigPicture.chatPhoto(n,c,sbn.packageName,sbn.postTime)?.let { photo->
                val image=ImageView(c).apply {
                    setImageDrawable(photo); scaleType=ImageView.ScaleType.FIT_CENTER
                    adjustViewBounds=true; maxHeight=Style.dp(c,180)
                    contentDescription=n.extras.getCharSequence(Notification.EXTRA_PICTURE_CONTENT_DESCRIPTION)?.toString()
                }
                detail.addView(image,LayoutParams(-1,-2).apply { topMargin=Style.dp(c,4); bottomMargin=Style.dp(c,8) })
            }
            val full=n.extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.take(8000)
            if(!full.isNullOrBlank()) detail.addView(Style.text(c,full,14f))
            // Chat apps hide the rest of the conversation; show the full history here.
            val conversation=Conversations.messages(n)
            if(conversation.size>1) {
                detail.addView(Style.text(c,c.getString(R.string.conversation_title),12f,Style.muted))
                conversation.forEach { detail.addView(Style.text(c,Conversations.line(c,it),13f).apply { maxLines=3; ellipsize=TextUtils.TruncateAt.END }) }
            }
            val actionLine=LinearLayout(c).apply { orientation=HORIZONTAL }
            for(action in actions) {
                val editor=replies[action]
                val button=Style.actionButton(c,action.title?.toString() ?: c.getString(R.string.action_fallback)) {
                    if(editor!=null) editor.open()
                    else if(Launch.pending(c,action.actionIntent)) close()
                }
                actionLine.addView(button,LayoutParams(-2,-2).apply { marginEnd=Style.dp(c,8) })
            }
            detail.addView(HorizontalScrollView(c).apply { addView(actionLine) })
            if(sbn.isClearable) detail.addView(Style.dismissButton(c,c.getString(R.string.dismiss)) { NotificationBridge.instance?.dismiss(sbn) })
            row.addView(detail)
            expand.setOnClickListener { toggleDetail() }
        }
        row.addView(Style.line(c,0xff303030.toInt()))
        return row
    }
}
