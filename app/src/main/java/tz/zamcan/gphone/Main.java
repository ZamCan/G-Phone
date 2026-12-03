package tz.zamcan.gphone;

import android.Manifest.permission;
import android.app.*;
import android.app.role.RoleManager;
import android.content.*;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.*;
import android.provider.*;
import android.telecom.*;
import android.telephony.PhoneNumberUtils;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import org.json.*;

public class Main extends Surface {
    final String[] tabs={"Keypad","Recents","Contacts","G Dials","Favorites"};
    String tab="Recents", digits="",query="";
    EditText entry; ListView list; ArrayAdapter<Item> adapter;
    List<Item> items=new ArrayList<>(); int generation;
    final ExecutorService worker=Executors.newSingleThreadExecutor();
    SharedPreferences prefs;
    SimDirectory sims;
    static class Item {
        String name,detail,number;
        Item(String a,String b,String c){name=a;detail=b;number=c;}
        public String toString(){return name+"\n"+detail;}
    }
    public void onCreate(Bundle s){super.onCreate(s);prefs=getSharedPreferences("phone",0);sims=new SimDirectory(this);
        if(s!=null){sims.selected=s.getInt("subscription",-1);tab=s.getString("tab","Keypad");digits=s.getString("digits","");}
        else if(Intent.ACTION_DIAL.equals(getIntent().getAction())){tab="Keypad";if(getIntent().getData()!=null && "tel".equals(getIntent().getScheme()))digits=getIntent().getData().getSchemeSpecificPart();}
    }
    protected void onResume(){super.onResume();draw();}
    @Override protected void onNewIntent(Intent intent){super.onNewIntent(intent);setIntent(intent);if(Intent.ACTION_DIAL.equals(intent.getAction())){tab="Keypad";query="";digits=intent.getData()!=null&&"tel".equals(intent.getScheme())?intent.getData().getSchemeSpecificPart():"";draw();}}
    protected void onPause(){sims.stop();super.onPause();}
    protected void onDestroy(){generation++;worker.shutdownNow();super.onDestroy();}
    protected void onSaveInstanceState(Bundle s){super.onSaveInstanceState(s);s.putInt("subscription",sims.selected);s.putString("tab",tab);s.putString("digits",digits);}
    TelecomManager phone(){return getSystemService(TelecomManager.class);}
    boolean granted(String p){return checkSelfPermission(p)==PackageManager.PERMISSION_GRANTED;}
    void ask(String p,int id){requestPermissions(new String[]{p},id);}
    void draw(){generation++;sims.detachNetwork();if(!tab.equals("G Dials"))sims.stop();page();
        LinearLayout head=row(root);
        TextView brand=label("G Phone",23);brand.setTypeface(null,1);
        android.graphics.drawable.Drawable mark=getDrawable(R.drawable.phone);
        mark.setBounds(0,0,dp(32),dp(32));brand.setCompoundDrawables(mark,null,null,null);brand.setCompoundDrawablePadding(dp(10));
        head.addView(brand,new LinearLayout.LayoutParams(0,dp(54),1));
        Button menu=button(head,"⋮",this::settings,false);
        menu.setLayoutParams(new LinearLayout.LayoutParams(dp(48),dp(48)));
        menu.setContentDescription("Phone settings");
        if(!tab.equals("Keypad"))title(tab);
        LinearLayout body=column();
        root.addView(body,new LinearLayout.LayoutParams(-1,0,1));
        if(tab.equals("Keypad"))pad(body);else if(tab.equals("G Dials"))sims.render(body);else directory(body);

        LinearLayout nav=row(root);nav.setBackground(tile(0xff152022,19));
        int[] icons={android.R.drawable.ic_dialog_dialer,android.R.drawable.ic_menu_recent_history,
            android.R.drawable.ic_menu_myplaces,R.drawable.phone,android.R.drawable.btn_star_big_off};
        for(int i=0;i<tabs.length;i++){
            String destination=tabs[i];
            boolean selected=destination.equals(tab);
            Button item=button(nav,destination,()->{tab=destination;query="";draw();},false);
            item.setBackgroundColor(android.graphics.Color.TRANSPARENT);
            item.setElevation(0);item.setTextSize(10);item.setTextColor(selected?teal:muted);
            item.setGravity(Gravity.CENTER);item.setSelected(selected);
            item.getLayoutParams().height=dp(56);
            icon(item,icons[i],selected?teal:muted,20);
        }
    }
    void pad(LinearLayout body){
        int[] material = DialerMaterial.THEMES[Style.get(this,"dialMaterial",4)];
        root.setBackground(new DialerMaterial(material,true,false,0));
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);body.addView(scroll,-1,-1);
        LinearLayout p=column();p.setGravity(Gravity.CENTER_VERTICAL);scroll.addView(p);
        ImageView emblem=new ImageView(this);
        android.graphics.drawable.Drawable handset=getDrawable(android.R.drawable.ic_menu_call).mutate();
        handset.setTint(white);
        emblem.setImageDrawable(handset);
        emblem.setPadding(dp(15),dp(15),dp(15),dp(15));
        emblem.setBackground(new DialerMaterial(material,false,false,dp(23)));
        LinearLayout.LayoutParams emblemSize=new LinearLayout.LayoutParams(dp(74),dp(74));
        emblemSize.gravity=Gravity.CENTER_HORIZONTAL;
        emblemSize.bottomMargin=dp(8);
        p.addView(emblem,emblemSize);
        entry=new EditText(this);entry.setSingleLine();entry.setGravity(17);entry.setTextSize(32);entry.setInputType(3);entry.setShowSoftInputOnFocus(false);entry.setHint("Phone number");input(entry);entry.setBackgroundColor(android.graphics.Color.TRANSPARENT);entry.setText(digits);entry.setSelection(entry.length());p.addView(entry);
        watch(entry,s->digits=s);String[] letters={"","ABC","DEF","GHI","JKL","MNO","PQRS","TUV","WXYZ","","＋",""};
        String keys="123456789*0#";for(int i=0;i<4;i++){LinearLayout r=row(p);for(int j=0;j<3;j++){int k=i*3+j;String key=keys.substring(k,k+1);
            Button b=button(r,key,()->insert(key),false);
            android.text.SpannableString caption=new android.text.SpannableString(key+(letters[k].isEmpty()?"":"\n"+letters[k]));
            if(caption.length()>1)caption.setSpan(new android.text.style.AbsoluteSizeSpan(11,true),2,caption.length(),0);
            b.setBackground(new DialerMaterial(material,false,false,dp(17)));
            b.setTextSize(28);b.setText(caption);b.setGravity(Gravity.CENTER);b.setIncludeFontPadding(false);
            b.getLayoutParams().height=dp(64);
            ((LinearLayout.LayoutParams)b.getLayoutParams()).setMargins(dp(5),dp(4),dp(5),dp(5));b.setContentDescription(key+" "+letters[k]);if(key.equals("0"))b.setOnLongClickListener(v->{insert("+");return true;});}}
        LinearLayout actions=row(p);Button save=button(actions,"+",()->saveDialog(digits),false);save.setContentDescription("Save number");
        save.setBackground(new DialerMaterial(material,false,false,dp(17)));Button dial=button(actions,"Call",this::call,true);dial.getLayoutParams().height=dp(58);
        ((LinearLayout.LayoutParams)dial.getLayoutParams()).weight=1.8f;
        dial.setBackground(new DialerMaterial(material,false,true,dp(30)));
        dial.setText("");dial.setContentDescription("Call");
        android.graphics.drawable.Drawable receiver=getDrawable(android.R.drawable.ic_menu_call).mutate();
        receiver.setTint(white);receiver.setBounds(0,0,dp(28),dp(28));
        android.text.SpannableString glyph=new android.text.SpannableString(" ");
        glyph.setSpan(new android.text.style.ImageSpan(receiver),0,1,0);
        dial.setText(glyph);dial.setGravity(Gravity.CENTER);
        Button del=button(actions,"⌫",()->{int a=entry.getSelectionStart(),b=entry.getSelectionEnd();if(a>=0&&b>=0)entry.getText().delete(a==b?Math.max(0,a-1):Math.min(a,b),Math.max(a,b));},false);
        del.setContentDescription("Delete digit");
        del.setBackground(new DialerMaterial(material,false,false,dp(17)));
        del.setOnLongClickListener(v->{entry.setText("");return true;});
        if(!getPackageName().equals(phone().getDefaultDialerPackage()))button(p,"Set up incoming calls",()->settings(),false);
        if(Line.current()!=null)button(p,"Return to call",()->startActivity(new Intent(this,Conversation.class)),true);
    }
    interface Changed{void run(String s);}
    void watch(EditText e,Changed changed){e.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int c,int f){} public void afterTextChanged(Editable e){} public void onTextChanged(CharSequence s,int a,int b,int c){changed.run(s.toString());}});}
    void insert(String s){int a=Math.max(0,entry.getSelectionStart()),b=Math.max(0,entry.getSelectionEnd());entry.getText().replace(Math.min(a,b),Math.max(a,b),s);}
    String normalized(){return PhoneNumberUtils.stripSeparators(digits);}
    void call(){String n=normalized();if(n==null||!n.matches("[+0-9*#]{1,80}")){toast("Enter a phone number or service code");return;}
        if(!granted(permission.CALL_PHONE)){ask(permission.CALL_PHONE,1);return;}
        if(!granted(permission.READ_PHONE_STATE)){ask(permission.READ_PHONE_STATE,2);return;}choose(n);}
    void choose(String n){try{
        List<PhoneAccountHandle> accounts=phone().getCallCapablePhoneAccounts();
        if(accounts.size()<2){place(n,accounts.isEmpty()?null:accounts.get(0));return;}
        String[] names=new String[accounts.size()];for(int i=0;i<names.length;i++){PhoneAccount a=phone().getPhoneAccount(accounts.get(i));names[i]=a==null?"Line "+(i+1):String.valueOf(a.getLabel());}
        new AlertDialog.Builder(this).setTitle("Choose calling SIM").setItems(names,(d,i)->place(n,accounts.get(i))).show();
    }catch(RuntimeException e){place(n,null);}}
    void place(String n,PhoneAccountHandle account){try{Bundle b=new Bundle();if(account!=null)b.putParcelable(TelecomManager.EXTRA_PHONE_ACCOUNT_HANDLE,account);phone().placeCall(Uri.fromParts("tel",n,null),b);}catch(RuntimeException e){toast("Android could not start this call. Check the SIM and calling permissions.");}}
    public void onRequestPermissionsResult(int id,String[] p,int[] r){super.onRequestPermissionsResult(id,p,r);
        if(id==41){sims.afterPermission(granted(permission.CALL_PHONE));return;}
        if(id==1&&granted(permission.CALL_PHONE))call();else if(id==2)choose(normalized());else draw();}
    void settings(){boolean defaultPhone=getPackageName().equals(phone().getDefaultDialerPackage());
        new AlertDialog.Builder(this).setTitle("Phone settings").setItems(new String[]{defaultPhone?"Default phone · G Phone":"Set as default phone","Incoming call notifications","App permissions","Export favorites","Import favorites","Appearance"},(d,i)->{
            try{if(i==0&&!defaultPhone){Intent intent=Build.VERSION.SDK_INT>=29?getSystemService(RoleManager.class).createRequestRoleIntent(RoleManager.ROLE_DIALER):new Intent(TelecomManager.ACTION_CHANGE_DEFAULT_DIALER).putExtra(TelecomManager.EXTRA_CHANGE_DEFAULT_DIALER_PACKAGE_NAME,getPackageName());startActivityForResult(intent,8);}
            if(i==1){if(Build.VERSION.SDK_INT>=33&&!granted(permission.POST_NOTIFICATIONS))ask(permission.POST_NOTIFICATIONS,5);else if(Build.VERSION.SDK_INT>=34&&!getSystemService(NotificationManager.class).canUseFullScreenIntent())startActivity(new Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,Uri.parse("package:"+getPackageName())));else startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,getPackageName()));}
            if(i==5)startActivity(new Intent(this,Appearance.class));
            if(i==3)startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/json").putExtra(Intent.EXTRA_TITLE,"GPhone-favorites.json"),10);
            if(i==4)startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("application/json"),11);
            if(i==2)startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+getPackageName())));}catch(RuntimeException e){toast("This setting is unavailable on this device");}}).show();}
    protected void onActivityResult(int id,int result,Intent data){super.onActivityResult(id,result,data);if((id==10||id==11)&&result==RESULT_OK&&data!=null&&data.getData()!=null){
        Uri file=data.getData();worker.execute(()->{String message;
            try{if(id==10){try(OutputStream stream=getContentResolver().openOutputStream(file,"wt")){stream.write(new JSONObject(prefs.getAll()).toString().getBytes("UTF-8"));}message="Favorites exported";}
            else{ByteArrayOutputStream bytes=new ByteArrayOutputStream();try(InputStream stream=getContentResolver().openInputStream(file)){byte[] block=new byte[4096];int count;while((count=stream.read(block))!=-1){if(bytes.size()+count>1048576)throw new IOException();bytes.write(block,0,count);}}
            JSONObject j=new JSONObject(bytes.toString("UTF-8"));SharedPreferences.Editor edit=prefs.edit();Iterator<String> keys=j.keys();while(keys.hasNext()){String key=keys.next();Object value=j.get(key);if(!(value instanceof String)||!key.matches("[+0-9*#]{1,80}")||((String)value).trim().isEmpty())throw new IOException();edit.putString(key,(String)value);}if(!edit.commit())throw new IOException();message="Favorites imported";}}
            catch(Exception e){message="Unable to read or write the favorites file";}final String status=message;runOnUiThread(()->{if(!isDestroyed()){toast(status);draw();}});});}if(id==8&&result==RESULT_OK&&Build.VERSION.SDK_INT>=33&&!granted(permission.POST_NOTIFICATIONS))ask(permission.POST_NOTIFICATIONS,5);}
    void directory(LinearLayout body){String pageName=tab;String perm=tab.equals("Recents")?permission.READ_CALL_LOG:tab.equals("Contacts")?permission.READ_CONTACTS:null;
        if(perm!=null&&!granted(perm)){body.addView(label(tab.equals("Contacts")?"Allow contacts access to find and call people.":"Set G Phone as your default phone and allow call history access.",16));button(body,"Allow access",()->ask(perm,3),true);if(tab.equals("Recents"))button(body,"Default phone settings",()->settings(),false);return;}
        EditText search=new EditText(this);search.setSingleLine();search.setHint("Search "+tab.toLowerCase(Locale.ROOT));search.setText(query);input(search);body.addView(search);
        if(tab.equals("Favorites"))button(body,"Add number or service code",()->saveDialog(""),false);
        list=new ListView(this);body.addView(list,new LinearLayout.LayoutParams(-1,0,1));TextView empty=label("No entries",16);body.addView(empty);list.setEmptyView(empty);items=new ArrayList<>();filter();
        watch(search,s->{query=s;filter();});
        list.setOnItemClickListener((a,v,i,id)->select(adapter.getItem(i)));list.setOnItemLongClickListener((a,v,i,id)->{Item x=adapter.getItem(i);if(pageName.equals("Favorites"))new AlertDialog.Builder(this).setMessage("Remove "+x.name+" from favorites?").setPositiveButton("Remove",(d,w)->{prefs.edit().remove(x.number).apply();draw();}).setNegativeButton("Cancel",null).show();else saveNamed(x.number,x.name);return true;});
        final int token=generation;worker.execute(()->{List<Item> loaded=new ArrayList<>();String error=null;try{load(pageName,loaded);}catch(Exception e){error="Unable to read this list";}final String msg=error;runOnUiThread(()->{if(token!=generation)return;items=loaded;filter();if(msg!=null)toast(msg);});});}
    void filter(){List<Item> found=new ArrayList<>();String q=query.toLowerCase(Locale.ROOT);for(Item i:items)if((i.name+" "+i.detail+" "+i.number).toLowerCase(Locale.ROOT).contains(q))found.add(i);
        adapter=new ArrayAdapter<>(this,android.R.layout.simple_list_item_1,found);list.setAdapter(adapter);}
    void load(String t,List<Item> out)throws Exception{
        if(t.equals("Favorites")){for(Map.Entry<String,?> e:prefs.getAll().entrySet())out.add(new Item(String.valueOf(e.getValue()),e.getKey(),e.getKey()));out.sort((a,b)->a.name.compareToIgnoreCase(b.name));return;}
        boolean people=t.equals("Contacts");Uri uri=people?ContactsContract.CommonDataKinds.Phone.CONTENT_URI:CallLog.Calls.CONTENT_URI;
        String[] cols=people?new String[]{"display_name","data1"}:new String[]{"name","number","date","type"};
        try(Cursor c=getContentResolver().query(uri,cols,null,null,people?"display_name COLLATE LOCALIZED":"date DESC")){while(c!=null&&c.moveToNext()&&(people||out.size()<200)){
            String n=c.getString(1),name=c.getString(0);if(n==null||n.isEmpty())continue;String detail=n;if(!people){int type=c.getInt(3);String kind=type==1?"Incoming":type==2?"Outgoing":type==3?"Missed":type==5?"Rejected":"Call";detail=kind+" · "+android.text.format.DateUtils.getRelativeTimeSpanString(c.getLong(2))+" · "+n;}
            out.add(new Item(name==null||name.isEmpty()?n:name,detail,n));}}}
    void select(Item item){digits=item.number;tab="Keypad";query="";draw();}
    void saveDialog(String n){LinearLayout form=column();EditText name=new EditText(this),number=new EditText(this);name.setHint("Name");number.setHint("Number or USSD");number.setInputType(3);number.setText(n);form.addView(name);form.addView(number);new AlertDialog.Builder(this).setTitle("Save favorite").setView(form).setPositiveButton("Save",(d,w)->saveNamed(number.getText().toString(),name.getText().toString())).setNegativeButton("Cancel",null).show();}
    void saveNamed(String num,String name){String n=PhoneNumberUtils.stripSeparators(num);if(n==null||!n.matches("[+0-9*#]{1,80}")||name.trim().isEmpty()){toast("Enter a name and valid number");return;}prefs.edit().putString(n,name.trim()).apply();toast("Saved "+name.trim());if(tab.equals("Favorites"))draw();}
}
