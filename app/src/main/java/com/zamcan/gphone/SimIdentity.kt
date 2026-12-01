package com.zamcan.gphone
import android.content.Context
import android.os.Build
import android.telephony.SubscriptionInfo
import android.telephony.TelephonyManager
import java.util.Locale

data class SimIdentity(val subscriptionId:Int,val slot:Int,val country:String,val mcc:String,val mnc:String,val carrier:String,val network:String,val roaming:Boolean?)
object SimIdentityReader {
 fun read(context:Context,sim:SubscriptionInfo):SimIdentity {
  val tm=runCatching{context.getSystemService(TelephonyManager::class.java).createForSubscriptionId(sim.subscriptionId)}.getOrNull()
  val operator=runCatching{tm?.simOperator.orEmpty()}.getOrDefault("")
  val valid=operator.matches(Regex("[0-9]{5,6}"))
  val mcc=if(valid)operator.take(3) else if(Build.VERSION.SDK_INT>=29)sim.mccString.orEmpty() else ""
  val mnc=if(valid)operator.drop(3) else if(Build.VERSION.SDK_INT>=29)sim.mncString.orEmpty() else ""
  return SimIdentity(sim.subscriptionId,sim.simSlotIndex,sim.countryIso.orEmpty().lowercase(Locale.ROOT),mcc,mnc,sim.carrierName.toString(),runCatching{tm?.networkOperatorName.orEmpty()}.getOrDefault(""),runCatching{tm?.isNetworkRoaming}.getOrNull())
 }
}
