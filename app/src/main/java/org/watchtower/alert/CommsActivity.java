package org.watchtower.alert;
import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.location.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import com.google.zxing.*;
import com.google.zxing.common.BitMatrix;
import com.journeyapps.barcodescanner.ScanContract;
import com.journeyapps.barcodescanner.ScanOptions;
import org.json.*;
import java.time.Instant;
import java.util.Locale;

public final class CommsActivity extends androidx.activity.ComponentActivity {
 static final int TEAL=0xff64e7ed,AMBER=0xffffbf69,RED=0xffff8178,MUTED=0xffa6beca;
 LinearLayout body;TextView status,report;ImageView qr;Button share;EditText note;LocationManager manager;Location fix;boolean listening=false;String human="";
 final Handler handler=new Handler(Looper.getMainLooper());
 final Runnable tick=new Runnable(){public void run(){if(listening){status.setText(fresh()?"GPS ready • location not yet shared":"Awaiting usable GPS fix");handler.postDelayed(this,1000);}}};
 final androidx.activity.result.ActivityResultLauncher<ScanOptions> scanner=registerForActivityResult(new ScanContract(),result->{if(result.getContents()!=null)receive(result.getContents());});
 int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
 TextView text(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setPadding(dp(7),dp(6),dp(7),dp(6));return t;}
 Button button(String s,Runnable run){Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setTextColor(TEAL);body.addView(b,new LinearLayout.LayoutParams(-1,dp(50)));b.setOnClickListener(v->run.run());return b;}
 @Override public void onCreate(Bundle state){super.onCreate(state);getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);manager=getSystemService(LocationManager.class);ScrollView sc=new ScrollView(this);body=new LinearLayout(this);body.setOrientation(1);body.setBackgroundColor(0xff071018);body.setPadding(dp(12),dp(8),dp(12),dp(8));sc.addView(body);setContentView(sc);
 sc.setOnApplyWindowInsetsListener((v,i)->{if(Build.VERSION.SDK_INT>=30){android.graphics.Insets z=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());body.setPadding(z.left+dp(12),z.top+dp(8),z.right+dp(12),z.bottom+dp(8));return WindowInsets.CONSUMED;}return i;});sc.requestApplyInsets();
 button("‹ Back",this::finish);body.addView(text("WATCHTOWER / EMERGENCY COMMS",20,TEAL));body.addView(text("OFFLINE SOS CARD • PROTOTYPE",15,AMBER));body.addView(text("A nearby WATCHTOWER user can scan your emergency location card without internet. QR cards are visible to anyone who scans them; they are not encrypted or authenticated. This is not a remote distress beacon.",14,MUTED));
 status=text("GPS off • no SOS sent",14,AMBER);body.addView(status);note=new EditText(this);note.setHint("Optional emergency note");note.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(160)});body.addView(note);button("Get emergency GPS position",this::enableGps);button("CREATE SOS LOCATION CARD",this::prepare).setTextColor(RED);
 report=text("",14,MUTED);body.addView(report);qr=new ImageView(this);qr.setScaleType(ImageView.ScaleType.FIT_CENTER);qr.setContentDescription("SOS QR code");qr.setVisibility(View.GONE);body.addView(qr,new LinearLayout.LayoutParams(-1,dp(280)));
 share=button("Share SOS using available service",()->{if(!human.isEmpty())new AlertDialog.Builder(this).setTitle("Share precise location?").setMessage("The receiving app or person receives your location. Delivery is not verified.").setNegativeButton("Cancel",null).setPositiveButton("Share",(d,i)->{Intent intent=new Intent(Intent.ACTION_SEND);intent.setType("text/plain");intent.putExtra(Intent.EXTRA_TEXT,human);startActivity(Intent.createChooser(intent,"Share SOS location"));}).show();});share.setEnabled(false);
 button("Clear displayed SOS",this::clearCard);button("Scan an SOS card",()->{ScanOptions options=new ScanOptions();options.setDesiredBarcodeFormats(ScanOptions.QR_CODE);options.setPrompt("Scan a WATCHTOWER SOS card");options.setBeepEnabled(false);options.setOrientationLocked(false);scanner.launch(options);});
 button("Open emergency dialer (911)",()->{try{startActivity(new Intent(Intent.ACTION_DIAL,android.net.Uri.parse("tel:911")));}catch(Exception e){status.setText("Dialer unavailable.");}});
 body.addView(text("TRUSTED CONTACT NETWORK",17,TEAL));body.addView(text("In development: mutual QR identity verification, authenticated Bluetooth pairing, encrypted direct messaging over Bluetooth and local Wi-Fi, and optional Tor. No trusted-contact messaging or remote SOS delivery in this build.",14,MUTED));body.addView(text("Use official emergency calling or satellite SOS features if available. WATCHTOWER does not automatically contact 911.",14,AMBER));if(getIntent().getBooleanExtra("sos",false))enableGps();
 }
 boolean fresh(){return fix!=null&&fix.hasAccuracy()&&fix.getAccuracy()<=100&&SystemClock.elapsedRealtimeNanos()-fix.getElapsedRealtimeNanos()<=30000000000L;}
 void enableGps(){if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION},77);return;}if(listening)return;try{if(manager==null||!manager.isProviderEnabled(LocationManager.GPS_PROVIDER)){status.setText("Enable Android location services.");return;}manager.requestLocationUpdates(LocationManager.GPS_PROVIDER,1000,0,listener,Looper.getMainLooper());listening=true;handler.removeCallbacks(tick);handler.post(tick);}catch(Exception e){status.setText("GPS unavailable.");}}
 final LocationListener listener=new LocationListener(){@Override public void onLocationChanged(Location l){fix=new Location(l);}@Override public void onProviderDisabled(String p){fix=null;status.setText("GPS disabled.");}@Override public void onProviderEnabled(String p){}@Override public void onStatusChanged(String p,int s,Bundle b){}};
 @Override public void onRequestPermissionsResult(int code,String[] p,int[] g){super.onRequestPermissionsResult(code,p,g);if(code==77){if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED)enableGps();else status.setText("Precise location permission required.");}}
 void prepare(){if(!fresh()){status.setText("No fresh usable GPS fix; no coordinates shared.");enableGps();return;}Location captured=new Location(fix);String message=note.getText().toString().trim();new AlertDialog.Builder(this).setTitle("Create emergency location card?").setMessage("Displays precise coordinates in a QR code. Does not transmit or call anyone. Show only to someone you trust.").setNegativeButton("Cancel",null).setPositiveButton("Create",(d,i)->makeCard(captured,message)).show();}
 void makeCard(Location l,String message){try{if(SystemClock.elapsedRealtimeNanos()-l.getElapsedRealtimeNanos()>30000000000L){status.setText("GPS fix expired. Try again.");return;}JSONObject x=new JSONObject().put("type","watchtower-sos-v1").put("lat",l.getLatitude()).put("lon",l.getLongitude()).put("accuracy",l.getAccuracy()).put("time",Instant.ofEpochMilli(l.getTime()).toString()).put("note",message);human=format(x);BitMatrix bits=new MultiFormatWriter().encode(x.toString(),BarcodeFormat.QR_CODE,640,640);Bitmap b=Bitmap.createBitmap(640,640,Bitmap.Config.RGB_565);int[] row=new int[640];for(int y=0;y<640;y++){for(int i=0;i<640;i++)row[i]=bits.get(i,y)?Color.BLACK:Color.WHITE;b.setPixels(row,0,640,0,y,640,1);}qr.setImageBitmap(b);qr.setVisibility(View.VISIBLE);report.setText(human+"\nNOT SENT • QR READY");share.setEnabled(true);}catch(Exception e){clearCard();status.setText("Could not create SOS card.");}}
 String format(JSONObject x)throws JSONException{return String.format(Locale.US,"WATCHTOWER SOS • sender reports an emergency\nWGS84 %.6f, %.6f\nReported GPS accuracy ±%.0f m\nFix time (UTC): %s\n%s",x.getDouble("lat"),x.getDouble("lon"),x.getDouble("accuracy"),x.getString("time"),x.optString("note"));}
 void receive(String value){try{if(value.length()>3000)throw new IllegalArgumentException();JSONObject x=new JSONObject(value);double lat=x.getDouble("lat"),lon=x.getDouble("lon"),a=x.getDouble("accuracy");if(!"watchtower-sos-v1".equals(x.getString("type"))||!Double.isFinite(lat)||!Double.isFinite(lon)||!Double.isFinite(a)||Math.abs(lat)>90||Math.abs(lon)>180||a<0||a>100||x.optString("note").length()>160)throw new IllegalArgumentException();Instant time=Instant.parse(x.getString("time"));String age=time.isAfter(Instant.now().plusSeconds(60))?"Timestamp in future":time.isBefore(Instant.now().minusSeconds(300))?"Location older than five minutes":"Recently reported location";new AlertDialog.Builder(this).setTitle("Unverified SOS card").setMessage(format(x)+"\n\n"+age+". Sender and location are not authenticated. Contact the person or emergency services as appropriate.").setPositiveButton("Close",null).show();}catch(Exception e){new AlertDialog.Builder(this).setTitle("Unsupported QR").setMessage("Not a valid WATCHTOWER SOS card. No action taken.").setPositiveButton("Close",null).show();}}
 void clearCard(){human="";if(qr!=null){qr.setImageDrawable(null);qr.setVisibility(View.GONE);}if(report!=null)report.setText("");if(share!=null)share.setEnabled(false);}
 @Override protected void onPause(){handler.removeCallbacks(tick);if(manager!=null&&listening)try{manager.removeUpdates(listener);}catch(Exception ignored){}listening=false;fix=null;super.onPause();}
 @Override protected void onDestroy(){clearCard();super.onDestroy();}
}
