package com.example.system

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class BridgedNotification(
    val key: String,
    val packageName: String,
    val title: String,
    val text: String,
    val postedAt: Long
)

object SvNotificationBridge {
    private val _connected = MutableStateFlow(false)
    val connected: StateFlow<Boolean> = _connected.asStateFlow()

    private val _notifications = MutableStateFlow<List<BridgedNotification>>(emptyList())
    val notifications: StateFlow<List<BridgedNotification>> = _notifications.asStateFlow()

    fun setConnected(connected: Boolean) {
        _connected.value = connected
        if (!connected) _notifications.value = emptyList()
    }

    fun updateAll(items: List<BridgedNotification>) {
        _notifications.value = items.take(20)
    }
}

class SvNotificationListener : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        SvNotificationBridge.setConnected(true)
        refreshSnapshot()
    }

    override fun onListenerDisconnected() {
        SvNotificationBridge.setConnected(false)
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        refreshSnapshot()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        refreshSnapshot()
    }

    private fun refreshSnapshot() {
        runCatching {
            val active = activeNotifications ?: return
            val mapped = active.map { sbn ->
                val extras = sbn.notification.extras
                val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
                val text = extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
                BridgedNotification(
                    key = sbn.key,
                    packageName = sbn.packageName,
                    title = title.ifBlank { sbn.packageName },
                    text = text,
                    postedAt = sbn.postTime
                )
            }.sortedByDescending { it.postedAt }
            SvNotificationBridge.updateAll(mapped)
        }
    }
}
