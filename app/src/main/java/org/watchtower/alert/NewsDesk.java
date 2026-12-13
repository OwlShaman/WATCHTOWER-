package org.watchtower.alert;

import android.graphics.Color;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.time.*;
import java.time.format.*;
import java.util.*;

/** A dedicated media desk keeps headline triage separate from agency warnings. */
final class NewsDesk {
    final MainActivity a;
    final LinearLayout desk,quick,list;
    final TextView coverage,sources,headline;
    final Button health,order;
    final EditText search;
    final List<Button> chips=new ArrayList<>();
    final List<JSONObject> stories=new ArrayList<>();
    int topic;
    boolean latest,old;
    int shown=12;
    static final int[] COLORS={0xff64e7ed,0xffffaa55,0xffff8582,0xffb6a6ff,0xff64e6b0,0xff67c2ff,0xffffd77a};

    NewsDesk(MainActivity host){
        a=host;desk=a.vertical();quick=a.vertical();
        LinearLayout top=a.row();top.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(a.heading("WORLD SAFETY NEWS"),new LinearLayout.LayoutParams(0,-2,1));
        health=a.button("Sources");top.addView(health);desk.addView(top);
        coverage=a.text("",13,a.MUTED);desk.addView(coverage);
        sources=a.text("",13,a.TEAL);desk.addView(sources);sources.setVisibility(View.GONE);
        health.setOnClickListener(v->{
            boolean open=sources.getVisibility()==View.GONE;
            sources.setVisibility(open?View.VISIBLE:View.GONE);health.setText(open?"Hide sources":"Sources");
        });
        desk.addView(a.text("Unverified media · Reading order reflects headlines and summaries. Only agency data can trigger alerts.",12,a.AMBER));
        search=new EditText(a);search.setHint("Search place, headline or publisher");search.setSingleLine();
        search.setTextSize(14);search.setTextColor(Color.WHITE);search.setHintTextColor(a.MUTED);
        search.setBackground(a.panel(0xff09202c,0xff2e6072,10));search.setPadding(a.dp(12),0,a.dp(8),0);
        search.setMaxWidth(a.dp(500));desk.addView(search,new LinearLayout.LayoutParams(-1,a.dp(44)));
        LinearLayout filters=a.row();HorizontalScrollView strip=new HorizontalScrollView(a);
        strip.setHorizontalScrollBarEnabled(false);
        for(int i=0;i<SafetySignals.TOPICS.length;i++){
            final int index=i;Button chip=a.button(SafetySignals.TOPICS[i]);chips.add(chip);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,a.dp(44));lp.setMargins(0,0,a.dp(5),0);
            filters.addView(chip,lp);chip.setOnClickListener(v->{topic=index;shown=12;render();});
        }
        strip.addView(filters);desk.addView(strip);
        order=a.button("Sort by time");order.setOnClickListener(v->{latest=!latest;render();});
        LinearLayout row=a.row();row.addView(order,a.weighted());
        a.addButton(row,"Agency alerts",()->a.show("Alerts"));desk.addView(row);
        list=a.vertical();desk.addView(list);
        search.addTextChangedListener(new android.text.TextWatcher(){
            public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            public void onTextChanged(CharSequence s,int start,int before,int count){}
            public void afterTextChanged(android.text.Editable s){shown=12;render();}
        });
        quick.setBackground(a.panel(0xff0a202e,0xff245867,12));quick.setPadding(a.dp(9),a.dp(6),a.dp(9),a.dp(6));
        headline=a.text("",13,Color.WHITE);headline.setMaxLines(3);headline.setEllipsize(android.text.TextUtils.TruncateAt.END);
        quick.addView(a.heading("WORLD NEWS    /    OPEN INTEL    ›"));quick.addView(headline);
        quick.setOnClickListener(v->a.show("History"));
    }
    static String time(String iso){
        try{return DateTimeFormatter.ofPattern("MMM d · HH:mm",Locale.US).withZone(ZoneId.systemDefault()).format(Instant.parse(iso));}
        catch(Exception e){return "Time unknown";}
    }
    void update(JSONObject news){
        stories.clear();old=a.stale(news);
        boolean show=Engine.prefs(a).getBoolean("display:"+NewsIntel.SOURCE,true);
        if(news==null)news=new JSONObject();
        JSONArray rows=news.optJSONArray("items");
        if(show&&rows!=null)for(int i=0;i<rows.length();i++){
            JSONObject x=rows.optJSONObject(i);if(x!=null&&x.optBoolean("mediaReport")&&a.usable(x))stories.add(x);
        }
        String state=old?"Coverage stale or unavailable":news.optString("coverage","Limited coverage");
        String label=!show?"News hidden in Settings":state+"  ·  "+stories.size()+" reports";
        coverage.setText(label+(news.has("checked")?"\nLast successful check  "+time(news.optString("checked")):""));
        StringBuilder detail=new StringBuilder("Checks at most every 15 minutes on a normal connection. English safety terms only. Search matches text, not confirmed event locations. Headlines with matching titles or links are grouped once. Times are local.\n");
        JSONObject providers=news.optJSONObject("providers");
        if(providers!=null)for(Iterator<String> it=providers.keys();it.hasNext();){
            String name=it.next();detail.append("\n").append(name).append("   ").append(providers.optString(name));
        }
        sources.setText(detail);
        headline.setText(stories.isEmpty()?label:(old?"Saved · ":"")+"Unverified · "+stories.get(0).optString("title"));
        a.mapScan.setText("NEWS   /   "+(!show?"Hidden":old?"Check coverage":stories.size()+" media reports")+"    ·    Open Intel    ›");render();
    }
    void render(){
        list.removeAllViews();
        for(int i=0;i<chips.size();i++)a.style(chips.get(i),topic==i);
        order.setText(latest?"Newest first ▾":"Impact first ▾");
        List<JSONObject> rows=new ArrayList<>();
        String q=Atlas.key(search.getText().toString().trim());
        for(JSONObject x:stories){
            if(topic!=0&&!SafetySignals.TOPICS[topic].equals(x.optString("newsCategory")))continue;
            if(q.isEmpty()||Atlas.key(x.optString("title")+" "+x.optString("source")).contains(q))rows.add(x);
        }
        if(latest)rows.sort((x,y)->y.optString("observed").compareTo(x.optString("observed")));
        if(rows.isEmpty())list.addView(a.text("No matching reports available. Check source status and local warnings.",14,a.MUTED));
        for(int i=0;i<Math.min(shown,rows.size());i++){
            JSONObject x=rows.get(i);String cat=x.optString("newsCategory");
            int index=Math.max(0,Arrays.asList(SafetySignals.TOPICS).indexOf(cat));
            int accent=old?a.MUTED:COLORS[index];
            LinearLayout card=a.card(list,accent);
            card.addView(a.value((old?"SAVED  /  ":"")+cat.toUpperCase(Locale.ROOT)+"   ·   "+x.optString("reason","Media"),11,accent));
            card.addView(a.value(x.optString("title"),16,Color.WHITE));
            card.addView(a.text(x.optString("source")+"   /   "+(x.optBoolean("indexed")?"Indexed ":"Published ")+time(x.optString("observed"))+"   ›",12,a.MUTED));
            card.setOnClickListener(v->a.openIncident(x,NewsIntel.SOURCE,old));
        }
        if(rows.size()>shown){
            Button more=a.button("Show more reports");list.addView(more);
            more.setOnClickListener(v->{shown+=12;render();});
        }
    }
}
