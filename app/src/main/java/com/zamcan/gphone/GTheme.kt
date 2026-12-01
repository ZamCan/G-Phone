package com.zamcan.gphone
import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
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
 val interaction=remember{MutableInteractionSource()}
 val pressed by interaction.collectIsPressedAsState()
 val scale by animateFloatAsState(if(pressed) .93f else 1f,label="key depth")
 val metal=p.name in listOf("Titanium","Gold","Copper","Rose Gold","Graphite")
 val crystal=p.name in listOf("Amethyst","Sapphire","Ruby")
 val ceramic=p.name in listOf("Emerald","Forest","Pearl")
 val light=p.name in listOf("Pearl","Arctic")
 val ink=if(light) Color(0xFF17232C) else Color.White
 Box(modifier.size(70.dp).graphicsLayer{scaleX=scale;scaleY=scale}.shadow(if(pressed) 2.dp else 8.dp,CircleShape).clip(CircleShape).clickable(interactionSource=interaction,indication=null,onClick=onClick),contentAlignment=Alignment.Center){
 Canvas(Modifier.matchParentSize()){
 val r=size.minDimension/2
 val center=Offset(size.width/2,size.height/2)
 val dark=lerp(p.base,Color.Black,.38f)
 val colors=when{
 metal->listOf(p.shine,p.base,p.shine.copy(alpha=.9f),dark,p.base)
 ceramic->listOf(lerp(p.shine,Color.White,.25f),p.shine,p.base,dark)
 p.name=="Aurora"->listOf(Color(0xFFB5F5DC),Color(0xFF7869C8),p.base,Color(0xFF17465D))
 else->listOf(p.shine,p.base,dark)
 }
 drawCircle(Brush.verticalGradient(colors),r,center)
 if(metal){for(i in 1..34){val y=size.height*i/35f;drawLine(Color.White.copy(alpha=if(i%3==0).12f else .035f),Offset(0f,y),Offset(size.width,y),.65.dp.toPx())}}
 if(crystal){for(i in 0..7){val angle=i*Math.PI/4;val next=(i+1)*Math.PI/4;val facet=Path().apply{moveTo(center.x*.76f,center.y*.82f);lineTo(center.x+r*kotlin.math.cos(angle).toFloat(),center.y+r*kotlin.math.sin(angle).toFloat());lineTo(center.x+r*kotlin.math.cos(next).toFloat(),center.y+r*kotlin.math.sin(next).toFloat());close()};drawPath(facet,if(i%2==0) Color.White.copy(alpha=.15f) else Color.Black.copy(alpha=.16f))}}
 if(!ceramic){drawOval(Brush.verticalGradient(listOf(Color.White.copy(alpha=.36f),Color.Transparent)),topLeft=Offset(r*.25f,r*.12f),size=androidx.compose.ui.geometry.Size(r*1.5f,r*.76f))}
 drawCircle(Brush.verticalGradient(listOf(Color.White.copy(alpha=.85f),p.shine.copy(alpha=.2f),Color.Black.copy(alpha=.65f))),r-1.dp.toPx(),center,style=Stroke(1.5.dp.toPx()))
 }
 Column(horizontalAlignment=Alignment.CenterHorizontally){
 Text(label,color=ink,style=MaterialTheme.typography.headlineSmall)
 val letters=mapOf("2" to "ABC","3" to "DEF","4" to "GHI","5" to "JKL","6" to "MNO","7" to "PQRS","8" to "TUV","9" to "WXYZ","0" to "+")[label]
 if(letters!=null) Text(letters,color=ink.copy(alpha=.85f),style=MaterialTheme.typography.labelSmall)
 }
 }
}
@Composable fun ThemePicker(context:Context){
 var open by remember{mutableStateOf(false)}
 TextButton(onClick={open=true}){Text("Theme: "+GThemes.all[GThemes.index.value].name)}
 if(open) AlertDialog(onDismissRequest={open=false},title={Text("Choose appearance")},text={androidx.compose.foundation.lazy.LazyColumn(Modifier.heightIn(max=400.dp)){items(GThemes.all.size){i-> val p=GThemes.all[i];Row(Modifier.fillMaxWidth().clickable{GThemes.select(context,i);open=false}.padding(10.dp),verticalAlignment=Alignment.CenterVertically){Box(Modifier.size(32.dp).clip(CircleShape).background(Brush.verticalGradient(listOf(p.shine,p.base))));Spacer(Modifier.width(12.dp));Text(p.name)}}}},confirmButton={TextButton(onClick={open=false}){Text("Close")}})
}
