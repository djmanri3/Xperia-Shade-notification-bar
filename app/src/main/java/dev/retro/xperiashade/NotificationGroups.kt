package dev.retro.xperiashade

import android.service.notification.StatusBarNotification

/** Keep profiles separate and preserve the newest-first order supplied by Notifications. */
data class NotificationGroupKey(val packageName: String, val user: android.os.UserHandle)

data class NotificationGroup(val key: NotificationGroupKey, val items: List<StatusBarNotification>)

object NotificationGroups {
    fun from(notifications: List<StatusBarNotification>): List<NotificationGroup> = notifications
        .groupBy { NotificationGroupKey(it.packageName,it.user) }
        .map { (key,items) -> NotificationGroup(key,items) }
}
