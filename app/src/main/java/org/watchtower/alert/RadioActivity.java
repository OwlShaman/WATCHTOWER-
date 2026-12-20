package org.watchtower.alert;
import android.app.*;
import android.content.*;
import android.media.*;
import android.os.*;
import android.speech.tts.TextToSpeech;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.net.URL;
import java.util.*;
public final class RadioActivity extends GateActivity {
 static final int TEAL=0xff7af1ed,MUTED=0xffa9c3cc;
 LinearLayout body;TextView status,station;Switch audio;MediaPlayer player;TextToSpeech speech;boolean ready=false,wanted=false,changing=false;int gen=0;String spoken="";final Handler h=new Handler(Looper.getMainLooper());
 int dp(int i){return Math.round(i*getResources().getDisplayMetrics().density);}
 GradientDrawable plate(int a,int b,int line){GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{a,b});d.setCornerRadius(dp(15));d.setStroke(dp(1),line);return d;}
 TextView label(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setPadding(dp(8),dp(7),dp(8),dp(7));return t;}
 Button button(String s,Runnable action){Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setTextColor(TEAL);b.setBackground(plate(0xff19434e,0xff09212a,0xff47939b));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(50));lp.setMargins(0,dp(4),0,dp(4));body.addView(b,lp);b.setOnClickListener(v->{TouchFeedback.play(this,v,TouchFeedback.TAP);action.run();});return b;}
 @Override public void onCreate(Bundle state){super.onCreate(state);ScrollView scroll=new ScrollView(this);body=new LinearLayout(this);body.setOrientation(1);body.setBackground(plate(0xff102d38,0xff041019,0xff245260));body.setPadding(dp(12),dp(10),dp(12),dp(10));scroll.addView(body);setContentView(scroll);
 scroll.setOnApplyWindowInsetsListener((v,i)->{if(Build.VERSION.SDK_INT>=30){android.graphics.Insets z=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());body.setPadding(z.left+dp(12),z.top+dp(10),z.right+dp(12),z.bottom+dp(10));return WindowInsets.CONSUMED;}return i;});scroll.requestApplyInsets();
 button("‹ Back to WATCHTOWER",this::finish);body.addView(label("WATCHTOWER / AUDIO INTELLIGENCE",23,TEAL));body.addView(label("Manual listening • one touch",14,MUTED));
 LinearLayout panel=new LinearLayout(this);panel.setOrientation(1);panel.setPadding(dp(10),dp(8),dp(10),dp(8));panel.setBackground(plate(0xff17434e,0xff07161e,0xff60d1d5));body.addView(panel);station=label("",19,TEAL);panel.addView(station);status=label("Audio off",16,MUTED);panel.addView(status);audio=new Switch(this);audio.setText("Audio on / off");audio.setTextColor(0xffe3f5f5);audio.setTextSize(20);audio.setPadding(dp(8),dp(10),dp(8),dp(10));panel.addView(audio);audio.setOnCheckedChangeListener((v,on)->{if(changing)return;TouchFeedback.play(this,v,TouchFeedback.TAP);if(on){wanted=true;start();}else stop("Audio off");});
 button("Choose audio source",this::choose);button("Advanced • authorized stream setup",this::configure);button("Public scanner directory ↗",()->open("https://www.broadcastify.com/listen/"));button("NOAA weather radio directory ↗",()->open("https://www.weather.gov/nwr/"));body.addView(label("Official alert voice reads cached NWS warnings using your Android speech engine. It is not scanner radio. Authorized online audio needs an approved feed. Playback stops when you leave. Background transcription has separate controls.",13,MUTED));
 body.addView(label("BACKGROUND TRANSCRIPTION • English",18,TEAL));
 body.addView(label("Set an authorized direct HTTPS MP3 feed above. Only use feeds permitting automated processing. First start downloads a 40 MB English model. Continuous data use. Transcripts can be wrong or delayed. Mentions are not verified incidents. Android may stop the session.",14,MUTED));
 TextView live=label("",15,TEAL);
 body.addView(live);
 button("Start silent transcription",()->{
    if(!valid(stream())){configure();return;}
    if(!getSystemService(NotificationManager.class).areNotificationsEnabled()){
        if(Build.VERSION.SDK_INT>=33)requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},451);
        Toast.makeText(this,"Enable notifications, then start again",Toast.LENGTH_LONG).show();return;
    }
    stop("Playback off");
    try{startForegroundService(new Intent(this,ScannerService.class));}
    catch(RuntimeException denied){Toast.makeText(this,"Android blocked scanner startup",Toast.LENGTH_LONG).show();}
 });
 button("Stop transcription",()->stopService(new Intent(this,ScannerService.class)));
 live.post(new Runnable(){public void run(){
    if(isDestroyed()||isFinishing())return;
    live.setText(ScannerService.state+"\\n"+ScannerService.transcript);
    live.postDelayed(this,1000);
 }});
 LocalScanner.show(this);
 speech=new TextToSpeech(this,s->{h.post(()->{if(isDestroyed()||speech==null)return;ready=s==TextToSpeech.SUCCESS&&speech.setLanguage(Locale.US)>=TextToSpeech.LANG_AVAILABLE;if(wanted&&mode()==0){if(ready)bulletin(true);else stop("Device speech voice unavailable");}});});refreshStation();}
 int mode(){return Engine.prefs(this).getInt("audio_mode",0);}
 String stream(){return Engine.prefs(this).getString("audio_stream","");}
 void refreshStation(){station.setText(mode()==0?"OFFICIAL ALERT VOICE":"AUTHORIZED INTERNET AUDIO");}
 void choose(){new AlertDialog.Builder(this).setTitle("Audio source").setSingleChoiceItems(new String[]{"Official local alert voice","Authorized internet stream"},mode(),(d,i)->{stop("Audio off");Engine.prefs(this).edit().putInt("audio_mode",i).apply();refreshStation();d.dismiss();if(i==1&&stream().isEmpty())configure();}).setNegativeButton("Cancel",null).show();}
 void configure(){EditText u=new EditText(this);u.setSingleLine(true);u.setHint("Direct HTTPS audio URL");u.setText(stream());AlertDialog d=new AlertDialog.Builder(this).setTitle("Authorized source • one-time setup").setMessage("Only enter a stream whose provider permits playback in this app. No credentials or private channels.").setView(u).setNegativeButton("Cancel",null).setPositiveButton("Save",null).create();d.setOnShowListener(v->d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(b->{String s=u.getText().toString().trim();if(!valid(s)){u.setError("Direct HTTPS audio URL required");return;}stopService(new Intent(this,ScannerService.class));stop("Audio off");Engine.prefs(this).edit().putString("audio_stream",s).putInt("audio_mode",1).apply();refreshStation();d.dismiss();}));d.show();}
 boolean valid(String s){try{URL u=new URL(s);return "https".equals(u.getProtocol())&&u.getHost().contains(".")&&u.getUserInfo()==null;}catch(Exception e){return false;}}
 void open(String u){try{startActivity(new Intent(Intent.ACTION_VIEW,android.net.Uri.parse(u)));}catch(Exception ignored){}}
 void start(){if(mode()==0){spoken="";if(!ready){status.setText("Preparing device speech engine…");h.postDelayed(()->{if(wanted&&!ready)stop("Device speech engine unavailable");},10000);return;}bulletin(true);}else if(!valid(stream())){stop("Choose an authorized audio source first");configure();}else play(stream());}
 void bulletin(boolean force){if(!wanted||!ready||speech==null)return;JSONObject state=Engine.load(this,"state"),n=state.optJSONObject("NWS local alerts");String message="Official warning status unavailable. Check local authorities.";try{if(n!=null&&!n.has("error")&&Engine.point(this).equals(state.optString("point"))&&java.time.Instant.parse(n.optString("checked")).isAfter(java.time.Instant.now().minusSeconds(2700))){JSONArray a=n.optJSONArray("items");StringBuilder sb=new StringBuilder("National Weather Service. ");int count=0;if(a!=null)for(int i=0;i<a.length()&&count<5;i++){JSONObject item=a.optJSONObject(i);if(item==null)continue;try{if(!java.time.Instant.parse(item.optString("expiry")).isAfter(java.time.Instant.now()))continue;}catch(Exception e){continue;}sb.append(item.optString("title")).append(". ");count++;}if(count==0)sb.append("No matching active warnings in the last retrieved report. This is not an all clear.");message=sb.toString();}}catch(Exception ignored){}status.setText("Alert voice on • monitoring cached official warnings");if(force||!message.equals(spoken)){spoken=message;if(speech.speak(message,TextToSpeech.QUEUE_FLUSH,null,"watchtower-alert")==TextToSpeech.ERROR){stop("Device speech playback unavailable");return;}}h.removeCallbacks(poll);h.postDelayed(poll,30000);}
 final Runnable poll=()->bulletin(false);
 void play(String url){if(!NetMode.bulk(this)){stop("Ordinary internet required");return;}try{status.setText("Connecting…");int token=++gen;MediaPlayer p=new MediaPlayer();player=p;p.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build());p.setDataSource(url);p.setOnPreparedListener(x->{if(token==gen&&wanted){x.start();status.setText("Playing • provider stream, latency unknown");}});p.setOnErrorListener((x,a,b)->{if(token==gen)stop("Stream unavailable");return true;});p.setOnCompletionListener(x->{if(token==gen)stop("Stream ended");});p.prepareAsync();h.postDelayed(()->{if(token==gen&&player!=null)try{if(!player.isPlaying())stop("Stream timed out");}catch(Exception ex){stop("Stream unavailable");}},20000);}catch(Exception e){stop("Cannot open stream");}}
 void stop(String s){wanted=false;gen++;h.removeCallbacksAndMessages(null);if(player!=null){try{player.release();}catch(Exception ignored){}player=null;}if(speech!=null)speech.stop();if(audio!=null){changing=true;audio.setChecked(false);changing=false;}if(status!=null)status.setText(s);}
 @Override protected void onPause(){stop("Audio off");super.onPause();}
 @Override protected void onDestroy(){stop("Audio off");if(speech!=null)speech.shutdown();super.onDestroy();}
}

