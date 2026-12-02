package com.zamcan.gphone

import android.telecom.Call
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.telecom.InCallService
import android.telecom.CallAudioState
import android.content.Intent
import androidx.compose.runtime.mutableStateOf

class GCallService : InCallService() {
 companion object {
  val calls = mutableStateOf<List<Call>>(emptyList())
  val revision = mutableStateOf(0)
  val audio = mutableStateOf<CallAudioState?>(null)
  var active: GCallService? = null
 }
 private val callback = object : Call.Callback() {
  override fun onStateChanged(call: Call, state: Int) { revision.value++; publishCall() }
  override fun onDetailsChanged(call: Call, details: Call.Details) { revision.value++; publishCall() }
  override fun onConferenceableCallsChanged(call: Call, conferenceableCalls: MutableList<Call>) { revision.value++; publishCall() }
  override fun onChildrenChanged(call: Call, children: MutableList<Call>) { revision.value++; publishCall() }
 }
 override fun onCreate() { super.onCreate(); active=this
 getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel("calls","Phone calls",NotificationManager.IMPORTANCE_HIGH))
 }
 override fun onCallAdded(call: Call) {
  super.onCallAdded(call)
  call.registerCallback(callback)
  calls.value=calls.value+call
  revision.value++
  val intent=Intent(this,CallActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
  publishCall()
  if(call.state!=Call.STATE_RINGING) runCatching { startActivity(intent) }
 }
 override fun onCallRemoved(call: Call) { call.unregisterCallback(callback); calls.value=calls.value-call; revision.value++; publishCall(); super.onCallRemoved(call) }
 override fun onCallAudioStateChanged(state: CallAudioState) { super.onCallAudioStateChanged(state); audio.value=state }
 override fun onDestroy() { calls.value.forEach{it.unregisterCallback(callback)}; calls.value=emptyList(); audio.value=null; active=null; getSystemService(NotificationManager::class.java).cancel(710); super.onDestroy() }
 private fun publishCall(){
 val nm=getSystemService(NotificationManager::class.java)
 val call=calls.value.firstOrNull{it.state==Call.STATE_RINGING} ?: calls.value.firstOrNull{it.state!=Call.STATE_DISCONNECTED}
 if(call==null){nm.cancel(710);return}
 val ringing=call.state==Call.STATE_RINGING
 val open=PendingIntent.getActivity(this,710,Intent(this,CallActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
 val b=Notification.Builder(this,"calls").setSmallIcon(android.R.drawable.sym_call_incoming).setContentTitle(if(ringing)"Incoming call" else "Call in progress").setContentText(call.details.handle?.schemeSpecificPart ?: "Unknown caller").setCategory(Notification.CATEGORY_CALL).setVisibility(Notification.VISIBILITY_PRIVATE).setOngoing(true).setContentIntent(open)
 if(ringing)b.setFullScreenIntent(open,true)
 runCatching{nm.notify(710,b.build())}
 }
 fun speaker(enabled:Boolean) { setAudioRoute(if(enabled) CallAudioState.ROUTE_SPEAKER else CallAudioState.ROUTE_WIRED_OR_EARPIECE) }
}
