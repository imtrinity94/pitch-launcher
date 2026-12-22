package com.imtrinity94.pitch.data

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import android.os.Parcelable
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** What one app has waiting: how many, and the latest in a few words. */
data class Waiting(val count: Int, val text: String, val at: Long)

/** Reads notifications so home can show them. They stay in memory and are never saved or sent. */
class NoteService : NotificationListenerService() {
    private val apps by lazy { Apps(applicationContext) }
    override fun onListenerConnected() { service = this; refresh(); Player.start(this) }
    override fun onListenerDisconnected() { if (service === this) { service = null; state.value = emptyMap(); Player.stop() } }
    override fun onNotificationPosted(sbn: StatusBarNotification?) = refresh()
    override fun onNotificationRemoved(sbn: StatusBarNotification?) = refresh()

    private fun refresh() {
        // Android can drop the connection between the callback and this call.
        val active = runCatching { activeNotifications }.getOrNull() ?: return
        val out = HashMap<String, Waiting>()
        for (s in active) {
            val (count, text) = runCatching { read(s) }.getOrNull() ?: continue
            val k = apps.ownerOf(s.packageName, s.user)
            val old = out[k]
            out[k] = if (old == null) Waiting(count, text, s.postTime) else if (s.postTime > old.at) Waiting(old.count + count, text, s.postTime) else old.copy(count = old.count + count)
        }
        state.value = out
    }

    private fun read(s: StatusBarNotification): Pair<Int, String>? {
        val n = s.notification
        if (s.packageName == packageName || !s.isClearable || n.category in SKIP) return null
        if (n.flags and (Notification.FLAG_GROUP_SUMMARY or Notification.FLAG_ONGOING_EVENT) != 0) return null
        val x = n.extras
        @Suppress("DEPRECATION")
        val chat: Array<Parcelable>? = x.getParcelableArray(Notification.EXTRA_MESSAGES)
        val last = chat?.lastOrNull() as? Bundle
        val who = (x.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE) ?: x.getCharSequence(Notification.EXTRA_TITLE))?.toString()?.trim().orEmpty()
        val text = (last?.getCharSequence("text") ?: x.getCharSequence(Notification.EXTRA_TEXT))?.toString()?.trim().orEmpty()
        if (who.isEmpty() && text.isEmpty()) return null
        val line = listOf(who, text).filter { it.isNotEmpty() }.joinToString(": ").replace(Regex("\\s+"), " ").take(140)
        return maxOf(chat?.size ?: 1, 1) to line
    }

    companion object {
        private val SKIP = setOf(Notification.CATEGORY_TRANSPORT, Notification.CATEGORY_SERVICE, Notification.CATEGORY_PROGRESS, Notification.CATEGORY_CALL, Notification.CATEGORY_SYSTEM)
        private val state = MutableStateFlow<Map<String, Waiting>>(emptyMap())
        private var service: NoteService? = null
        val waiting: StateFlow<Map<String, Waiting>> = state

        fun allowed(c: Context): Boolean = Settings.Secure.getString(c.contentResolver, "enabled_notification_listeners").orEmpty().split(':')
            .any { ComponentName.unflattenFromString(it)?.packageName == c.packageName }

        /** After an update Android sometimes forgets to reconnect. */
        fun nudge(c: Context) { if (service == null && allowed(c)) runCatching { requestRebind(ComponentName(c, NoteService::class.java)) } }
    }
}
