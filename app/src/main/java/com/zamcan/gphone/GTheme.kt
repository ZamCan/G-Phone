package com.zamcan.gphone
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

data class GPalette(val name:String,val base:Color,val shine:Color)
object GThemes {
 val all=listOf(
 GPalette("Emerald",Color(0xFF143E32),Color(0xFF50B78B)),
 GPalette("Graphite",Color(0xFF202329),Color(0xFF727B87)),
 GPalette("Ocean",Color(0xFF123F66),Color(0xFF55AEEA)),
 GPalette("Pearl",Color(0xFFBBC2C8),Color(0xFFFFFFFF)),
 GPalette("Gold",Color(0xFF70501D),Color(0xFFEBC675)),
 GPalette("Ruby",Color(0xFF641C31),Color(0xFFE46A83)),
 GPalette("Titanium",Color(0xFF363E49),Color(0xFFC7D0DA)),
 GPalette("Amethyst",Color(0xFF38205D),Color(0xFFB58AEE)),
 GPalette("Rose Gold",Color(0xFF95584C),Color(0xFFF7C5B2)),
 GPalette("Obsidian",Color(0xFF08090C),Color(0xFF454951)),
 GPalette("Aurora",Color(0xFF164B58),Color(0xFF8BD9B6)),
 GPalette("Sapphire",Color(0xFF14255D),Color(0xFF557FF2)),
 GPalette("Copper",Color(0xFF713D24),Color(0xFFE8A16B)),
 GPalette("Arctic",Color(0xFF7196AA),Color(0xFFE4F8FF)),
 GPalette("Forest",Color(0xFF172F1B),Color(0xFF79A65B)),
 GPalette("Sunset",Color(0xFFA33C38),Color(0xFFFFB66C)))
 val index=mutableStateOf(0)
 fun load(c:Context){index.value=c.getSharedPreferences("appearance",0).getInt("theme",0).coerceIn(all.indices)}
 fun select(c:Context,i:Int){index.value=i.coerceIn(all.indices);c.getSharedPreferences("appearance",0).edit().putInt("theme",index.value).apply()}
}
@Composable fun SculptedKey(label:String,onClick:()->Unit,modifier:Modifier=Modifier){
 val p=GThemes.all[GThemes.index.value]
 Box(modifier.size(70.dp).shadow(6.dp,CircleShape).clip(CircleShape).background(Brush.verticalGradient(listOf(p.shine,p.base))).border(1.dp,Color.White.copy(alpha=.45f),CircleShape).clickable(onClick=onClick),contentAlignment=Alignment.Center){
 Text(label,color=Color.White,style=MaterialTheme.typography.headlineSmall)
 }
}
@Composable fun ThemePicker(context:Context){
 var open by remember{mutableStateOf(false)}
 TextButton(onClick={open=true}){Text("Theme: "+GThemes.all[GThemes.index.value].name)}
 if(open) AlertDialog(onDismissRequest={open=false},title={Text("Choose appearance")},text={androidx.compose.foundation.lazy.LazyColumn(Modifier.heightIn(max=400.dp)){items(GThemes.all.size){i-> val p=GThemes.all[i];Row(Modifier.fillMaxWidth().clickable{GThemes.select(context,i);open=false}.padding(10.dp),verticalAlignment=Alignment.CenterVertically){Box(Modifier.size(32.dp).clip(CircleShape).background(Brush.verticalGradient(listOf(p.shine,p.base))));Spacer(Modifier.width(12.dp));Text(p.name)}}}},confirmButton={TextButton(onClick={open=false}){Text("Close")}})
}
