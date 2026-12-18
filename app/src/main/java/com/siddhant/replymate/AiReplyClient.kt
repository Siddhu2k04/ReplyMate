package com.siddhant.replymate
import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
object AiReplyClient {
 data class Output(val replies:List<String>,val provider:String)
 fun generate(c:Context,message:String,mood:String):Output {
  require(message.isNotBlank()){"No message preview found. Enable notification access or test from the app."}
  val g=ReplyMatePrefs.groq(c); val gm=ReplyMatePrefs.gemini(c); val p=ReplyMatePrefs.provider(c)
  var error:Exception?=null
  if(p=="AUTO"||p=="GROQ") if(g.isNotBlank()&&!g.startsWith("PASTE_")) try{return Output(groq(g,message,mood),"Groq")}catch(e:Exception){error=e}
  if(p=="AUTO"||p=="GEMINI") if(gm.isNotBlank()&&!gm.startsWith("PASTE_")) try{return Output(gemini(gm,message,mood),"Gemini")}catch(e:Exception){if(error==null)error=e}
  throw IllegalStateException(error?.message ?: "Add a valid API key in ReplyMate settings.")
 }
 private fun prompt(msg:String,mood:String)="""Generate exactly 3 distinct, concise, natural chat replies in the tone: $mood. Match the incoming language where possible. Do not invent facts. Return ONLY JSON: {\"replies\":[\"one\",\"two\",\"three\"]}. Incoming message: ${msg.take(1200)}"""
 private fun groq(key:String,msg:String,mood:String):List<String>{
  val body=JSONObject().put("model",ApiConfig.GROQ_MODEL).put("temperature",0.8).put("max_tokens",350).put("messages",JSONArray().put(JSONObject().put("role","user").put("content",prompt(msg,mood))))
  val r=request("https://api.groq.com/openai/v1/chat/completions",mapOf("Authorization" to "Bearer $key"),body)
  return parse(r.getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content"))
 }
 private fun gemini(key:String,msg:String,mood:String):List<String>{
  val body=JSONObject().put("contents",JSONArray().put(JSONObject().put("parts",JSONArray().put(JSONObject().put("text",prompt(msg,mood)))))).put("generationConfig",JSONObject().put("temperature",0.8).put("maxOutputTokens",350))
  val r=request("https://generativelanguage.googleapis.com/v1beta/models/${ApiConfig.GEMINI_MODEL}:generateContent?key=$key",emptyMap(),body)
  return parse(r.getJSONArray("candidates").getJSONObject(0).getJSONObject("content").getJSONArray("parts").getJSONObject(0).getString("text"))
 }
 private fun request(url:String,headers:Map<String,String>,body:JSONObject):JSONObject {
  val c=URL(url).openConnection() as HttpURLConnection
  try { c.requestMethod="POST"; c.connectTimeout=20000; c.readTimeout=35000; c.doOutput=true; c.setRequestProperty("Content-Type","application/json; charset=utf-8"); headers.forEach{(k,v)->c.setRequestProperty(k,v)}
   c.outputStream.use{it.write(body.toString().toByteArray(Charsets.UTF_8))}; val code=c.responseCode; val stream=if(code in 200..299)c.inputStream else c.errorStream; val raw=stream.bufferedReader().use{it.readText()}
   if(code !in 200..299){val detail=try{JSONObject(raw).optJSONObject("error")?.optString("message")}catch(_:Exception){null}; throw IllegalStateException("AI API error $code: ${detail?:raw.take(220)}")}; return JSONObject(raw)
  } finally {c.disconnect()}
 }
 private fun parse(raw:String):List<String>{val s=raw.trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim();val a=s.indexOf('{');val b=s.lastIndexOf('}');if(a<0||b<=a)throw IllegalStateException("AI returned invalid JSON. Try again.");val arr=JSONObject(s.substring(a,b+1)).getJSONArray("replies");val list=(0 until arr.length()).map{arr.getString(it).trim()}.filter{it.isNotEmpty()}.take(3);if(list.size!=3)throw IllegalStateException("AI did not return three replies.");return list}
}
