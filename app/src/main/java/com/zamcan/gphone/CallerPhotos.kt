package com.zamcan.gphone
import android.content.Context
import android.net.Uri
import android.graphics.BitmapFactory
import android.graphics.Bitmap
import android.telephony.PhoneNumberUtils
import java.io.File
import java.security.MessageDigest

object CallerPhotos {
 private fun key(number:String?):String {
  if(number==null)return "default"
  val normalized=PhoneNumberUtils.normalizeNumber(number)
  require(normalized.isNotBlank())
  return MessageDigest.getInstance("SHA-256").digest(normalized.toByteArray()).joinToString(""){"%02x".format(it)}
 }
 private fun file(c:Context,n:String?)=File(c.filesDir,"caller-photos/"+key(n)+".jpg")
 fun save(c:Context,n:String?,uri:Uri):Boolean=runCatching {
  val bounds=BitmapFactory.Options().apply{inJustDecodeBounds=true}
  c.contentResolver.openInputStream(uri)?.use{BitmapFactory.decodeStream(it,null,bounds)}
  require(bounds.outWidth>0 && bounds.outHeight>0)
  var sample=1
  while(maxOf(bounds.outWidth,bounds.outHeight)/sample>1024)sample*=2
  val bitmap=c.contentResolver.openInputStream(uri)?.use{BitmapFactory.decodeStream(it,null,BitmapFactory.Options().apply{inSampleSize=sample})} ?: error("Invalid image")
  val target=file(c,n);target.parentFile?.mkdirs()
  val temp=File(target.parentFile,target.name+".tmp")
  try {temp.outputStream().use{require(bitmap.compress(Bitmap.CompressFormat.JPEG,90,it))};require(temp.renameTo(target))} finally {bitmap.recycle();temp.delete()}
  true
 }.getOrDefault(false)
 fun remove(c:Context,n:String?)=runCatching{file(c,n).delete()}.getOrDefault(false)
 fun load(c:Context,n:String?):Bitmap?=runCatching{val specific=n?.let{file(c,it)};BitmapFactory.decodeFile((specific?.takeIf{it.exists()} ?: file(c,null)).absolutePath)}.getOrNull()
}
