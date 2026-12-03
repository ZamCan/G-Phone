package tz.zamcan.gphone;

import android.Manifest;
import android.app.AlertDialog;
import android.content.*;
import android.net.Uri;
import android.os.Build;
import android.telecom.PhoneAccountHandle;
import android.telephony.*;
import android.widget.*;
import java.io.*;
import java.util.*;

final class SimDirectory {
    private final Main app;
    private final SubscriptionManager manager;
    private final TelephonyManager telephony;
    private final List<String[]> catalog=new ArrayList<>();
    private final Map<String,String> operators=new HashMap<>();
    private boolean listening;
    int selected=-1;
    private final SubscriptionManager.OnSubscriptionsChangedListener changes=
        new SubscriptionManager.OnSubscriptionsChangedListener(){
            public void onSubscriptionsChanged(){if(listening && app.tab.equals("G Dials"))app.draw();}
        };

    SimDirectory(Main activity){
        app=activity;
        manager=app.getSystemService(SubscriptionManager.class);
        telephony=app.getSystemService(TelephonyManager.class);
        try(BufferedReader reader=new BufferedReader(new InputStreamReader(app.getAssets().open("operators.tsv"),"UTF-8"))){
            String row;while((row=reader.readLine())!=null){String[] fields=row.split("\t",3);if(fields.length==3)operators.put(fields[0]+"/"+fields[1],fields[2]);}
        }catch(IOException ignored){}
        for(String asset:new String[]{"services.tsv","network-queries.tsv"})try(BufferedReader reader=new BufferedReader(new InputStreamReader(app.getAssets().open(asset),"UTF-8"))){
            String row;while((row=reader.readLine())!=null)catalog.add(row.split("\t",-1));
        }catch(IOException e){app.toast("Service directory unavailable");}
    }
    void start(){
        if(manager==null||listening||!app.granted(Manifest.permission.READ_PHONE_STATE))return;
        try{manager.addOnSubscriptionsChangedListener(changes);listening=true;}catch(RuntimeException ignored){}
    }
    private TelephonyManager observedLine;
    private PhoneStateListener networkListener;
    void detachNetwork(){
        if(observedLine!=null && networkListener!=null){
            try{observedLine.listen(networkListener,PhoneStateListener.LISTEN_NONE);}catch(RuntimeException ignored){}
        }
        observedLine=null;networkListener=null;
    }
    private void observeNetwork(TelephonyManager line,TextView status){
        status.setText("Checking network…");
        observedLine=line;
        networkListener=new PhoneStateListener(){
            @Override public void onServiceStateChanged(ServiceState state){
                if(networkListener!=this || state==null)return;
                String text;
                switch(state.getState()){
                    case ServiceState.STATE_IN_SERVICE:
                        String name=state.getOperatorAlphaLong();
                        text=(name==null||name.trim().isEmpty()?"Connected":name)+(state.getRoaming()?" · Roaming":"");
                        break;
                    case ServiceState.STATE_EMERGENCY_ONLY:text="Emergency calls only";break;
                    case ServiceState.STATE_POWER_OFF:text="Radio off";break;
                    default:text="No service";
                }
                status.setText(text);
            }
        };
        try{line.listen(networkListener,PhoneStateListener.LISTEN_SERVICE_STATE);}
        catch(RuntimeException unavailable){status.setText("Network status unavailable");detachNetwork();}
    }
    void stop(){detachNetwork();if(listening){try{manager.removeOnSubscriptionsChangedListener(changes);}catch(RuntimeException ignored){}listening=false;}}
    List<SubscriptionInfo> active(){
        if(manager==null)return Collections.emptyList();
        List<SubscriptionInfo> sims=manager.getActiveSubscriptionInfoList();
        return sims==null?Collections.emptyList():sims;
    }
    String network(SubscriptionInfo sim){
        if(Build.VERSION.SDK_INT>=29 && sim.getMccString()!=null && sim.getMncString()!=null)
            return sim.getMccString()+sim.getMncString();
        String code=telephony.createForSubscriptionId(sim.getSubscriptionId()).getSimOperator();
        return code==null?"":code;
    }
    String country(SubscriptionInfo sim){return sim.getCountryIso()==null?"":sim.getCountryIso().toLowerCase(Locale.ROOT);}
    String slot(SubscriptionInfo s){return s.getSimSlotIndex()<0?"Subscription":"SIM "+(s.getSimSlotIndex()+1);}
    String identity(SubscriptionInfo s){return s.getSubscriptionId()+"/"+country(s)+"/"+network(s);}
    SharedPreferences custom(SubscriptionInfo s){return app.getSharedPreferences("services_"+identity(s).replace('/','_'),0);}
    void render(LinearLayout body){
        if(!app.granted(Manifest.permission.READ_PHONE_STATE)){
            body.addView(app.label("Allow phone access to identify your active SIMs and match carrier services.",16));
            app.button(body,"Sync SIM cards",()->app.ask(Manifest.permission.READ_PHONE_STATE,40),true);return;
        }
        start();
        try{renderActive(body);}catch(RuntimeException e){
            detachNetwork();body.removeAllViews();selected=-1;
            body.addView(app.label("Android could not read the active subscriptions.",16));
            app.button(body,"Sync again",()->app.draw(),false);}
    }
    void renderActive(LinearLayout body){
        List<SubscriptionInfo> sims=active();if(sims.isEmpty()){
            selected=-1;body.addView(app.label("No active subscription visible. Enable a SIM or eSIM, then refresh.",16));app.button(body,"Sync again",()->app.draw(),false);return;}
        SubscriptionInfo choice=sims.get(0);for(SubscriptionInfo s:sims)if(s.getSubscriptionId()==selected)choice=s;
        final SubscriptionInfo sim=choice;selected=sim.getSubscriptionId();
        if(sims.size()>1){LinearLayout tabs=app.row(body);for(SubscriptionInfo s:sims)app.button(tabs,slot(s),()->{selected=s.getSubscriptionId();app.query="";app.draw();},s.getSubscriptionId()==selected);}
        TelephonyManager line=telephony.createForSubscriptionId(selected);
        String iso=country(sim), operator=network(sim),key=identity(sim);
        String region=iso.isEmpty()?"Country unavailable":new Locale("",iso).getDisplayCountry();
        CharSequence carrier=sim.getCarrierName();
        String carrierName=carrier==null||carrier.toString().trim().isEmpty()?operators.getOrDefault(iso+"/"+operator,slot(sim)):carrier.toString();
        LinearLayout carrierCard=app.column();
        carrierCard.setBackground(app.tile(app.pale,19));
        carrierCard.setPadding(app.dp(14),app.dp(6),app.dp(14),app.dp(6));
        body.addView(carrierCard,-1,-2);
        TextView heading=app.label(carrierName,21);heading.setTypeface(null,1);carrierCard.addView(heading);
        carrierCard.addView(app.label(slot(sim)+(iso.isEmpty()?"":" · "+region),14));
        if(app.granted(Manifest.permission.READ_PHONE_NUMBERS)){
            String number="";try{number=Build.VERSION.SDK_INT>=33?manager.getPhoneNumber(selected):sim.getNumber();}catch(RuntimeException ignored){}
            carrierCard.addView(app.label(number==null||number.trim().isEmpty()?"Number unavailable from SIM":number,14));
        }else app.button(carrierCard,"Show SIM phone number",()->app.ask(Manifest.permission.READ_PHONE_NUMBERS,42),false);
        TextView status=app.label("",15);status.setTextColor(app.teal);carrierCard.addView(status);
        observeNetwork(line,status);
        LinearLayout actions=app.row(body);app.button(actions,"Refresh",()->app.draw(),false);app.button(actions,"Add service",()->add(sim),false);
        EditText search=new EditText(app);search.setSingleLine();search.setHint("Search this SIM’s services");search.setText(app.query);app.input(search);body.addView(search);
        ListView list=new ListView(app);body.addView(list,new LinearLayout.LayoutParams(-1,0,1));
        TextView empty=app.label("No matching services. Add a code supplied by your operator.",16);body.addView(empty);list.setEmptyView(empty);
        List<String[]> available=new ArrayList<>();for(String[] r:catalog)
            if(CarrierMatch.accepts(r[3],r[4],iso,operator)&&available.stream().noneMatch(old->old[2].equals(r[2])&&r.length>6))available.add(r);
        for(Map.Entry<String,?> entry:custom(sim).getAll().entrySet())available.add(new String[]{String.valueOf(entry.getValue()),"Personal service",entry.getKey(),iso,operator,""});
        list.setDivider(null);
        Runnable filter=()->{
            SortedMap<String,List<String[]>> groups=new TreeMap<>();
            String term=app.query.trim().toLowerCase(Locale.ROOT);
            for(String[] row:available){
                if(!String.join(" ",row[0],row[1],row[2]).toLowerCase(Locale.ROOT).contains(term))continue;
                String[] parts=row[1].split(" · ");
                String group=parts[parts.length-1];
                if(group.equals("Airtime credit")||group.equals("Data")||group.equals("Bundles")||group.equals("Balance"))group="Airtime & data";
                groups.computeIfAbsent(group,k->new ArrayList<>()).add(row);
            }
            list.setAdapter(new ServiceCards(app,groups,
                entry->launch(key,entry),entry->details(sim,key,entry)));
        };
        filter.run();app.watch(search,q->{app.query=q;filter.run();});
    }
    private boolean querying;
    private void queryCarrier(String key,String[] item){
        if(querying){app.toast("A carrier request is already open");return;}
        if(!app.granted(Manifest.permission.CALL_PHONE)){pendingQuery=item;pendingKey=key;app.ask(Manifest.permission.CALL_PHONE,41);return;}
        try{
            SubscriptionInfo sim=null;for(SubscriptionInfo s:active())if(s.getSubscriptionId()==selected&&identity(s).equals(key))sim=s;
            if(sim==null){app.toast("SIM changed. Select the service again.");app.draw();return;}
            android.os.Handler handler=new android.os.Handler(android.os.Looper.getMainLooper());
            AlertDialog dialog=new AlertDialog.Builder(app).setTitle(slot(sim)+" · "+item[0]).setMessage("Waiting for your network…").setPositiveButton("Close",null).create();
            querying=true;dialog.setOnDismissListener(d->querying=false);dialog.show();
            Runnable timeout=()->{if(dialog.isShowing())dialog.setMessage("Your network has not returned a response.");};
            handler.postDelayed(timeout,45000);
            TelephonyManager.UssdResponseCallback response=new TelephonyManager.UssdResponseCallback(){
                public void onReceiveUssdResponse(TelephonyManager tm,String request,CharSequence result){handler.removeCallbacks(timeout);if(!app.isDestroyed()&&dialog.isShowing())dialog.setMessage(result);}
                public void onReceiveUssdResponseFailed(TelephonyManager tm,String request,int failure){handler.removeCallbacks(timeout);if(!app.isDestroyed()&&dialog.isShowing())dialog.setMessage("The carrier could not complete this request.");}
            };
            try{telephony.createForSubscriptionId(selected).sendUssdRequest(item[2],response,handler);}
            catch(RuntimeException e){handler.removeCallbacks(timeout);dialog.setMessage("USSD is unavailable on this line.");}
        }catch(RuntimeException e){querying=false;app.toast("SIM service unavailable");}
    }
    private String[] pendingQuery;
    void add(SubscriptionInfo s){LinearLayout form=app.column();EditText title=new EditText(app),code=new EditText(app);
        title.setHint("Service name");code.setHint("Carrier code");code.setInputType(3);form.addView(title);form.addView(code);
        new AlertDialog.Builder(app).setTitle("Add to "+slot(s)).setView(form).setNegativeButton("Cancel",null)
            .setPositiveButton("Save",(d,w)->{String n=code.getText().toString().trim(),t=title.getText().toString().trim();
                if(!n.matches("[+*#0-9]{1,80}")||t.isEmpty()){app.toast("Enter a name and a valid code");return;}
                custom(s).edit().putString(n,t).apply();app.draw();}).show();}
    void details(SubscriptionInfo sim,String key,String[] row){
        AlertDialog.Builder dialog=new AlertDialog.Builder(app).setTitle(row[0]).setMessage(slot(sim)+" · "+sim.getCarrierName()+"\n"+row[2]+"\n"+(row[5].isEmpty()?"Entered on this phone":Uri.parse(row[5]).getHost()))
            .setPositiveButton("Dial", (d,w)->route(key,row[2])).setNegativeButton("Cancel",null);
        if(!row[5].isEmpty())dialog.setNeutralButton("Source",(d,w)->{try{app.startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(row[5])));}catch(ActivityNotFoundException e){app.toast("No browser available");}});
        else dialog.setNeutralButton("Remove",(d,w)->{custom(sim).edit().remove(row[2]).apply();app.draw();});
        dialog.show();}
    String pendingKey,pendingNumber;
    void afterPermission(boolean allowed){String key=pendingKey,n=pendingNumber;String[] query=pendingQuery;pendingQuery=null;pendingKey=null;pendingNumber=null;if(query!=null){if(allowed&&app.tab.equals("G Dials"))queryCarrier(key,query);return;}if(allowed&&key!=null&&app.tab.equals("G Dials"))route(key,n);}
    void launch(String key,String[] item){
        if(item.length>6 && "query".equals(item[6])){queryCarrier(key,item);return;}
        if(item[1].endsWith("Emergency")){new AlertDialog.Builder(app).setTitle("Call "+item[0]+"?").setPositiveButton("Call",(d,i)->route(key,item[2])).setNegativeButton("Cancel",null).show();return;}
        route(key,item[2]);}
    void route(String key,String number){
        if(!app.granted(Manifest.permission.CALL_PHONE)){pendingKey=key;pendingNumber=number;app.ask(Manifest.permission.CALL_PHONE,41);return;}
        try{SubscriptionInfo match=null;for(SubscriptionInfo s:active())if(identity(s).equals(key))match=s;
            if(match==null||match.getSubscriptionId()!=selected){app.toast("SIM changed. Select the service again.");app.draw();return;}
            List<PhoneAccountHandle> accounts=app.phone().getCallCapablePhoneAccounts();
            if(Build.VERSION.SDK_INT>=30){for(PhoneAccountHandle h:accounts)if(telephony.getSubscriptionId(h)==match.getSubscriptionId()){app.place(number,h);return;}}
            else if(accounts.size()==1&&active().size()==1){app.place(number,accounts.get(0));return;}
            else if(!accounts.isEmpty()){final SubscriptionInfo confirmed=match;String[] names=new String[accounts.size()];for(int i=0;i<names.length;i++){
                android.telecom.PhoneAccount a=app.phone().getPhoneAccount(accounts.get(i));names[i]=a==null?"Calling account "+(i+1):String.valueOf(a.getLabel());}
                new AlertDialog.Builder(app).setTitle("Confirm calling account for "+slot(confirmed)).setItems(names,(d,i)->{try{for(SubscriptionInfo s:active())if(identity(s).equals(key)){app.place(number,accounts.get(i));return;}}catch(RuntimeException ignored){}app.toast("SIM changed");}).show();return;}
            app.toast("No calling account available for this SIM");
        }catch(RuntimeException e){app.toast("Android could not identify this SIM’s calling account");}
    }
}
