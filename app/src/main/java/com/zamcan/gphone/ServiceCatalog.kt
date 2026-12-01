package com.zamcan.gphone

import android.content.Context
import android.telephony.SubscriptionInfo
import org.json.JSONArray

data class DialService(val name:String,val category:String,val code:String,val country:String,val operator:String,val source:String,val mcc:String,val mnc:String)

class ServiceCatalog(private val context:Context) {
 private val records:List<DialService> = runCatching {
  val array=JSONArray(context.assets.open("services.json").bufferedReader().use{it.readText()})
  (0 until array.length()).mapNotNull { i ->
   val o=array.getJSONObject(i)
   if(o.optString("status")!="verified" || o.optString("source").isBlank() || o.optString("verifiedAt").isBlank()) null
   else DialService(o.getString("name"),o.getString("category"),o.getString("code"),o.getString("country"),o.getString("operator"),o.getString("source"),o.optString("mcc"),o.optString("mnc"))
  }
 }.getOrDefault(emptyList())
 fun forSim(sim:SubscriptionInfo?,query:String):List<DialService> {
  if(sim==null)return emptyList()
  val identity=SimIdentityReader.read(context,sim)
  val country=identity.country
  val operator=identity.carrier
  return records.filter { it.country.equals(country,true) && (if(it.mcc.isNotBlank() || it.mnc.isNotBlank()) it.mcc==identity.mcc && it.mnc==identity.mnc else it.operator.equals(operator,true)||it.operator=="*") && (it.name.contains(query,true)||it.category.contains(query,true)) }
 }
}
