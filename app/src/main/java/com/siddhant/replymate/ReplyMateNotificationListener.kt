package com.siddhant.replymate

import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class ReplyMateNotificationListener : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val allowed = setOf(
            "com.whatsapp",
            "com.whatsapp.w4b",
            "com.instagram.android",
            "org.telegram.messenger",
            "com.google.android.gm"
        )
        if (sbn.packageName !in allowed) return
        if ((sbn.notification.flags and android.app.Notification.FLAG_GROUP_SUMMARY) != 0) return

        val extras = sbn.notification.extras
        val title = extras.getCharSequence("android.title")?.toString().orEmpty()
        var text = (
            extras.getCharSequence("android.bigText")
                ?: extras.getCharSequence("android.text")
                ?: extras.getCharSequence("android.subText")
            )?.toString().orEmpty()

        if (text.isBlank()) {
            val messages = extras.getParcelableArray("android.messages")
            text = messages?.mapNotNull { item ->
                (item as? Bundle)?.getCharSequence("text")?.toString()
            }?.joinToString("\n").orEmpty()
        }

        if (text.isBlank()) return
        val sender = title.ifBlank {
            when (sbn.packageName) {
                "com.whatsapp", "com.whatsapp.w4b" -> "WhatsApp"
                "com.instagram.android" -> "Instagram"
                "org.telegram.messenger" -> "Telegram"
                "com.google.android.gm" -> "Gmail"
                else -> "Message"
            }
        }

        getSharedPreferences(PREFS, MODE_PRIVATE).edit()
            .putString("title", sender.take(120))
            .putString("message", text.take(1200))
            .putString("package", sbn.packageName)
            .putLong("received_at", System.currentTimeMillis())
            .apply()
    }

    companion object {
        const val PREFS = "replymate_notifications"
    }
}
