package tz.zamcan.gphone;
import android.app.*;
import android.content.*;
import android.os.*;
import android.telecom.*;
import java.util.*;

public class Line extends InCallService {
    static Line service;
    final List<Call> calls=new ArrayList<>();
    static Conversation screen;
    final Call.Callback callback=new Call.Callback(){
        public void onStateChanged(Call c,int state){refresh();}
        public void onChildrenChanged(Call c,List<Call> children){refresh();}
        public void onParentChanged(Call c,Call parent){refresh();}
        public void onConferenceableCallsChanged(Call c,List<Call> peers){refresh();}
        public void onDetailsChanged(Call c,Call.Details details){refresh();}
    };
    static Call current(){if(service==null)return null;for(int s:new int[]{Call.STATE_RINGING,Call.STATE_ACTIVE,Call.STATE_DIALING,Call.STATE_CONNECTING,Call.STATE_SELECT_PHONE_ACCOUNT,Call.STATE_HOLDING})
        for(Call c:service.calls)if(c.getParent()==null&&c.getState()==s)return c;
        return service.calls.isEmpty()?null:service.calls.get(0);}
    static String address(Call c){if(c.getDetails().getHandle()==null)return "Private number";return c.getDetails().getHandle().getSchemeSpecificPart();}
    static String name(Call c){CharSequence n=c.getDetails().getCallerDisplayName();return n==null||n.length()==0?address(c):n.toString();}
    public void onCreate(){super.onCreate();service=this;NotificationManager nm=getSystemService(NotificationManager.class);
        NotificationChannel channel=new NotificationChannel("calls","Phone calls",NotificationManager.IMPORTANCE_HIGH);channel.setSound(null,null);nm.createNotificationChannel(channel);}
    public void onCallAdded(Call c){super.onCallAdded(c);calls.add(c);c.registerCallback(callback);refresh();if(c.getState()!=Call.STATE_RINGING)onBringToForeground(false);}
    public void onCallRemoved(Call c){c.unregisterCallback(callback);calls.remove(c);refresh();super.onCallRemoved(c);}
    public void onCanAddCallChanged(boolean allowed){if(screen!=null)screen.draw();}
    public void onCallAudioStateChanged(CallAudioState state){super.onCallAudioStateChanged(state);if(screen!=null)screen.draw();}
    public void onBringToForeground(boolean dialpad){startActivity(new Intent(this,Conversation.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_SINGLE_TOP).putExtra("pad",dialpad));}
    void refresh(){if(screen!=null)screen.draw();Call c=current();NotificationManager nm=getSystemService(NotificationManager.class);if(c==null){nm.cancel(4);return;}
        boolean ringing=c.getState()==Call.STATE_RINGING;PendingIntent open=PendingIntent.getActivity(this,4,new Intent(this,Conversation.class),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        Notification.Builder b=new Notification.Builder(this,"calls").setSmallIcon(getApplicationInfo().icon).setContentTitle(name(c)).setContentText(ringing?"Incoming call · Tap to answer":"Tap for call controls").setCategory(Notification.CATEGORY_CALL).setVisibility(Notification.VISIBILITY_PRIVATE).setContentIntent(open).setOngoing(true).setOnlyAlertOnce(true);
        if(ringing&&(Build.VERSION.SDK_INT<34||nm.canUseFullScreenIntent()))b.setFullScreenIntent(open,true);
        try{nm.notify(4,b.build());}catch(SecurityException denied){/* Notification access may have been revoked; Telecom retains call state. */}}
    public void onDestroy(){for(Call c:calls)c.unregisterCallback(callback);calls.clear();refresh();service=null;super.onDestroy();}
}
