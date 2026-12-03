package tz.zamcan.gphone;

import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.telephony.PhoneNumberUtils;
import android.telephony.TelephonyManager;
import java.io.*;
import java.util.Locale;

final class Style {
    static final String[] themes={"Emerald","Graphite","Ocean","Pearl","Gold","Ruby","Titanium","Amethyst","Rose Gold","Obsidian","Aurora","Sapphire","Copper","Arctic","Forest","Sunset"};
    static final int[] accent={0xff00665b,0xff37444e,0xff11627f,0xffa8a3a1,0xffa77819,0xff96334d,0xff576472,0xff694593,0xffad726c,0xff34313e,0xff467e83,0xff264d8c,0xff934421,0xff82b4c5,0xff285b36,0xffa64a24};
    static final int[] light={0xffe3f3ec,0xffe6edf0,0xffe0f1fa,0xfffff7f2,0xffffedc5,0xfffbe9ec,0xffe5e9ed,0xfff1e9fa,0xfffae5e2,0xffe7e3ed,0xffe0f5ed,0xffe5edfc,0xfffaeae1,0xffe8f8ff,0xffe8f1e6,0xffffe6d4};
    static final String[] motion={"Concentric rings","Voice waves","Orbit","Still"};
    static final String[] controls={"Round buttons","Full-width bars","Slide to act"};
    static SharedPreferences prefs(Context c){return c.getSharedPreferences("appearance",0);}
    static int get(Context c,String key,int max){return Math.max(0,Math.min(max-1,prefs(c).getInt(key,0)));}
    static String numberKey(Context c,String number){
        if(number==null)return "";
        String n=PhoneNumberUtils.normalizeNumber(number);
        if(!n.matches("\\+?[0-9]+"))return "";
        String iso=Locale.getDefault().getCountry();
        try{String sim=c.getSystemService(TelephonyManager.class).getSimCountryIso();if(sim!=null&&!sim.isEmpty())iso=sim;}catch(RuntimeException ignored){}
        String global=PhoneNumberUtils.formatNumberToE164(n,iso.toUpperCase(Locale.ROOT));
        return global==null?n:global;
    }
    static File file(Context c,String key){File dir=new File(c.getFilesDir(),"caller-photos");dir.mkdirs();return new File(dir,key+".jpg");}
    static void importPhoto(Context c,Uri uri,String key)throws IOException{
        BitmapFactory.Options opt=new BitmapFactory.Options();opt.inJustDecodeBounds=true;
        try(InputStream is=c.getContentResolver().openInputStream(uri)){BitmapFactory.decodeStream(is,null,opt);}
        if(opt.outWidth<=0||opt.outHeight<=0)throw new IOException();
        opt.inJustDecodeBounds=false;opt.inSampleSize=1;
        while(Math.max(opt.outWidth,opt.outHeight)/opt.inSampleSize>1024)opt.inSampleSize*=2;
        Bitmap bitmap;
        try(InputStream is=c.getContentResolver().openInputStream(uri)){bitmap=BitmapFactory.decodeStream(is,null,opt);}
        if(bitmap==null)throw new IOException();
        File dest=file(c,key),tmp=File.createTempFile("import",".jpg",dest.getParentFile());
        try{try(OutputStream out=new FileOutputStream(tmp)){if(!bitmap.compress(Bitmap.CompressFormat.JPEG,88,out))throw new IOException();}
            if(!tmp.renameTo(dest))throw new IOException();
        }finally{bitmap.recycle();tmp.delete();}
    }
    static File lookup(Context c,String number){
        String key=numberKey(c,number);
        if(!key.isEmpty()){
            File specific=file(c,key);if(specific.isFile())return specific;
            try{
                String normalized=PhoneNumberUtils.normalizeNumber(number);
                byte[] hash=java.security.MessageDigest.getInstance("SHA-256").digest(normalized.getBytes("UTF-8"));
                StringBuilder previous=new StringBuilder();for(byte b:hash)previous.append(String.format(Locale.ROOT,"%02x",b));
                File legacy=file(c,previous.toString());if(legacy.isFile()&&legacy.renameTo(specific))return specific;
            }catch(Exception ignored){}
        }
        File all=file(c,"all"),legacy=file(c,"default");
        if(!all.isFile()&&legacy.isFile())legacy.renameTo(all);
        return all;
    }
}
