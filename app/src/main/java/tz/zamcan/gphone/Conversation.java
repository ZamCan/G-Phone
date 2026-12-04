package tz.zamcan.gphone;
import android.os.*;
import android.telecom.*;
import android.view.*;
import android.widget.*;
import android.app.*;
import java.util.*;

public class Conversation extends Surface{
    boolean keypad;
    public void onCreate(Bundle s){super.onCreate(s);getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED|WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON);keypad=getIntent().getBooleanExtra("pad",false);}
    public void onStart(){super.onStart();Line.screen=this;draw();}
    public void onStop(){if(Line.screen==this)Line.screen=null;super.onStop();}
    protected void onNewIntent(android.content.Intent i){super.onNewIntent(i);keypad=i.getBooleanExtra("pad",keypad);draw();}
    void draw(){Call c=Line.current();if(c==null){finish();return;}page();
        Line svc=Line.service;int state=c.getState();String status=state==Call.STATE_RINGING?"Incoming call":state==Call.STATE_ACTIVE?"Connected":state==Call.STATE_HOLDING?"On hold":state==Call.STATE_DISCONNECTED?"Call ended":"Calling";
        boolean incoming=state==Call.STATE_RINGING;
        teal=highlight(Style.get(this,incoming?"ringTheme":"callTheme",Style.themes.length));
        root.setBackground(new android.graphics.drawable.GradientDrawable(
            android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{mix(0xff071415,teal,.21f),0xff0a1517,0xff070f11}));
        if(svc==null){finish();return;}
        ScrollView scroll=new ScrollView(this);root.addView(scroll,-1,-1);LinearLayout body=column();scroll.setFillViewport(true);scroll.addView(body);
        body.setGravity(Gravity.CENTER_HORIZONTAL);body.setPadding(dp(6),dp(12),dp(6),dp(12));
        TextView brand=label("G PHONE",12);brand.setGravity(Gravity.CENTER);brand.setLetterSpacing(.22f);brand.setTextColor(muted);body.addView(brand);
        TextView stateLabel=label(status,14);stateLabel.setGravity(Gravity.CENTER);stateLabel.setTextColor(teal);stateLabel.setTypeface(null,1);stateLabel.setPadding(dp(16),dp(7),dp(16),dp(7));stateLabel.setBackground(tile(mix(0xff15242a,teal,.14f),24));LinearLayout.LayoutParams stateSize=new LinearLayout.LayoutParams(-2,-2);stateSize.topMargin=dp(14);body.addView(stateLabel,stateSize);
        body.addView(new CallPortrait(this,Line.address(c),Line.name(c),incoming,incoming||state==Call.STATE_DIALING||state==Call.STATE_CONNECTING),-1,dp(incoming?270:keypad?126:204));
        TextView caller=label(Line.name(c),32);
        caller.setGravity(Gravity.CENTER);caller.setTypeface(android.graphics.Typeface.create("sans-serif-medium",0));caller.setLetterSpacing(-.025f);caller.setMaxLines(2);
        body.addView(caller);
        if(!Line.address(c).equals(Line.name(c))){TextView number=label(Line.address(c),18);number.setGravity(Gravity.CENTER);number.setTextColor(muted);body.addView(number);}
        try{PhoneAccountHandle handle=c.getDetails().getAccountHandle();PhoneAccount account=handle==null?null:getSystemService(TelecomManager.class).getPhoneAccount(handle);if(account!=null&&account.getLabel()!=null){TextView line=label(account.getLabel().toString(),13);line.setTextColor(muted);line.setGravity(Gravity.CENTER);body.addView(line);}}catch(RuntimeException ignored){}
        if(incoming){body.addView(new Space(this),new LinearLayout.LayoutParams(1,dp(20),1));CallActions.add(this,body,true,()->c.answer(0),()->c.reject(false,null));return;}
        if(state==Call.STATE_SELECT_PHONE_ACCOUNT){List<PhoneAccountHandle> a=getSystemService(TelecomManager.class).getCallCapablePhoneAccounts();if(a!=null)for(PhoneAccountHandle h:a){PhoneAccount acc=getSystemService(TelecomManager.class).getPhoneAccount(h);button(body,acc==null?"Calling SIM":String.valueOf(acc.getLabel()),()->c.phoneAccountSelected(h,false),false);}}
        if(state==Call.STATE_ACTIVE){Chronometer time=new Chronometer(this);long connected=c.getDetails().getConnectTimeMillis();if(connected>0){time.setBase(SystemClock.elapsedRealtime()-Math.max(0,System.currentTimeMillis()-connected));time.setTextColor(teal);time.setTextSize(24);time.setGravity(Gravity.CENTER);time.setTypeface(android.graphics.Typeface.create("sans-serif-light",0));time.start();body.addView(time);}}
        LinearLayout panel=column();panel.setPadding(dp(8),dp(12),dp(8),dp(12));panel.setBackground(tile(0xff101d22,28));LinearLayout.LayoutParams panelSize=new LinearLayout.LayoutParams(-1,-2);panelSize.setMargins(0,dp(18),0,dp(12));body.addView(panel,panelSize);
        CallAudioState audio=svc.getCallAudioState();
        if(audio!=null){
            LinearLayout sound=row(panel);sound.setGravity(Gravity.CENTER);
            tool(sound,audio.isMuted()?"Unmute":"Mute","mic",()->svc.setMuted(!audio.isMuted()),audio.isMuted());
            if((audio.getSupportedRouteMask()&CallAudioState.ROUTE_SPEAKER)!=0){
                boolean speaker=audio.getRoute()==CallAudioState.ROUTE_SPEAKER;
                tool(sound,"Speaker","volume",()->{if(!speaker)svc.setAudioRoute(CallAudioState.ROUTE_SPEAKER);
                    else if((audio.getSupportedRouteMask()&CallAudioState.ROUTE_WIRED_OR_EARPIECE)!=0)svc.setAudioRoute(CallAudioState.ROUTE_WIRED_OR_EARPIECE);
                    else routes(svc,audio);},speaker);
            }
            tool(sound,"Keypad","keys",()->{keypad=!keypad;draw();},keypad);
        }
        LinearLayout controls=row(panel);controls.setGravity(Gravity.CENTER);
        if(audio!=null)tool(controls,"Audio","audio",()->routes(svc,audio),false);
        else tool(controls,"Keypad","keys",()->{keypad=!keypad;draw();},keypad);
        if(state==Call.STATE_ACTIVE && c.getDetails().can(Call.Details.CAPABILITY_HOLD))
            tool(controls,"Hold","pause",()->c.hold(),false);
        if(svc.canAddCall())tool(controls,"Add call","add",()->startActivity(new android.content.Intent(this,Main.class)),false);
        if(state==Call.STATE_HOLDING)button(body,"Retrieve call",()->c.unhold(),true);
        if(c.getDetails().can(Call.Details.CAPABILITY_SWAP_CONFERENCE))button(body,"Switch calls",()->c.swapConference(),false);
        else for(Call other:svc.calls)if(other!=c&&other.getParent()==null&&other.getState()==Call.STATE_HOLDING)
            button(body,"Switch to "+Line.name(other),()->other.unhold(),false);
        if(c.getDetails().can(Call.Details.CAPABILITY_MERGE_CONFERENCE))button(body,"Merge calls",()->c.mergeConference(),true);
        else for(Call peer:c.getConferenceableCalls())button(body,"Merge with "+Line.name(peer),()->{if(c.getConferenceableCalls().contains(peer))c.conference(peer);},true);
        for(Call child:c.getChildren())body.addView(label(Line.name(child),16));
        if(keypad){TextView heading=label("Touch-tone keypad",13);heading.setTextColor(muted);panel.addView(heading);String keys="123456789*0#";for(int i=0;i<4;i++){LinearLayout r=row(panel);for(int j=0;j<3;j++){char ch=keys.charAt(i*3+j);Button digit=button(r,""+ch,()->{c.playDtmfTone(ch);new Handler(Looper.getMainLooper()).postDelayed(()->c.stopDtmfTone(),140);},false);digit.setTextSize(24);digit.setBackground(tile(0xff1d3036,25));digit.getLayoutParams().height=dp(50);}}}
        body.addView(new Space(this),new LinearLayout.LayoutParams(1,dp(12),1));CallActions.add(this,body,false,null,()->c.disconnect());}
    void tool(LinearLayout parent,String name,String icon,Runnable action,boolean on){
        Button b=button(parent,name,action,on);b.setTextColor(on?teal:ink);b.setBackground(tile(on?mix(0xff16312a,teal,.20f):0xff1b2a31,28));b.setTypeface(android.graphics.Typeface.create("sans-serif-medium",0));b.setTextSize(13);((LinearLayout.LayoutParams)b.getLayoutParams()).setMargins(dp(5),dp(5),dp(5),dp(5));b.getLayoutParams().height=dp(80);b.setSelected(on);
        int id=getResources().getIdentifier("call_"+icon,"drawable",getPackageName());
        if(id!=0){android.graphics.drawable.Drawable d=getDrawable(id).mutate();d.setTint(on?teal:ink);d.setBounds(0,0,dp(27),dp(27));b.setCompoundDrawables(null,d,null,null);b.setGravity(Gravity.CENTER);b.setPadding(0,dp(8),0,dp(4));b.getLayoutParams().height=dp(80);b.setCompoundDrawablePadding(dp(6));}
    }
    void routes(Line svc,CallAudioState audio){List<String> names=new ArrayList<>();List<Integer> ids=new ArrayList<>();int[] routes={1,2,4,8};String[] labels={"Earpiece","Bluetooth","Wired headset","Speaker"};for(int i=0;i<routes.length;i++)if((audio.getSupportedRouteMask()&routes[i])!=0){names.add(labels[i]);ids.add(routes[i]);}
        new AlertDialog.Builder(this).setTitle("Call audio").setItems(names.toArray(new String[0]),(d,i)->svc.setAudioRoute(ids.get(i))).show();}
}
