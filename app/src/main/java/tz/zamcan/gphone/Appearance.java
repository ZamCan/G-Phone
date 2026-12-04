package tz.zamcan.gphone;

import android.app.*;
import android.content.*;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.*;

public class Appearance extends Surface {
    String target="";
    boolean ringing=true;
    public void onCreate(Bundle s){super.onCreate(s);if(s!=null){target=s.getString("target","");ringing=s.getBoolean("ringing",true);}draw();}
    protected void onSaveInstanceState(Bundle s){super.onSaveInstanceState(s);s.putString("target",target);s.putBoolean("ringing",ringing);}
    void draw(){
        page();title("Appearance");ScrollView scroll=new ScrollView(this);root.addView(scroll);LinearLayout options=column();scroll.addView(options);
        LinearLayout modes=row(options);button(modes,"Incoming",()->{ringing=true;draw();},ringing);button(modes,"Outgoing",()->{ringing=false;draw();},!ringing);
        options.addView(new CallPortrait(this,null,"",ringing,true),-1,dp(152));
        CallActions.add(this,options,ringing,()->toast("Answer preview"),()->toast(ringing?"Decline preview":"End call preview"));
        choice(options,"Keypad material","dialMaterial",DialerMaterial.NAMES);
        palette(options,"Dialer palette","dialTheme");
        palette(options,ringing?"Ringing palette":"Calling palette",ringing?"ringTheme":"callTheme");
        choice(options,"Animation",ringing?"ringMotion":"callMotion",Style.motion);
        choice(options,"Call controls","controlStyle",Style.controls);
        button(options,"Default caller picture",()->picture("all"),false);
        button(options,"Saved contact picture",()->{
            Intent pick=new Intent(Intent.ACTION_PICK,android.provider.ContactsContract.CommonDataKinds.Phone.CONTENT_URI);
            try{startActivityForResult(pick,22);}catch(ActivityNotFoundException e){toast("Contact picker unavailable");}
        },false);
    }
    void palette(LinearLayout group,String title,String key){
        int current=Style.get(this,key,Style.themes.length);
        TextView header=label(title+" · "+Style.themes[current],17);header.setTypeface(null,1);group.addView(header);
        for(int i=0;i<Style.themes.length;i+=4){
            LinearLayout line=row(group);
            for(int j=i;j<Math.min(i+4,Style.themes.length);j++){
                final int index=j;
                LinearLayout item=column();item.setGravity(Gravity.CENTER);item.setPadding(dp(2),dp(6),dp(2),dp(6));
                LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(dp(2),dp(2),dp(2),dp(2));line.addView(item,lp);
                item.setBackground(tile(index==current?mix(0xff172429,Style.accent[index],.48f):0xff172429,16));
                TextView swatch=label(index==current?"✓":"",18);swatch.setGravity(Gravity.CENTER);swatch.setTextColor(0xff101820);
                GradientDrawable color=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{Style.light[index],Style.accent[index]});
                color.setCornerRadius(dp(30));color.setStroke(dp(index==current?2:1),index==current?white:Style.light[index]);
                swatch.setBackground(color);item.addView(swatch,new LinearLayout.LayoutParams(dp(38),dp(38)));
                TextView name=label(Style.themes[index],11);name.setGravity(Gravity.CENTER);name.setPadding(0,dp(5),0,0);item.addView(name);
                item.setContentDescription(Style.themes[index]+(index==current?", selected":""));item.setFocusable(true);item.setSelected(index==current);
                animatePress(item);item.setOnClickListener(v->{Style.prefs(this).edit().putInt(key,index).apply();draw();});
            }
        }
    }
    void choice(LinearLayout group,String label,String key,String[] names){
        int value=Style.get(this,key,names.length);button(group,label+"  ·  "+names[value],()->new AlertDialog.Builder(this).setTitle(label)
            .setSingleChoiceItems(names,value,(d,i)->{Style.prefs(this).edit().putInt(key,i).apply();d.dismiss();draw();}).show(),false);}
    void picture(String key){target=key;new AlertDialog.Builder(this).setTitle(key.equals("all")?"Default picture":key).setItems(new String[]{"Choose picture","Remove picture"},(d,i)->{
        if(i==1){Style.file(this,key).delete();CallPortrait.cache.evictAll();draw();return;}
        try{startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"),21);}catch(ActivityNotFoundException e){toast("No image picker available");}
    }).show();}
    protected void onActivityResult(int id,int result,Intent data){super.onActivityResult(id,result,data);if(id==22){
            if(result!=RESULT_OK||data==null||data.getData()==null)return;
            try(android.database.Cursor cursor=getContentResolver().query(data.getData(),new String[]{android.provider.ContactsContract.CommonDataKinds.Phone.NUMBER},null,null,null)){
                if(cursor!=null&&cursor.moveToFirst()){String key=Style.numberKey(this,cursor.getString(0));if(!key.isEmpty()){picture(key);return;}}
                toast("This contact has no callable number");
            }catch(RuntimeException e){toast("Could not read the selected contact");}return;
        }if(id!=21||result!=RESULT_OK||data==null||data.getData()==null||target.isEmpty())return;
        String key=target;android.net.Uri uri=data.getData();CallPortrait.photos.execute(()->{boolean ok=true;try{Style.importPhoto(getApplicationContext(),uri,key);CallPortrait.cache.evictAll();}catch(Exception e){ok=false;}
            final boolean saved=ok;runOnUiThread(()->{if(!isDestroyed()){toast(saved?"Picture saved":"Could not open this image");draw();}});});}
}
