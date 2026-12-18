package com.siddhant.replymate

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class ReplyMateNotificationListener : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val allowed = setOf(
            "com.whatsapp",
            "com.instagram.android",
            "org.telegram.messenger",
            "com.google.android.gm"
        )
        if (sbn.packageName !in allowed) return
        if ((sbn.notification.flags and android.app.Notification.FLAG_GROUP_SUMMARY) != 0) return

        val extras = sbn.notification.extras
        val title = extras.getCharSequence("android.title")?.toString().orEmpty()
        val text = (
            extras.getCharSequence("android.bigText")
                ?: extras.getCharSequence("android.text")
                ?: extras.getCharSequence("android.subText")
            )?.toString().orEmpty()

        if (title.isBlank() || text.isBlank()) return

        getSharedPreferences(PREFS, MODE_PRIVATE).edit()
            .putString("title", title.take(120))
            .putString("message", text.take(1200))
            .putString("package", sbn.packageName)
            .putLong("received_at", System.currentTimeMillis())
            .apply()
    }

    companion object {
        const val PREFS = "replymate_notifications"
    }
}
