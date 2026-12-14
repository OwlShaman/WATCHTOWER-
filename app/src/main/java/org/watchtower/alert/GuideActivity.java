package org.watchtower.alert;

import android.app.Activity;
import android.os.Bundle;
import android.os.Build;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;

public final class GuideActivity extends GateActivity {
    private static final int BG=0xff071018, PANEL=0xff10212d, TEAL=0xff64e7ed, TEXT=0xffe2edf4, MUTED=0xffa3b8c7, AMBER=0xffffbf69;
    LinearLayout root,content;
    int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    TextView text(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setLineSpacing(dp(3),1.03f);if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;}
    GradientDrawable panel(int color){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(14));d.setStroke(dp(1),0xff2b5265);return d;}
    void space(LinearLayout l,int h){l.addView(new View(this),new LinearLayout.LayoutParams(1,dp(h)));}
    void section(String title,String subtitle,String body,boolean open){
        LinearLayout card=new LinearLayout(this);card.setOrientation(LinearLayout.VERTICAL);card.setBackground(panel(PANEL));card.setPadding(dp(15),dp(12),dp(15),dp(12));
        LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.setMargins(0,0,0,dp(10));content.addView(card,cp);
        TextView heading=text(title+"  "+(open?"−":"+"),17,TEAL,true);heading.setMinHeight(dp(48));heading.setGravity(Gravity.CENTER_VERTICAL);heading.setFocusable(true);card.addView(heading);
        TextView sub=text(subtitle,13,MUTED,false);card.addView(sub);space(card,7);
        TextView detail=text(body,15,TEXT,false);detail.setVisibility(open?View.VISIBLE:View.GONE);card.addView(detail);
        heading.setContentDescription(title+", "+(open?"expanded":"collapsed")+". Tap to toggle.");
        heading.setOnClickListener(v->{boolean expand=detail.getVisibility()!=View.VISIBLE;detail.setVisibility(expand?View.VISIBLE:View.GONE);heading.setText(title+"  "+(expand?"−":"+"));heading.setContentDescription(title+", "+(expand?"expanded":"collapsed")+". Tap to toggle.");if(Engine.prefs(this).getBoolean("haptics",true))v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);});
    }
    void compact(String title,String body){LinearLayout card=new LinearLayout(this);card.setOrientation(1);card.setPadding(dp(12),dp(8),dp(12),dp(8));card.setBackground(panel(PANEL));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,0,0,dp(7));content.addView(card,lp);card.addView(text(title,13,TEAL,true));card.addView(text(body,13,TEXT,false));}
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setBackgroundColor(BG);root.setPadding(dp(14),dp(8),dp(14),dp(8));
        root.setOnApplyWindowInsetsListener((v,i)->{if(Build.VERSION.SDK_INT>=30){android.graphics.Insets z=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());root.setPadding(z.left+dp(14),z.top+dp(8),z.right+dp(14),z.bottom+dp(8));return WindowInsets.CONSUMED;}return i;});
        setContentView(root);root.requestApplyInsets();
        LinearLayout bar=new LinearLayout(this);bar.setGravity(Gravity.CENTER_VERTICAL);
        Button back=new Button(this);back.setText("‹ Back");back.setAllCaps(false);back.setTextColor(TEAL);back.setBackground(panel(PANEL));back.setContentDescription("Return to WATCHTOWER");bar.addView(back,new LinearLayout.LayoutParams(dp(90),dp(48)));back.setOnClickListener(v->finish());
        TextView top=text("ABOUT & USER GUIDE",18,TEAL,true);top.setGravity(Gravity.CENTER);bar.addView(top,new LinearLayout.LayoutParams(0,-2,1));root.addView(bar);space(root,8);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));content=new LinearLayout(this);content.setOrientation(LinearLayout.VERTICAL);scroll.addView(content);
        LinearLayout hero=new LinearLayout(this);hero.setOrientation(LinearLayout.VERTICAL);hero.setPadding(dp(16),dp(16),dp(16),dp(16));hero.setBackground(panel(0xff0c2934));content.addView(hero);ImageView logo=new ImageView(this);logo.setImageResource(R.mipmap.ic_launcher);logo.setContentDescription("WATCHTOWER emblem");hero.addView(logo,new LinearLayout.LayoutParams(dp(64),dp(64)));
        hero.addView(text("WATCHTOWER",26,TEAL,true));hero.addView(text("Global intelligence • Field navigation • Preparedness",14,MUTED,false));space(hero,8);
        String version="0.9.1";try{version=getPackageManager().getPackageInfo(getPackageName(),0).versionName;}catch(Exception ignored){}
        hero.addView(text("Version "+version+"  /  Experimental Android release",12,AMBER,false));space(hero,8);
        hero.addView(text("KNOW MORE. GO FURTHER.",19,TEAL,true));hero.addView(text("Intelligence for the connected world. Navigation for when it goes dark. WATCHTOWER brings global agency reports, local weather, detailed terrain and offline field tools into one command center.",15,TEXT,false));space(content,9);
        compact("YOUR FIELD ADVANTAGE","Monitor selected hazards, health and security advisories. Open detailed incident briefs. Compare weather against a ten-year baseline. Carry saved topography, aerial imagery, resource records, GPS, waypoints and a precision-style digital compass into the field.");
        compact("DEPLOY IN MINUTES","1  Explore immediately or set a password at first launch. Change it later in Settings. Set your monitoring location and allow notifications if desired.\n2  Refresh intelligence; tap cards or map markers for details.\n3  Download your area with extra zoom detail and aerial imagery before leaving service. Check coverage.\n4  Open Saved maps, enable GPS, set a waypoint and record your trail. Use Retrace to follow saved points; restart recording after opening the compass.\n5  Open Emergency Radio for authorized online streams; tune preferences in Settings.");
        compact("WORLD SAFETY NEWS","Home scans English reports automatically and rotates headlines every 12 seconds. Tap a headline for the publisher, time, matched wording and available summary. A saved city name may affect the order. A text match cannot confirm the event location. Open Intel for the full list or Sources for feed status. Agency notices include health and product safety publications. News cannot trigger emergency notifications.");
        compact("WIND, SMOKE AND FIRE","Open Map and select Wind, Smoke or Fire edge. On the world view, Wind opens at the saved area or an Oregon example region. Use Find or pan anywhere. White numbers show station readings in mph. Tap a number to check its time. Arrows point downwind. Use Play or drag the slider through hourly model forecasts. Switch Smoke to Satellite history for observed plumes. Tapping a mapped fire opens its latest available perimeter information. Check Sources for age and coverage. Models can miss local winds and smoke. Blank areas are not an all-clear.");
        compact("READ THE MAP","Use Find to search the offline Natural Earth index. Tap a symbol or open Reports in view to inspect agency details. A numbered circle contains several reports. The amber city lights are static Natural Earth place symbols. They do not show power availability or hazards. World resets your view. Local returns to the monitoring area. A search leaves your watch location unchanged.");
        compact("BUILT FOR BLACKOUTS","SOS sharing uses coordinates, a directions link and an exact map-point link; delivery is not verified.");
        compact("THREAT WATCH","Save a monitoring location and allow notifications. Enable scheduled background monitoring or start a rapid scan session in Settings. Android can delay or stop background work; alerts are generated from retrieved official reports, not server push.");
        compact("OFFLINE FIELD MANUAL","Open Field Manual from Home for illustrated emergency response, first aid, camp setup, fire safety and water treatment. All essential instructions are bundled in the APK.");
        compact("INTELLIGENCE YOU CAN INSPECT","Agency timestamps and stale-data indicators show what is known. Maps and trails remain on-device; monitoring coordinates and map requests go to relevant providers. USGS, NASA, NWS, NOAA, USDA, CDC, CISA and other selected sources. No guaranteed alert delivery.");
        TextView warning=text("FIELD SAFETY • Keep official emergency alerts on. Follow authorities. Direct bearings are not safe routes; mapped water is not verified potable. Carry a backup map and compass. Experimental build; do not rely on it alone.",14,AMBER,true);warning.setPadding(dp(14),dp(14),dp(14),dp(14));warning.setBackground(panel(0xff30251d));content.addView(warning);space(content,14);
    }
}
