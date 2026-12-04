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
    TextView directorySummary;
    Item detailItem;
    String recentFilter="All"; LinearLayout recentFilters;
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
    @Override protected void onNewIntent(Intent intent){super.onNewIntent(intent);setIntent(intent);if(Intent.ACTION_DIAL.equals(intent.getAction())){detailItem=null;tab="Keypad";query="";digits=intent.getData()!=null&&"tel".equals(intent.getScheme())?intent.getData().getSchemeSpecificPart():"";draw();}}
    protected void onPause(){sims.stop();super.onPause();}
    protected void onDestroy(){generation++;worker.shutdownNow();super.onDestroy();}
    protected void onSaveInstanceState(Bundle s){super.onSaveInstanceState(s);s.putInt("subscription",sims.selected);s.putString("tab",tab);s.putString("digits",digits);}
    TelecomManager phone(){return getSystemService(TelecomManager.class);}
    boolean granted(String p){return checkSelfPermission(p)==PackageManager.PERMISSION_GRANTED;}
    void ask(String p,int id){requestPermissions(new String[]{p},id);}
    void draw(){generation++;sims.detachNetwork();if(!tab.equals("G Dials"))sims.stop();page();
        if(detailItem!=null){contactDetail(detailItem);return;}
        LinearLayout head=row(root);
        TextView brand=label("G Phone",24);brand.setTypeface(android.graphics.Typeface.create("sans-serif-medium",0));brand.setLetterSpacing(-.025f);
        android.graphics.drawable.Drawable mark=getDrawable(R.drawable.phone);
        mark.setBounds(0,0,dp(32),dp(32));brand.setCompoundDrawables(mark,null,null,null);brand.setCompoundDrawablePadding(dp(10));
        head.addView(brand,new LinearLayout.LayoutParams(0,dp(54),1));
        Button menu=button(head,"⋮",this::settings,false);
        menu.setLayoutParams(new LinearLayout.LayoutParams(dp(48),dp(48)));
        menu.setContentDescription("Phone settings");
        if(!tab.equals("Keypad")){TextView heading=label(tab,32);heading.setTypeface(android.graphics.Typeface.create("sans-serif-medium",0));heading.setLetterSpacing(-.035f);root.addView(heading);}
        LinearLayout body=column();
        root.addView(body,new LinearLayout.LayoutParams(-1,0,1));
        if(tab.equals("Keypad"))pad(body);else if(tab.equals("G Dials"))sims.render(body);else directory(body);

        LinearLayout nav=row(root);nav.setBackground(tile(0xff101a20,25));nav.setPadding(dp(4),dp(4),dp(4),dp(4));
        int[] icons={android.R.drawable.ic_dialog_dialer,android.R.drawable.ic_menu_recent_history,
            android.R.drawable.ic_menu_myplaces,R.drawable.phone,android.R.drawable.btn_star_big_off};
        for(int i=0;i<tabs.length;i++){
            String destination=tabs[i];
            boolean selected=destination.equals(tab);
            Button item=button(nav,destination,()->{tab=destination;query="";draw();},false);
            item.setBackground(selected?tile(mix(0xff17252a,teal,.14f),19):new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x22ffffff),null,null));
            item.setElevation(0);item.setTextSize(10);item.setTextColor(selected?teal:muted);
            item.setGravity(Gravity.CENTER);item.setSelected(selected);
            item.getLayoutParams().height=dp(58);item.setPadding(0,dp(6),0,dp(4));item.setTypeface(android.graphics.Typeface.create("sans-serif-medium",0));
            icon(item,icons[i],selected?teal:muted,20);
        }
    }
    void pad(LinearLayout body){
        int[] material = DialerMaterial.THEMES[Style.get(this,"dialMaterial",DialerMaterial.THEMES.length)];
        int palette=Style.get(this,"dialTheme",Style.themes.length);
        if(palette!=0){material=material.clone();material[0]=mix(material[0],Style.accent[palette],.15f);material[1]=mix(material[1],Style.accent[palette],.64f);material[2]=mix(material[2],Style.light[palette],.72f);}
        root.setBackground(new DialerMaterial(material,true,false,0));
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);body.addView(scroll,-1,-1);
        LinearLayout p=column();p.setGravity(Gravity.CENTER_VERTICAL);p.setPadding(dp(6),dp(2),dp(6),dp(4));scroll.addView(p);
        ImageView emblem=new ImageView(this);
        android.graphics.drawable.Drawable handset=getDrawable(android.R.drawable.ic_menu_call).mutate();
        handset.setTint(white);
        emblem.setImageDrawable(handset);
        emblem.setPadding(dp(15),dp(15),dp(15),dp(15));
        emblem.setBackground(new DialerMaterial(material,false,false,dp(23)));
        LinearLayout.LayoutParams emblemSize=new LinearLayout.LayoutParams(dp(54),dp(54));
        emblemSize.gravity=Gravity.CENTER_HORIZONTAL;
        emblemSize.bottomMargin=dp(8);
        p.addView(emblem,emblemSize);
        entry=new EditText(this);entry.setSingleLine();entry.setGravity(17);entry.setTextSize(34);entry.setTypeface(android.graphics.Typeface.create("sans-serif-light",0));entry.setLetterSpacing(.025f);entry.setInputType(3);entry.setShowSoftInputOnFocus(false);entry.setHint("Phone number");input(entry);entry.setBackground(tile(mix(material[0],material[1],.20f),22));entry.setPadding(dp(12),dp(10),dp(12),dp(10));entry.setText(digits);entry.setSelection(entry.length());p.addView(entry);
        watch(entry,s->digits=s);String[] letters={"","ABC","DEF","GHI","JKL","MNO","PQRS","TUV","WXYZ","","＋",""};
        String keys="123456789*0#";for(int i=0;i<4;i++){LinearLayout r=row(p);for(int j=0;j<3;j++){int k=i*3+j;String key=keys.substring(k,k+1);
            Button b=button(r,key,()->insert(key),false);
            android.text.SpannableString caption=new android.text.SpannableString(key+(letters[k].isEmpty()?"":"\n"+letters[k]));
            if(caption.length()>1)caption.setSpan(new android.text.style.AbsoluteSizeSpan(11,true),2,caption.length(),0);
            b.setBackground(new DialerMaterial(material,false,false,dp(32)));
            b.setTextSize(28);b.setText(caption);b.setGravity(Gravity.CENTER);b.setIncludeFontPadding(false);
            b.getLayoutParams().height=dp(64);b.setTypeface(android.graphics.Typeface.create("sans-serif-light",0));
            ((LinearLayout.LayoutParams)b.getLayoutParams()).setMargins(dp(5),dp(4),dp(5),dp(5));b.setContentDescription(key+" "+letters[k]);b.setOnClickListener(v->{v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);insert(key);});if(key.equals("0"))b.setOnLongClickListener(v->{insert("+");return true;});}}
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
        if(id==1&&granted(permission.CALL_PHONE))call();else if(id==2&&granted(permission.READ_PHONE_STATE))choose(normalized());else draw();}
    void settings(){
        boolean defaultPhone=getPackageName().equals(phone().getDefaultDialerPackage());
        ScrollView scroll=new ScrollView(this);LinearLayout content=column();content.setPadding(dp(16),dp(4),dp(16),dp(12));scroll.addView(content);
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Phone settings").setView(scroll).setNegativeButton("Close",null).create();
        TextView status=label(defaultPhone?"G Phone is your default phone":"Set G Phone as your default phone",17);status.setTextColor(teal);status.setTypeface(null,1);content.addView(status);
        String[] titles={defaultPhone?"Default phone settings":"Set as default phone","Incoming call notifications","App permissions","Export favorites","Import favorites","Appearance"};
        String[] subtitles={"Manage Android calling role","Ringing, lock screen and notification access","Contacts, calls and SIM access","Save a local copy of favorites","Restore favorites from a file","Keypad materials, caller themes and animations"};
        int[] order={5,0,1,2,3,4};for(int i:order){
            LinearLayout card=column();card.setPadding(dp(12),dp(9),dp(12),dp(9));card.setBackground(tile(0xff18262c,20));LinearLayout.LayoutParams size=new LinearLayout.LayoutParams(-1,-2);size.setMargins(0,dp(4),0,dp(4));content.addView(card,size);
            TextView title=label(titles[i],17);title.setTypeface(android.graphics.Typeface.create("sans-serif-medium",0));card.addView(title);TextView detail=label(subtitles[i],13);detail.setTextColor(muted);card.addView(detail);
            card.setFocusable(true);animatePress(card);card.setOnClickListener(v->{dialog.dismiss();settingAction(i,defaultPhone);});
        }
        dialog.show();
    }
    void settingAction(int i,boolean defaultPhone){
        if(i==0&&defaultPhone){try{startActivity(new Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS));}catch(RuntimeException e){toast("Default app settings unavailable");}return;}
            try{if(i==0&&!defaultPhone){Intent intent=Build.VERSION.SDK_INT>=29?getSystemService(RoleManager.class).createRequestRoleIntent(RoleManager.ROLE_DIALER):new Intent(TelecomManager.ACTION_CHANGE_DEFAULT_DIALER).putExtra(TelecomManager.EXTRA_CHANGE_DEFAULT_DIALER_PACKAGE_NAME,getPackageName());startActivityForResult(intent,8);}
            if(i==1){if(Build.VERSION.SDK_INT>=33&&!granted(permission.POST_NOTIFICATIONS))ask(permission.POST_NOTIFICATIONS,5);else if(Build.VERSION.SDK_INT>=34&&!getSystemService(NotificationManager.class).canUseFullScreenIntent())startActivity(new Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,Uri.parse("package:"+getPackageName())));else startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,getPackageName()));}
            if(i==5)startActivity(new Intent(this,Appearance.class));
            if(i==3)startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/json").putExtra(Intent.EXTRA_TITLE,"GPhone-favorites.json"),10);
            if(i==4)startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("application/json"),11);
            if(i==2)startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+getPackageName())));}catch(RuntimeException e){toast("This setting is unavailable on this device");} }
    protected void onActivityResult(int id,int result,Intent data){super.onActivityResult(id,result,data);if((id==10||id==11)&&result==RESULT_OK&&data!=null&&data.getData()!=null){
        Uri file=data.getData();worker.execute(()->{String message;
            try{if(id==10){try(OutputStream stream=getContentResolver().openOutputStream(file,"wt")){stream.write(new JSONObject(prefs.getAll()).toString().getBytes("UTF-8"));}message="Favorites exported";}
            else{ByteArrayOutputStream bytes=new ByteArrayOutputStream();try(InputStream stream=getContentResolver().openInputStream(file)){byte[] block=new byte[4096];int count;while((count=stream.read(block))!=-1){if(bytes.size()+count>1048576)throw new IOException();bytes.write(block,0,count);}}
            JSONObject j=new JSONObject(bytes.toString("UTF-8"));SharedPreferences.Editor edit=prefs.edit();Iterator<String> keys=j.keys();while(keys.hasNext()){String key=keys.next();Object value=j.get(key);if(!(value instanceof String)||!key.matches("[+0-9*#]{1,80}")||((String)value).trim().isEmpty())throw new IOException();edit.putString(key,(String)value);}if(!edit.commit())throw new IOException();message="Favorites imported";}}
            catch(Exception e){message="Unable to read or write the favorites file";}final String status=message;runOnUiThread(()->{if(!isDestroyed()){toast(status);draw();}});});}if(id==8&&result==RESULT_OK&&Build.VERSION.SDK_INT>=33&&!granted(permission.POST_NOTIFICATIONS))ask(permission.POST_NOTIFICATIONS,5);}
    void directory(LinearLayout body){String pageName=tab;String perm=tab.equals("Recents")?permission.READ_CALL_LOG:tab.equals("Contacts")?permission.READ_CONTACTS:null;
        if(perm!=null&&!granted(perm)){body.addView(label(tab.equals("Contacts")?"Allow contacts access to find and call people.":"Set G Phone as your default phone and allow call history access.",16));button(body,"Allow access",()->ask(perm,3),true);if(tab.equals("Recents"))button(body,"Default phone settings",()->settings(),false);return;}
        EditText search=new EditText(this);search.setSingleLine();search.setHint("Search "+tab.toLowerCase(Locale.ROOT));search.setText(query);input(search);search.setBackground(tile(0xff17242a,24));search.setPadding(dp(18),0,dp(18),0);body.addView(search,new LinearLayout.LayoutParams(-1,dp(52)));
        if(tab.equals("Recents")){recentFilters=row(body);recentFilters.setPadding(0,dp(8),0,dp(4));recentChips();}
        directorySummary=label("Loading…",13);directorySummary.setTextColor(muted);directorySummary.setLetterSpacing(.035f);body.addView(directorySummary);
        if(tab.equals("Favorites"))button(body,"Add number or service code",()->saveDialog(""),false);
        if(tab.equals("Contacts"))button(body,"Add contact",()->{try{startActivity(new Intent(Intent.ACTION_INSERT,ContactsContract.Contacts.CONTENT_URI));}catch(RuntimeException e){toast("Contact editor unavailable");}},false);
        list=new ListView(this);list.setDivider(null);list.setDividerHeight(dp(6));list.setClipToPadding(false);list.setPadding(0,dp(4),0,dp(8));body.addView(list,new LinearLayout.LayoutParams(-1,0,1));TextView empty=label("No entries to display",16);empty.setGravity(Gravity.CENTER);body.addView(empty);list.setEmptyView(empty);items=new ArrayList<>();filter();
        watch(search,s->{query=s;filter();});
        list.setOnItemClickListener((a,v,i,id)->select(adapter.getItem(i)));list.setOnItemLongClickListener((a,v,i,id)->{Item x=adapter.getItem(i);if(pageName.equals("Favorites"))new AlertDialog.Builder(this).setMessage("Remove "+x.name+" from favorites?").setPositiveButton("Remove",(d,w)->{prefs.edit().remove(x.number).apply();draw();}).setNegativeButton("Cancel",null).show();else saveNamed(x.number,x.name);return true;});
        final int token=generation;worker.execute(()->{List<Item> loaded=new ArrayList<>();String error=null;try{load(pageName,loaded);}catch(Exception e){error="Unable to read this list";}final String msg=error;runOnUiThread(()->{if(token!=generation)return;items=loaded;filter();if(msg!=null)toast(msg);});});}
    void recentChips(){recentFilters.removeAllViews();for(String kind:new String[]{"All","Missed","Incoming","Outgoing"}){Button b=button(recentFilters,kind,()->{recentFilter=kind;recentChips();filter();},kind.equals(recentFilter));b.setTextSize(12);b.setElevation(0);b.getLayoutParams().height=dp(44);}}
    void filter(){List<Item> found=new ArrayList<>();String q=query.toLowerCase(Locale.ROOT);for(Item i:items)if((!tab.equals("Recents")||recentFilter.equals("All")||i.detail.startsWith(recentFilter+" ·"))&&(i.name+" "+i.detail+" "+i.number).toLowerCase(Locale.ROOT).contains(q))found.add(i);
        directorySummary.setText(found.size()+" "+(tab.equals("Recents")?"calls":tab.equals("Contacts")?"contacts":"favorites")+(query.isEmpty()?"":" found"));
        adapter=new ArrayAdapter<Item>(this,android.R.layout.simple_list_item_1,found){
            @Override public View getView(int position,View recycled,android.view.ViewGroup parent){
                Item item=getItem(position); LinearLayout card;
                if(recycled instanceof LinearLayout)card=(LinearLayout)recycled;else{
                    card=new LinearLayout(Main.this);card.setGravity(Gravity.CENTER_VERTICAL);card.setPadding(dp(10),dp(9),dp(10),dp(9));card.setMinimumHeight(dp(74));card.setBackground(tile(0xff142126,21));
                    TextView avatar=label("",19);avatar.setGravity(Gravity.CENTER);avatar.setTypeface(null,1);card.addView(avatar,new LinearLayout.LayoutParams(dp(46),dp(46)));
                    LinearLayout words=column();words.setPadding(dp(10),0,dp(6),0);card.addView(words,new LinearLayout.LayoutParams(0,-2,1));
                    TextView name=label("",17);name.setTypeface(android.graphics.Typeface.create("sans-serif-medium",0));name.setSingleLine();name.setEllipsize(android.text.TextUtils.TruncateAt.END);words.addView(name);
                    TextView info=label("",13);info.setMaxLines(2);info.setEllipsize(android.text.TextUtils.TruncateAt.END);words.addView(info);
                    ImageView arrow=new ImageView(Main.this);arrow.setImageResource(android.R.drawable.ic_menu_call);arrow.setColorFilter(teal);arrow.setPadding(dp(10),dp(10),dp(10),dp(10));card.addView(arrow,new LinearLayout.LayoutParams(dp(42),dp(42)));
                    arrow.setFocusable(false);arrow.setBackground(tile(mix(0xff17252a,teal,.14f),24));
                }
                TextView avatar=(TextView)card.getChildAt(0);LinearLayout words=(LinearLayout)card.getChildAt(1);
                String name=item.name.trim();String initial=name.isEmpty()?"?":new String(Character.toChars(name.codePointAt(0))).toUpperCase(Locale.ROOT);
                avatar.setText(initial);int color=mix(0xff17272d,teal,.29f);avatar.setBackground(tile(color,24));avatar.setTextColor(ink);
                ((TextView)words.getChildAt(0)).setText(item.name);TextView info=(TextView)words.getChildAt(1);info.setText(item.detail);info.setTextColor(item.detail.startsWith("Missed ·")||item.detail.startsWith("Rejected ·")?0xffffa0a8:muted);
                ImageView action=(ImageView)card.getChildAt(2);action.setContentDescription("Call "+item.name);action.setOnClickListener(v->callItem(item));
                card.setContentDescription(item.name+", "+item.detail+". Open details");card.setOnClickListener(v->select(item));card.setOnLongClickListener(v->{select(item);return true;});return card;
            }
        };list.setAdapter(adapter);}
    void load(String t,List<Item> out)throws Exception{
        if(t.equals("Favorites")){for(Map.Entry<String,?> e:prefs.getAll().entrySet())out.add(new Item(String.valueOf(e.getValue()),e.getKey(),e.getKey()));out.sort((a,b)->a.name.compareToIgnoreCase(b.name));return;}
        boolean people=t.equals("Contacts");Uri uri=people?ContactsContract.CommonDataKinds.Phone.CONTENT_URI:CallLog.Calls.CONTENT_URI;
        String[] cols=people?new String[]{"display_name","data1"}:new String[]{"name","number","date","type","duration"};
        try(Cursor c=getContentResolver().query(uri,cols,null,null,people?"display_name COLLATE LOCALIZED":"date DESC")){while(c!=null&&c.moveToNext()&&(people||out.size()<200)){
            String n=c.getString(1),name=c.getString(0);if(n==null||n.isEmpty())continue;String detail=n;if(!people){int type=c.getInt(3);String kind=type==1?"Incoming":type==2?"Outgoing":type==3?"Missed":type==5?"Rejected":"Call";detail=kind+" · "+android.text.format.DateUtils.getRelativeTimeSpanString(c.getLong(2))+" · "+n;long seconds=c.getLong(4);if(seconds>0)detail+=" · "+String.format(Locale.ROOT,"%d:%02d",seconds/60,seconds%60);}
            out.add(new Item(name==null||name.isEmpty()?n:name,detail,n));}}}
    void select(Item item){detailItem=item;draw();}
    void callItem(Item item){digits=item.number;call();}
    @Override public void onBackPressed(){if(detailItem!=null){detailItem=null;draw();}else super.onBackPressed();}
    void backToDirectory(){detailItem=null;draw();}
    void contactDetail(Item item){
        LinearLayout header=row(root);Button back=button(header,"‹",this::backToDirectory,false);back.setContentDescription("Back to "+tab);back.setLayoutParams(new LinearLayout.LayoutParams(dp(48),dp(48)));TextView section=label(tab.equals("Recents")?"Call details":"Contact details",20);section.setTypeface(null,1);header.addView(section,new LinearLayout.LayoutParams(0,-2,1));
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));LinearLayout content=column();content.setPadding(dp(2),dp(16),dp(2),dp(12));scroll.addView(content);
        LinearLayout identity=column();identity.setGravity(Gravity.CENTER);identity.setPadding(dp(14),dp(22),dp(14),dp(18));identity.setBackground(tile(mix(0xff14232a,teal,.10f),28));content.addView(identity,-1,-2);
        FrameLayout portrait=new FrameLayout(this);identity.addView(portrait,new LinearLayout.LayoutParams(dp(100),dp(100)));
        TextView initials=label("",42);initials.setGravity(Gravity.CENTER);initials.setTypeface(android.graphics.Typeface.create("sans-serif-light",0));String name=item.name.trim();initials.setText(name.isEmpty()?"?":new String(Character.toChars(name.codePointAt(0))).toUpperCase(Locale.ROOT));initials.setBackground(tile(mix(0xff1b3237,teal,.36f),50));portrait.addView(initials,new FrameLayout.LayoutParams(-1,-1));
        ImageView image=new ImageView(this);image.setScaleType(ImageView.ScaleType.CENTER_CROP);image.setBackground(tile(0xff203638,50));image.setClipToOutline(true);image.setVisibility(View.GONE);portrait.addView(image,new FrameLayout.LayoutParams(-1,-1));
        TextView title=label(item.name,29);title.setGravity(Gravity.CENTER);title.setTypeface(android.graphics.Typeface.create("sans-serif-medium",0));identity.addView(title);TextView number=label(item.number,17);number.setGravity(Gravity.CENTER);number.setTextColor(muted);number.setTextIsSelectable(true);identity.addView(number);
        LinearLayout actions=row(content);actions.setPadding(0,dp(12),0,dp(12));Button dial=button(actions,"Call",()->callItem(item),true);icon(dial,android.R.drawable.ic_menu_call,0xff041911,24);Button sms=button(actions,"Message",()->{try{startActivity(new Intent(Intent.ACTION_SENDTO,Uri.fromParts("smsto",item.number,null)));}catch(RuntimeException e){toast("Messaging unavailable");}},false);icon(sms,android.R.drawable.ic_dialog_email,ink,24);Button edit=button(actions,"Keypad",()->{digits=item.number;tab="Keypad";query="";detailItem=null;draw();},false);icon(edit,android.R.drawable.ic_dialog_dialer,ink,24);for(int i=0;i<actions.getChildCount();i++)actions.getChildAt(i).getLayoutParams().height=dp(76);
        boolean saved=prefs.contains(item.number);Button favorite=button(content,saved?"Remove from favorites":"Add to favorites",()->{if(prefs.contains(item.number)){prefs.edit().remove(item.number).apply();draw();}else{saveNamed(item.number,item.name);draw();}},false);favorite.setContentDescription(saved?"Remove favorite":"Add favorite");
        Button copy=button(content,"Copy phone number",()->{getSystemService(android.content.ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("Phone number",item.number));toast("Number copied");},false);
        if(!item.detail.equals(item.number)){TextView activity=label("Selected call",18);activity.setTypeface(null,1);content.addView(activity);TextView event=label(item.detail,15);event.setPadding(dp(14),dp(14),dp(14),dp(14));event.setBackground(tile(0xff17242a,20));content.addView(event);}
        TextView historyTitle=label("Recent activity",19);historyTitle.setTypeface(null,1);content.addView(historyTitle);LinearLayout history=column();content.addView(history);TextView pending=label(granted(permission.READ_CALL_LOG)?"Loading call history…":"Call history permission is not enabled.",14);pending.setTextColor(muted);history.addView(pending);
        int token=generation;worker.execute(()->{android.graphics.Bitmap photo=null;List<String> events=new ArrayList<>();Uri contact=null;
            if(granted(permission.READ_CONTACTS))try{Uri lookup=Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI,Uri.encode(item.number));try(Cursor c=getContentResolver().query(lookup,new String[]{ContactsContract.PhoneLookup._ID},null,null,null)){if(c!=null&&c.moveToFirst())contact=ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI,c.getLong(0));}if(contact!=null)try(InputStream stream=ContactsContract.Contacts.openContactPhotoInputStream(getContentResolver(),contact,false)){if(stream!=null)photo=android.graphics.BitmapFactory.decodeStream(stream);}}catch(Exception ignored){}
            if(granted(permission.READ_CALL_LOG))try(Cursor c=getContentResolver().query(CallLog.Calls.CONTENT_URI,new String[]{"number","type","date","duration"},"number = ?",new String[]{item.number},"date DESC")){while(c!=null&&c.moveToNext()&&events.size()<12){int type=c.getInt(1);String kind=type==1?"Incoming":type==2?"Outgoing":type==3?"Missed":type==5?"Rejected":"Call";long duration=c.getLong(3);events.add(kind+" · "+android.text.format.DateUtils.getRelativeTimeSpanString(c.getLong(2))+(duration>0?" · "+String.format(Locale.ROOT,"%d:%02d",duration/60,duration%60):""));}}catch(Exception ignored){}
            final android.graphics.Bitmap picture=photo;final Uri person=contact;runOnUiThread(()->{if(token!=generation||isDestroyed())return;if(picture!=null){image.setImageBitmap(picture);image.setVisibility(View.VISIBLE);initials.setVisibility(View.GONE);}if(person!=null)button(content,"View or edit saved contact",()->{try{startActivity(new Intent(Intent.ACTION_VIEW,person));}catch(RuntimeException e){toast("Contact editor unavailable");}},false);history.removeAllViews();if(events.isEmpty()){TextView empty=label(granted(permission.READ_CALL_LOG)?"No matching recent calls":"Call history permission is not enabled.",14);empty.setTextColor(muted);history.addView(empty);}else for(String event:events){TextView e=label(event,15);e.setTextColor(event.startsWith("Missed")?0xffffa0a8:ink);e.setPadding(dp(12),dp(12),dp(12),dp(12));e.setBackground(tile(0xff17242a,16));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,dp(3),0,dp(3));history.addView(e,lp);}});});
    }
    void saveDialog(String n){LinearLayout form=column();EditText name=new EditText(this),number=new EditText(this);name.setHint("Name");number.setHint("Number or USSD");number.setInputType(3);number.setText(n);form.addView(name);form.addView(number);new AlertDialog.Builder(this).setTitle("Save favorite").setView(form).setPositiveButton("Save",(d,w)->saveNamed(number.getText().toString(),name.getText().toString())).setNegativeButton("Cancel",null).show();}
    void saveNamed(String num,String name){String n=PhoneNumberUtils.stripSeparators(num);if(n==null||!n.matches("[+0-9*#]{1,80}")||name.trim().isEmpty()){toast("Enter a name and valid number");return;}prefs.edit().putString(n,name.trim()).apply();toast("Saved "+name.trim());if(tab.equals("Favorites"))draw();}
}
