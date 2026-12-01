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
        ScrollView scroll=new ScrollView(this);root.addView(scroll,-1,-1);LinearLayout body=column();scroll.addView(body);
        body.addView(new CallPortrait(this,Line.address(c),Line.name(c),incoming,incoming||state==Call.STATE_DIALING||state==Call.STATE_CONNECTING),-1,dp(164));
        body.addView(label(status,17));body.addView(label(Line.name(c),30));
        if(!Line.address(c).equals(Line.name(c)))body.addView(label(Line.address(c),18));
        if(state==Call.STATE_RINGING){CallActions.add(this,body,true,()->c.answer(0),()->c.reject(false,null));return;}
        if(state==Call.STATE_SELECT_PHONE_ACCOUNT){List<PhoneAccountHandle> a=getSystemService(TelecomManager.class).getCallCapablePhoneAccounts();if(a!=null)for(PhoneAccountHandle h:a){PhoneAccount acc=getSystemService(TelecomManager.class).getPhoneAccount(h);button(body,acc==null?"Calling SIM":String.valueOf(acc.getLabel()),()->c.phoneAccountSelected(h,false),false);}}
        if(state==Call.STATE_ACTIVE){Chronometer time=new Chronometer(this);long connected=c.getDetails().getConnectTimeMillis();if(connected>0){time.setBase(SystemClock.elapsedRealtime()-Math.max(0,System.currentTimeMillis()-connected));time.start();body.addView(time);}}
        CallAudioState audio=svc.getCallAudioState();
        if(audio!=null){
            LinearLayout sound=row(body);
            tool(sound,audio.isMuted()?"Unmute":"Mute","mic",()->svc.setMuted(!audio.isMuted()),audio.isMuted());
            if((audio.getSupportedRouteMask()&CallAudioState.ROUTE_SPEAKER)!=0){
                boolean speaker=audio.getRoute()==CallAudioState.ROUTE_SPEAKER;
                tool(sound,"Speaker","volume",()->{if(!speaker)svc.setAudioRoute(CallAudioState.ROUTE_SPEAKER);
                    else if((audio.getSupportedRouteMask()&CallAudioState.ROUTE_WIRED_OR_EARPIECE)!=0)svc.setAudioRoute(CallAudioState.ROUTE_WIRED_OR_EARPIECE);
                    else routes(svc,audio);},speaker);
            }
            tool(sound,"Audio","audio",()->routes(svc,audio),false);
        }
        LinearLayout controls=row(body);
        tool(controls,"Keypad","keys",()->{keypad=!keypad;draw();},keypad);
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
        if(keypad){String keys="123456789*0#";for(int i=0;i<4;i++){LinearLayout r=row(body);for(int j=0;j<3;j++){char ch=keys.charAt(i*3+j);button(r,""+ch,()->{c.playDtmfTone(ch);new Handler(Looper.getMainLooper()).postDelayed(()->c.stopDtmfTone(),140);},false);}}}
        CallActions.add(this,body,false,null,()->c.disconnect());}
    void tool(LinearLayout parent,String name,String icon,Runnable action,boolean on){
        Button b=button(parent,name,action,on);
        int id=getResources().getIdentifier("call_"+icon,"drawable",getPackageName());
        if(id!=0){android.graphics.drawable.Drawable d=getDrawable(id).mutate();d.setTint(on?white:teal);d.setBounds(0,0,dp(22),dp(22));b.setCompoundDrawables(null,d,null,null);b.setGravity(Gravity.CENTER);b.setPadding(0,dp(8),0,dp(4));b.getLayoutParams().height=dp(64);}
    }
    void routes(Line svc,CallAudioState audio){List<String> names=new ArrayList<>();List<Integer> ids=new ArrayList<>();int[] routes={1,2,4,8};String[] labels={"Earpiece","Bluetooth","Wired headset","Speaker"};for(int i=0;i<routes.length;i++)if((audio.getSupportedRouteMask()&routes[i])!=0){names.add(labels[i]);ids.add(routes[i]);}
        new AlertDialog.Builder(this).setTitle("Call audio").setItems(names.toArray(new String[0]),(d,i)->svc.setAudioRoute(ids.get(i))).show();}
}
