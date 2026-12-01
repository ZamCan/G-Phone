package com.zamcan.gphone

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class ServiceHistory(context: Context) {
 private val prefs = context.getSharedPreferences("g_service_activity", Context.MODE_PRIVATE)
 data class Event(val serviceId: String, val slot: Int?, val timestamp: Long, val state: String)
 @Synchronized fun events(): List<Event> = runCatching {
  val a = JSONArray(prefs.getString("events", "[]"))
  (0 until a.length()).map { i ->
   val o = a.getJSONObject(i)
   Event(o.getString("id"), if(o.isNull("slot")) null else o.getInt("slot"), o.getLong("time"), o.getString("state"))
  }
 }.getOrDefault(emptyList())
 @Synchronized fun record(id: String, slot: Int?, state: String) {
  require(id.length in 1..128)
  require(state in setOf("opened", "requested", "response_received", "failed", "unknown"))
  val a = JSONArray()
  (listOf(Event(id,slot,System.currentTimeMillis(),state))+events()).take(200).forEach {
   a.put(JSONObject().put("id",it.serviceId).put("slot",it.slot ?: JSONObject.NULL).put("time",it.timestamp).put("state",it.state))
  }
  prefs.edit().putString("events",a.toString()).apply()
 }
 fun clear() { prefs.edit().remove("events").apply() }
 fun favorites(): Set<String> = prefs.getStringSet("favorites",emptySet()).orEmpty().toSet()
 @Synchronized fun toggleFavorite(id:String) {
  require(id.length in 1..128)
  val next=favorites().toMutableSet()
  if(!next.add(id)) next.remove(id)
  prefs.edit().putStringSet("favorites",next).apply()
 }
}
