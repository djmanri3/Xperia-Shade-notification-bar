package dev.retro.xperiashade

import android.app.*
import android.content.*
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.os.Bundle
import android.service.notification.StatusBarNotification
import android.telephony.TelephonyManager
import android.view.View
import android.view.MotionEvent
import android.view.WindowInsets
import android.graphics.Insets
import android.media.MediaMetadata
import android.media.Rating
import android.media.session.MediaSession
import android.media.session.MediaController
import android.media.session.PlaybackState
import java.io.File

/** Dependency-free device tests. Run with tools/device-test.sh. */
class SmokeInstrumentation : Instrumentation() {
    override fun onCreate(arguments: Bundle?) { super.onCreate(arguments); start() }
    private fun onMain(block: () -> Unit) {
        var failure: Throwable?=null
        runOnMainSync { try { block() } catch(t: Throwable) { failure=t } }
        failure?.let { throw it }
    }
    override fun onStart() {
        val report=Bundle()
        var count=0
        try {
            onMain {
                val c=targetContext
                // Local Binder fixture: validate connection ownership and restoration without
                // requiring a Shizuku grant or touching the system status bar.
                if(!AdbStatusBar.connected) {
                    var stopped=false; var hidden=false; var attaches=0
                    val bridge=object: IStatusBarBridge.Stub() {
                        override fun attach(client: android.os.IBinder): Boolean { attaches++; return true }
                        override fun setHidden(value: Boolean): Boolean { hidden=value; return true }
                        override fun stop() { hidden=false; stopped=true }
                        override fun destroy() { stop() }
                    }
                    try {
                        check(AdbStatusBar.connect(bridge,"test") && AdbStatusBar.source=="test"); count++
                        check(AdbStatusBar.connect(bridge,"test") && attaches==1); count++
                        check(AdbStatusBar.setHidden(true) && hidden && AdbStatusBar.hidden); count++
                        AdbStatusBar.disconnect("Shizuku")
                        check(AdbStatusBar.connected && !stopped); count++
                        AdbStatusBar.disconnect("test")
                        check(!AdbStatusBar.connected && !hidden && stopped && AdbStatusBar.source==null); count++
                    } finally { AdbStatusBar.disconnect("test") }
                }
                // Group interleaved arrivals by application, keeping profiles separate.
                fun groupedNote(id: Int,pkg: String,user: android.os.UserHandle=android.os.Process.myUserHandle()): StatusBarNotification {
                    val n=Notification.Builder(c,"test").setSmallIcon(R.drawable.ic_shade).setContentTitle("Aviso $id").build()
                    return StatusBarNotification(pkg,pkg,id,null,android.os.Process.myUid(),0,0,n,user,id.toLong())
                }
                val newest=groupedNote(3,c.packageName)
                val other=groupedNote(2,"example.other")
                val older=groupedNote(1,c.packageName)
                val grouped=NotificationGroups.from(listOf(newest,other,older))
                check(grouped.size==2 && grouped[0].items.map { it.id }==listOf(3,1) && grouped[1].items.single().id==2); count++
                val otherProfile=groupedNote(4,c.packageName,android.os.UserHandle.getUserHandleForUid(100000+android.os.Process.myUid()))
                check(NotificationGroups.from(listOf(newest,otherProfile)).size==2); count++
                var expandedState=false; var created=0; var actions=0
                val groupView=NotificationGroupView(c,grouped[0],false,{ expandedState=it }) {
                    created++
                    android.widget.Button(c).apply { text="Synthetic action"; setOnClickListener { actions++ } }
                }
                check(!groupView.expanded && created==0); count++
                val groupHeader=(groupView.getChildAt(0) as android.view.ViewGroup).getChildAt(0)
                groupHeader.performClick()
                check(groupView.expanded && expandedState && created==2); count++
                groupHeader.performAccessibilityAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_COLLAPSE,null)
                check(!groupView.expanded && !expandedState); count++
                groupHeader.performAccessibilityAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_EXPAND,null)
                check(groupView.expanded && created==2); count++
                ((groupView.getChildAt(1) as android.view.ViewGroup).getChildAt(0)).performClick()
                check(actions==1); count++
                // Messaging-style conversations (WhatsApp): a chat collapses several messages
                // into one notification, so the whole history must stay reachable.
                val juan=Person.Builder().setName("Juan").build()
                val ana=Person.Builder().setName("Ana").build()
                val chat=Notification.Builder(c,"test").setSmallIcon(R.drawable.ic_shade).setContentTitle("Juan").setStyle(
                    Notification.MessagingStyle(juan)
                        .addMessage("Hola",1000,juan)
                        .addMessage("¿Qué tal?",2000,ana)
                        .addMessage("Todo bien",3000,juan)).build()
                val parsed=Conversations.messages(chat)
                check(parsed.map { it.text }==listOf("Hola","¿Qué tal?","Todo bien") &&
                    parsed.map { it.sender }==listOf("Juan","Ana","Juan") &&
                    parsed.last().time==3000L) { "Conversation history was not parsed: $parsed" }; count++
                check(Conversations.messages(Notification.Builder(c,"test").setSmallIcon(R.drawable.ic_shade).build()).isEmpty()); count++
                // Chat photos arrive through BigPictureStyle, which the listener only sees as
                // serialized extras; all three carriers (bitmap, Icon, bigLargeIcon) must resolve.
                val photoBitmap=Bitmap.createBitmap(60,40,Bitmap.Config.ARGB_8888)
                fun photoNote(style: Notification.BigPictureStyle)=Notification.Builder(c,"test")
                    .setSmallIcon(R.drawable.ic_shade).setContentTitle("Foto").setStyle(style).build()
                check(BigPicture.photo(photoNote(Notification.BigPictureStyle().bigPicture(photoBitmap)),c)!=null) {
                    "BigPictureStyle bitmap photo was not extracted" }; count++
                check(BigPicture.photo(photoNote(Notification.BigPictureStyle().bigPicture(android.graphics.drawable.Icon.createWithBitmap(photoBitmap))),c)!=null) {
                    "BigPictureStyle icon photo was not extracted" }; count++
                check(BigPicture.photo(photoNote(Notification.BigPictureStyle().bigLargeIcon(photoBitmap)),c)!=null) {
                    "BigPictureStyle bigLargeIcon was not extracted" }; count++
                check(BigPicture.photo(Notification.Builder(c,"test").setSmallIcon(R.drawable.ic_shade).build(),c)==null); count++
                // WhatsApp references photos by content URI inside the messages instead of
                // embedding them; with the URI unreadable and no matching shared media,
                // the chat must not fall back to the avatar (that was the old behavior).
                val photoChat=Notification.Builder(c,"test").setSmallIcon(R.drawable.ic_shade).setContentTitle("Foto")
                    .setLargeIcon(android.graphics.drawable.Icon.createWithBitmap(photoBitmap))
                    .setStyle(Notification.MessagingStyle(juan).addMessage("x",1000,juan)).build()
                photoChat.extras.putParcelableArray(Notification.EXTRA_MESSAGES,arrayOf(Bundle().apply {
                    putCharSequence("text","📷 Foto"); putString("uri","content://nothing/photo.jpg")
                    putString("type","image/jpeg"); putLong("time",1000L) }))
                check(BigPicture.photo(photoChat,c)==null) { "Plain chat message must not yield an embedded photo" }; count++
                check(BigPicture.chatPhoto(photoChat,c,"dev.retro.xperiashade.no.media")==null) {
                    "Unreadable chat photo must not fall back to the avatar" }; count++
                lateinit var chatRow: View
                val panel=PanelView(c,{})
                chatRow=panel.notification(StatusBarNotification(c.packageName,c.packageName,21,null,
                    android.os.Process.myUid(),0,0,chat,android.os.Process.myUserHandle(),3000L))
                // The expanded detail must carry the attached photo next to the row icon.
                val photoRow=panel.notification(StatusBarNotification(c.packageName,c.packageName,22,null,
                    android.os.Process.myUid(),0,0,photoNote(Notification.BigPictureStyle().bigPicture(photoBitmap)),
                    android.os.Process.myUserHandle(),4000L))
                var photoImages=0
                fun countPhotos(view: View) {
                    if(view is android.widget.ImageView && view.drawable!=null) photoImages++
                    if(view is android.view.ViewGroup) for(i in 0 until view.childCount) countPhotos(view.getChildAt(i))
                }
                countPhotos(photoRow)
                check(photoImages>=2) { "Row detail must render the attached photo: images=$photoImages" }; count++
                val thumbRow=panel.notification(StatusBarNotification(c.packageName,c.packageName,23,null,
                    android.os.Process.myUid(),0,0,photoChat,android.os.Process.myUserHandle(),5000L))
                val beforeThumbs=photoImages
                countPhotos(thumbRow)
                check(photoImages-beforeThumbs==1) {
                    "Row detail must not render the avatar as the photo: images=${photoImages-beforeThumbs}" }; count++
                val rendered=mutableListOf<String>()
                fun collect(view: View) {
                    if(view is android.widget.TextView) rendered.add(view.text.toString())
                    if(view is android.view.ViewGroup) for(i in 0 until view.childCount) collect(view.getChildAt(i))
                }
                collect(chatRow)
                val more=c.resources.getQuantityString(R.plurals.more_messages,2,2)
                check(rendered.any { it==more }) { "Row must summarize hidden messages: $rendered" }; count++
                check(rendered.any { it.endsWith("Juan: Hola") } && rendered.any { it.endsWith("Ana: ¿Qué tal?") } &&
                    rendered.any { it.endsWith("Juan: Todo bien") }) { "Details must list the whole conversation: $rendered" }; count++
                // Cover displays can be wider than the old 540 dp cap, especially with
                // a custom density. Compact presets must not leave side gutters there.
                val cover=android.graphics.Rect(0,0,1248,2772)
                check(PanelGeometry.contentWidth(1248,cover,2.25f,0)==1248); count++
                check(PanelGeometry.contentWidth(1248,cover,2.25f,360)==1248); count++
                check(PanelGeometry.contentWidth(2772,android.graphics.Rect(0,0,2772,1248),2.25f,480)==2772); count++
                check(PanelGeometry.contentWidth(2184,android.graphics.Rect(0,0,2184,1968),2.25f,0)==1215); count++
                check(PanelGeometry.contentWidth(2184,android.graphics.Rect(0,0,2184,1968),2.25f,360)==810); count++
                val hiddenNavigation=WindowInsets.Builder()
                    .setInsetsIgnoringVisibility(WindowInsets.Type.navigationBars(),Insets.of(0,0,0,66))
                    .setInsets(WindowInsets.Type.navigationBars(),Insets.NONE)
                    .setVisible(WindowInsets.Type.navigationBars(),false)
                    .build()
                check(PanelGeometry.area(1080,2340,hiddenNavigation,true,2.75f).bottom==2252) {
                    "Hidden gesture bar must still leave its stable navigation area free"
                }; count++
                val buttons=WindowInsets.Builder().setInsetsIgnoringVisibility(WindowInsets.Type.navigationBars(),Insets.of(0,0,0,144)).build()
                check(PanelGeometry.area(1080,2340,buttons,true,3f).bottom==2172); count++
                val sideNavigation=WindowInsets.Builder().setInsetsIgnoringVisibility(WindowInsets.Type.navigationBars(),Insets.of(0,0,144,0)).build()
                check(PanelGeometry.area(2340,1080,sideNavigation,true,3f).right==2196); count++
                check(PanelGeometry.area(1080,2340,WindowInsets.Builder().build(),true,3f).bottom==2244) {
                    "Missing overlay insets must retain a safe fallback area"
                }; count++
                val originalGrid=Prefs(c).classicGrid
                try {
                    for(grid in listOf(true,false)) {
                        Prefs(c).classicGrid=grid
                        for((w,h) in listOf(320 to 720,360 to 640,600 to 720,840 to 360)) {
                            val view=PanelView(c,{},true)
                            view.measure(View.MeasureSpec.makeMeasureSpec(Style.dp(c,w),View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(Style.dp(c,h),View.MeasureSpec.EXACTLY))
                            view.layout(0,0,view.measuredWidth,view.measuredHeight)
                            val bmp=Bitmap.createBitmap(view.width,view.height,Bitmap.Config.ARGB_8888)
                            view.draw(Canvas(bmp)); check(view.width>0 && view.height>0)
                            bmp.recycle(); count++
                        }
                    }
                } finally { Prefs(c).classicGrid=originalGrid }
                // Dispatch through the real ViewGroup/ScrollView hierarchy: body and handle must both close.
                fun drag(startY: Int, endX: Int, endY: Int, cancel: Boolean=false): Boolean {
                    var closed=false
                    val view=PanelView(c,{closed=true},true)
                    view.measure(View.MeasureSpec.makeMeasureSpec(Style.dp(c,360),View.MeasureSpec.EXACTLY),
                        View.MeasureSpec.makeMeasureSpec(Style.dp(c,720),View.MeasureSpec.EXACTLY))
                    view.layout(0,0,view.measuredWidth,view.measuredHeight)
                    val t=android.os.SystemClock.uptimeMillis()
                    fun event(action: Int, x: Int, y: Int, elapsed: Long) {
                        val e=MotionEvent.obtain(t,t+elapsed,action,Style.dp(c,x).toFloat(),Style.dp(c,y).toFloat(),0)
                        view.dispatchTouchEvent(e); e.recycle()
                    }
                    event(MotionEvent.ACTION_DOWN,180,startY,0)
                    event(MotionEvent.ACTION_MOVE,endX,endY,300)
                    event(if(cancel) MotionEvent.ACTION_CANCEL else MotionEvent.ACTION_UP,endX,endY,600)
                    return closed
                }
                check(drag(520,180,300)) { "Upward drag in body did not close shade" }; count++
                check(drag(696,180,480)) { "Upward drag on handle did not close shade" }; count++
                check(!drag(520,180,516)) { "Small movement closed shade" }; count++
                check(!drag(520,300,515)) { "Horizontal movement closed shade" }; count++
                check(!drag(520,180,300,true)) { "Cancelled gesture closed shade" }; count++
                // Hidden indicators must produce an opaque, completely blank mask. A transparent
                // strip would expose the underlying SystemUI clock and connectivity icons.
                val blankStrip=StatusStrip(c,false)
                blankStrip.refresh(); blankStrip.layout(0,0,1080,96)
                val mask=Bitmap.createBitmap(1080,96,Bitmap.Config.ARGB_8888)
                blankStrip.draw(Canvas(mask))
                for(y in 0 until mask.height) for(x in 0 until mask.width)
                    check(mask.getPixel(x,y)==Color.BLACK) { "Hidden strip exposes pixels or draws indicators" }
                mask.recycle(); count++
                // Battery options must keep the classic look by default, and each option
                // must actually change what the strip draws.
                val batteryPrefs=Prefs(c)
                check(!batteryPrefs.batteryPercentInside && batteryPrefs.batteryLevelColor) {
                    "Battery options must default to the classic look" }; count++
                val originalBatteryPrefs=mapOf(
                    "time" to batteryPrefs.iconTime,"battery" to batteryPrefs.iconBattery,
                    "signal" to batteryPrefs.iconSignal,"wifi" to batteryPrefs.iconWifi,
                    "bluetooth" to batteryPrefs.iconBluetooth,"airplane" to batteryPrefs.iconAirplane,
                    "ringer" to batteryPrefs.iconRinger,"gps" to batteryPrefs.iconGps,
                    "saver" to batteryPrefs.iconSaver,"apps" to batteryPrefs.iconNotifications,
                    "inside" to batteryPrefs.batteryPercentInside,"levelColor" to batteryPrefs.batteryLevelColor)
                try {
                    batteryPrefs.iconTime=false; batteryPrefs.iconBattery=true
                    batteryPrefs.iconSignal=false; batteryPrefs.iconWifi=false
                    batteryPrefs.iconBluetooth=false; batteryPrefs.iconAirplane=false
                    batteryPrefs.iconRinger=false; batteryPrefs.iconGps=false
                    batteryPrefs.iconSaver=false; batteryPrefs.iconNotifications=false
                    fun stripBitmap(inside: Boolean, levelColor: Boolean): Bitmap {
                        batteryPrefs.batteryPercentInside=inside; batteryPrefs.batteryLevelColor=levelColor
                        val strip=StatusStrip(c,true)
                        strip.refresh(); strip.layout(0,0,1080,96)
                        val b=Bitmap.createBitmap(1080,96,Bitmap.Config.ARGB_8888)
                        strip.draw(Canvas(b)); return b
                    }
                    val mono=stripBitmap(false,false)
                    for(y in 0 until mono.height) for(x in 0 until mono.width) {
                        val px=mono.getPixel(x,y)
                        check(px!=0xff75b642.toInt() && px!=0xffed6464.toInt()) {
                            "Level colors leaked into the monochrome battery fill" }
                    }
                    mono.recycle(); count++
                    val colored=stripBitmap(false,true)
                    var hasLevelColor=false
                    for(y in 0 until colored.height) for(x in 0 until colored.width) {
                        val px=colored.getPixel(x,y)
                        if(px==0xff75b642.toInt() || px==0xffed6464.toInt()) hasLevelColor=true
                    }
                    check(hasLevelColor) { "The level-colored fill must appear while level colors are on" }; count++
                    val outside=stripBitmap(false,true)
                    val inside=stripBitmap(true,true)
                    var diff=0
                    for(y in 0 until inside.height) for(x in 0 until inside.width)
                        if(inside.getPixel(x,y)!=outside.getPixel(x,y)) diff++
                    check(diff>0) { "Drawing the percentage inside the icon must change the strip" }; count++
                    outside.recycle(); inside.recycle(); colored.recycle()
                } finally {
                    batteryPrefs.iconTime=originalBatteryPrefs["time"]!!
                    batteryPrefs.iconBattery=originalBatteryPrefs["battery"]!!
                    batteryPrefs.iconSignal=originalBatteryPrefs["signal"]!!
                    batteryPrefs.iconWifi=originalBatteryPrefs["wifi"]!!
                    batteryPrefs.iconBluetooth=originalBatteryPrefs["bluetooth"]!!
                    batteryPrefs.iconAirplane=originalBatteryPrefs["airplane"]!!
                    batteryPrefs.iconRinger=originalBatteryPrefs["ringer"]!!
                    batteryPrefs.iconGps=originalBatteryPrefs["gps"]!!
                    batteryPrefs.iconSaver=originalBatteryPrefs["saver"]!!
                    batteryPrefs.iconNotifications=originalBatteryPrefs["apps"]!!
                    batteryPrefs.batteryPercentInside=originalBatteryPrefs["inside"]!!
                    batteryPrefs.batteryLevelColor=originalBatteryPrefs["levelColor"]!!
                }
                for(kind in 0..7) {
                    val b=Bitmap.createBitmap(80,80,Bitmap.Config.ARGB_8888)
                    val canvas=Canvas(b); canvas.scale(4f,4f)
                    val paint=Paint(Paint.ANTI_ALIAS_FLAG).apply { color=Color.WHITE }
                    when(kind) {
                        0 -> StatusGlyphs.wifi(canvas,paint,Path())
                        1 -> StatusGlyphs.bluetooth(canvas,paint,Path())
                        2 -> StatusGlyphs.cellular(canvas,paint,4,true)
                        3 -> StatusGlyphs.airplane(canvas,paint,Path())
                        4 -> StatusGlyphs.silent(canvas,paint,Path())
                        5 -> StatusGlyphs.vibrate(canvas,paint,Path())
                        6 -> StatusGlyphs.gps(canvas,paint,Path())
                        7 -> StatusGlyphs.batterySaver(canvas,paint,Path())
                    }
                    for(i in 0..79) check(Color.alpha(b.getPixel(i,0))==0 && Color.alpha(b.getPixel(i,79))==0 &&
                        Color.alpha(b.getPixel(0,i))==0 && Color.alpha(b.getPixel(79,i))==0) { "Status icon $kind touches its viewport edge" }
                    if(kind==0) check(Color.alpha(b.getPixel(40,66))>0) { "Wi-Fi dot missing" }
                    if(kind==2) check(Color.alpha(b.getPixel(13,60))>0) { "Cellular bar missing" }
                    b.recycle(); count++
                }
                // Generation labels are pure NETWORK_TYPE_* mappings; unknown or Wi-Fi types stay unlabeled.
                check(MobileSignal.generationOf(TelephonyManager.NETWORK_TYPE_GPRS)=="2G" &&
                    MobileSignal.generationOf(TelephonyManager.NETWORK_TYPE_EDGE)=="2G" &&
                    MobileSignal.generationOf(TelephonyManager.NETWORK_TYPE_UMTS)=="3G" &&
                    MobileSignal.generationOf(TelephonyManager.NETWORK_TYPE_HSPAP)=="3G" &&
                    MobileSignal.generationOf(TelephonyManager.NETWORK_TYPE_LTE)=="4G" &&
                    MobileSignal.generationOf(TelephonyManager.NETWORK_TYPE_NR)=="5G" &&
                    MobileSignal.generationOf(TelephonyManager.NETWORK_TYPE_IWLAN)==null &&
                    MobileSignal.generationOf(TelephonyManager.NETWORK_TYPE_UNKNOWN)==null &&
                    MobileSignal.generationOf(null)==null); count++
                for(tile in Tile.entries) {
                    val v=GlyphView(c,tile).apply { lit=true }
                    v.layout(0,0,64,64)
                    val b=Bitmap.createBitmap(64,64,Bitmap.Config.ARGB_8888)
                    v.draw(Canvas(b)); b.recycle(); count++
                    QuickSettings.active(c,tile)
                }
                val old=Notifications.entries.toMap()
                try {
                    Notifications.entries.clear()
                    fun note(id: Int, time: Long, flags: Int=0, pkg: String=c.packageName): StatusBarNotification {
                        val n=Notification.Builder(c,"test").setSmallIcon(R.drawable.ic_shade).setContentTitle("Test").build().apply { this.flags=flags }
                        return StatusBarNotification(pkg,pkg,id,null,android.os.Process.myUid(),0,0,n,android.os.Process.myUserHandle(),time)
                    }
                    val one=note(1,100); val two=note(2,200); val summary=note(3,300,Notification.FLAG_GROUP_SUMMARY); val own=note(ShadeService.NOTIFICATION_ID,400)
                    listOf(one,two,summary,own).forEach { Notifications.entries[it.key]=it }
                    check(Notifications.visible().map { it.id }==listOf(2,1)); count++
                    Notifications.entries.remove(two.key); check(Notifications.visible().size==1); count++
                    check(!Notifications.visible().any { it.notification.flags and Notification.FLAG_GROUP_SUMMARY!=0 }); count++
                    // The strip shows one icon per app, even with several notifications from the same package.
                    val dupA=note(6,500,pkg="com.dup.a"); val dupB=note(7,600,pkg="com.dup.a"); val dupOther=note(8,700,pkg="com.dup.b")
                    listOf(dupA,dupB,dupOther).forEach { Notifications.entries[it.key]=it }
                    check(Notifications.visible().size==4); count++
                    check(Notifications.distinctApps().map { it.id }==listOf(8,7,1)) { "The status bar must show one icon per app" }; count++
                    listOf(dupA,dupB,dupOther).forEach { Notifications.entries.remove(it.key) }
                    val sortingSession=MediaSession(c,"XperiaShadeSortingTest")
                    try {
                        val media=Notification.Builder(c,"test").setSmallIcon(R.drawable.ic_shade).setContentTitle("Media")
                            .setStyle(Notification.MediaStyle().setMediaSession(sortingSession.sessionToken)).build()
                        val mediaNote=StatusBarNotification(c.packageName,c.packageName,4,null,android.os.Process.myUid(),0,0,media,android.os.Process.myUserHandle(),1L)
                        Notifications.entries[mediaNote.key]=mediaNote
                        check(Notifications.visible().first().id==4) { "Older media notification must precede newer ordinary notifications" }; count++
                        val newer=note(5,10000); Notifications.entries[newer.key]=newer
                        check(Notifications.visible().first().id==4 && Notifications.visible()[1].id==5); count++
                    } finally { sortingSession.release() }
                } finally { Notifications.entries.clear(); Notifications.entries.putAll(old) }
            }
            // Inactive, private session: exercises real MediaController commands without controlling the user's player.
            var fixture: MediaSession?=null
            var fixtureController: MediaController?=null
            val calls=java.util.concurrent.ConcurrentHashMap<String,Boolean>()
            try {
                onMain {
                    fixture=MediaSession(targetContext,"XperiaShadeMediaCardTest").apply {
                        setCallback(object: MediaSession.Callback() {
                            override fun onPlay() { calls["play"]=true }
                            override fun onPause() { calls["pause"]=true }
                            override fun onSkipToPrevious() { calls["previous"]=true }
                            override fun onSkipToNext() { calls["next"]=true }
                            override fun onSetRating(rating: Rating) { calls["favorite"]=rating.hasHeart() }
                        },android.os.Handler(android.os.Looper.getMainLooper()))
                        setRatingType(Rating.RATING_HEART)
                        setMetadata(MediaMetadata.Builder().putString(MediaMetadata.METADATA_KEY_ARTIST,"Artista de prueba")
                            .putString(MediaMetadata.METADATA_KEY_TITLE,"Canción de prueba")
                            .putRating(MediaMetadata.METADATA_KEY_USER_RATING,Rating.newHeartRating(false)).build())
                        setPlaybackState(PlaybackState.Builder().setState(PlaybackState.STATE_PAUSED,0,1f)
                            .setActions(PlaybackState.ACTION_PLAY or PlaybackState.ACTION_PAUSE or PlaybackState.ACTION_SKIP_TO_PREVIOUS or
                                PlaybackState.ACTION_SKIP_TO_NEXT or PlaybackState.ACTION_SET_RATING).build())
                    }
                    fixtureController=MediaController(targetContext,fixture!!.sessionToken)
                }
                waitForIdleSync()
                onMain {
                    val model=MediaCardModel(targetContext,fixtureController,null)
                    check(model.artist=="Artista de prueba" && model.title=="Canción de prueba"); count++
                    check(!model.playing && !model.favorite && MediaCommand.entries.all { model.supported(it) }); count++
                    for(width in listOf(320,600)) {
                        val card=MediaCardView(targetContext,model,{})
                        card.measure(View.MeasureSpec.makeMeasureSpec(Style.dp(targetContext,width),View.MeasureSpec.EXACTLY),
                            View.MeasureSpec.makeMeasureSpec(Style.dp(targetContext,200),View.MeasureSpec.AT_MOST))
                        card.layout(0,0,card.measuredWidth,card.measuredHeight)
                        val b=Bitmap.createBitmap(card.width,card.height,Bitmap.Config.ARGB_8888)
                        card.draw(Canvas(b)); b.recycle(); count++
                        if(width==320) {
                            fun clickControls(view: View) {
                                if(view is MediaControlButton) check(view.performClick())
                                else if(view is android.view.ViewGroup) for(i in 0 until view.childCount) clickControls(view.getChildAt(i))
                            }
                            clickControls(card)
                        }
                    }
                }
                repeat(30) { if(calls.keys.containsAll(listOf("play","previous","next","favorite"))) return@repeat; Thread.sleep(50) }
                check(listOf("play","previous","next","favorite").all { calls[it]==true }) { "Media card did not deliver commands: $calls" }; count++
                onMain {
                    fixture!!.setPlaybackState(PlaybackState.Builder().setState(PlaybackState.STATE_PLAYING,0,1f)
                        .setActions(PlaybackState.ACTION_PAUSE).build())
                }
                waitForIdleSync()
                onMain {
                    val model=MediaCardModel(targetContext,fixtureController,null)
                    check(model.playing && !model.supported(MediaCommand.NEXT) && model.execute(MediaCommand.PLAY_PAUSE)); count++
                }
                repeat(30) { if(calls["pause"]==true) return@repeat; Thread.sleep(50) }
                check(calls["pause"]==true) { "Pause command did not reach session" }; count++
            } finally { onMain { fixture?.release() } }
            val activity=startActivitySync(Intent(targetContext,MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            waitForIdleSync()
            onMain { check(!activity.isFinishing); activity.finish() }; count++
            val shizukuActivity=startActivitySync(Intent(targetContext,ShizukuActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            waitForIdleSync()
            onMain { check(!shizukuActivity.isFinishing); shizukuActivity.finish() }; count++
            val panelActivity=startActivitySync(Intent(targetContext,PanelActivity::class.java).putExtra("preview",true).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            waitForIdleSync()
            onMain { check(!panelActivity.isFinishing) }; count++
            // Attached rows: a swipe must cancel child clicks, await system acknowledgement,
            // and preserve permanent notifications. All fixtures belong to this test app.
            var dismissals=0; var taps=0; var expansions=0
            lateinit var swipeRow: SwipeNotificationLayout
            fun mountRow(clearable: Boolean, accepted: Boolean=true) {
                onMain {
                    swipeRow=SwipeNotificationLayout(panelActivity,clearable,{ dismissals++; accepted },{true },{ expansions++ })
                    swipeRow.addView(android.widget.Button(panelActivity).apply {
                        text="Synthetic notification"; setOnClickListener { taps++ }
                    },android.widget.LinearLayout.LayoutParams(-1,180))
                    val scroll=android.widget.ScrollView(panelActivity).apply { addView(swipeRow) }
                    panelActivity.setContentView(scroll)
                }
                waitForIdleSync()
                var laidOut=false
                repeat(40) {
                    onMain { laidOut=swipeRow.isAttachedToWindow && swipeRow.width>0 && swipeRow.height>0 }
                    if(!laidOut) Thread.sleep(50)
                }
                check(laidOut) { "Notification fixture was not laid out" }
            }
            fun rowGesture(endX: Float, endY: Float=60f, cancel: Boolean=false) {
                onMain {
                    val parent=swipeRow.parent as View
                    val t=android.os.SystemClock.uptimeMillis()
                    fun send(a: Int,x: Float,y: Float,ms: Long) {
                        val e=MotionEvent.obtain(t,t+ms,a,x,y,0); parent.dispatchTouchEvent(e); e.recycle()
                    }
                    send(MotionEvent.ACTION_DOWN,100f,60f,0)
                    send(MotionEvent.ACTION_MOVE,endX, endY,120)
                    send(if(cancel) MotionEvent.ACTION_CANCEL else MotionEvent.ACTION_UP,endX,endY,240)
                }
                Thread.sleep(350); waitForIdleSync()
            }
            /** Two fingers land and slide together by `shift` pixels; below slop it must not fire. */
            fun multiRowGesture(shift: Float) {
                onMain {
                    val parent=swipeRow.parent as View
                    val t=android.os.SystemClock.uptimeMillis()
                    val props=arrayOf(MotionEvent.PointerProperties(),MotionEvent.PointerProperties())
                    props[0].apply { id=0; toolType=MotionEvent.TOOL_TYPE_FINGER }
                    props[1].apply { id=1; toolType=MotionEvent.TOOL_TYPE_FINGER }
                    val coords=arrayOf(MotionEvent.PointerCoords(),MotionEvent.PointerCoords())
                    fun send(a: Int,x0: Float,y0: Float,x1: Float,y1: Float,ms: Long) {
                        coords[0].apply { x=x0; y=y0; pressure=1f }
                        coords[1].apply { x=x1; y=y1; pressure=1f }
                        val e=MotionEvent.obtain(t,t+ms,a,2,props,coords,0,0,1f,1f,0,0,0,0)
                        parent.dispatchTouchEvent(e); e.recycle()
                    }
                    // Pointer index bits are required: without them the framework reads
                    // every pointer event as pointer 0 and strips the second finger.
                    send(MotionEvent.ACTION_DOWN,100f,60f,260f,60f,0)
                    send(MotionEvent.ACTION_POINTER_DOWN or (1 shl MotionEvent.ACTION_POINTER_INDEX_SHIFT),100f,60f,260f,60f,40)
                    send(MotionEvent.ACTION_MOVE,100f-shift,60f,260f-shift,60f,120)
                    send(MotionEvent.ACTION_POINTER_UP or (1 shl MotionEvent.ACTION_POINTER_INDEX_SHIFT),100f-shift,60f,260f-shift,60f,200)
                    send(MotionEvent.ACTION_UP,100f-shift,60f,260f-shift,60f,240)
                }
                Thread.sleep(150); waitForIdleSync()
            }
            fun awaitUi(condition: () -> Boolean): Boolean {
                repeat(40) {
                    var ready=false; onMain { ready=condition() }
                    if(ready) return true
                    Thread.sleep(50)
                }
                return false
            }
            mountRow(true); rowGesture(100f)
            check(taps==1 && dismissals==0) { "Tap must open without dismissing: taps=$taps dismissals=$dismissals width=${swipeRow.width} height=${swipeRow.height}" }; count++
            rowGesture(900f)
            check(taps==1 && dismissals==1) { "Right swipe must dismiss without opening" }; count++
            mountRow(true); rowGesture(-700f)
            check(dismissals==2 && taps==1) { "Left swipe must dismiss without opening" }; count++
            mountRow(false); rowGesture(900f)
            check(dismissals==2) { "Permanent notification was dismissed" }; count++
            mountRow(true); rowGesture(900f,cancel=true)
            check(dismissals==2) { "Cancelled swipe dismissed a notification" }; count++
            mountRow(true,false); rowGesture(900f)
            check(awaitUi { swipeRow.alpha==1f && swipeRow.translationX==0f }) { "Rejected cancellation left a hidden row" }; count++
            mountRow(true); multiRowGesture(2f)
            onMain { check(expansions==0 && dismissals==3) { "A tiny two-finger move must not expand or dismiss: expansions=$expansions dismissals=$dismissals taps=$taps" } }; count++
            multiRowGesture(60f)
            onMain { check(expansions==1 && dismissals==3 && taps==1) { "Two-finger gesture must expand exactly once: expansions=$expansions dismissals=$dismissals taps=$taps" } }; count++
            rowGesture(900f)
            check(expansions==1 && dismissals==4) { "One-finger swipe must still dismiss after expanding: expansions=$expansions dismissals=$dismissals" }; count++
            val first=RemoteInput.Builder("message").setLabel("Mensaje").build()
            val second=RemoteInput.Builder("other").setLabel("Otro campo").build()
            val fill=NotificationReply.intent(arrayOf(first,second),mapOf("message" to "prueba local", "other" to "segundo"))
            val extracted=RemoteInput.getResultsFromIntent(fill)!!
            check(extracted.getCharSequence("message")=="prueba local" && extracted.getCharSequence("other")=="segundo"); count++
            val receiver=PendingIntent.getBroadcast(targetContext,990,Intent(targetContext,DebugReplyReceiver::class.java),PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            val replyAction=Notification.Action.Builder(android.graphics.drawable.Icon.createWithResource(targetContext,R.drawable.ic_shade),"Responder",receiver).addRemoteInput(first).build()
            lateinit var replyView: InlineReplyView
            onMain {
                DebugReplyReceiver.results=null
                replyView=InlineReplyView(panelActivity,replyAction)
                panelActivity.setContentView(replyView); replyView.open()
                val editor=replyView.getChildAt(0) as android.widget.EditText
                editor.setText("respuesta sintética local")
                check(DebugReplyReceiver.results==null) { "Typing must never send a reply" }; count++
                (replyView.getChildAt(1) as android.widget.Button).performClick()
            }
            Thread.sleep(250); waitForIdleSync()
            onMain { check(DebugReplyReceiver.results?.getCharSequence("message")=="respuesta sintética local") { "RemoteInput did not reach local receiver" }; count++ }
            val access=targetContext.getSystemService(NotificationManager::class.java).isNotificationListenerAccessGranted(ComponentName(targetContext,NotificationBridge::class.java))
            if(access) {
                onMain { android.service.notification.NotificationListenerService.requestRebind(ComponentName(targetContext,NotificationBridge::class.java)) }
                fun awaitCondition(condition: () -> Boolean): Boolean {
                    repeat(200) {
                        var ok=false; onMain { ok=condition() }
                        if(ok) return true
                        Thread.sleep(100)
                    }
                    return false
                }
                check(awaitCondition { Notifications.connected }) { "Listener did not connect" }; count++
                val shellOutput=uiAutomation.executeShellCommand("cmd notification post -t XperiaShadeIntegration xperia-integration pipeline-test").use {
                    android.os.ParcelFileDescriptor.AutoCloseInputStream(it).readBytes().decodeToString()
                }
                check(shellOutput.contains("posting for user")) { "Test notification command failed: $shellOutput" }
                var testNote: StatusBarNotification?=null
                check(awaitCondition {
                    testNote=Notifications.visible().firstOrNull { it.packageName=="com.android.shell" && it.tag=="xperia-integration" }
                    testNote!=null
                }) { "Synthetic system notification was not delivered" }; count++
                check(testNote!!.notification.extras.getCharSequence(Notification.EXTRA_TITLE).toString()=="XperiaShadeIntegration"); count++
                onMain { NotificationBridge.instance!!.dismiss(testNote!!) }
                check(awaitCondition { !Notifications.entries.containsKey(testNote!!.key) }) { "Dismissal not confirmed by system listener" }; count++
            }
            val monitor=addMonitor(MainActivity::class.java.name,null,false)
            val pending=PendingIntent.getActivity(targetContext,810,Intent(targetContext,MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),PendingIntent.FLAG_IMMUTABLE)
            onMain { check(Launch.pending(targetContext,pending)) }
            val opened=waitForMonitorWithTimeout(monitor,5000)
            removeMonitor(monitor)
            check(opened!=null) { "PendingIntent did not open activity" }; count++
            onMain { opened?.finish() }
            onMain { if(!panelActivity.isFinishing) panelActivity.finish() }
            report.putString("stream","PASS: $count checks (layouts, all glyphs, generation mapping, notification ordering/filtering, big picture photos, activities${if(access) ", live listener receipt, PendingIntent and dismissal" else "; live listener skipped: access not granted"}).\n")
            report.putInt("checks",count); finish(Activity.RESULT_OK,report)
        } catch(t: Throwable) {
            report.putString("stream","FAIL after $count checks: ${t.stackTraceToString()}"); finish(Activity.RESULT_CANCELED,report)
        }
    }
}
