package org.watchtower.alert;
import android.app.*;
import android.content.*;
import android.os.*;
import android.graphics.Color;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.util.*;
import java.net.*;
import java.io.*;

public final class IncidentActivity extends GateActivity {
 static final int TEAL=0xff64e7ed,TEXT=0xffe3eef2,MUTED=0xff9cb4c3;
 LinearLayout body; JSONObject item; String source; TextView extra; final java.util.concurrent.ExecutorService io=java.util.concurrent.Executors.newSingleThreadExecutor();
 int dp(int i){return Math.round(i*getResources().getDisplayMetrics().density);}
 TextView text(String s,int n,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(n);t.setTextColor(color);t.setPadding(dp(8),dp(6),dp(8),dp(6));return t;}
 void heading(String s){body.addView(text(s,17,TEAL));}
 void field(String name,JSONObject o,String key){if(o==null||o.isNull(key))return;String v=o.optString(key);if(v.isEmpty()||v.equals("null"))return;body.addView(text(name+" • "+v,15,TEXT));}
 void button(String s,Runnable r){Button b=new Button(this);b.setText(s);b.setAllCaps(false);body.addView(b);b.setOnClickListener(v->r.run());}
 void link(String label,String address){try{URL u=new URL(address);if(!u.getProtocol().equals("https")||!(u.getHost().equals("earthquake.usgs.gov")||u.getHost().equals("eonet.gsfc.nasa.gov")||u.getHost().equals("www.nhc.noaa.gov")||u.getHost().equals("www.weather.gov")||u.getHost().equals("www.who.int")||u.getHost().equals("www.cpsc.gov")||u.getHost().equals("www.gdacs.org")||u.getHost().equals("gdacs.org")))return;button(label,()->{try{startActivity(new Intent(Intent.ACTION_VIEW,android.net.Uri.parse(address)));}catch(Exception ignored){}});}catch(Exception ignored){}}
 @Override public void onCreate(Bundle b){super.onCreate(b);try{item=new JSONObject(getIntent().getStringExtra("item"));}catch(Exception ex){finish();return;}source=getIntent().getStringExtra("source");if(source==null)source="Agency report";
 LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setBackgroundColor(0xff071018);root.setPadding(dp(10),dp(8),dp(10),dp(8));setContentView(root);root.setOnApplyWindowInsetsListener((v,i)->{if(Build.VERSION.SDK_INT>=30){android.graphics.Insets z=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());root.setPadding(z.left+dp(10),z.top+dp(8),z.right+dp(10),z.bottom+dp(8));return WindowInsets.CONSUMED;}return i;});root.requestApplyInsets();Button back=new Button(this);back.setText("‹ Back to intelligence");root.addView(back);back.setOnClickListener(v->finish());ScrollView scroll=new ScrollView(this);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));body=new LinearLayout(this);body.setOrientation(1);scroll.addView(body);
 if(item.optBoolean("mediaReport")){
     heading("WORLD NEWS   /   "+item.optString("newsCategory","Safety").toUpperCase(Locale.ROOT));
     body.addView(text(item.optString("title"),23,Color.WHITE));
     body.addView(text((getIntent().getBooleanExtra("old",false)?"SAVED COPY   /   ":"")+"UNVERIFIED MEDIA REPORT",13,0xffffbf69));
     String link=item.optString("sourceUrl");
     field("Publisher",item,"source");
     body.addView(text(item.optString("observedType","Report time")+"   "+NewsDesk.time(item.optString("observed"))+"   ·   device time",14,TEXT));
     if(!item.optString("excerpt").isEmpty()){
         heading("PUBLISHER SUMMARY");
         body.addView(text(item.optString("excerpt"),16,TEXT));
     }
     heading("WHY IT APPEARS HERE");
     if(!item.optString("match").isEmpty())body.addView(text("Matched “"+item.optString("match")+"” in the "+(item.optBoolean("fromSummary")?"summary":"headline"),15,TEAL));
     body.addView(text(item.optString("reason","Safety coverage")+" · Matched wording in a headline or feed summary. The report time may differ from the event time.",15,TEXT));
     if(NewsIntel.validLink(link))button("Read at "+android.net.Uri.parse(link).getHost()+"  ↗",()->{
         try{startActivity(new Intent(Intent.ACTION_VIEW,android.net.Uri.parse(link)));}
         catch(Exception e){Toast.makeText(this,"Cannot open the link",Toast.LENGTH_SHORT).show();}
     });
     String impact=SafetySignals.impact(item.optString("title"),item.optString("excerpt"));
     if(!impact.isEmpty())body.addView(text("Context in the report   ·   “"+impact+"”",14,TEXT));
     if(!item.optString("mentions").isEmpty())body.addView(text("Mentions "+item.optString("mentions")+". A name match alone cannot establish proximity.",14,0xffffbf69));
     Map<String,String> links=SafetySignals.additional(item.optString("title"),item.optString("excerpt"),item.optString("newsCategory"));
     if(!links.isEmpty()){
         heading("ALSO IN THIS REPORT");
         for(Map.Entry<String,String> match:links.entrySet())body.addView(text(match.getKey()+"  ·  “"+match.getValue()+"”",14,TEXT));
     }
     JSONArray alternates=item.optJSONArray("alternateReports");
     if(alternates!=null&&alternates.length()>0){
         heading("MATCHING HEADLINE LINKS");
         body.addView(text("These links have matching wording; syndicated copies are not independent confirmation and may describe different events.",13,MUTED));
         for(int j=0;j<Math.min(6,alternates.length());j++){
             JSONObject other=alternates.optJSONObject(j);if(other==null)continue;
             String address=other.optString("sourceUrl");if(!NewsIntel.validLink(address))continue;
             button(other.optString("source")+"   /   "+NewsDesk.time(other.optString("observed"))+"  ↗",()->{
                 try{startActivity(new Intent(Intent.ACTION_VIEW,android.net.Uri.parse(address)));}
                 catch(Exception ex){Toast.makeText(this,"Cannot open the link",Toast.LENGTH_SHORT).show();}
             });
         }
     }
     related();
     heading("CHECK BEFORE ACTING");
     body.addView(text("Check the location, date and current local authority notices. A publisher’s address does not establish where an incident happened. News alone never triggers an emergency notification.",15,TEXT));
     button("Open agency alerts",()->{startActivity(new Intent(this,MainActivity.class).putExtra("open_alerts",true).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP));finish();});
     return;
 }
 if(item.optBoolean("advisory")){
    heading(source.toUpperCase(Locale.ROOT));
    body.addView(text(item.optString("title"),23,Color.WHITE));
    body.addView(text((getIntent().getBooleanExtra("old",false)?"SAVED COPY  /  ":"")+"Published "+item.optString("publicationDay",NewsDesk.time(item.optString("observed"))),14,0xffffbf69));
    body.addView(text(item.optString("description"),16,TEXT));
    body.addView(text("Check the original publication for the geographic area or product affected. This bulletin does not establish local exposure.",14,MUTED));
    link("Read agency bulletin  ↗",item.optString("sourceUrl"));return;
 }
 heading("WATCHTOWER / INCIDENT BRIEF");body.addView(text(item.optString("title"),24,Color.WHITE));body.addView(text(source+(getIntent().getBooleanExtra("old",false)?" • STALE CACHE":" • SOURCE REPORT"),13,0xffffbf69));int priority=ThreatPriority.level(item,getIntent().getBooleanExtra("old",false));body.addView(text(ThreatPriority.name(priority)+" • display priority, not an official warning level",13,ThreatPriority.color(priority)));body.addView(text(item.optString("description"),15,TEXT));
 heading("SOURCE INTELLIGENCE");for(String[] k:new String[][]{{"Observed / issued (UTC)","observed"},{"Source update (UTC)","updated"},{"Expires (UTC)","expiry"},{"Issuer","issuer"},{"Area","area"},{"Severity","severity"},{"Certainty","certainty"},{"Urgency","urgency"},{"Magnitude","magnitude"},{"Depth (km)","depthKm"},{"Location","place"},{"Latitude","lat"},{"Longitude","lon"},{"Felt reports","felt"},{"Estimated shaking intensity (MMI)","mmi"},{"Reported intensity (CDI)","cdi"},{"USGS review status","review"},{"USGS impact alert","alert"},{"Tsunami flag (1 = issued flag, not a warning)","tsunami"},{"Latest measurement (provider units)","measurement"},{"Observation records","observations"},{"Geometry type","geometryType"}})field(k[0],item,k[1]);
 field("Agency description",item,"eventDescription");field("Official instructions",item,"instruction");
 if(Engine.prefs(this).contains("point")&&item.has("lat")&&item.has("lon"))try{String[] p=Engine.point(this).split(",");double km=Rules.km(Double.parseDouble(p[0]),Double.parseDouble(p[1]),item.getDouble("lat"),item.getDouble("lon"));body.addView(text(String.format(Locale.US,"Direct distance from monitoring point: %.1f km / %.1f mi",km,km/1.609344),15,TEXT));}catch(Exception ignored){}
 if(source.startsWith("GDACS")){link("Original GDACS disaster report",item.optString("sourceUrl"));field("GDACS source alert level",item,"gdacsLevel");}
 if(source.startsWith("USGS")&&item.optString("category").equals("Earthquakes")){link("Official USGS event page",item.optString("sourceUrl"));body.addView(text("ShakeMap, impact estimates and tsunami products are included only when the source publishes them. A tsunami flag is not itself an official warning.",13,MUTED));}
 if(source.startsWith("NASA")||item.optString("detailUrl").contains("eonet.gsfc.nasa.gov")){link("NASA observation record",item.optString("sourceUrl"));if(item.optString("title").toLowerCase(Locale.ROOT).matches(".*(cyclone|storm|hurricane|typhoon).*")){link("Official tropical cyclone advisories (NHC / CPHC)", "https://www.nhc.noaa.gov/");body.addView(text("NHC covers Atlantic and northeastern/central Pacific basins. For other basins consult the responsible regional meteorological agency. An observed storm location is not a forecast track.",13,MUTED));}}
 extra=text("Cached data shown above. Load agency details when ordinary internet is available.",14,MUTED);body.addView(extra);String url=item.optString("detailUrl");if(valid(url))button("Load deeper agency information",()->load(url));heading("SAFETY");body.addView(text("Follow official warnings and evacuation instructions. Missing fields mean the source did not supply them. This report is not a prediction, an all-clear, or a verified safe route.",14,0xffffbf69));
 }
 void related(){
     JSONArray rows=Engine.load(this,NewsIntel.CACHE).optJSONArray("items");
     if(rows==null)return;
     int shown=0;
     for(int i=0;i<rows.length()&&shown<3;i++){
         JSONObject other=rows.optJSONObject(i);
         if(other==null||!other.optBoolean("mediaReport")||item.optString("source").equals(other.optString("source"))||
            !item.optString("newsCategory").equals(other.optString("newsCategory")))continue;
         String address=other.optString("sourceUrl");
         if(!NewsIntel.validLink(address)||!SafetySignals.similar(item.optString("title"),other.optString("title")))continue;
         try{if(!java.time.Instant.parse(other.optString("expiry")).isAfter(java.time.Instant.now()))continue;}catch(Exception ex){continue;}
         if(shown++==0){
             heading("SIMILAR HEADLINES");
             body.addView(text("These stories share words. They may describe different events or repeat the same source.",13,MUTED));
         }
         button(other.optString("source")+"   /   "+NewsDesk.time(other.optString("observed"))+"\n"+other.optString("title")+"  ↗",()->{
             try{startActivity(new Intent(Intent.ACTION_VIEW,android.net.Uri.parse(address)));}
             catch(Exception e){Toast.makeText(this,"Cannot open the link",Toast.LENGTH_SHORT).show();}
         });
     }
 }
 static boolean valid(String url){try{URL u=new URL(url);return u.getProtocol().equals("https")&&(u.getHost().equals("earthquake.usgs.gov")&&u.getPath().startsWith("/earthquakes/feed/")||u.getHost().equals("eonet.gsfc.nasa.gov")&&u.getPath().startsWith("/api/v3/events/"));}catch(Exception e){return false;}}
 void load(String url){if(!NetMode.bulk(this)){extra.setText("Ordinary internet required for expanded incident information.");return;}extra.setText("Retrieving agency record…");io.submit(()->{String result;try{JSONObject doc=new JSONObject(new String(FieldData.bytes(url,4000000),java.nio.charset.StandardCharsets.UTF_8));StringBuilder out=new StringBuilder();JSONObject props=doc.optJSONObject("properties");if(props!=null){for(String key:new String[]{"title","place","mag","magType","felt","cdi","mmi","alert","status","tsunami","sig","nst","gap","dmin","rms","net"})if(!props.isNull(key))out.append(key).append(": ").append(props.optString(key)).append('\n');JSONObject products=props.optJSONObject("products");if(products!=null){out.append("\nAvailable USGS products:\n");Iterator<String> it=products.keys();while(it.hasNext())out.append("• ").append(it.next()).append('\n');}}else{JSONArray observations=doc.optJSONArray("geometry"),sources=doc.optJSONArray("sources");out.append("NASA EONET observation history\n");if(observations!=null)for(int i=Math.max(0,observations.length()-12);i<observations.length();i++){JSONObject obs=observations.optJSONObject(i);if(obs==null)continue;out.append(obs.optString("date")).append(" • ").append(obs.optString("type"));if(!obs.isNull("magnitudeValue"))out.append(" • ").append(obs.optString("magnitudeValue")).append(" ").append(obs.optString("magnitudeUnit"));if("Point".equals(obs.optString("type")))out.append(" • ").append(obs.optString("coordinates"));out.append('\n');}if(sources!=null){out.append("\nReporting agencies:\n");for(int i=0;i<sources.length();i++){JSONObject obj=sources.optJSONObject(i);if(obj!=null)out.append("• ").append(obj.optString("id")).append('\n');}}}result=out.length()==0?"No extra fields supplied.":out.toString();}catch(Exception e){result="Agency detail unavailable. Cached report retained.";}final String display=result;runOnUiThread(()->{if(!isDestroyed())extra.setText(display);});});}
 @Override protected void onDestroy(){io.shutdownNow();super.onDestroy();}
}
