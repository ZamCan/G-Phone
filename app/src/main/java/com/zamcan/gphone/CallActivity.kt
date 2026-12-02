package com.zamcan.gphone

import android.os.Bundle
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.VideoProfile
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.shadow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

class CallActivity: ComponentActivity() {
 override fun onCreate(savedInstanceState:Bundle?) {
  super.onCreate(savedInstanceState)
  GThemes.load(this)
  setContent {
   val calls by GCallService.calls
   val revision by GCallService.revision
   val audio by GCallService.audio
   val call=remember(calls,revision){calls.firstOrNull{it.state==Call.STATE_RINGING} ?: calls.firstOrNull{it.state==Call.STATE_ACTIVE} ?: calls.firstOrNull()}
   var keypad by remember { mutableStateOf(false) }
   val palette=GThemes.all[GThemes.index.value]
   val theme=palette.name=="Pearl" || palette.name=="Arctic"
   MaterialTheme(colorScheme=if(theme) lightColorScheme(primary=palette.base) else darkColorScheme(primary=palette.shine)) {
    Surface(Modifier.fillMaxSize(), color=Color.Transparent) {
     Column(Modifier.fillMaxSize().background(Brush.verticalGradient(if(theme) listOf(palette.shine,Color.White) else listOf(palette.base,Color(0xFF101C1A)))).verticalScroll(rememberScrollState()).padding(24.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(16.dp)) {
      Text("G Phone",style=MaterialTheme.typography.titleMedium)
      val callerNumber=call?.details?.handle?.schemeSpecificPart
      val photo=remember(callerNumber){CallerPhotos.load(this@CallActivity,callerNumber)}
      Surface(Modifier.size(112.dp).shadow(8.dp,CircleShape),shape=CircleShape,color=MaterialTheme.colorScheme.primaryContainer){Box(contentAlignment=Alignment.Center){if(photo!=null) Image(photo.asImageBitmap(),contentDescription="Caller image",modifier=Modifier.fillMaxSize().clip(CircleShape),contentScale=ContentScale.Crop) else Text(callerNumber?.takeLast(2) ?: "G",style=MaterialTheme.typography.headlineLarge)}}
      Text(call?.details?.handle?.schemeSpecificPart ?: "Unknown caller",style=MaterialTheme.typography.headlineMedium)
      Text(when(call?.state){Call.STATE_RINGING->"Incoming call";Call.STATE_ACTIVE->"Connected";Call.STATE_HOLDING->"On hold";Call.STATE_DIALING->"Calling";else->"Call"})
      if(call==null) { Button(onClick={finish()}){Text("Close")} }
      else {
       if(call.state==Call.STATE_RINGING) GAction("phone","Answer",{call.answer(VideoProfile.STATE_AUDIO_ONLY)},Color(0xFF168447))
       else {
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
         FilterChip(selected=audio?.isMuted==true,onClick={GCallService.active?.setMuted(audio?.isMuted!=true)},label={Text("Mute")})
         FilterChip(selected=audio?.route==CallAudioState.ROUTE_SPEAKER,onClick={GCallService.active?.speaker(audio?.route!=CallAudioState.ROUTE_SPEAKER)},label={Text("Speaker")})
        }
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
         GAction("keypad","Keypad",{keypad=!keypad})
         OutlinedButton(enabled=call.state==Call.STATE_HOLDING || call.details.can(Call.Details.CAPABILITY_HOLD),onClick={if(call.state==Call.STATE_HOLDING)call.unhold() else call.hold()}){Text(if(call.state==Call.STATE_HOLDING)"Resume" else "Hold")}
        }
        val held=calls.firstOrNull{it.state==Call.STATE_HOLDING}
        val multi=calls.count{it.state!=Call.STATE_DISCONNECTED && it.parent==null}>1
        if(!multi) OutlinedButton(onClick={startActivity(Intent(this@CallActivity,MainActivity::class.java))}){Text("Add call")}
        if(multi) {
        Button(enabled=call.conferenceableCalls.isNotEmpty() || call.details.can(Call.Details.CAPABILITY_MERGE_CONFERENCE),onClick={val other=call.conferenceableCalls.firstOrNull();if(other!=null)call.conference(other) else call.mergeConference()}){Text("Merge calls")}
        if(held!=null) OutlinedButton(onClick={held.unhold()}){Text("Retrieve")}
        if(held!=null && call.state==Call.STATE_ACTIVE && call.details.can(Call.Details.CAPABILITY_HOLD)) OutlinedButton(onClick={held.unhold()}){Text("Switch")}
        }
        if(call.details.can(Call.Details.CAPABILITY_SWAP_CONFERENCE)) OutlinedButton(onClick={call.swapConference()}){Text("Swap conference")}
        call.children.forEach { child -> Text(child.details.handle?.schemeSpecificPart ?: "Conference participant") }
        if(keypad) listOf("123","456","789","*0#").forEach { line -> Row { line.forEach { digit -> SculptedKey(digit.toString(),{call.playDtmfTone(digit);android.os.Handler(mainLooper).postDelayed({call.stopDtmfTone()},150)}) } } }
       }
       GAction("end",if(call.state==Call.STATE_RINGING)"Decline" else "End call",{if(call.state==Call.STATE_RINGING)call.reject(false,null) else call.disconnect()},Color(0xFFB3261E))
      }
      ThemePicker(this@CallActivity)
     }
    }
   }
  }
 }
}
