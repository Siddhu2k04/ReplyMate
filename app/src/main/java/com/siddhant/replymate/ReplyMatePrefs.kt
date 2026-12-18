package com.siddhant.replymate
import android.content.Context
object ReplyMatePrefs {
 private const val P = "replymate_settings"
 fun groq(c:Context)=c.getSharedPreferences(P,0).getString("groq",ApiConfig.GROQ_KEY).orEmpty()
 fun gemini(c:Context)=c.getSharedPreferences(P,0).getString("gemini",ApiConfig.GEMINI_KEY).orEmpty()
 fun provider(c:Context)=c.getSharedPreferences(P,0).getString("provider","AUTO").orEmpty()
 fun mood(c:Context)=c.getSharedPreferences(P,0).getString("mood","Friendly").orEmpty()
 fun save(c:Context,g:String,gm:String,p:String,m:String){c.getSharedPreferences(P,0).edit().putString("groq",g.trim()).putString("gemini",gm.trim()).putString("provider",p).putString("mood",m).apply()}
}
