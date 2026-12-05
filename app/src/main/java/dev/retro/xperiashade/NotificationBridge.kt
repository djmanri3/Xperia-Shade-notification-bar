package dev.retro.xperiashade

import android.content.ComponentName
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class NotificationBridge : NotificationListenerService() {
    companion object {
        private var reference=java.lang.ref.WeakReference<NotificationBridge>(null)
        var instance: NotificationBridge?
            get()=reference.get()
            private set(value) { reference=java.lang.ref.WeakReference(value) }
    }
    override fun onListenerConnected() {
        super.onListenerConnected(); instance = this; Notifications.connected = true
        Notifications.entries.clear()
        try { activeNotifications?.forEach { Notifications.entries[it.key] = it } } catch (_: SecurityException) { }
        MediaSessions.start(this)
        Events.changed()
    }
    override fun onNotificationPosted(sbn: StatusBarNotification) {
        Notifications.entries[sbn.key] = sbn; Events.changed()
        if(MediaSessions.isMedia(sbn.notification)) MediaSessions.notificationsChanged()
    }
    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        Notifications.entries.remove(sbn.key); Events.changed()
        if(MediaSessions.isMedia(sbn.notification)) MediaSessions.notificationsChanged()
    }
    override fun onNotificationRankingUpdate(rankingMap: RankingMap) { Events.changed() }
    override fun onListenerDisconnected() {
        MediaSessions.stop()
        instance = null; Notifications.connected = false; Notifications.entries.clear(); Events.changed()
        requestRebind(ComponentName(this, NotificationBridge::class.java))
    }
    override fun onDestroy() {
        MediaSessions.stop()
        instance = null; Notifications.connected = false; Notifications.entries.clear(); Events.changed(); super.onDestroy()
    }
    fun dismiss(sbn: StatusBarNotification): Boolean {
        if(!sbn.isClearable) return false
        return try { cancelNotification(sbn.key); true } catch (_: SecurityException) { false }
    }
    fun dismissAll() { Notifications.visible().filter { it.isClearable }.forEach { dismiss(it) } }
}
