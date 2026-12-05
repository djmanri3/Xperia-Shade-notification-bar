package dev.retro.xperiashade

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.service.notification.StatusBarNotification

/** Observes sessions through the user's existing notification-listener access. No polling. */
object MediaSessions {
    var revision=0L
        private set
    @android.annotation.SuppressLint("StaticFieldLeak") // Tracker receives applicationContext only and is cleared on listener disconnect.
    private var tracker: Tracker?=null
    fun token(n: Notification): MediaSession.Token? = try {
        if(Build.VERSION.SDK_INT>=33) n.extras.getParcelable(Notification.EXTRA_MEDIA_SESSION,MediaSession.Token::class.java)
        else { @Suppress("DEPRECATION") n.extras.getParcelable(Notification.EXTRA_MEDIA_SESSION) }
    } catch (_: RuntimeException) { null }
    fun isMedia(n: Notification): Boolean = try { token(n)!=null ||
        n.extras.getString("android.template").orEmpty().contains("MediaStyle") ||
        (n.category==Notification.CATEGORY_TRANSPORT && !n.actions.isNullOrEmpty()) } catch (_: RuntimeException) { false }
    private fun changed() { revision++; Events.changed() }
    fun start(c: Context) { stop(); tracker=Tracker(c.applicationContext).also { it.start() } }
    fun stop() { tracker?.stop(); tracker=null; changed() }
    fun notificationsChanged() { tracker?.sync() }
    fun current(c: Context): MediaCardModel? {
        val controllers=tracker?.controllers?.values.orEmpty()
        val selected=controllers.filter { controller ->
            val metadata=controller.metadata
            !metadata?.getString(MediaMetadata.METADATA_KEY_TITLE).isNullOrBlank() ||
                !metadata?.description?.title.isNullOrBlank() ||
                Notifications.visible().any { token(it.notification)==controller.sessionToken }
        }.maxByOrNull { controller ->
            when(controller.playbackState?.state) {
                PlaybackState.STATE_PLAYING -> 4
                PlaybackState.STATE_BUFFERING, PlaybackState.STATE_CONNECTING -> 3
                PlaybackState.STATE_PAUSED -> 2
                else -> 1
            }
        }
        if(selected!=null) {
            val note=Notifications.visible().firstOrNull { token(it.notification)==selected.sessionToken }
                ?: Notifications.visible().firstOrNull { it.packageName==selected.packageName && isMedia(it.notification) }
            return MediaCardModel(c,selected,note)
        }
        val note=Notifications.visible().firstOrNull { isMedia(it.notification) } ?: return null
        val controller=token(note.notification)?.let { try { MediaController(c.applicationContext,it) } catch (_: RuntimeException) { null } }
        return MediaCardModel(c,controller,note)
    }
    private class Tracker(private val c: Context) {
        val controllers=linkedMapOf<MediaSession.Token,MediaController>()
        private val callbacks=mutableMapOf<MediaSession.Token,MediaController.Callback>()
        private val manager=c.getSystemService(MediaSessionManager::class.java)
        private val component=ComponentName(c,NotificationBridge::class.java)
        private val handler=Handler(Looper.getMainLooper())
        private val listener=MediaSessionManager.OnActiveSessionsChangedListener { sync() }
        fun start() {
            try { manager.addOnActiveSessionsChangedListener(listener,component,handler) } catch (_: SecurityException) { }
            sync()
        }
        fun sync() {
            val wanted=linkedMapOf<MediaSession.Token,MediaController>()
            try { manager.getActiveSessions(component).forEach { wanted[it.sessionToken]=controllers[it.sessionToken] ?: it } }
            catch (_: SecurityException) { }
            for(note in Notifications.visible()) {
                val token=token(note.notification) ?: continue
                if(token !in wanted) try { wanted[token]=controllers[token] ?: MediaController(c,token) } catch (_: RuntimeException) { }
            }
            for(token in controllers.keys.toList()) if(token !in wanted) {
                callbacks.remove(token)?.let { controllers[token]?.unregisterCallback(it) }
            }
            for((token,controller) in wanted) if(token !in callbacks) {
                val callback=object: MediaController.Callback() {
                    override fun onMetadataChanged(metadata: MediaMetadata?) { changed() }
                    override fun onPlaybackStateChanged(state: PlaybackState?) { changed() }
                    override fun onSessionDestroyed() {
                        callbacks.remove(token)?.let { controller.unregisterCallback(it) }
                        controllers.remove(token); changed()
                    }
                }
                try { controller.registerCallback(callback,handler); callbacks[token]=callback } catch (_: RuntimeException) { }
            }
            controllers.clear(); controllers.putAll(wanted); changed()
        }
        fun stop() {
            try { manager.removeOnActiveSessionsChangedListener(listener) } catch (_: SecurityException) { }
            callbacks.forEach { (token,callback) -> controllers[token]?.unregisterCallback(callback) }
            callbacks.clear(); controllers.clear(); handler.removeCallbacksAndMessages(null)
        }
    }
}
