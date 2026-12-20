package org.watchtower.alert;

import android.app.*;
import android.content.*;
import android.net.Uri;
import android.widget.*;
import java.util.*;
import org.json.*;

final class LocalScanner {
    static final String ENABLE = "local_dispatch", CHANNEL = "dispatch_history";
    static final String[] CITY = {"Eugene", "Springfield"};
    static String url(int i) {
        return "https://coeapps.eugene-or.gov/"+(i==0?"EPD":"SPD")+"DispatchLog/";
    }

    static void show(RadioActivity a) {
        SharedPreferences p = Engine.prefs(a);
        a.body.addView(a.label("LOCAL SCANNER  /  Lane County",19,a.TEAL));
        a.body.addView(a.label("Fire & EMS • external sources, coverage and delay vary",14,a.MUTED));
        a.button("CallSign • map and audio ↗",()->a.open("https://callsignlane.com/"));
        a.button("County radio feeds ↗",()->a.open("https://www.broadcastify.com/listen/ctid/2224"));
        a.button("Fire & EMS open calls ↗",()->a.open("https://coeapps.eugene-or.gov/RuralFireCad/opencalls"));
        Switch toggle = new Switch(a);
        toggle.setText("Delayed police reports • ~2 hours behind");
        toggle.setTextColor(a.TEAL);
        toggle.setChecked(p.getBoolean(ENABLE,false));
        a.body.addView(toggle);
        a.body.addView(a.label("Fixed Eugene + Springfield coverage. Selected incident types only. Partial logs, not active threats. Enable background watch in Settings for periodic checks. Map opens an external search.",14,a.MUTED));
        LinearLayout list = new LinearLayout(a);
        list.setOrientation(LinearLayout.VERTICAL);
        Runnable render = () -> {
            list.removeAllViews();
            if (!p.getBoolean(ENABLE,false)) return;
            if (!a.getSystemService(NotificationManager.class).areNotificationsEnabled())
                list.addView(a.label("Notifications disabled in Android",14,a.MUTED));
            for(int i=0;i<2;i++) {
                String k=CHANNEL+i;
                list.addView(a.label(CITY[i]+" • "+p.getString(k+"status","Awaiting check"),15,a.TEAL));
                if (!p.contains(k)) continue;
                try {
                    JSONArray calls=new JSONArray(p.getString(k,"[]"));
                    for(int j=0;j<calls.length();j++) {
                        JSONArray item=calls.getJSONArray(j);
                        String location=item.getString(3)+", Oregon";
                        TextView t=a.label(item.getString(2)+" • "+item.getString(4)+"\n"+item.getString(1)+" PT\n"+location+" ↗",15,a.MUTED);
                        t.setOnClickListener(v->a.open("geo:0,0?q="+Uri.encode(location)));
                        list.addView(t);
                    }
                } catch(JSONException ignored) {}
            }
        };
        Runnable check=()->new Thread(()->{
            poll(a.getApplicationContext());
            a.runOnUiThread(()->{if(!a.isDestroyed())render.run();});
        },"dispatch-check").start();
        toggle.setOnCheckedChangeListener((v,on)->{
            p.edit().putBoolean(ENABLE,on).apply();
            render.run();
            if(on)check.run();
        });
        a.button("Check reports • 10 min interval",()->{
            if(toggle.isChecked())check.run();
            else Toast.makeText(a,"Enable delayed reports first",Toast.LENGTH_SHORT).show();
        });
        a.body.addView(list);
        render.run();
        for(int i=0;i<2;i++){int index=i;a.button(CITY[i]+" police log ↗",()->a.open(url(index)));}
    }

    static synchronized void poll(Context c) {
        SharedPreferences p=Engine.prefs(c);
        for(int i=0;i<2;i++){
            if(!p.getBoolean(ENABLE,false)||Thread.currentThread().isInterrupted())return;
            String k=CHANNEL+i;
            long now=System.currentTimeMillis();
            if(!NetMode.online(c)||NetMode.limited(c)){
                p.edit().putString(k+"status","Network restricted • cached only").apply();
                continue;
            }
            long elapsed=now-p.getLong(k+"attempt",0);
            if(elapsed>=0 && elapsed<600000L)continue;
            p.edit().putLong(k+"attempt",now).apply();
            try {
                List<String[]> calls=DispatchLog.parse(Engine.get(url(i)),i==1,now);
                if(!p.getBoolean(ENABLE,false))return;
                JSONObject seen=new JSONObject(p.getString(k+"seen","{}"));
                Iterator<String> ids=seen.keys();
                while(ids.hasNext())if(now-seen.optLong(ids.next())>86400000L)ids.remove();
                JSONArray data=new JSONArray();
                for(String[] item:calls){
                    data.put(new JSONArray(Arrays.asList(item)));
                    if(!seen.has(item[0]))notifyReport(c,i,item);
                    seen.put(item[0],now);
                }
                p.edit().putString(k,data.toString()).putString(k+"seen",seen.toString())
                    .putString(k+"status",calls.size()+" matches • checked "+new Date(now)).apply();
            } catch(Exception e){
                p.edit().putString(k+"status","Check failed • cached only").apply();
            }
        }
    }

    static void notifyReport(Context c,int i,String[] item){
        NotificationManager nm=c.getSystemService(NotificationManager.class);
        if(!nm.areNotificationsEnabled())return;
        nm.createNotificationChannel(new NotificationChannel(CHANNEL,"Delayed police reports",NotificationManager.IMPORTANCE_LOW));
        PendingIntent tap=PendingIntent.getActivity(c,0,new Intent(c,RadioActivity.class),PendingIntent.FLAG_IMMUTABLE);
        try {
            nm.notify(CITY[i]+item[0],92,new Notification.Builder(c,CHANNEL)
                .setSmallIcon(android.R.drawable.ic_dialog_info).setContentIntent(tap)
                .setContentTitle(CITY[i]+" • delayed police log (~2h)")
                .setContentText(item[2]+" • "+item[1]+" PT")
                .setVisibility(Notification.VISIBILITY_PRIVATE).setAutoCancel(true).build());
        } catch(SecurityException ignored){}
    }
}