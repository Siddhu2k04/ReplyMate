package com.siddhant.replymate
import android.inputmethodservice.InputMethodService
import android.graphics.Color
import android.view.View
import android.view.Gravity
import android.view.inputmethod.EditorInfo
import android.widget.*
import android.os.Handler
import android.os.Looper
import kotlin.concurrent.thread
class ReplyMateImeService:InputMethodService(){
 private var selectedMood="Friendly";private var box:LinearLayout?=null
 override fun onCreateInputView():View{
  val root=LinearLayout(this).apply{orientation=1;setPadding(5,5,5,6);setBackgroundColor(Color.rgb(235,240,248))}
  root.addView(TextView(this).apply{text="ReplyMate AI • AI reply suggestions";textSize=14f;setTextColor(Color.rgb(20,33,61));setPadding(7,6,7,6)})
  val moods=LinearLayout(this).apply{orientation=0};listOf("Friendly","Funny","Caring","Professional","Flirty").forEach{m->moods.addView(Button(this).apply{text=m;textSize=9f;isAllCaps=false;setOnClickListener{selectedMood=m;generate()}},LinearLayout.LayoutParams(0,42,1f))};root.addView(moods)
  box=LinearLayout(this).apply{orientation=1;setPadding(2,2,2,4)};root.addView(box)
  listOf("qwertyuiop","asdfghjkl","zxcvbnm").forEach{row->val line=LinearLayout(this).apply{gravity=Gravity.CENTER};row.forEach{ch->line.addView(key(ch.toString()){currentInputConnection?.commitText(ch.toString(),1)},LinearLayout.LayoutParams(0,43,1f))};root.addView(line)}
  val bottom=LinearLayout(this);bottom.addView(key("?123"){},LinearLayout.LayoutParams(0,43,1f));bottom.addView(key("Space"){currentInputConnection?.commitText(" ",1)},LinearLayout.LayoutParams(0,43,3f));bottom.addView(key("⌫"){currentInputConnection?.deleteSurroundingText(1,0)},LinearLayout.LayoutParams(0,43,1f));bottom.addView(key("↵"){currentInputConnection?.commitText("\n",1)},LinearLayout.LayoutParams(0,43,1f));root.addView(bottom)
  generate();return root
 }
 private fun key(s:String,action:()->Unit)=Button(this).apply{text=s;textSize=13f;isAllCaps=false;setPadding(0,0,0,0);setOnClickListener{action()}}
 private fun generate(){val b=box?:return;b.removeAllViews();val p=getSharedPreferences(ReplyMateNotificationListener.PREFS,0);val msg=p.getString("message","").orEmpty();val title=p.getString("title","").orEmpty();b.addView(TextView(this).apply{text=if(msg.isBlank())"No notification preview. Enable access and wait for a message." else "From $title: ${msg.take(100)}";textSize=10f;setTextColor(Color.DKGRAY)});val loading=TextView(this).apply{text="Generating AI suggestions...";textSize=11f};b.addView(loading)
  if(msg.isBlank()){loading.text="Open ReplyMate app, add API key and enable notification access.";return}
  thread{try{val r=AiReplyClient.generate(this,msg,selectedMood);Handler(Looper.getMainLooper()).post{b.removeView(loading);b.addView(TextView(this).apply{text="Powered by ${r.provider}";textSize=9f;setTextColor(Color.GRAY)});r.replies.forEachIndexed{i,reply->b.addView(Button(this).apply{text="${i+1}. $reply";textSize=11f;isAllCaps=false;setOnClickListener{currentInputConnection?.commitText(reply,1)}})}}}catch(e:Exception){Handler(Looper.getMainLooper()).post{loading.text=e.message?:"AI unavailable. Check key and internet."}}}
 }
 override fun onStartInputView(info:EditorInfo?,restarting:Boolean){super.onStartInputView(info,restarting);generate()}
}
