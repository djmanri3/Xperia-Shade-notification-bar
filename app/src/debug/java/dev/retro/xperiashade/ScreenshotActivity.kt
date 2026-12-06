package dev.retro.xperiashade

import android.app.*
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.service.notification.StatusBarNotification
import android.view.*
import android.widget.*

/** Documentation fixture. Uses production views with synthetic in-memory notifications.
 * Does not post notifications, read the listener, or alter the user's saved appearance.
 */
class ScreenshotActivity : Activity() {
    private var session: android.media.session.MediaSession?=null
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.BLACK))
        showDemo()
    }
    private fun showDemo() {
        session?.release(); session=null
        val prefs=Prefs(this)
        val oldGrid=prefs.classicGrid; val oldTheme=prefs.theme; val oldBrightness=prefs.brightness
        val panel: PanelView
        try {
            prefs.classicGrid=intent.getBooleanExtra("grid",true)
            prefs.theme=XperiaTheme.SAPPHIRE; prefs.brightness=false
            panel=PanelView(this,{finish()},true)
        } finally { prefs.classicGrid=oldGrid; prefs.theme=oldTheme; prefs.brightness=oldBrightness }
        val root=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setBackgroundColor(Color.BLACK) }
        root.addView(Style.text(this,"DEMOSTRACIÓN · DATOS DE EJEMPLO",11f,Style.muted).apply {
            gravity=Gravity.CENTER; setPadding(0,Style.dp(this@ScreenshotActivity,8),0,Style.dp(this@ScreenshotActivity,8))
        })
        root.addView(panel,LinearLayout.LayoutParams(-1,0,1f))
        setContentView(root)
        window.insetsController?.hide(WindowInsets.Type.systemBars())
        window.insetsController?.systemBarsBehavior=WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        panel.postDelayed({ populate(panel) },250)
    }
    override fun onNewIntent(intent: Intent) { super.onNewIntent(intent); setIntent(intent); showDemo() }
    private fun populate(panel: PanelView) {
        if(!panel.isAttachedToWindow) return
        // The fixture only replaces the example list, never the live notification model.
        val observer=PanelView::class.java.getDeclaredField("observer").apply { isAccessible=true }.get(panel)
        @Suppress("UNCHECKED_CAST")
        Events.remove(observer as () -> Unit)
        (PanelView::class.java.getDeclaredField("handler").apply { isAccessible=true }.get(panel) as android.os.Handler)
            .removeCallbacksAndMessages(null)
        val list=PanelView::class.java.getDeclaredField("list").apply { isAccessible=true }.get(panel) as LinearLayout
        val render=PanelView::class.java.getDeclaredMethod("notification",StatusBarNotification::class.java).apply { isAccessible=true }
        list.removeAllViews()
        session=android.media.session.MediaSession(this,"DocumentationExample").apply {
            setMetadata(android.media.MediaMetadata.Builder()
                .putString(android.media.MediaMetadata.METADATA_KEY_ARTIST,"Xperia Shade · Ejemplo")
                .putString(android.media.MediaMetadata.METADATA_KEY_TITLE,"Canción de demostración").build())
            setPlaybackState(android.media.session.PlaybackState.Builder()
                .setState(android.media.session.PlaybackState.STATE_PAUSED,0,0f)
                .setActions(android.media.session.PlaybackState.ACTION_PLAY or android.media.session.PlaybackState.ACTION_PAUSE or
                    android.media.session.PlaybackState.ACTION_SKIP_TO_PREVIOUS or android.media.session.PlaybackState.ACTION_SKIP_TO_NEXT).build())
        }
        val controller=android.media.session.MediaController(this,session!!.sessionToken)
        list.addView(MediaCardView(this,MediaCardModel(this,controller,null),{}))
        val pending=PendingIntent.getBroadcast(this,9905,Intent(this,DebugReplyReceiver::class.java),PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val reply=Notification.Action.Builder(android.graphics.drawable.Icon.createWithResource(this,R.drawable.ic_shade),"Responder",pending)
            .addRemoteInput(RemoteInput.Builder("message").setLabel("Escribe una respuesta").build()).build()
        val samples=listOf(
            "Proyecto Xperia" to "Las notificaciones de una misma app aparecen agrupadas.",
            "Reunión de equipo" to "La reunión de demostración empieza a las 16:00.",
            "Recordatorio" to "Puedes responder y descartar cada aviso por separado."
        ).mapIndexed { index,(title,text) ->
            val note=Notification.Builder(this,"screenshot-only").setSmallIcon(android.R.drawable.ic_dialog_email)
                .setContentTitle(title).setContentText(text).addAction(reply).build()
            @Suppress("DEPRECATION")
            StatusBarNotification(packageName,packageName,9910+index,null,android.os.Process.myUid(),0,0,note,
                android.os.Process.myUserHandle(),300L-index)
        }
        val group=NotificationGroups.from(samples).single()
        list.addView(NotificationGroupView(this,group,intent.getBooleanExtra("expanded",false),{}, { render.invoke(panel,it) as View }))
        val note=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(Style.dp(this@ScreenshotActivity,16),Style.dp(this@ScreenshotActivity,12),Style.dp(this@ScreenshotActivity,16),Style.dp(this@ScreenshotActivity,12)) }
        note.addView(Style.text(this,"Vista de demostración",16f))
        note.addView(Style.text(this,"Contenido de ejemplo · no son mensajes reales",12f,Style.muted))
        list.addView(note)
    }
    override fun onStart() { super.onStart(); ShadeService.instance?.setPreviewVisible(true) }
    override fun onStop() { super.onStop() }
    override fun onDestroy() { session?.release(); if(isFinishing) ShadeService.instance?.setPreviewVisible(false); super.onDestroy() }
}
