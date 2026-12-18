package com.esli.aurahome.notifications

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Counts active, non-ongoing notifications per app.
 * Android requires the user to grant Notification access before this service can run.
 */
class NotificationBadgeService : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        synchronized(lock) {
            keys.clear()
            val current = runCatching { activeNotifications }.getOrNull().orEmpty()
            for (notification in current) addLocked(notification)
        }
        publish()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        synchronized(lock) { keys.clear() }
        publish()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val posted = sbn ?: return
        if (!isCountable(posted)) return
        synchronized(lock) { addLocked(posted) }
        publish()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        val removed = sbn ?: return
        val changed = synchronized(lock) {
            val set = keys[removed.packageName] ?: return@synchronized false
            set.remove(removed.key)
            if (set.isEmpty()) keys.remove(removed.packageName)
            true
        }
        if (changed) publish()
    }

    private fun addLocked(sbn: StatusBarNotification) {
        if (!isCountable(sbn)) return
        keys.getOrPut(sbn.packageName) { mutableSetOf() }.add(sbn.key)
    }

    private fun isCountable(sbn: StatusBarNotification): Boolean {
        if (sbn.packageName == packageName) return false
        if (sbn.isOngoing) return false
        val notification = sbn.notification ?: return false
        if (notification.flags and Notification.FLAG_GROUP_SUMMARY != 0) return false
        return true
    }

    private fun publish() {
        val snapshot = synchronized(lock) {
            keys.mapValues { (_, values) -> values.size.coerceAtMost(99) }
        }
        badges.value = snapshot
    }

    companion object {
        private val lock = Any()
        private val keys = mutableMapOf<String, MutableSet<String>>()

        /** packageName -> unread notification count, capped at 99 per app. */
        val badges = MutableStateFlow<Map<String, Int>>(emptyMap())
    }
}
