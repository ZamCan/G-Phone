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
        root.addView(label(status,18));title(Line.name(c));if(!Line.address(c).equals(Line.name(c)))root.addView(label(Line.address(c),20));
        ScrollView scroll=new ScrollView(this);root.addView(scroll,-1,-1);LinearLayout body=column();scroll.addView(body);
        if(state==Call.STATE_RINGING){button(body,"Answer",()->c.answer(0),true);button(body,"Decline",()->c.reject(false,null),false);return;}
        if(state==Call.STATE_SELECT_PHONE_ACCOUNT){List<PhoneAccountHandle> a=getSystemService(TelecomManager.class).getCallCapablePhoneAccounts();if(a!=null)for(PhoneAccountHandle h:a){PhoneAccount acc=getSystemService(TelecomManager.class).getPhoneAccount(h);button(body,acc==null?"Calling SIM":String.valueOf(acc.getLabel()),()->c.phoneAccountSelected(h,false),false);}}
        if(state==Call.STATE_ACTIVE){Chronometer time=new Chronometer(this);long connected=c.getDetails().getConnectTimeMillis();if(connected>0){time.setBase(SystemClock.elapsedRealtime()-Math.max(0,System.currentTimeMillis()-connected));time.start();body.addView(time);}}
        CallAudioState audio=svc.getCallAudioState();if(audio!=null){LinearLayout r=row(body);button(r,audio.isMuted()?"Unmute":"Mute",()->svc.setMuted(!audio.isMuted()),audio.isMuted());button(r,"Audio",()->routes(svc,audio),false);}
        LinearLayout controls=row(body);button(controls,keypad?"Hide keys":"Keypad",()->{keypad=!keypad;draw();},false);
        if(state==Call.STATE_HOLDING)button(controls,"Resume",()->c.unhold(),false);else if(c.getDetails().can(Call.Details.CAPABILITY_HOLD))button(controls,"Hold",()->c.hold(),false);
        for(Call other:svc.calls)if(other!=c&&other.getState()==Call.STATE_HOLDING)button(body,"Switch to "+Line.name(other),()->other.unhold(),false);
        if(keypad){String keys="123456789*0#";for(int i=0;i<4;i++){LinearLayout r=row(body);for(int j=0;j<3;j++){char ch=keys.charAt(i*3+j);button(r,""+ch,()->{c.playDtmfTone(ch);new Handler(Looper.getMainLooper()).postDelayed(()->c.stopDtmfTone(),140);},false);}}}
        button(body,"End call",()->c.disconnect(),true);}
    void routes(Line svc,CallAudioState audio){List<String> names=new ArrayList<>();List<Integer> ids=new ArrayList<>();int[] routes={1,2,4,8};String[] labels={"Earpiece","Bluetooth","Wired headset","Speaker"};for(int i=0;i<routes.length;i++)if((audio.getSupportedRouteMask()&routes[i])!=0){names.add(labels[i]);ids.add(routes[i]);}
        new AlertDialog.Builder(this).setTitle("Call audio").setItems(names.toArray(new String[0]),(d,i)->svc.setAudioRoute(ids.get(i))).show();}
}
