package org.watchtower.alert;
import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.location.*;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.time.Instant;
import java.util.Locale;

public final class CommsActivity extends GateActivity {
 static final int TEAL=0xff7ceeea,AMBER=0xffffc375,RED=0xffff8780,MUTED=0xffa6beca;
 LinearLayout root,body;TextView status,report;Button send,view,copy;EditText note;LocationManager manager;Location fix,prepared;boolean listening=false;String human="";
 final Handler handler=new Handler(Looper.getMainLooper());
 final Runnable tick=new Runnable(){public void run(){if(listening){updateStatus();handler.postDelayed(this,1000);}}};
 int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
 GradientDrawable plate(int a,int b,int line){GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{a,b});d.setCornerRadius(dp(15));d.setStroke(dp(1),line);return d;}
 TextView text(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setPadding(dp(10),dp(7),dp(10),dp(7));return t;}
 Button button(String s,Runnable run,boolean emergency){Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setTextSize(15);b.setTypeface(Typeface.DEFAULT_BOLD);b.setTextColor(emergency?0xffffddd9:TEAL);b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x407ceeea),emergency?plate(0xff682c32,0xff32181e,RED):plate(0xff1b414b,0xff081923,0xff458e98),null));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(emergency?62:50));lp.setMargins(0,dp(4),0,dp(4));body.addView(b,lp);b.setOnClickListener(v->{TouchFeedback.play(this,v,TouchFeedback.TAP);run.run();});return b;}
 @Override public void onCreate(Bundle state){super.onCreate(state);manager=getSystemService(LocationManager.class);root=new LinearLayout(this);root.setOrientation(1);root.setBackground(plate(0xff102e38,0xff041019,0xff285764));setContentView(root);root.setOnApplyWindowInsetsListener((v,i)->{if(Build.VERSION.SDK_INT>=30){android.graphics.Insets z=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()|WindowInsets.Type.ime());root.setPadding(z.left+dp(10),z.top+dp(8),z.right+dp(10),z.bottom+dp(8));return WindowInsets.CONSUMED;}root.setPadding(dp(10),dp(8),dp(10),dp(8));return i;});root.requestApplyInsets();
 ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);root.addView(scroll,new LinearLayout.LayoutParams(-1,-1));body=new LinearLayout(this);body.setOrientation(1);scroll.addView(body);
 button("‹ Back to WATCHTOWER",this::finish,false);TextView title=text("WATCHTOWER",25,TEAL);title.setTypeface(Typeface.DEFAULT_BOLD);body.addView(title);body.addView(text("EMERGENCY LOCATION / SOS",16,AMBER));body.addView(text("Share a precise GPS position with a tappable map and directions link. No QR code or WATCHTOWER installation required for the recipient.",14,MUTED));
 status=text("GPS off • no SOS sent",16,AMBER);status.setBackground(plate(0xff183941,0xff0a1c24,0xff438b95));body.addView(status);
 note=new EditText(this);note.setTextColor(Color.WHITE);note.setHintTextColor(MUTED);note.setHint("Optional emergency note");note.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(160)});body.addView(note);
 button("Get / refresh GPS position",this::enableGps,false);send=button("SHARE SOS LOCATION",this::prepareShare,true);
 report=text("No location prepared. Nothing has been sent.",14,MUTED);report.setTextIsSelectable(true);report.setBackground(plate(0xff18313a,0xff071820,0xff376c77));body.addView(report);
 view=button("Open reported location in maps ↗",this::openMap,false);view.setEnabled(false);copy=button("Copy SOS message",this::copyMessage,false);copy.setEnabled(false);
 button("Clear displayed SOS",this::clearCard,false);
 button("Open emergency dialer (911)",()->{try{startActivity(new Intent(Intent.ACTION_DIAL,Uri.parse("tel:911")));}catch(Exception e){status.setText("Dialer unavailable.");}},true);
 body.addView(text("DELIVERY STATUS",16,TEAL));body.addView(text("Choose your recipient in the phone's share menu. Sending and delivery depend on that service. A shared message contains a fixed location and timestamp; it does not update as you move. Do not rely on this as an emergency dispatch system. Use official emergency calling or satellite SOS when available.",13,MUTED));
 body.addView(text("PRIVACY",16,TEAL));body.addView(text("You control who receives the location. A normal app reset removes local data, not already-sent messages. Shared copies may remain with recipients or other apps. No automatic deletion on screenshot or device capture.",13,MUTED));
 if(getIntent().getBooleanExtra("sos",false))enableGps();
 }
 boolean fresh(Location l){return l!=null&&l.hasAccuracy()&&SosMessage.valid(l.getLatitude(),l.getLongitude(),l.getAccuracy())&&CourseMath.fresh(SystemClock.elapsedRealtimeNanos()-l.getElapsedRealtimeNanos(),30000000000L);}
 boolean fresh(){return fresh(fix);}
 void updateStatus(){if(fresh()){status.setText(String.format(Locale.US,"GPS READY • ±%.0f m\nLocation not automatically transmitted",fix.getAccuracy()));status.setTextColor(TEAL);}else{status.setText("Awaiting fresh usable GPS position…");status.setTextColor(AMBER);}}
 void enableGps(){if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION},77);return;}if(listening){updateStatus();return;}try{if(manager==null||!manager.isProviderEnabled(LocationManager.GPS_PROVIDER)){status.setText("Enable Android location services.");return;}manager.requestLocationUpdates(LocationManager.GPS_PROVIDER,1000,0,listener,Looper.getMainLooper());listening=true;handler.removeCallbacks(tick);handler.post(tick);}catch(Exception e){status.setText("GPS unavailable.");}}
 final LocationListener listener=new LocationListener(){@Override public void onLocationChanged(Location l){fix=new Location(l);updateStatus();}@Override public void onProviderDisabled(String p){fix=null;status.setText("GPS disabled.");}@Override public void onProviderEnabled(String p){}@Override public void onStatusChanged(String p,int s,Bundle b){}};
 @Override public void onRequestPermissionsResult(int code,String[] p,int[] g){super.onRequestPermissionsResult(code,p,g);if(code==77){if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED)enableGps();else status.setText("Precise location permission required.");}}
 void prepareShare(){if(!fresh()){status.setText("Wait for a usable GPS fix, then tap Share SOS again.");enableGps();return;}Location captured=new Location(fix);String message=note.getText().toString();new AlertDialog.Builder(this).setTitle("Share SOS with a contact?").setMessage("Your precise GPS location and note will be included with map and directions links. You choose the recipient and send the message.").setNegativeButton("Cancel",null).setPositiveButton("Share location",(d,i)->{if(!fresh(captured)){status.setText("GPS fix expired; tap Share SOS again.");return;}prepared=captured;human=SosMessage.format(captured.getLatitude(),captured.getLongitude(),captured.getAccuracy(),Instant.ofEpochMilli(captured.getTime()),message);report.setText(human+"\n\nPrepared • sending not verified");view.setEnabled(true);copy.setEnabled(true);Intent intent=new Intent(Intent.ACTION_SEND);intent.setType("text/plain");intent.putExtra(Intent.EXTRA_SUBJECT,"WATCHTOWER SOS — emergency location");intent.putExtra(Intent.EXTRA_TEXT,human);try{startActivity(Intent.createChooser(intent,"Send SOS to a contact"));}catch(Exception ex){status.setText("No sharing service available. Copy the SOS message instead.");}}).show();}
 void openMap(){if(prepared==null)return;new AlertDialog.Builder(this).setTitle("Last reported SOS location").setMessage("Opens an external map provider. The location may be old; do not assume the route is safe.").setNegativeButton("Cancel",null).setNeutralButton("View point",(d,i)->launch(SosMessage.map(prepared.getLatitude(),prepared.getLongitude()))).setPositiveButton("Directions",(d,i)->launch(SosMessage.directions(prepared.getLatitude(),prepared.getLongitude()))).show();}
 void launch(String link){try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(link)));}catch(Exception e){status.setText("No map application or browser available.");}}
 void copyMessage(){if(human.isEmpty())return;android.content.ClipboardManager cb=getSystemService(android.content.ClipboardManager.class);if(cb!=null){cb.setPrimaryClip(ClipData.newPlainText("WATCHTOWER SOS",human));Toast.makeText(this,"SOS copied. Share only with intended recipients.",Toast.LENGTH_LONG).show();}}
 void clearCard(){human="";prepared=null;if(report!=null)report.setText("No location prepared. Nothing has been sent from this screen.");if(view!=null)view.setEnabled(false);if(copy!=null)copy.setEnabled(false);}
 @Override protected void onResume(){super.onResume();if(getIntent().getBooleanExtra("sos",false)&&checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED)enableGps();}
 @Override protected void onPause(){handler.removeCallbacks(tick);if(manager!=null&&listening)try{manager.removeUpdates(listener);}catch(Exception ignored){}listening=false;fix=null;super.onPause();}
 @Override protected void onDestroy(){clearCard();super.onDestroy();}
}
