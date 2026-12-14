package org.watchtower.alert;

import android.graphics.*;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.time.*;
import java.time.format.*;
import java.util.*;

/** Automatic editorial briefing. Never supplies location pins or local alert policy. */
final class NewsDesk {
    final MainActivity a;
    final LinearLayout desk,quick,list,rail,lead;
    final TextView coverage,sources,headline,category,byline,position;
    final Button health,order,bulletins;
    final List<Button> chips=new ArrayList<>();
    final List<JSONObject> stories=new ArrayList<>(),notices=new ArrayList<>(),rotation=new ArrayList<>();
    int topic,index;
    boolean latest,old,official;
    int shown=12;
    String summary="",agencyStatus="";
    static final int[] COLORS={0xff64e7ed,0xffffaa55,0xffff8582,0xffffcf62,0xff64e6b0,0xff67c2ff,0xffb7abff,0xffffa861,0xff6cdaff,0xffff8aab,0xff83edbd};
    static final String[] ICONS={"History","Storms","Safety","Blackout","Health","Transport","People","Factory","Cyber","Conflict","Recalls"};
    static int kind(JSONObject x){return Math.max(0,Arrays.asList(SafetySignals.TOPICS).indexOf(x.optString("newsCategory")));}
    static boolean matches(JSONObject x,int k){if(kind(x)==k)return true;JSONArray related=x.optJSONArray("relatedTopics");if(related!=null)for(int i=0;i<related.length();i++)if(SafetySignals.TOPICS[k].equals(related.optString(i)))return true;return false;}
    static boolean review(JSONObject x){try{return Instant.parse(x.getString("observed")).isBefore(Instant.now().minusSeconds(172800));}catch(Exception e){return true;}}
    LinearLayout.LayoutParams flex(){return new LinearLayout.LayoutParams(0,-2,1);}
    NewsDesk(MainActivity host){
        a=host;desk=a.vertical();quick=a.vertical();
        LinearLayout top=a.row();top.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(a.heading("THREAT INTELLIGENCE"),flex());
        health=a.button("Sources");top.addView(health);desk.addView(top);
        coverage=a.text("",12,a.MUTED);desk.addView(coverage);
        sources=a.text("",13,a.TEAL);desk.addView(sources);sources.setVisibility(View.GONE);
        health.setOnClickListener(v->{
            boolean open=sources.getVisibility()==View.GONE;
            sources.setVisibility(open?View.VISIBLE:View.GONE);health.setText(open?"Hide":"Sources");
        });
        LinearLayout filters=a.row();HorizontalScrollView strip=new HorizontalScrollView(a);
        strip.setHorizontalScrollBarEnabled(false);
        for(int i=0;i<SafetySignals.TOPICS.length;i++){
            final int k=i;Button chip=a.button(SafetySignals.TOPICS[i]);chips.add(chip);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,a.dp(44));lp.setMargins(0,0,a.dp(5),0);
            filters.addView(chip,lp);chip.setOnClickListener(v->{group=-1;official=false;topic=k;shown=12;render();});
        }
        strip.addView(filters);desk.addView(strip);
        order=a.button("Sort by time");order.setOnClickListener(v->{if(official){a.show("Alerts");return;}latest=!latest;render();});
        LinearLayout row=a.row();row.addView(order,a.weighted());
        bulletins=a.button("Agency notices");row.addView(bulletins,a.weighted());
        bulletins.setOnClickListener(v->{group=-1;official=!official;shown=12;topic=0;render();});
        desk.addView(row);
        list=a.vertical();desk.addView(list);
        lead=a.vertical();quick.addView(lead);
        lead.setPadding(a.dp(11),a.dp(4),a.dp(9),a.dp(9));
        LinearLayout cap=a.row();cap.setGravity(Gravity.CENTER_VERTICAL);
        category=a.value("",11,a.TEAL);category.setLetterSpacing(.065f);cap.addView(category,flex());
        position=a.value("",12,Color.WHITE);position.setGravity(Gravity.CENTER);position.setMinHeight(a.dp(40));
        position.setPadding(a.dp(9),0,a.dp(6),0);cap.addView(position);
        position.setOnClickListener(v->openAll());lead.addView(cap);
        headline=a.value("",20,Color.WHITE);headline.setLetterSpacing(-.013f);
        headline.setLineSpacing(0,1.02f);headline.setMinLines(2);headline.setMaxLines(4);
        headline.setEllipsize(android.text.TextUtils.TruncateAt.END);
        lead.addView(headline);
        byline=a.text("",12,0xffbbd1df);lead.addView(byline);
        lead.setOnClickListener(v->{
            if(rotation.isEmpty()){openAll();return;}
            JSONObject x=rotation.get(index);
            if(a.usable(x))a.openIncident(x,NewsIntel.SOURCE,old||x.optBoolean("providerSaved")||review(x));else a.render();
        });
        rail=a.row();rail.setPadding(0,a.dp(6),0,a.dp(3));quick.addView(rail);
    }
    void openAll(){group=-1;official=false;topic=0;shown=12;render();a.show("History");}
    static String time(String iso){
        try{return DateTimeFormatter.ofPattern("MMM d · HH:mm",Locale.US).withZone(ZoneId.systemDefault()).format(Instant.parse(iso));}
        catch(Exception e){return "Time unknown";}
    }
    static int score(JSONObject x,Instant now){
        try{
            long h=Math.max(0,Duration.between(Instant.parse(x.getString("observed")),now).toHours());
            int weight=x.optInt("readRank");
            // Direct sources have publication dates. Index time is weaker evidence of freshness.
            int urgency=weight==3?55:weight==2?35:weight==1?14:17;
            if(x.optBoolean("fromSummary"))urgency-=8;
            if(weight==1&&kind(x)==6)urgency-=9;
            if(weight==0&&x.optBoolean("background"))urgency-=13;
            return (x.optString("mentions").isEmpty()?0:18)+urgency-(int)Math.min(60,h)-(x.optBoolean("indexed")?7:0);
        }catch(Exception ignored){return -999;}
    }
    void update(JSONObject news){
        String previous=rotation.isEmpty()?"":rotation.get(0).optString("id");
        stories.clear();rotation.clear();old=a.stale(news);
        boolean show=Engine.prefs(a).getBoolean("display:"+NewsIntel.SOURCE,true);
        if(news==null)news=new JSONObject();
        JSONArray rows=news.optJSONArray("items");
        String place=Engine.prefs(a).contains("point")?Engine.prefs(a).getString("place",""):"";
        if(show&&rows!=null)for(int i=0;i<rows.length();i++){
            JSONObject x=rows.optJSONObject(i);
            if(x!=null&&x.optBoolean("mediaReport")&&a.usable(x)){
                try{x.put("mentions",SafetySignals.placeMention(place,x.optString("title"),x.optString("excerpt")));}catch(JSONException ignored){}
                stories.add(x);
            }
        }
        Instant now=Instant.now();
        stories.sort(Comparator.comparingInt((JSONObject x)->score(x,now)).thenComparing(x->x.optString("observed")).reversed());
        // Rotate across subjects so a single heavily covered story cannot monopolize Home.
        HashSet<Integer> seen=new HashSet<>();
        for(JSONObject x:stories)if(!review(x)&&seen.add(kind(x)))rotation.add(x);
        for(JSONObject x:stories)if(!review(x)&&!rotation.contains(x))rotation.add(x);
        if(rotation.isEmpty())for(JSONObject x:stories)if(seen.add(kind(x)))rotation.add(x);
        if(rotation.isEmpty()||!previous.equals(rotation.get(0).optString("id"))||index>=rotation.size())index=0;
        String state=!show?"News hidden in Settings":old?(news.has("checked")?"Saved reports":!NetMode.online(a)?"Offline · waiting for a connection":NetMode.limited(a)?"Paused on limited connection":news.has("error")?"Feeds unavailable":Engine.prefs(a).getInt("refresh_minutes",1)==0?"Manual refresh selected":"Checking news feeds…"):news.optString("coverage","Limited coverage");
        summary=state+(news.has("checked")?"   ·   "+time(news.optString("checked")):"");
        StringBuilder detail=new StringBuilder("English-language news. Checks every 15 minutes while active on a normal connection. Android may delay scheduled background checks. Times are local. Dedicated digital/technology and regional feeds supplement general news. The global index rotates digital, transport/civil safety and broad searches, one per scan; index throttling may delay coverage. Digital, transport, conflict and utilities reports may remain visible for seven days as recent history, not live warnings. Counts can overlap. A keyword match is not verification.\n");
        JSONObject providers=news.optJSONObject("providers");
        if(providers!=null)for(Iterator<String> it=providers.keys();it.hasNext();){
            String name=it.next();detail.append("\n").append(name).append("   ").append(providers.optString(name));
            JSONObject health=news.optJSONObject("providerHealth"),info=health==null?null:health.optJSONObject(name);
            if(info!=null){
                String success=info.optString("lastSuccess"),retry=info.optString("retryAt");
                detail.append("\n   Last received: ").append(success.isEmpty()?"Never":time(success));
                if(!retry.isEmpty()&&!info.optBoolean("responded"))detail.append(" · retry after ").append(time(retry));
            }
        }
        sources.setText(detail);
        int[] groups=counts();
        a.mapScan.setText("INTEL     "+(!show?"News hidden":old?state:stories.size()+" media reports")+"     /     View reports   ›");
        buildRail(groups);displayLead();render();
    }
    static final int[][] GROUPS={{2,9},{3,8},{7,5},{4,10},{1,6}};
    static final String[] GROUP_NAMES={"Safety","Systems","Industry","Health","Hazards"};
    static String groupName(int id){return SafetySignals.TOPICS[GROUPS[id][0]]+" + "+SafetySignals.TOPICS[GROUPS[id][1]];}
    static final int[] GROUP_COLOR={0xffff7e78,0xffffcb68,0xffff985c,0xff51efbf,0xff70cfff};
    int[] counts(){
        int[] counts=new int[GROUPS.length];
        for(JSONObject x:stories)for(int i=0;i<GROUPS.length;i++)
            if(matches(x,GROUPS[i][0])||matches(x,GROUPS[i][1]))counts[i]++;
        return counts;
    }
    int group=-1;
    void buildRail(int[] counts){
        rail.removeAllViews();
        for(int i=0;i<counts.length;i++){
            final int g=i;int ink=old?a.MUTED:GROUP_COLOR[i];
            LinearLayout col=a.vertical();col.setGravity(Gravity.CENTER);
            col.setBackground(a.glass((ink&0xffffff)|0x21000000,0xff071723,(ink&0xffffff)|0x52000000));
            LinearLayout.LayoutParams size=flex();size.setMargins(a.dp(2),0,a.dp(2),0);
            rail.addView(col,size);
            LinearLayout header=a.row();header.setGravity(Gravity.CENTER);header.setPadding(0,a.dp(6),0,0);
            ImageView icon=new ImageView(a);icon.setImageDrawable(new FieldArt(ICONS[GROUPS[i][0]],ink,a.dp(22)));
            header.addView(icon,new LinearLayout.LayoutParams(a.dp(22),a.dp(22)));
            header.addView(a.value(old&&stories.isEmpty()?"–":""+counts[i],16,ink));col.addView(header);
            TextView name=a.text(GROUP_NAMES[i],11,0xffd0e1ec);name.setGravity(Gravity.CENTER);name.setPadding(0,a.dp(1),0,a.dp(6));col.addView(name);
            col.setContentDescription(groupName(g)+" · "+(old?"coverage uncertain":counts[g]+" reports"));
            col.setOnClickListener(v->{group=g;topic=0;official=false;shown=12;render();a.show("History");});
        }
    }
    void agency(JSONObject state,boolean same){
        notices.clear();
        StringBuilder info=new StringBuilder();
        for(String name:new String[]{Bulletins.WHO,Bulletins.CPSC,MainActivity.SOURCES[5],MainActivity.SOURCES[7],MainActivity.SOURCES[6],MainActivity.SOURCES[3]}){
            if(!Engine.prefs(a).getBoolean("display:"+name,true))continue;
            JSONObject b=same?state.optJSONObject(name):null;
            JSONArray data=b==null?null:b.optJSONArray("items");
            if(info.length()>0)info.append("\n");
            info.append(name).append(a.stale(b)?"   ·   Stale or unavailable":"   ·   "+time(b.optString("checked")));
            if(data==null)continue;
            for(int i=0;i<data.length();i++){
                JSONObject x=data.optJSONObject(i);
                if(x==null||!a.usable(x))continue;
                try{x.put("agencyName",name).put("saved",a.stale(b));notices.add(x);}catch(Exception ignored){}
            }
        }
        notices.sort(Comparator.comparing((JSONObject x)->x.optString("observed")).reversed());
        agencyStatus=info.toString();
    }
    void advance(){
        if(rotation.size()<2||lead.isPressed())return;
        android.view.accessibility.AccessibilityManager manager=a.getSystemService(android.view.accessibility.AccessibilityManager.class);
        if(manager!=null&&manager.isTouchExplorationEnabled())return;
        index=(index+1)%rotation.size();displayLead();
    }
    void displayLead(){
        JSONObject x=rotation.isEmpty()?null:rotation.get(index);
        int accent=x==null?a.TEAL:old?a.MUTED:COLORS[kind(x)];
        lead.setBackground(new FieldSkin(accent,true));
        category.setTextColor(accent);
        category.setText(x==null?"WORLD NEWS":x.optString("newsCategory").toUpperCase(Locale.ROOT)+"   /   "+(index+1)+" of "+rotation.size());
        category.setCompoundDrawablesWithIntrinsicBounds(new FieldArt(x==null?"SOS":ICONS[kind(x)],accent,a.dp(21)),null,null,null);
        category.setCompoundDrawablePadding(a.dp(6));
        position.setText("All intel  ›");
        headline.setText(x==null?summary:x.optString("title"));
        if(x!=null&&!x.optString("mentions").isEmpty())category.setText("MENTIONS "+x.optString("mentions").toUpperCase(Locale.ROOT));
        byline.setText(x==null?"Automatic safety scan   ·   View sources in Intel":(review(x)?"Recent history · ":old||x.optBoolean("providerSaved")?"Saved · ":"")+"Unverified   ·   "+x.optString("source")+"   ·   "+(x.optBoolean("indexed")?"Indexed ":"")+time(x.optString("observed")));
    }
    void render(){
        list.removeAllViews();
        for(int i=0;i<chips.size();i++)a.style(chips.get(i),!official&&group==-1&&topic==i);
        order.setText(official?"Local alerts":latest?"Newest first ▾":"Priority first ▾");
        bulletins.setText(official?"Back to news":"Agency notices");
        coverage.setText(official?"Agency publications • check dates and affected areas":(group>=0?groupName(group)+"\n":"")+summary+"\nUnverified media   ·   "+stories.size()+" reports across all topics");
        if(official){
            list.addView(a.text(agencyStatus,12,a.MUTED));
        }
        List<JSONObject> rows=new ArrayList<>();
        for(JSONObject x:official?notices:stories){
            if(!official&&topic!=0&&!matches(x,topic))continue;
            if(!official&&group>=0&&!matches(x,GROUPS[group][0])&&!matches(x,GROUPS[group][1]))continue;
            rows.add(x);
        }
        if(latest)rows.sort((x,y)->y.optString("observed").compareTo(x.optString("observed")));
        if(rows.isEmpty())list.addView(a.text("No current reports here. Check source status and local warnings.",14,a.MUTED));
        for(int i=0;i<Math.min(shown,rows.size());i++){
            JSONObject x=rows.get(i);
            boolean agency=official,saved=agency?x.optBoolean("saved"):old||x.optBoolean("providerSaved")||review(x);
            String cat=agency?x.optString("agencyName"):x.optString("newsCategory");
            int accent=saved?a.MUTED:COLORS[kind(x)];
            LinearLayout card=a.card(list,accent);
            TextView label=a.value((saved?"SAVED  /  ":"")+cat.toUpperCase(Locale.ROOT)+(agency?"":"   ·   "+x.optString("reason","Media")),11,accent);
            label.setCompoundDrawablesWithIntrinsicBounds(new FieldArt(agency?"Alerts":ICONS[kind(x)],accent,a.dp(22)),null,null,null);
            label.setCompoundDrawablePadding(a.dp(7));card.addView(label);
            if(!agency&&!x.optString("mentions").isEmpty())card.addView(a.text("Mentions "+x.optString("mentions")+" · location unconfirmed",12,a.AMBER));
            card.addView(a.value(x.optString("title"),17,Color.WHITE));
            String excerpt=x.optString(agency?"description":"excerpt");
            if(!excerpt.isEmpty()&&!excerpt.equals(x.optString("title"))){
                TextView snippet=a.text(excerpt,13,0xffc0d3df);snippet.setMaxLines(2);snippet.setEllipsize(android.text.TextUtils.TruncateAt.END);card.addView(snippet);
            }
            card.addView(a.text(agency?x.optString("publicationDay",x.optString("observed"))+"  ›":x.optString("source")+"   /   "+x.optString("observedType",x.optBoolean("indexed")?"Indexed":"Published")+" "+time(x.optString("observed"))+"   ›",12,a.MUTED));
            if(!agency){JSONArray alternate=x.optJSONArray("alternateReports");if(alternate!=null&&alternate.length()>0)card.addView(a.text(alternate.length()+" matching-headline links · not independent confirmation",11,a.MUTED));}
            card.setOnClickListener(v->a.openIncident(x,agency?cat:NewsIntel.SOURCE,saved));
        }
        if(rows.size()>shown){
            Button more=a.button("Show more reports");list.addView(more);
            more.setOnClickListener(v->{shown+=12;render();});
        }
    }
}
