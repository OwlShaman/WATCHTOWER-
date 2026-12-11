package org.watchtower.alert;
import android.app.*;
import android.os.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
public final class MainActivity extends Activity {
    static final int BG=0xff0a131a, TEAL=0xff82e3cc, MUTED=0xffb0c3cc, AMBER=0xffffce85;
    static final String[] SOURCES={"NWS local alerts","USGS global earthquakes","NASA global natural events","NOAA space weather"};
    LinearLayout root, body, feed, hist, settings, mapPane; TextView status,summary,history; WorldMap map; Button refresh,historical; final java.util.Map<String,Button> tabsByName=new LinkedHashMap<>(), filterButtons=new LinkedHashMap<>();
    final ExecutorService worker=Executors.newSingleThreadExecutor();String page="Map";boolean busy=false; final Handler handler=new Handler(Looper.getMainLooper());
    final Runnable tick=new Runnable(){public void run(){if(!isFinishing()&&!isDestroyed()){render();handler.postDelayed(this,30000);}}};
    int dp(int n){return (int)(getResources().getDisplayMetrics().density*n+.5f);}
    LinearLayout vertical(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);return l;}
    TextView text(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setPadding(dp(3),dp(3),dp(3),dp(3));return t;}
    android.graphics.drawable.GradientDrawable panel(int fill,int stroke,int radius){android.graphics.drawable.GradientDrawable d=new android.graphics.drawable.GradientDrawable();d.setColor(fill);d.setCornerRadius(dp(radius));d.setStroke(dp(1),stroke);return d;}
    void style(Button b,boolean selected){int fill=selected?0xff164638:0xff13232e,stroke=selected?0xff68ddbc:0xff344b58;b.setTextColor(selected?0xffb6ffe8:0xffd3e3e8);b.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x557fead2),panel(fill,stroke,12),null));}
    Button button(String s){Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setMinHeight(dp(44));b.setMinimumHeight(dp(44));b.setMinWidth(0);b.setMinimumWidth(0);b.setPadding(dp(9),dp(5),dp(9),dp(5));b.setTextSize(12);b.setTypeface(android.graphics.Typeface.DEFAULT,android.graphics.Typeface.BOLD);style(b,false);return b;}
    void feedback(View v){v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);}
    LinearLayout.LayoutParams weighted(){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(46),1);lp.setMargins(dp(3),dp(3),dp(3),dp(3));return lp;}
    LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(0);return l;}
    void addButton(LinearLayout r,String label,Runnable cb){Button b=button(label);r.addView(b,weighted());b.setOnClickListener(v->{feedback(v);cb.run();});}
    ScrollView scroll(LinearLayout content){ScrollView s=new ScrollView(this);if(content.getParent() instanceof ViewGroup)((ViewGroup)content.getParent()).removeView(content);s.addView(content);return s;}
    @Override public void onCreate(Bundle b){super.onCreate(b);getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);
        root=vertical();root.setBackgroundColor(BG);root.setPadding(dp(10),dp(6),dp(10),dp(6));setContentView(root);
        root.setOnApplyWindowInsetsListener((v,insets)->{if(Build.VERSION.SDK_INT>=30){android.graphics.Insets i=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());root.setPadding(i.left+dp(10),i.top+dp(6),i.right+dp(10),i.bottom+dp(6));return WindowInsets.CONSUMED;}return insets;});
        root.requestApplyInsets();
        LinearLayout header=row();header.setGravity(Gravity.CENTER_VERTICAL);LinearLayout title=vertical();TextView brand=text("WATCHTOWER",24,TEAL);brand.setTypeface(android.graphics.Typeface.DEFAULT,android.graphics.Typeface.BOLD);brand.setLetterSpacing(.08f);title.addView(brand);title.addView(text("GLOBAL INTELLIGENCE  /  0.1.3",10,MUTED));header.addView(title,new LinearLayout.LayoutParams(0,-2,1));Button sync=button("↻");sync.setContentDescription("Refresh official sources");header.addView(sync,new LinearLayout.LayoutParams(dp(48),dp(44)));sync.setOnClickListener(v->{feedback(v);run(false);});root.addView(header);status=text("Starting…",12,MUTED);root.addView(status);
        body=vertical();root.addView(body,new LinearLayout.LayoutParams(-1,0,1));
        mapPane=vertical();summary=text("",12,AMBER);mapPane.addView(summary);
        FrameLayout mapFrame=new FrameLayout(this);mapFrame.setBackground(panel(0xff07131d,0xff345969,16));mapFrame.setClipToOutline(true);
        map=new WorldMap(this,this::showPins);mapFrame.addView(map,new FrameLayout.LayoutParams(-1,-1));mapPane.addView(mapFrame,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout rail=vertical();FrameLayout.LayoutParams railParams=new FrameLayout.LayoutParams(dp(52),-2,Gravity.END|Gravity.CENTER_VERTICAL);railParams.setMargins(0,0,dp(8),0);mapFrame.addView(rail,railParams);
        String[] names={"+","−","◎","⌂"};String[] desc={"Zoom in","Zoom out","World overview","My monitored area"};
        Runnable[] actions={()->map.scale(1.5f,map.getWidth()/2f,map.getHeight()/2f),()->map.scale(.67f,map.getWidth()/2f,map.getHeight()/2f),map::world,()->{String[] a=Engine.point(this).split(",");map.local(Double.parseDouble(a[0]),Double.parseDouble(a[1]));}};
        for(int i=0;i<names.length;i++){Button control=button(names[i]);control.setTextSize(23);control.setContentDescription(desc[i]);LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,dp(48));cp.setMargins(0,dp(3),0,dp(3));rail.addView(control,cp);final Runnable action=actions[i];control.setOnClickListener(v->{feedback(v);action.run();});}
        HorizontalScrollView sc=new HorizontalScrollView(this);sc.setHorizontalScrollBarEnabled(false);LinearLayout filters=row();String[] cats={"All","Earthquakes","Fires","Volcanoes","Other hazards"};String[] captions={"All","Quakes","Fires","Volcanoes","Other"};for(int i=0;i<cats.length;i++){String s=cats[i];Button b1=button(captions[i]);b1.setContentDescription(s);LinearLayout.LayoutParams fp=new LinearLayout.LayoutParams(-2,dp(44));fp.setMargins(dp(3),dp(5),dp(3),dp(4));filters.addView(b1,fp);filterButtons.put(s,b1);style(b1,s.equals("All"));b1.setOnClickListener(v->{feedback(v);map.filter(s);for(String k:filterButtons.keySet())style(filterButtons.get(k),k.equals(s));renderSummary();});}sc.addView(filters);mapPane.addView(sc);
        
        LinearLayout legend=row();for(String cat:new String[]{"Earthquakes","Fires","Volcanoes","Other hazards","Home"}){String label=cat.equals("Earthquakes")?"Quakes":cat.equals("Other hazards")?"Other":cat;legend.addView(text("● "+label,10,cat.equals("Home")?0xff54aaff:color(cat)),new LinearLayout.LayoutParams(0,-2,1));}mapPane.addView(legend);mapPane.addView(text("Tap markers • pinch to zoom • warnings in Alerts",11,MUTED));
        feed=vertical();hist=vertical();settings=vertical();
        history=text("",15,Color.WHITE);hist.addView(text("HISTORICAL INTELLIGENCE",19,TEAL));historical=button("Download / update ten-year weather baseline");hist.addView(historical);historical.setOnClickListener(v->run(true));hist.addView(history);
        settings.addView(text("Monitoring point • latitude, longitude",16,TEAL));EditText location=new EditText(this);location.setSingleLine(true);location.setText(Engine.point(this));settings.addView(location);Button save=button("Save monitoring point");settings.addView(save);save.setOnClickListener(v->{try{String[] p=location.getText().toString().split(",");if(p.length!=2)throw new IllegalArgumentException();double lat=Double.parseDouble(p[0].trim()),lon=Double.parseDouble(p[1].trim());if(!Double.isFinite(lat)||!Double.isFinite(lon)||Math.abs(lat)>90||Math.abs(lon)>180)throw new IllegalArgumentException();Engine.prefs(this).edit().putString("point",lat+","+lon).remove("comparison").apply();render();run(false);}catch(Exception ex){status.setText("Invalid coordinates");}});
        settings.addView(text("Public safety: dedicated security feeds not yet connected. Offline messaging, satellite and Wear OS are planned. Map data is stored with the app; new hazards require source connectivity. No guaranteed delivery or all-clear.",14,MUTED));
        refresh=sync;
        LinearLayout tabs=row();String[] tabNames={"Map","Alerts","History","Settings"};String[] tabLabels={"◉ Map","◇ Alerts","◷ History","⚙ Settings"};for(int i=0;i<tabNames.length;i++){String s=tabNames[i];Button b1=button(tabLabels[i]);tabsByName.put(s,b1);tabs.addView(b1,weighted());b1.setOnClickListener(v->{feedback(v);show(s);});}root.addView(tabs);show("Map");
        if(Build.VERSION.SDK_INT>=33&&checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=PackageManager.PERMISSION_GRANTED)requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},9);
        MonitorJob.schedule(this);render();run(false);
    }
    void show(String s){page=s;for(String k:tabsByName.keySet())style(tabsByName.get(k),k.equals(s));body.removeAllViews();if(s.equals("Map"))body.addView(mapPane,new LinearLayout.LayoutParams(-1,-1));else body.addView(scroll(s.equals("Alerts")?feed:s.equals("History")?hist:settings),new LinearLayout.LayoutParams(-1,-1));}
    void showPins(List<WorldMap.Pin> items){String[] titles=new String[items.size()];for(int i=0;i<items.size();i++)titles[i]=items.get(i).title;if(items.size()==1)detail(items.get(0));else new AlertDialog.Builder(this).setTitle("Events at this map position").setItems(titles,(d,i)->detail(items.get(i))).setNegativeButton("Close",null).show();}
    void detail(WorldMap.Pin p){new AlertDialog.Builder(this).setTitle(p.title).setMessage(p.detail+"\n\n"+String.format(Locale.US,"Coordinates: %.3f, %.3f",p.lat,p.lon)).setPositiveButton("Close",null).show();}
    boolean usable(JSONObject x){String expiry=x.optString("expiry");try{return expiry.isEmpty()||Instant.parse(expiry).isAfter(Instant.now());}catch(Exception e){return false;}}
    boolean stale(JSONObject b){if(b==null||b.has("error"))return true;try{return Instant.parse(b.optString("checked")).isBefore(Instant.now().minus(Duration.ofMinutes(45)));}catch(Exception e){return true;}}
    int color(String cat){switch(cat){case "Earthquakes":return 0xffff5858;case "Fires":return 0xffffa340;case "Volcanoes":return 0xffca8cff;default:return 0xff64d6be;}}
    void renderSummary(){int count=0;for(WorldMap.Pin p:map.pins)if(!p.category.equals("Home")&&map.visible(p))count++;summary.setText(map.filter.toUpperCase(Locale.ROOT)+"  /  "+count+" OBSERVATIONS  •  NOT AN ALL-CLEAR");}
    void render(){JSONObject state=Engine.load(this,"state");boolean same=Engine.point(this).equals(state.optString("point"));feed.removeAllViews();List<WorldMap.Pin> pins=new ArrayList<>();String[] pt=Engine.point(this).split(",");try{pins.add(new WorldMap.Pin(Double.parseDouble(pt[0]),Double.parseDouble(pt[1]),0xff54aaff,"Home","Monitored location","Saved location, not live GPS."));}catch(Exception ignored){}
        int fresh=0;for(String src:SOURCES){JSONObject block=same?state.optJSONObject(src):null;boolean old=stale(block);if(!old)fresh++;feed.addView(text(src,19,TEAL));String checked=block==null?"Never":block.optString("checked","Never");feed.addView(text((old?"STALE / UNAVAILABLE • ":"Last retrieved • ")+checked,12,old?AMBER:MUTED));JSONArray items=block==null?null:block.optJSONArray("items");int count=0;if(items!=null)for(int i=0;i<items.length();i++){JSONObject item=items.optJSONObject(i);if(item==null||!usable(item))continue;String t=item.optString("title"),d=item.optString("description"),cat=item.optString("category");String observed=item.optString("observed");String full=src+"\n"+(old?"STALE CACHE — current status unknown.\n":"")+(observed.isEmpty()?"":"Observed: "+observed+"\n")+d;if(count++<100){TextView label=text(t,16,Color.WHITE);feed.addView(label);feed.addView(text(d,13,MUTED));}
            double a=item.optDouble("lat"),b=item.optDouble("lon");if(!cat.isEmpty()&&Double.isFinite(a)&&Double.isFinite(b)&&Math.abs(a)<=90&&Math.abs(b)<=180)pins.add(new WorldMap.Pin(a,b,old?0xff819097:color(cat),cat,t,full));}
            if(count==0)feed.addView(text(old?"No usable cached items. Current status unknown.":"No matching items; not an all-clear.",14,MUTED));
        }map.update(pins);renderSummary();history.setText(Engine.prefs(this).getString("comparison","No baseline loaded for this monitoring point."));if(!busy)status.setText(fresh+"/4 sources fresh · Gray markers are stale");
    }
    void run(boolean historic){if(busy)return;busy=true;refresh.setEnabled(false);historical.setEnabled(false);status.setText(historic?"Downloading historical archive…":"Refreshing official sources…");worker.submit(()->{String msg="";try{if(historic)Engine.history(this);else{Engine.poll(this);try{Engine.compare(this);}catch(Exception ignored){Engine.prefs(this).edit().putString("comparison","Historical comparison unavailable; cached baseline retained.").apply();}}}catch(Exception ex){msg="Refresh incomplete; check connection.";}final String message=msg;runOnUiThread(()->{if(isFinishing()||isDestroyed())return;busy=false;refresh.setEnabled(true);historical.setEnabled(true);render();if(!message.isEmpty())status.setText(message);});});}
    @Override protected void onResume(){super.onResume();handler.removeCallbacks(tick);handler.post(tick);}
    @Override protected void onPause(){handler.removeCallbacks(tick);super.onPause();}
    @Override protected void onDestroy(){handler.removeCallbacks(tick);worker.shutdownNow();super.onDestroy();}
}
