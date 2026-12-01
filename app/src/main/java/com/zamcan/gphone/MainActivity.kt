package com.zamcan.gphone

import android.Manifest
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.Alignment
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.ContactsContract
import android.telephony.SubscriptionManager
import android.telephony.SubscriptionInfo
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color

class MainActivity : ComponentActivity() {
 private var sims by mutableStateOf<List<SubscriptionInfo>>(emptyList())
 private var contacts by mutableStateOf<List<Pair<String,String>>>(emptyList())
 private var notice by mutableStateOf("")
 private var photoNumber:String?=null
 private val photoPicker=registerForActivityResult(ActivityResultContracts.GetContent()){uri->if(uri!=null)notice=if(CallerPhotos.save(this,photoNumber,uri)) "Caller image saved" else "Unable to save image"}
 private fun choosePhoto(number:String?){photoNumber=number;photoPicker.launch("image/*")}
 private var history by mutableStateOf<List<String>>(emptyList())
 private val prefs by lazy { getSharedPreferences("activity", MODE_PRIVATE) }
 private fun record(label:String) { history=(listOf(label)+history).take(50); prefs.edit().putString("history",org.json.JSONArray(history).toString()).apply() }
 private val permissions = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { refresh() }
 private fun refresh() {
  sims = try { getSystemService(SubscriptionManager::class.java).activeSubscriptionInfoList.orEmpty().sortedBy { it.simSlotIndex } } catch(e: Exception) { emptyList() }
  contacts = if(checkSelfPermission(Manifest.permission.READ_CONTACTS)==PackageManager.PERMISSION_GRANTED) {
   runCatching { val result=mutableListOf<Pair<String,String>>()
    val p=ContactsContract.CommonDataKinds.Phone
    contentResolver.query(p.CONTENT_URI,arrayOf(p.DISPLAY_NAME,p.NUMBER),null,null,p.DISPLAY_NAME)?.use { while(it.moveToNext()) result.add((it.getString(0) ?: "") to (it.getString(1) ?: "")) }
    result.distinct()
   }.getOrDefault(emptyList())
  } else emptyList()
 }
 override fun onResume(){super.onResume();refresh()}
 private fun requestRole(){if(android.os.Build.VERSION.SDK_INT>=29){val r=getSystemService(android.app.role.RoleManager::class.java);if(r.isRoleAvailable(android.app.role.RoleManager.ROLE_DIALER)&&!r.isRoleHeld(android.app.role.RoleManager.ROLE_DIALER))startActivityForResult(r.createRequestRoleIntent(android.app.role.RoleManager.ROLE_DIALER),42)}else startActivity(Intent(android.telecom.TelecomManager.ACTION_CHANGE_DEFAULT_DIALER).putExtra(android.telecom.TelecomManager.EXTRA_CHANGE_DEFAULT_DIALER_PACKAGE_NAME,packageName))}
 private fun ussd(code:String,id:Int){if(checkSelfPermission(Manifest.permission.CALL_PHONE)!=PackageManager.PERMISSION_GRANTED){permissions.launch(arrayOf(Manifest.permission.CALL_PHONE));notice="Grant call permission then retry";return};if(!code.matches(Regex("[*#0-9]+"))){notice="Invalid service code";return};try{getSystemService(android.telephony.TelephonyManager::class.java).createForSubscriptionId(id).sendUssdRequest(code,object:android.telephony.TelephonyManager.UssdResponseCallback(){override fun onReceiveUssdResponse(t:android.telephony.TelephonyManager,r:String,response:CharSequence){notice=response.toString()};override fun onReceiveUssdResponseFailed(t:android.telephony.TelephonyManager,r:String,failureCode:Int){notice="Network did not complete request ($failureCode)"}},android.os.Handler(mainLooper))}catch(e:Exception){notice="USSD unavailable on this device"}}
 private fun dial(value:String, label:String="Dial request") {
  if(value.isBlank() || !value.matches(Regex("[+0-9*#(),; -]+"))) { notice="Invalid dialing string";return }
  try { startActivity(Intent(Intent.ACTION_DIAL,Uri.fromParts("tel",value,null))); record(label); notice="Opened system dialer. Confirm the number and SIM there." } catch(e:Exception){notice="Dialer unavailable"}
 }
 override fun onCreate(savedInstanceState:Bundle?) {
  super.onCreate(savedInstanceState)
  GThemes.load(this)
  history=runCatching { val a=org.json.JSONArray(prefs.getString("history","[]")); (0 until a.length()).map { a.getString(it) } }.getOrDefault(emptyList())
  setContent {
   var tab by remember { mutableStateOf("Recents") }
   var number by remember { mutableStateOf("") }
   var selected by remember { mutableStateOf<Int?>(null) }
   var query by remember { mutableStateOf("") }
   val sim=sims.firstOrNull{it.subscriptionId==selected} ?: sims.firstOrNull()
   val catalog=remember { ServiceCatalog(this) }
   val services=remember(sim,query){catalog.forSim(sim,query)}
   val palette=GThemes.all[GThemes.index.value]
   MaterialTheme(colorScheme=if(isSystemInDarkTheme()) darkColorScheme(primary=palette.shine) else lightColorScheme(primary=palette.base)) {
    Scaffold(bottomBar={NavigationBar { listOf("Recents","Contacts","G Dials","Keypad").forEach { name -> NavigationBarItem(selected=tab==name,onClick={tab=name;query=""},icon={GPhoneGlyph(when(name){"Recents"->"history";"Contacts"->"person";"G Dials"->"sim";else->"keypad"},Modifier.size(26.dp),MaterialTheme.colorScheme.onSurface)},label={Text(name)}) } }}) { padding ->
     Column(Modifier.padding(padding).padding(16.dp).fillMaxSize(),verticalArrangement=Arrangement.spacedBy(12.dp)) {
      Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text("G Phone",style=MaterialTheme.typography.headlineLarge);ThemePicker(this@MainActivity)}
      if(tab=="G Dials") {
       if(sims.isEmpty()) { Text("No accessible active SIM"); OutlinedButton(onClick={permissions.launch(arrayOf(Manifest.permission.READ_PHONE_STATE))}){Text("Sync SIM cards")} }
       else Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){sims.forEach { s -> FilterChip(selected=sim?.subscriptionId==s.subscriptionId,onClick={selected=s.subscriptionId},label={Text("SIM ${s.simSlotIndex+1} · ${s.carrierName}")}) }}
       OutlinedTextField(query,{query=it},label={Text("Find services")},modifier=Modifier.fillMaxWidth())
       if(services.isEmpty()) Text("No verified services available for this SIM yet.")
       LazyColumn(verticalArrangement=Arrangement.spacedBy(8.dp)){items(services){service -> ElevatedCard(onClick={sim?.let{ussd(service.code,it.subscriptionId)}},modifier=Modifier.fillMaxWidth()){Column(Modifier.padding(16.dp)){Text(service.name,style=MaterialTheme.typography.titleMedium);Text(service.category);Text("Run on selected SIM")}}}}
      } else if(tab=="Keypad") {
       OutlinedTextField(number,{number=it},modifier=Modifier.fillMaxWidth(),label={Text("Phone number")},singleLine=true)
       Column(Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(palette.base,palette.base.copy(alpha=.8f))),RoundedCornerShape(28.dp)).padding(12.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){listOf("123","456","789","*0#").forEach { line -> Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly){line.forEach { digit -> SculptedKey(digit.toString(),{number+=digit}) }}}}
       Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly,verticalAlignment=Alignment.CenterVertically){GAction("person","Contacts",{tab="Contacts"});GAction("phone","Call",{dial(number)},Color(0xFF168447));GAction("delete","Delete",{number=number.dropLast(1)})}
      } else if(tab=="Contacts") {
       OutlinedButton(onClick={choosePhoto(null)}){Text("Default caller image")}
       TextButton(onClick={CallerPhotos.remove(this@MainActivity,null);notice="Default image removed"}){Text("Remove default image")}
       if(checkSelfPermission(Manifest.permission.READ_CONTACTS)!=PackageManager.PERMISSION_GRANTED) Button(onClick={permissions.launch(arrayOf(Manifest.permission.READ_CONTACTS))}){Text("Allow contacts")}
       OutlinedTextField(query,{query=it},label={Text("Search contacts")},modifier=Modifier.fillMaxWidth())
       LazyColumn{items(contacts.filter{it.first.contains(query,true)||it.second.contains(query)}){c -> Column { TextButton(onClick={number=c.second;tab="Keypad"}){Text(c.first+" · "+c.second)};Row{TextButton(onClick={choosePhoto(c.second)}){Text("Caller image")};TextButton(onClick={CallerPhotos.remove(this@MainActivity,c.second);notice="Contact image removed"}){Text("Reset")}} }}}
      } else {
       Text("Recent calls",style=MaterialTheme.typography.titleLarge)
       Button(onClick={requestRole()}){Text("Set as default phone")}
       Text("System call history is not accessible in this utility build.")
       Text("G Activity · requests only")
       OutlinedButton(onClick={history=emptyList();prefs.edit().remove("history").apply()}){Text("Clear activity")}
       history.take(5).forEach { Text(it) }
       Button(onClick={try{startActivity(Intent(Intent.ACTION_VIEW,Uri.parse("content://call_log/calls")))}catch(e:Exception){notice="Call history unavailable"}}){Text("Open system recents")}
       OutlinedButton(onClick={tab="Keypad"}){Text("Open keypad")}
      }
      if(notice.isNotEmpty()) Text(notice,style=MaterialTheme.typography.bodySmall)
     }
    }
   }
  }
 }
}
