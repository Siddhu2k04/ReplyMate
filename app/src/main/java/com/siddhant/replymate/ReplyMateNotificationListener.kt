package com.siddhant.replymate
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
class ReplyMateNotificationListener:NotificationListenerService(){
 override fun onNotificationPosted(sbn:StatusBarNotification){
  val allowed=setOf("com.whatsapp","com.instagram.android","org.telegram.messenger","com.google.android.gm")
  if(sbn.packageName !in allowed)return
  val e=sbn.notification.extras;val title=e.getCharSequence("android.title")?.toString().orEmpty();val text=(e.getCharSequence("android.bigText")?:e.getCharSequence("android.text"))?.toString().orEmpty()
  if(title.isBlank()||text.isBlank())return
  getSharedPreferences(PREFS,MODE_PRIVATE).edit().putString("title",title.take(120)).putString("message",text.take(1200)).putString("package",sbn.packageName).apply()
 }
 companion object{const val PREFS="replymate_notifications"}
}
