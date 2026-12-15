package org.watchtower.alert;
import android.app.*;
import android.content.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicReference;
public final class ReleaseSmoke extends Instrumentation {
 private boolean audit;
 private String installerPhase;
 private boolean inferenceSmoke;
 @Override public void onCreate(Bundle b){super.onCreate(b);audit=b!=null&&"yes".equals(b.getString("strixAudit"));installerPhase=b==null?null:b.getString("strixInstaller");inferenceSmoke=b!=null&&"yes".equals(b.getString("strixInference"));start();}
 // Exercise the actual Android installer, not a simulated copy of the transfer loop.
 private void installerTest(Bundle result)throws Exception{
    Context ctx=getTargetContext();
    check((ctx.getApplicationInfo().flags&android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE)!=0,"Debug only");
    java.io.File root=new java.io.File(ctx.getFilesDir(),"strix-advanced");
    java.io.File target=new java.io.File(root,"gemma-4-E4B-it.litertlm");
    java.io.File partial=new java.io.File(root,target.getName()+".partial");
    java.io.File receipt=new java.io.File(ctx.getFilesDir(),"strix-installer-test-prefix");
    boolean initial="interrupt".equals(installerPhase);
    check(initial||"resume".equals(installerPhase),"Unknown installer phase");
    long prefix=32L*1024*1024;
    check(!target.exists(),"Unexpected completed model at start");
    if(initial)check(!partial.exists()&&!receipt.exists(),"Requires clean installer storage");
    else check(partial.length()>=prefix&&receipt.isFile(),"Saved partial missing after process restart");
    long before=partial.length();
    ReserveActivity kit=(ReserveActivity)launch(ReserveActivity.class);
    java.lang.reflect.Method method=ReserveActivity.class.getDeclaredMethod("downloadAdvanced");
    method.setAccessible(true);
    long started=SystemClock.elapsedRealtime();
    ui(()->{try{method.invoke(kit);}catch(Exception e){throw new AssertionError(e);}});
    long deadline=started+(initial?180000L:1800000L);
    long last=before;
    while(SystemClock.elapsedRealtime()<deadline){
        long size=partial.length();
        if(initial&&size>=prefix){
            byte[] digest=prefixHash(partial,prefix);
            java.nio.file.Files.write(receipt.toPath(),digest);
            check(!target.exists(),"Duplicate final file before verification");
            result.putString("stream","\nSTRIX_INSTALLER_INTERRUPT bytes="+size+" elapsed_ms="+(SystemClock.elapsedRealtime()-started)+"\n");
            // CI immediately force-stops the process before starting a new instrumentation run.
            return;
        }
        if(!initial&&target.isFile()){
            check(target.length()==3654467584L,"Wrong final size");
            check(!partial.exists(),"Duplicate partial file");
            String[] files=root.list();
            check(files!=null&&files.length==1&&files[0].equals(target.getName()),"Model directory contains extra files");
            check(java.util.Arrays.equals(java.nio.file.Files.readAllBytes(receipt.toPath()),prefixHash(target,prefix)),"Saved prefix changed");
            StrixPackage.verifyAssets(root.toPath(),java.util.Collections.singletonList(new StrixPackage.Asset(target.getName(),3654467584L,"f335f2bfd1b758dc6476db16c0f41854bd6237e2658d604cbe566bcefd00a7bc")));
            result.putString("stream","\nSTRIX_INSTALLER_RESUME_COMPLETE saved_bytes="+before+" final_bytes="+target.length()+" elapsed_ms="+(SystemClock.elapsedRealtime()-started)+" single_copy=true sha256_verified=true\n");
            return;
        }
        if(!initial&&size>0)check(size>=last,"Saved partial shrank");
        if(size>last)last=size;
        SystemClock.sleep(200);
    }
    throw new AssertionError("Installer phase timed out: "+installerPhase+" saved="+before+" current="+partial.length());
 }
 private byte[] prefixHash(java.io.File f,long bytes)throws Exception{
    java.security.MessageDigest hash=java.security.MessageDigest.getInstance("SHA-256");
    try(java.io.InputStream in=new java.io.FileInputStream(f)){
        byte[] buf=new byte[65536];
        while(bytes>0){int n=in.read(buf,0,(int)Math.min(bytes,buf.length));check(n>0,"Missing prefix bytes");hash.update(buf,0,n);bytes-=n;}
    }
    return hash.digest();
 }
 void check(boolean condition,String name){if(!condition)throw new AssertionError(name);}
 void ui(Runnable r){AtomicReference<Throwable> error=new AtomicReference<>();runOnMainSync(()->{try{r.run();}catch(Throwable t){error.set(t);}});if(error.get()!=null)throw new AssertionError(error.get());waitForIdleSync();}
 Activity visibleScreen;
 Activity launch(Class<? extends Activity> cls){Intent i=new Intent(getTargetContext(),cls);if(cls==ReserveActivity.class)i.putExtra("strix",true);i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);Activity a=startActivitySync(i);waitForIdleSync();visibleScreen=a;return a;}
 View find(View v,String label){if(v instanceof TextView&&label.contentEquals(((TextView)v).getText()))return v;if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++){View hit=find(g.getChildAt(i),label);if(hit!=null)return hit;}}return null;}
 void click(View v,String label){View hit=find(v,label);check(hit!=null,"Missing control: "+label);check(hit.performClick(),"Click failed: "+label);}
 void capture(String name)throws Exception{waitForIdleSync();SystemClock.sleep(420);AtomicReference<android.graphics.Bitmap> frame=new AtomicReference<>();
 ui(()->{
     Window window=visibleScreen.getWindow();
     check((window.getAttributes().flags&WindowManager.LayoutParams.FLAG_SECURE)==0,"Capture permitted");
     View v=window.getDecorView();
     android.graphics.Bitmap image=android.graphics.Bitmap.createBitmap(v.getWidth(),v.getHeight(),android.graphics.Bitmap.Config.ARGB_8888);
     v.draw(new android.graphics.Canvas(image));frame.set(image);
 });
 android.graphics.Bitmap b=frame.get();
 if(name.equals("route")){
    SystemClock.sleep(600);
    android.graphics.Bitmap actual=getUiAutomation().takeScreenshot();
    if(actual!=null){b.recycle();b=actual;}
 }
 check(b!=null&&b.getWidth()>0&&b.getHeight()>0,"Screenshot "+name);try(java.io.FileOutputStream out=getTargetContext().openFileOutput("preview-"+name+".png",Context.MODE_PRIVATE)){check(b.compress(android.graphics.Bitmap.CompressFormat.PNG,100,out),"Encode screenshot");}finally{b.recycle();}}
 String script(ReserveActivity kit,String code)throws Exception{
    java.util.concurrent.CountDownLatch done=new java.util.concurrent.CountDownLatch(1);
    AtomicReference<String> value=new AtomicReference<>();
    runOnMainSync(()->kit.browser.evaluateJavascript(code,v->{value.set(v);done.countDown();}));
    check(done.await(25,java.util.concurrent.TimeUnit.SECONDS),"Reserve script timeout");
    return value.get();
 }
 void waitKit(ReserveActivity kit,String test)throws Exception{
    for(int i=0;i<180;i++){
        if("true".equals(script(kit,test)))return;
        SystemClock.sleep(400);
    }
    throw new AssertionError("Reserve check "+test+" failed. "+script(kit,"document.body && document.body.innerText.slice(0,190)"));
 }
 // Run only on a disposable ARM64 device with the verified model already
 // installed. This exercises the real WebView send action and native runtime.
 // No download, mocked inference, or legacy classifier is permitted.
 private void advancedInferenceTest(Bundle result)throws Exception{
    Context ctx=getTargetContext();
    check((ctx.getApplicationInfo().flags&android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE)!=0,"Debug only");
    check(java.util.Arrays.asList(Build.SUPPORTED_64_BIT_ABIS).contains("arm64-v8a"),"ARM64 device required");
    android.net.ConnectivityManager net=ctx.getSystemService(android.net.ConnectivityManager.class);
    check(net!=null&&net.getActiveNetwork()==null,"Disconnect networking before inference smoke test");
    ReserveActivity kit=(ReserveActivity)launch(ReserveActivity.class);
    waitKit(kit,"typeof advancedInstalled!=='undefined' && advancedPilot && advancedInstalled");
    script(kit,"observations=[];resetChat();currentQuery='';context={};discardPhoto();go('ask')");
    JSONArray records=new JSONArray();
    runAdvancedTurn(kit,records,"text-arithmetic","What is 17 plus 26? Answer in a complete sentence.",false,"43");
    runAdvancedTurn(kit,records,"context-start","For this exercise, I have a tarp and rope. Explain one use of these items.",false,null);
    runAdvancedTurn(kit,records,"context-followup","What two items did I tell you I had?",false,null);
    String reply=records.getJSONObject(2).getString("answer").toLowerCase(java.util.Locale.ROOT);
    check(reply.contains("tarp")&&reply.contains("rope"),"Context recall smoke failed");
    android.graphics.Bitmap image=android.graphics.Bitmap.createBitmap(320,240,android.graphics.Bitmap.Config.ARGB_8888);
    android.graphics.Canvas canvas=new android.graphics.Canvas(image);
    canvas.drawColor(android.graphics.Color.WHITE);
    android.graphics.Paint paint=new android.graphics.Paint();
    paint.setColor(android.graphics.Color.RED);canvas.drawRect(20,50,135,165,paint);
    paint.setColor(android.graphics.Color.BLUE);canvas.drawCircle(230,108,57,paint);
    java.io.ByteArrayOutputStream bytes=new java.io.ByteArrayOutputStream();
    image.compress(android.graphics.Bitmap.CompressFormat.JPEG,95,bytes);image.recycle();
    String photo=android.util.Base64.encodeToString(bytes.toByteArray(),android.util.Base64.NO_WRAP);
    script(kit,"resetChat();currentQuery='';context={};discardPhoto();draw();cameraPreview('data:image/jpeg;base64,"+photo+"')");
    waitKit(kit,"!!siteImage && !loadingImage");
    runAdvancedTurn(kit,records,"visual-shapes","Describe the two colored shapes in the attached image.",true,null);
    String visual=records.getJSONObject(3).getString("answer").toLowerCase(java.util.Locale.ROOT);
    check(visual.contains("red")&&visual.contains("blue")&&visual.contains("circle")&&(visual.contains("square")||visual.contains("rectangle")),"Visual fixture recognition smoke failed");
    result.putString("stream","\nSTRIX_NATIVE_SMOKE_COMPLETE turns=4 offline=true actual_inference=true\n"+records.toString()+"\n");
 }
 private void runAdvancedTurn(ReserveActivity kit,JSONArray records,String id,String question,boolean visual,String expected)throws Exception{
    long started=SystemClock.elapsedRealtime();
    script(kit,"draft="+JSONObject.quote(question)+";actions.best()");
    long deadline=started+600000L;
    while(SystemClock.elapsedRealtime()<deadline){
        if("true".equals(script(kit,"!!advancedTurn && advancedTurn.question==="+JSONObject.quote(question)+" && typeof advancedTurn.failed==='boolean'")))break;
        SystemClock.sleep(1000);
    }
    String raw=script(kit,"JSON.stringify(advancedTurn)");
    check(raw!=null&&!"null".equals(raw),"No Advanced response state: "+id);
    JSONObject turn=new JSONObject(new JSONArray("["+raw+"]").getString(0));
    check(question.equals(turn.optString("question")),"Stale response: "+id);
    String answer=turn.optString("answer");
    JSONObject record=new JSONObject().put("id",id).put("question",question).put("visual",visual)
        .put("answer",answer).put("elapsed_ms",SystemClock.elapsedRealtime()-started)
        .put("ok",turn.has("failed")&&!turn.optBoolean("failed",true));
    records.put(record);
    // Preserve output for diagnosis even if a later assertion fails.
    try(java.io.FileOutputStream out=getTargetContext().openFileOutput("strix-native-smoke.json",Context.MODE_PRIVATE)){
        out.write(records.toString(2).getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }
    check(record.getBoolean("ok")&&answer.startsWith("STRIX Advanced · generated locally"),"Native inference failed: "+id+" "+answer);
    check(expected==null||answer.contains(expected),"Expected fact absent: "+id+" "+answer);
 }
 @Override public void onStart(){Bundle result=new Bundle();try{
 if(installerPhase!=null){installerTest(result);finish(Activity.RESULT_OK,result);return;}
 if(inferenceSmoke){advancedInferenceTest(result);finish(Activity.RESULT_OK,result);return;}
 if(audit){StrixAudit.run(this);result.putString("stream","\nSTRIX_AUDIT_COMPLETE\n");finish(Activity.RESULT_OK,result);return;}
 Context ctx=getTargetContext();check((ctx.getApplicationInfo().flags&android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE)!=0,"Debug only");
 check(!new PasscodeStore(ctx).configured()&&!Engine.prefs(ctx).getBoolean("welcome_choice_v1",false),"Requires clean disposable emulator data");
 MainActivity main=(MainActivity)launch(MainActivity.class);
 ui(()->{check(main.welcomeDialog!=null&&main.welcomeDialog.isShowing(),"First-launch choice");click(main.welcomeDialog.getWindow().getDecorView(),"EXPLORE NOW");check(!new PasscodeStore(ctx).configured(),"Explore must not create password");check((main.getWindow().getAttributes().flags&WindowManager.LayoutParams.FLAG_SECURE)==0,"Screenshots must be allowed");main.show("Map");main.show("Settings");main.onBackPressed();check("Map".equals(main.page),"Back to map");main.onBackPressed();check("Home".equals(main.page),"Back to home");});
 check(Engine.prefs(ctx).getBoolean("welcome_choice_v1",false),"Welcome choice persisted");capture("home");ui(()->main.show("Map"));ui(()->{check(main.map.getHeight()>=main.dp(220),"Map viewport remains usable");check(main.tabsByName.get("Map").getCompoundDrawables()[1] instanceof FieldArt,"Native map icon");});capture("map");
 ui(()->{
    check(main.map.atlas.countries.size()>150,"Offline country labels");
    check(!main.map.atlas.search("Tokyo").isEmpty(),"Offline city lookup");
    check(!main.map.atlas.search("Japan").isEmpty(),"Offline country lookup");
    main.map.atlas.focus(main.map.atlas.search("Tokyo").get(0));
    check(Math.abs(main.map.centerLon-139.7)<1,"Center on Tokyo");
    check(!Engine.prefs(ctx).contains("point"),"Search must not override monitored area");
    main.map.setDetail(4);
    check(main.map.detail.eligible()&&DetailTiles.atlasUrl(6,56,25).endsWith("/6/25/56.jpeg"),"Worldwide HD layer outside US");
    main.map.setDetail(1);
 });
 capture("regional");
 ui(()->{
    check(ctx.getPackageName().equals("org.watchtower.alert.reserve"),"Isolated Reserve preview");
    check(main.map.cities.size()>7000,"Expanded offline gazetteer");
    java.util.List<WorldMap.City> hits=main.map.atlas.search("Eugene");
    check(!hits.isEmpty()&&hits.get(0).region.contains("Oregon"),"Eugene in offline search");
    main.map.atlas.focus(hits.get(0));
    main.map.setDetail(0);
 });
 SystemClock.sleep(850);capture("oregon");
 ui(()->main.map.setDetail(1));
 ui(()->{main.map.world();main.show("History");check(main.newsDesk.chips.size()==11,"News topics");main.newsDesk.chips.get(1).performClick();check(main.newsDesk.topic==1,"News filtering");main.newsDesk.chips.get(0).performClick();});
 capture("intel");
 ui(()->main.show("Settings"));capture("settings");ui(()->main.show("Home"));
 ui(()->{Engine.prefs(ctx).edit().putBoolean("protect_screens",true).commit();main.applyScreenProtection();check((main.getWindow().getAttributes().flags&WindowManager.LayoutParams.FLAG_SECURE)!=0,"Optional screenshot protection");Engine.prefs(ctx).edit().putBoolean("protect_screens",false).commit();main.applyScreenProtection();});
 PasscodeStore store=new PasscodeStore(ctx);char[] secret="Test2468".toCharArray();check(store.set(secret),"Create verifier");check(store.verify(secret),"Correct password");check(!store.verify("Wrong246".toCharArray()),"Reject incorrect password");check(store.disable(),"Disable lock");check(!store.configured(),"Password optional");java.util.Arrays.fill(secret,'\0');
 CompassActivity compass=(CompassActivity)launch(CompassActivity.class);
 ui(()->{check(compass.dial!=null&&compass.course!=null,"Compass created");check(!compass.hasTarget(),"No fictional waypoint");compass.day=true;compass.buildScreen();check(compass.day&&compass.dial!=null,"Day UI");compass.day=false;compass.buildScreen();check(compass.dial!=null,"Night UI");check((compass.getWindow().getAttributes().flags&WindowManager.LayoutParams.FLAG_SECURE)==0,"Compass screenshots");compass.finish();});
 CompassMapActivity picker=(CompassMapActivity)launch(CompassMapActivity.class);
 ui(()->{check(picker.status!=null,"Offline map picker");check(picker.status.getText().toString().contains("downloaded map"),"Map library");picker.finish();});
 RadioActivity radio=(RadioActivity)launch(RadioActivity.class);
 ui(()->{check(radio.audio!=null&&!radio.audio.isChecked(),"Audio initially off");check(radio.mode()==0,"No mandatory audio setup");radio.stop("Audio off");check(!radio.audio.isChecked(),"Audio switch off");radio.finish();});
 CommsActivity sos=(CommsActivity)launch(CommsActivity.class);
 ui(()->{check(sos.send!=null&&sos.view!=null&&!sos.view.isEnabled(),"SOS initially has no prepared location");check(find(sos.getWindow().getDecorView(),"SHARE SOS LOCATION")!=null,"Direct SOS sharing");check(find(sos.getWindow().getDecorView(),"Scan an SOS card")==null,"No SOS QR scanner");sos.finish();});
 Instant now=Instant.parse("2026-12-11T12:00:00Z");JSONObject fixture=new JSONObject("{\"articles\":[{\"title\":\"Flooding reported\",\"url\":\"https://example.org/a\",\"domain\":\"example.org\",\"seendate\":\"20261211T110000Z\"},{\"title\":\"Flooding reported!\",\"url\":\"https://example.net/b\",\"domain\":\"example.net\",\"seendate\":\"20261211T110000Z\"},{\"title\":\"Old headline\",\"url\":\"https://example.org/old\",\"seendate\":\"20261209T110000Z\"},{\"title\":\"Unsafe link\",\"url\":\"http://example.org/a\",\"seendate\":\"20261211T110000Z\"}]}");
 check(NewsIntel.providerName(0).equals("GDELT")&&NewsIntel.providerName(1).equals(NewsIntel.RSS_NAMES[0])&&NewsIntel.providerName(NewsIntel.RSS.length).equals(NewsIntel.RSS_NAMES[NewsIntel.RSS.length-1]),"Every configured provider has a correctly indexed name");
 check(NewsIntel.nextLane(0)==1&&NewsIntel.nextLane(1)==2&&NewsIntel.nextLane(2)==0,"Index search lane rotation");
 JSONArray rows=NewsIntel.parse(fixture,now);check(rows.length()==1,"News deduplication and age filter");JSONObject item=rows.getJSONObject(0);check(!item.optBoolean("notify")&&!item.has("lat")&&item.optBoolean("mediaReport"),"Media report cannot become verified emergency");
 String rss="<rss version=\"2.0\"><channel><item><title>Flooding reported</title><link>https://example.org/flood</link><pubDate>Fri, 11 Dec 2026 11:00:00 GMT</pubDate></item><item><title>Sports results</title><link>https://example.org/sport</link><pubDate>Fri, 11 Dec 2026 11:00:00 GMT</pubDate></item></channel></rss>";
 JSONArray fallback=NewsIntel.parseRss(rss,"Fixture publisher",now);check(fallback.length()==1&&fallback.getJSONObject(0).optString("source").equals("Fixture publisher")&&!fallback.getJSONObject(0).optBoolean("notify"),"Fallback source attribution, relevance and no notifications");
 JSONArray combined=NewsIntel.merge(java.util.Arrays.asList(rows,fallback));
 check(combined.length()==1&&!combined.getJSONObject(0).optBoolean("indexed"),"Prefer direct publisher on duplicate");
 String urgent=rss.replace("Flooding reported","Regional update</title><description>Wildfire prompts mandatory evacuation").replace("evacuation</title>","evacuation</description>");
 JSONArray contextNews=NewsIntel.parseRss(urgent,"Fixture publisher",now);
 check(contextNews.length()==1&&contextNews.getJSONObject(0).optInt("readRank")==3,"Read impact from RSS summary");
 check(NewsIntel.parseRss(rss.replace("2026","2022"),"Old",now).length()==0,"Old report rejected");
 String incidentFeed="<rss version=\"2.0\"><channel><item><title>Airport passenger data stolen</title><link>https://example.org/breach</link><pubDate>Mon, 7 Dec 2026 11:00:00 GMT</pubDate></item></channel></rss>";
 JSONArray reviewNews=NewsIntel.parseRss(incidentFeed,"Fixture cyber desk",now,true);
 check(reviewNews.length()==1&&reviewNews.getJSONObject(0).optString("newsCategory").equals("Digital services")&&!reviewNews.getJSONObject(0).optBoolean("notify")&&!reviewNews.getJSONObject(0).has("lat"),"Historical cyber report is not a warning or pin");
 check(NewsIntel.parseRss(incidentFeed,"Fixture",now,false).length()==0,"Normal live window unchanged");
 check(NewsIntel.retain(new JSONArray(),reviewNews,now).getJSONObject(0).optBoolean("providerSaved"),"Preserve unexpired report across rolling feed");
 check(NewsIntel.retain(null,reviewNews,now.plusSeconds(8*86400)).length()==0,"Expire history");
 JSONArray flood=new JSONArray();for(int i=0;i<75;i++)flood.put(NewsIntel.article("Flooding reported at district "+i,"","https://example.org/flood/"+i,"Fixture",now,false));
 JSONArray balanced=NewsIntel.merge(java.util.Arrays.asList(flood,reviewNews));
 boolean foundCyber=false;for(int i=0;i<balanced.length();i++)if(balanced.getJSONObject(i).optString("newsCategory").equals("Digital services"))foundCyber=true;
 check(foundCyber,"One category cannot crowd out cyber");
 check(NewsIntel.parseRss(rss.replace("https://","http://"),"Link",now).length()==0,"Reject non-HTTPS");
 check(NewsIntel.parseRss(rss.replace("Flooding reported","Shooting stars"),"Headline",now).length()==0,"No meteor headline");
 check(!NewsIntel.validLink("https://site.test@other.org/"),"Reject misleading host");
 check(NewsIntel.retryDelay("7200",now.toEpochMilli(),1)>=7200000L&&NewsIntel.retryDelay(null,now.toEpochMilli(),2)>=7200000L,"Provider retry-after and backoff");
 ManualActivity manual=(ManualActivity)launch(ManualActivity.class);
 capture("manual");ui(()->manual.detail(18));capture("water-guide");ui(()->{check(FieldManual.TOPICS.length>=20,"Bundled guide coverage");manual.detail(0);check(manual.opened==0&&manual.content.getChildCount()>4,"Offline guide rendered");manual.onBackPressed();check(manual.opened==-1,"Return to manual library");manual.search.setText("boiling drinking water");check(manual.content.getChildCount()>1,"Offline search");manual.finish();});
 String gd="<rss xmlns:gdacs=\"http://www.gdacs.org\" xmlns:georss=\"http://www.georss.org/georss\"><channel><item><title>Flood advisory fixture</title><gdacs:eventtype>FL</gdacs:eventtype><gdacs:eventid>123</gdacs:eventid><gdacs:alertlevel>Orange</gdacs:alertlevel><georss:point>45 -120</georss:point></item></channel></rss>";
 String nested="\ufeff"+gd.replace("<title>Flood advisory fixture</title>","<title>Flood <b>advisory</b> fixture</title>").replace("<georss:point>45 -120</georss:point>","<geo:lat xmlns:geo='http://www.w3.org/2003/01/geo/wgs84_pos#'>45</geo:lat><geo:long xmlns:geo='http://www.w3.org/2003/01/geo/wgs84_pos#'>-120</geo:long>");
 check(GdacsGeo.parse(nested).getJSONObject(0).getDouble("lon")==-120,"Nested feeds and WGS84 coordinates");
 check(!GdacsGeo.parse(gd.replace("45 -120","104 -120")).getJSONObject(0).has("lat"),"Reject out-of-bounds point");
 JSONArray geo=GdacsGeo.parse(gd);check(geo.length()==1&&geo.getJSONObject(0).getDouble("lat")==45&&ThreatPriority.level(geo.getJSONObject(0),false)==3,"GDACS source coordinates and alert priority");check(ThreatPriority.level(geo.getJSONObject(0),true)==0,"Stale priority suppression");check(ThreatPriority.level(item,false)==1,"Unverified media not elevated");
 ui(()->{check(main.map.terrain!=null,"Bundled static Earth imagery");main.show("Map");main.map.update(java.util.Collections.singletonList(new WorldMap.Pin(45,-120,0xffffa760,"Floods / tsunami","Fixture","Source report",3,false,"fixture")));main.renderSummary();check(main.summary.getText().toString().contains("1 SOURCE REPORTS"),"Map counts");main.map.update(java.util.Collections.emptyList());});
 JSONObject localQuake=new JSONObject().put("notify",true).put("observed",now.minusSeconds(30).toString()).put("expiry",now.plusSeconds(60).toString());check(WatchPolicy.nearby(localQuake,"USGS global earthquakes","45,-120",now),"Fresh local earthquake notification");
 check(!WatchPolicy.nearby(item,"World news intelligence","45,-120",now),"Unverified media no emergency notification");
 JSONObject fire=new JSONObject().put("category","Fires").put("lat",45).put("lon",-120).put("observed",now.minusSeconds(60).toString());check(WatchPolicy.nearby(fire,"NASA global natural events","45,-120",now)&&!WatchPolicy.nearby(fire,"NASA global natural events","0,0",now),"Nearby wildfire radius");
 check(!WatchPolicy.due(100000,90000,60000)&&WatchPolicy.due(150000,90000,60000),"Source refresh throttling");
 android.graphics.Bitmap black=android.graphics.Bitmap.createBitmap(256,256,android.graphics.Bitmap.Config.ARGB_8888);black.eraseColor(android.graphics.Color.BLACK);check(DetailTiles.usableSatellite(black)==null,"Reject blank satellite tile");black.setPixel(0,0,android.graphics.Color.WHITE);check(DetailTiles.usableSatellite(black)==null,"Reject almost entirely blank tile");for(int x=0;x<30;x++)for(int y=0;y<30;y++)black.setPixel(x,y,android.graphics.Color.WHITE);android.graphics.Bitmap visible=DetailTiles.usableSatellite(black);check(visible!=null&&android.graphics.Color.alpha(visible.getPixel(100,100))==0&&visible.getPixel(0,0)==android.graphics.Color.WHITE,"Preserve useful satellite pixels and reveal base beneath gaps");black.recycle();visible.recycle();
 visibleScreen=main;
 JSONObject publication=new JSONObject().put("Title","Test report").put("Summary","Advisory").put("PublicationDate",now.toString()).put("UrlName","test-report");
 JSONObject envelope=new JSONObject().put("value",new JSONArray().put(publication));
 JSONArray health=Bulletins.readWho(envelope.toString(),now);
 check(health.length()==1&&!WatchPolicy.nearby(health.getJSONObject(0),Bulletins.WHO,"0,0",now),"WHO advisory isolation");
 check(Bulletins.readWho(envelope.toString(),now.plusSeconds(32L*86400)).length()==0,"Old bulletins removed");
 JSONArray recalls=Bulletins.readCpsc(rss.replace("example.org","www.cpsc.gov").replace("Fri, 11 Dec 2026 11:00:00 GMT","December 10, 2026"),now);
 check(recalls.length()==2&&"December 10, 2026".equals(recalls.getJSONObject(0).getString("publicationDay"))&&!recalls.getJSONObject(0).getBoolean("notify"),"US recall publication day only");
 check(Bulletins.recallTime("Fri, 11 Dec 2026 06:00:00 EST").equals(now.minusSeconds(3600)),"Recall date and timezone");
 check(Bulletins.readCpsc(rss.replace("example.org","www.cpsc.gov"),now).length()==2,"Consumer notices");
 JSONObject cap=new JSONObject().put("status","Actual").put("messageType","Alert").put("expires",now.plusSeconds(900).toString()).put("event","Civil Danger Warning").put("instruction","Official text").put("areaDesc","Example county");
 JSONObject warning=new JSONObject().put("features",new JSONArray().put(new JSONObject().put("properties",cap)));
 JSONObject localItem=Engine.readNws(warning,now).getJSONObject(0);
 check("Civil Danger Warning".equals(localItem.getString("title"))&&"Example county".equals(localItem.getString("area"))&&localItem.optBoolean("notify"),"Local CAP type and instructions preserved");
 cap.put("status","Test");check(Engine.readNws(warning,now).length()==0,"Ignore CAP tests");
 JSONObject first=NewsIntel.article("Mass shooting reported","Test only","https://example.org/one","Test",Instant.now(),false);
 JSONObject second=NewsIntel.article("Hospital ransomware outage","Test only","https://example.org/two","Test",Instant.now(),false);
 JSONObject expired=NewsIntel.article("Chemical spill","Test only","https://example.org/old","Test",Instant.now().minusSeconds(200000),false);
 JSONObject batch=new JSONObject().put("checked",Instant.now().toString()).put("items",new JSONArray().put(first).put(second).put(expired));
 ui(()->main.show("Home"));
 ui(()->{main.newsDesk.update(batch);
    check(main.newsDesk.stories.size()==2,"Expire old news");
    check(main.newsDesk.headline.isShown()&&main.newsDesk.headline.getText().length()>0,"Headline visible on Home");
    check(main.newsDesk.rail.getChildCount()==5,"Threat categories accessible");
    main.newsDesk.rail.getChildAt(0).performClick();
    check(main.newsDesk.group==0&&main.newsDesk.list.getChildCount()==1,"Public safety briefing");
    main.newsDesk.chips.get(0).performClick();main.show("Home");
    String was=main.newsDesk.headline.getText().toString();main.newsDesk.advance();
    check(!was.contentEquals(main.newsDesk.headline.getText()),"Home advances without a query");
 });
 ui(()->main.newsDesk.update(new JSONObject()));
 Engine.save(ctx,NewsIntel.CACHE,batch);
 waitForIdleSync();
 ui(()->{check(main.newsDesk.stories.size()==2,"Updated cache shows without user action");});
 Engine.save(ctx,NewsIntel.CACHE,new JSONObject());
 waitForIdleSync();
 ui(()->check(main.newsDesk.stories.isEmpty(),"Clearing cache removes news"));
 PreviewFeeds.load(ctx);
 ui(()->{main.show("Home");main.map.world();main.render();});
 capture("populated");
 // The emulator caps the display override at 1920 px high. Exercise an additional
 // full-resolution layout pass on the live Android content tree for tall phones.
 ui(()->{
    View root=main.root;
    int beforeW=root.getWidth(),beforeH=root.getHeight();
    try{
        int exact=View.MeasureSpec.EXACTLY;
        root.measure(View.MeasureSpec.makeMeasureSpec(1080,exact),View.MeasureSpec.makeMeasureSpec(2424,exact));
        root.layout(0,0,1080,2424);
        check(main.newsDesk.headline.getWidth()>0&&main.map.getWidth()>900,"Tall screen map and news");
        check(main.tabsByName.get("Settings").isShown(),"Tall screen navigation");
        android.graphics.Bitmap screen=android.graphics.Bitmap.createBitmap(1080,2424,android.graphics.Bitmap.Config.ARGB_8888);
        try(java.io.FileOutputStream out=getTargetContext().openFileOutput("preview-tall.png",Context.MODE_PRIVATE)){
            root.draw(new android.graphics.Canvas(screen));
            check(screen.compress(android.graphics.Bitmap.CompressFormat.PNG,100,out),"Encode tall screen");
        }catch(java.io.IOException ex){throw new AssertionError(ex);}finally{screen.recycle();}
    }finally{
        root.measure(View.MeasureSpec.makeMeasureSpec(beforeW,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(beforeH,View.MeasureSpec.EXACTLY));
        root.layout(0,0,beforeW,beforeH);root.requestLayout();
    }
 });
 ui(()->{main.render();main.show("Map");main.map.world();});
 capture("reports");
 ui(()->main.show("History"));
 capture("news");
 ui(()->main.newsDesk.bulletins.performClick());
 capture("bulletins");
 ui(()->main.newsDesk.bulletins.performClick());
 ui(()->{
    main.newsDesk.bulletins.performClick();check(main.newsDesk.official,"Open direct agency notices");
    main.newsDesk.bulletins.performClick();check(!main.newsDesk.official,"Return to news");
    main.newsDesk.order.performClick();check(main.newsDesk.latest,"Change news sort");
    main.newsDesk.health.performClick();check(main.newsDesk.sources.getVisibility()==View.VISIBLE,"Source detail");
 });
 FlowPreview weatherFeeds=new FlowPreview(ctx);
 ui(()->{main.show("Map");weatherFeeds.winds(main.air);});capture("wind");
 ui(()->weatherFeeds.movement(main.air,0));ui(()->weatherFeeds.movement(main.air,1));
 ui(()->{main.air.seek(6);check(main.air.offset==6,"Last forecast hour");main.air.seek(0);weatherFeeds.smoke(main.air);});capture("smoke");
 if(weatherFeeds.forecast.size()>=2){
    for(int i=0;i<=6;i++){
        final int hour=i;
        ui(()->main.air.seek(hour));
        capture("sky"+hour);
    }
 }
 ui(()->weatherFeeds.satellite(main.air));capture("satellite");
 ui(()->weatherFeeds.fires(main.air));capture("fire-edge");
 ui(()->{main.show("History");check(!main.air.playing,"Stop playback off map");});
 ReserveActivity kit=(ReserveActivity)launch(ReserveActivity.class);
 waitKit(kit,"typeof totals==='function' && !!document.querySelector('.strix svg')");
 check("true".equals(script(kit,"scenario('my son is struggling to breathe').urgent && solveWater(parseWater('2 adults and a newborn need water for 5 days')).goal===15")),"STRIX offline edge cases");
 script(kit,"go('home')");
 capture("reserve");
 long strixTime=SystemClock.elapsedRealtime();
 long initialPss=android.os.Debug.getPss();
 org.json.JSONArray matches=StrixModels.infer(getTargetContext(),"lost in the woods",new org.json.JSONArray().put("food inventory").put("lost in the woods"),null).getJSONArray("guides");
 long textMs=SystemClock.elapsedRealtime()-strixTime;
 check(matches.getJSONArray(0).getInt(0)==1,"offline text inference");
 try(java.io.InputStream is=getContext().getAssets().open("sample.jpg")){
    android.graphics.Bitmap sample=android.graphics.BitmapFactory.decodeStream(is);
    long imgTime=SystemClock.elapsedRealtime();
    org.json.JSONObject joint=StrixModels.infer(getTargetContext(),"food",new org.json.JSONArray().put("food").put("shelter"),sample);
    check(joint.getJSONArray("guides").getJSONArray(0).getInt(0)==0,"joint guide priority");
    org.json.JSONArray objects=joint.getJSONArray("labels");
    android.util.Log.i("PreviewFeeds","STRIX LATENCY single text ms "+textMs+" image ms "+(SystemClock.elapsedRealtime()-imgTime)+" before KiB "+initialPss+" after KiB "+android.os.Debug.getPss());
    check(objects.length()>0&&objects.toString().toLowerCase(java.util.Locale.ROOT).contains("burger"),"Expected burger in top five labels "+objects);
    java.io.ByteArrayOutputStream photo=new java.io.ByteArrayOutputStream();
    sample.compress(android.graphics.Bitmap.CompressFormat.JPEG,90,photo);
    script(kit,"go('ask');cameraPreview('data:image/jpeg;base64,"+android.util.Base64.encodeToString(photo.toByteArray(),android.util.Base64.NO_WRAP)+"')");
    waitKit(kit,"imageLabels?.length>0 && !!document.querySelector('#askPhotoPreview') && !!document.querySelector('#askPhotoFile')");
    script(kit,"document.querySelector('#query').value='What would be the ideal camp setup based on this image?';document.querySelector('#query').oninput();actions.best()");
    waitKit(kit,"document.querySelector('#guideResults').innerText.includes('Camp setup from your photo') && document.querySelector('#guideResults').innerText.includes('cannot locate a safe patch')");
    capture("strix-photo-chat");
    script(kit,"actions.detach();actions.resetSearch();resetChat();draw()");
    waitKit(kit,"!frameData && !document.querySelector('#askPhotoPreview')");
    script(kit,"go('survey');cameraPreview('data:image/jpeg;base64,"+android.util.Base64.encodeToString(photo.toByteArray(),android.util.Base64.NO_WRAP)+"')");
    waitKit(kit,"imageLabels?.length>0 && !!siteImage");
    script(kit,"actions.clearPhoto();document.querySelector('#siteGear').value='Tarp, pad';document.querySelector('#siteGroup').value=4;actions.siteCheck();document.querySelector('.surveyMap').scrollIntoView({block:'center'})");
    waitKit(kit,"!!document.querySelector('.surveyMap')");
    capture("layout");
    check("true".equals(script(kit,"document.querySelector('#site_tree').checked=true;actions.siteCheck();!document.querySelector('.surveyMap')")),"Suppress layout on tree hazard");
    script(kit,"go('read','camp');back()");
    waitKit(kit,"document.querySelector('#site_tree').checked && get('siteGroup')==='4' && !document.querySelector('.surveyMap')");
    script(kit,"go('read','camp')");
    capture("shelter");
    script(kit,"go('resources');document.querySelector('#metric').value='battery';actions.metric();[1000,80,90,10,60,2].forEach((n,i)=>document.querySelector('#m'+i).value=n);actions.compute()");
    waitKit(kit,"document.querySelector('#result').innerText.includes('720')");
    capture("resources");
    check("true".equals(script(kit,"inferTopics('earthquake').some(t=>t.name==='earthquake')")),"Offline learned topics");
    ui(()->{
        int[] pos=new int[2];
        kit.browser.getLocationInWindow(pos);
        WindowInsets bars=kit.browser.getRootWindowInsets();
        check(bars!=null && pos[1]>=bars.getSystemWindowInsetTop(),"STRIX content starts below status bar");
    });
    for(String message:new String[]{"I fell from a cliff and my ankle is swollen..","I feel from a small cliff, and my ankle is swelling what should I do?"}){
        script(kit,"sessionChange([]);go('ask');$('#query').value="+JSONObject.quote(message)+";$('#query').oninput();document.querySelector('[data-act=best]').click()");
        waitKit(kit,"!!document.querySelector('[data-rule=fallRisk]') && !!document.querySelector('[data-rule=limb]')");
        check("true".equals(script(kit,"(()=>{let t=$('#guideResults').innerText;return ['911','Stay still','ankle','Keep weight off','How far'].every(s=>t.includes(s)) && !t.includes('I need more information')})()")),"Visible fall and limb instructions");
    }
    capture("strix-fall");
    script(kit,"sessionChange([])");
    script(kit,"go('ask');currentQuery='A child sipped laundry detergent';actions.pin();currentQuery='He is unresponsive now';draw();actions.best()");
    waitKit(kit,"!!document.querySelector('[data-rule=exposure]') && !!document.querySelector('[data-rule=unresponsive]')");
    script(kit,"actions.pin();currentQuery='He is awake and breathing normally now';draw();actions.best()");
    waitKit(kit,"!!document.querySelector('[data-rule=monitor]') && !document.querySelector('[data-rule=unresponsive]')");
    check("true".equals(script(kit,"sessionChange([]);currentQuery='Water notice missing. How long do I boil tap water?';draw();actions.best();!!document.querySelector('[data-rule=advisory]') && !document.querySelector('[data-rule=source]')")),"Unverified water advisory");
    script(kit,"sessionChange([])");
    script(kit,"go('ask');currentQuery='lost in the woods';actions.semantic()");
    waitKit(kit,"!!document.querySelector('#similar .item')");
    script(kit,"currentQuery='Lost in freezing weather and injured';actions.pin();currentQuery='I am dehydrated, no signal';draw();actions.best()");
    waitKit(kit,"['lost','hypothermia','injury','dry','nocall'].every(k=>!!document.querySelector('[data-rule='+k+']'))");
    check("true".equals(script(kit,"sessionChange([]);context={climate:'cold',noCall:true};currentQuery='Lost in the forest';actions.pin();loadKept().length===1 && loadKept()[0].conditions.noCall===true")),"Saved condition before reload");
    // An unsaved draft must disappear, unlike the explicitly kept observation.
    script(kit,"context={noCall:true,climate:'hot'};currentQuery='Unsaved draft';window.beforeRestart=true;location.reload()");
    waitKit(kit,"typeof window.beforeRestart==='undefined' && document.readyState==='complete' && typeof loadKept==='function'");
    check("true".equals(script(kit,"observations.length===1 && observations[0].text==='Lost in the forest'")),"Restored observation after reload");
    check("true".equals(script(kit,"observations[0].conditions.noCall===true && observations[0].conditions.climate==='cold'")),"Restored saved conditions");
    check("true".equals(script(kit,"Object.keys(context).length===0 && currentQuery===''")),"Discarded unsaved conditions and draft");
    script(kit,"go('ask');actions.best()");
    waitKit(kit,"['lost','hypothermia','nocall'].every(k=>!!document.querySelector('[data-rule='+k+']'))");
    capture("retained");
    check("true".equals(script(kit,"sessionChange([]);go('home');!loadKept().length && !observations.length")),"Removed saved observation");
    System.out.println("STRIX MODELS "+objects);
    android.util.Log.i("PreviewFeeds","STRIX MODELS "+objects+" combined ms "+(SystemClock.elapsedRealtime()-strixTime)+" PSS KiB "+android.os.Debug.getPss());
    sample.recycle();
 }
 check("true".equals(script(kit,"state.people[0].count=4;state.days=90;go('stores');totals().waterGap===360 && recipes.length>=185")),"Reserve water math");
 capture("kitchen");
 script(kit,"go('garden');actions.newBed();document.querySelector('#planted').value=plus(today(),-46);actions.saveBed();actions.plant(0);actions.picked();");
 waitKit(kit,"document.querySelectorAll('#bedGrid button').length===24 && live(state.beds[0])===23");
 capture("garden");
 script(kit,"go('read',searchGuides('my buddy cut his leg and it won’t stop bleeding')[0].id)");
 waitKit(kit,"document.querySelector('h1').textContent==='Severe bleeding'");
 capture("first-aid");
 script(kit,"go('ask')");
 waitKit(kit,"!!document.querySelector('.strix svg')");
 capture("strix");
 script(kit,"actions.example(3)");
 waitKit(kit,"Array.from(document.querySelectorAll('[data-rule]')).map(n=>n.dataset.rule).join(',')==='flood,bleed,nocall,traffic'");
 capture("triage");
 script(kit,"actions.example(0)");
 waitKit(kit,"document.querySelector('.waterAns')?.innerText.includes('14 full days')===true");
 capture("water-math");
 script(kit,"actions.example(1)");
 waitKit(kit,"document.querySelector('#guideResults').innerText.includes('higher ground')");
 capture("legacy-scenario");
 script(kit,"sessionChange([]);go('ask')");
 check("true".equals(script(kit,"!!document.querySelector('.composer') && !!document.querySelector('header .restartChat:not([hidden])')")),"Conversation controls");
 String[] householdMessages={
   "Armed protesters just took over our street and the police department is under attack, I have a family of 6, with four children, there ages range from 2 months to 8 years old. What should we do?",
   "We are all together and safe inside. No one is hurt. I am the only adult here. No signal. We have a battery radio. The baby uses powdered formula and we have no clean water.",
   "Smoke is filling our hallway and the only exit is blocked. Signal is back. 911 answered."
 };
 for(int i=0;i<householdMessages.length;i++){
    script(kit,"$('#query').value="+JSONObject.quote(householdMessages[i])+";$('#query').oninput();document.querySelector('[data-act=best]').click()");
    waitKit(kit,"currentQuery==="+JSONObject.quote(householdMessages[i])+" && !!document.querySelector('.familyReply')");
    String body=script(kit,"$('#guideResults').innerText");
    check(!body.contains("higher ground")&&!body.contains("floodwater")&&body.contains("4 children")&&body.contains("2-month-old"),"Household facts retained");
    if(i==0){
       check(body.contains("6 of you")&&body.contains("police department")&&body.contains("inside")&&body.contains("text 911"),"Household priorities");
       capture("family-services");
    }
    if(i==1)check(body.contains("only available adult")&&body.contains("radio")&&body.contains("unsafe water"),"Revised caregiver and feeding needs");
    if(i==2)check(body.contains("blocked")&&body.contains("smoke")&&body.contains("reached dispatch")&&!body.contains("keep all 6 of you inside"),"Reassess shelter and dispatch");
 }
 check("true".equals(script(kit,"earlier.length===2 && !loadKept().length && !$('#query').value")),"Session-only conversation");
 script(kit,"sessionChange([])");
 String deviceCase="Armed protesters are shooting people in our neighborhood, I have a family of 6, with four children ages 2 months to 8 years old. We need to get out of the area undetected. What is the best way to do that.";
 script(kit,"$('#query').value="+JSONObject.quote(deviceCase)+";$('#query').oninput();document.querySelector('[data-act=best]').click()");
 waitKit(kit,"!!document.querySelector('.familyReply .firstMove')");
 String replyText=script(kit,"$('#guideResults').innerText");
 check(replyText.contains("shooting reported") && replyText.contains("6 of you") && replyText.contains("4 children") && replyText.contains("2-month-old") && replyText.contains("way out") && replyText.contains("text 911") && replyText.contains("Are you inside") && !replyText.contains("higher ground"),"Civilian family emergency");
 capture("scenario");
 script(kit,"document.querySelector('.nextAsk button').click()");
 waitKit(kit,"earlier.length===1 && !$('#guideResults').innerText.includes('Are you inside') && $('#guideResults').innerText.includes('4 children')");
 script(kit,"sessionChange([])");

 script(kit,"go('routes')");
 waitKit(kit,"!!roads && roads.lines.length>12000");
 check("true".equals(script(kit,"origin=[-123.101,44.051];finish=[-123.087,44.055];path=trace(roads.lines,origin,finish,[]);draw();path.length>1000")),"Lane route");
 waitKit(kit,"(()=>{let c=document.querySelector('#road'),d=c.getContext('2d').getImageData(0,0,c.width,c.height).data,total=0;for(let i=0;i<d.length;i+=4)if(d[i+1]>68)total++;return total>4000})()");
 capture("route");
 check("true".equals(script(kit,"go('comms');acceptMessage('<b>Plain only</b>');document.querySelector('main .note').textContent==='<b>Plain only</b>'&&!document.querySelector('main .note b')")),"Check-in contents must stay plain text");
 check("true".equals(script(kit,"checkState(JSON.parse(localStorage.getItem(key))).beds.length===1")),"Restore validation");
 android.util.Log.i("PreviewFeeds","Reserve coverage "+script(kit,"[sites.forests.length,listings.length,roads.lines.length,recipes.length,books.length]"));
 ui(kit::finish);
 ui(main::finish);result.putString("stream","\nWATCHTOWER_RELEASE_SMOKE_PASS\n");finish(Activity.RESULT_OK,result);
 }catch(Throwable t){result.putString("stream","\nWATCHTOWER_RELEASE_SMOKE_FAIL\n"+android.util.Log.getStackTraceString(t));finish(Activity.RESULT_CANCELED,result);}}
}
