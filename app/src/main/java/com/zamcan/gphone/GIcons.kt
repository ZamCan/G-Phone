package com.zamcan.gphone
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp

@Composable fun GPhoneGlyph(kind:String,modifier:Modifier=Modifier,ink:Color=Color.White){
 Canvas(modifier){
 val w=size.width;val h=size.height;val s=w*.075f
 fun p(x:Float,y:Float)=Offset(w*x,h*y)
 fun line(x:Float,y:Float,a:Float,b:Float){drawLine(ink,p(x,y),p(a,b),s,StrokeCap.Round)}
 when(kind){
 "phone","end"->{val path=Path().apply{moveTo(w*.22f,h*.09f);lineTo(w*.39f,h*.32f);lineTo(w*.29f,h*.43f);quadraticBezierTo(w*.39f,h*.64f,w*.59f,h*.71f);lineTo(w*.71f,h*.57f);lineTo(w*.93f,h*.73f);quadraticBezierTo(w*.9f,h*.96f,w*.73f,h*.94f);quadraticBezierTo(w*.12f,h*.79f,w*.08f,h*.25f);quadraticBezierTo(w*.08f,h*.12f,w*.22f,h*.09f);close()};drawPath(path,ink)}
 "keypad"->for(y in 0..2)for(x in 0..2)drawCircle(ink,w*.075f,p(.24f+x*.26f,.24f+y*.26f))
 "history"->{drawCircle(ink,w*.37f,p(.5f,.5f),style=Stroke(s));line(.5f,.25f,.5f,.5f);line(.5f,.5f,.68f,.62f)}
 "person"->{drawCircle(ink,w*.16f,p(.5f,.28f),style=Stroke(s));drawArc(ink,180f,180f,false,p(.16f,.52f),Size(w*.68f,h*.65f),style=Stroke(s))}
 "delete"->{val path=Path().apply{moveTo(w*.08f,h*.5f);lineTo(w*.35f,h*.18f);lineTo(w*.91f,h*.18f);lineTo(w*.91f,h*.82f);lineTo(w*.35f,h*.82f);close()};drawPath(path,ink,style=Stroke(s));line(.49f,.35f,.73f,.65f);line(.73f,.35f,.49f,.65f)}
 "sim"->{val path=Path().apply{moveTo(w*.25f,h*.1f);lineTo(w*.62f,h*.1f);lineTo(w*.82f,h*.3f);lineTo(w*.82f,h*.9f);lineTo(w*.25f,h*.9f);close()};drawPath(path,ink,style=Stroke(s));drawRect(ink,p(.39f,.45f),Size(w*.28f,h*.29f),style=Stroke(s))}
 else->{line(.2f,.5f,.8f,.5f);line(.5f,.2f,.5f,.8f)}
 }
 }
}
@Composable fun GAction(kind:String,label:String,onClick:()->Unit,base:Color=GThemes.all[GThemes.index.value].base){
 val shape=RoundedCornerShape(22.dp)
 Column(horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(5.dp)){
 Box(Modifier.size(if(kind=="phone") 76.dp else 56.dp).shadow(7.dp,shape).clip(shape).background(Brush.verticalGradient(listOf(lerp(base,Color.White,.42f),base,lerp(base,Color.Black,.45f)))).border(1.dp,Color.White.copy(alpha=.55f),shape).clickable(onClick=onClick).semantics{contentDescription=label;role=Role.Button},contentAlignment=Alignment.Center){GPhoneGlyph(kind,Modifier.size(28.dp))}
 Text(label,style=MaterialTheme.typography.labelMedium)
 }
}
