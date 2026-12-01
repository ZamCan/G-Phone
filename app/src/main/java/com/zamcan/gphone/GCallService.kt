package com.zamcan.gphone

import android.telecom.Call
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
  override fun onStateChanged(call: Call, state: Int) { revision.value++ }
  override fun onDetailsChanged(call: Call, details: Call.Details) { revision.value++ }
  override fun onConferenceableCallsChanged(call: Call, conferenceableCalls: MutableList<Call>) { revision.value++ }
  override fun onChildrenChanged(call: Call, children: MutableList<Call>) { revision.value++ }
 }
 override fun onCreate() { super.onCreate(); active=this }
 override fun onCallAdded(call: Call) {
  super.onCallAdded(call)
  call.registerCallback(callback)
  calls.value=calls.value+call
  revision.value++
  val intent=Intent(this,CallActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
  // Background activity launch can be restricted; notification entry is required for reliable incoming calls.
  if(call.state!=Call.STATE_RINGING) runCatching { startActivity(intent) }
 }
 override fun onCallRemoved(call: Call) { call.unregisterCallback(callback); calls.value=calls.value-call; revision.value++; super.onCallRemoved(call) }
 override fun onCallAudioStateChanged(state: CallAudioState) { super.onCallAudioStateChanged(state); audio.value=state }
 override fun onDestroy() { calls.value.forEach{it.unregisterCallback(callback)}; calls.value=emptyList(); audio.value=null; active=null; super.onDestroy() }
 fun speaker(enabled:Boolean) { setAudioRoute(if(enabled) CallAudioState.ROUTE_SPEAKER else CallAudioState.ROUTE_WIRED_OR_EARPIECE) }
}
