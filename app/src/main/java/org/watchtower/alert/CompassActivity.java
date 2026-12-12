package org.watchtower.alert;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.drawable.GradientDrawable;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.hardware.*;
import android.location.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.Locale;

public final class CompassActivity extends GateActivity implements SensorEventListener {
 static final int TEAL=0xff64e7ed, AMBER=0xffffbf69, MUTED=0xffa4bdc9;
 SensorManager sensors; Sensor rotation,magnet,accel; LocationManager gps;
 final float[] matrix=new float[9],oriented=new float[9],angles=new float[3];
 float[] gravity,field; boolean useRotation=false,valid=false,wantGps=false,registeredGps=false,trueMode=false;
 int accuracy=SensorManager.SENSOR_STATUS_UNRELIABLE; float magnetic=0,pitch=0,roll=0; long lastHeading=0;
 double targetLat=Double.NaN,targetLon=Double.NaN; Location fix;
 TextView heading,quality,details,trueValue,magValue,gpsValue,elevationValue,coordinateValue,waypointValue; Button northButton,gpsButton; Dial dial; String targetName="Map waypoint"; long lastRender=0;
 final Handler timer=new Handler(Looper.getMainLooper());
 final Runnable tick=new Runnable(){public void run(){render();timer.postDelayed(this,1000);}};
 int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
 static float normalize(float a){return (a%360+360)%360;}
 static String direction(float h){String[] names={"N","NNE","NE","ENE","E","ESE","SE","SSE","S","SSW","SW","WSW","W","WNW","NW","NNW"};return names[Math.round(normalize(h)/22.5f)%16];}
 TextView text(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setGravity(Gravity.CENTER);t.setPadding(dp(6),dp(6),dp(6),dp(6));return t;}
 Button button(String s,Runnable action){Button b=new Button(this);b.setAllCaps(false);b.setTextColor(TEAL);b.setText(s);b.setTextSize(12);b.setPadding(dp(3),0,dp(3),0);b.setBackground(plate(0xff17343f,0xff09141b,0xff428b98));b.setOnClickListener(v->action.run());return b;}
 @Override public void onCreate(Bundle b){
  super.onCreate(b);targetLat=getIntent().getDoubleExtra("targetLat",Double.NaN);targetLon=getIntent().getDoubleExtra("targetLon",Double.NaN);
  sensors=getSystemService(SensorManager.class);gps=getSystemService(LocationManager.class);
  if(sensors!=null){rotation=sensors.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);magnet=sensors.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD);accel=sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);}
  LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setBackgroundColor(0xff071018);root.setPadding(dp(10),dp(8),dp(10),dp(8));setContentView(root);
  root.setOnApplyWindowInsetsListener((v,i)->{if(Build.VERSION.SDK_INT>=30){android.graphics.Insets z=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());root.setPadding(z.left+dp(10),z.top+dp(8),z.right+dp(10),z.bottom+dp(8));return WindowInsets.CONSUMED;}return i;});root.requestApplyInsets();
  LinearLayout bar=new LinearLayout(this);bar.setGravity(Gravity.CENTER_VERTICAL);bar.addView(button("‹ Back",this::finish),new LinearLayout.LayoutParams(dp(74),dp(44)));
  LinearLayout brand=new LinearLayout(this);brand.setOrientation(1);TextView logo=text("WATCHTOWER",20,Color.WHITE);logo.setTypeface(Typeface.create("sans-serif-condensed",Typeface.BOLD));logo.setLetterSpacing(.12f);brand.addView(logo);TextView sub=text("F I E L D   C O M P A S S",10,TEAL);brand.addView(sub);bar.addView(brand,new LinearLayout.LayoutParams(0,-2,1));root.addView(bar);
  ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));LinearLayout content=new LinearLayout(this);content.setOrientation(1);scroll.addView(content);
  heading=text("—°",45,Color.WHITE);heading.setTypeface(Typeface.create("sans-serif-condensed",Typeface.BOLD));heading.setBackground(plate(0xff0b303b,0xff07141b,0xff48b9c7));content.addView(heading);space(content,5);
  LinearLayout strip=strip(content,0xff285666);trueValue=metric(strip,"TRUE NORTH");magValue=metric(strip,"MAGNETIC");gpsValue=metric(strip,"GPS ACCURACY");
  dial=new Dial();int width=getResources().getDisplayMetrics().widthPixels;int height=getResources().getDisplayMetrics().heightPixels;int size=Math.min(width-dp(20),Math.max(dp(220),height-dp(240)));content.addView(dial,new LinearLayout.LayoutParams(-1,size));
  LinearLayout position=strip(content,0xff285666);elevationValue=metric(position,"ELEVATION");coordinateValue=metric(position,"WGS84 COORDINATES");
  coordinateValue.setOnClickListener(v->{if(freshFix()){android.content.ClipboardManager cb=getSystemService(android.content.ClipboardManager.class);if(cb!=null){cb.setPrimaryClip(android.content.ClipData.newPlainText("GPS coordinates",String.format(Locale.US,"%.6f, %.6f",fix.getLatitude(),fix.getLongitude())));Toast.makeText(this,"Coordinates copied",Toast.LENGTH_SHORT).show();}}});
  space(content,5);LinearLayout target=strip(content,0xffb78b3b);waypointValue=metric(target,"WAYPOINT / DIRECT BEARING");waypointValue.setTextColor(AMBER);
  space(content,5);LinearLayout sensor=strip(content,0xff285666);quality=metric(sensor,"SENSOR / CALIBRATION");details=metric(sensor,"REFERENCE");
  LinearLayout controls=new LinearLayout(this);northButton=button("Magnetic",()->{trueMode=!trueMode;if(trueMode&&!freshFix())enableGps();render();});Button wp=button("Waypoint",this::waypoint);gpsButton=button("Enable GPS",()->{if(wantGps){wantGps=false;stopGps();fix=null;}else enableGps();render();});
  for(Button b1:new Button[]{northButton,wp,gpsButton}){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(48),1);lp.setMargins(dp(2),dp(5),dp(2),0);controls.addView(b1,lp);}content.addView(controls);content.addView(button("Calibration & sensor help",this::calibration));
  content.addView(text("Hold flat, away from metal and magnets. Direct bearings are not safe routes. Carry a physical backup compass.",11,MUTED));
  render();
 }
 GradientDrawable plate(int top,int bottom,int stroke){GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{top,bottom});d.setCornerRadius(dp(9));d.setStroke(dp(1),stroke);return d;}
 void space(LinearLayout l,int n){l.addView(new View(this),new LinearLayout.LayoutParams(1,dp(n)));}
 LinearLayout strip(LinearLayout parent,int stroke){LinearLayout l=new LinearLayout(this);l.setGravity(Gravity.CENTER_VERTICAL);l.setBackground(plate(0xff142b35,0xff09151c,stroke));parent.addView(l,new LinearLayout.LayoutParams(-1,-2));return l;}
 TextView metric(LinearLayout row,String label){LinearLayout col=new LinearLayout(this);col.setOrientation(1);col.addView(text(label,10,MUTED));TextView val=text("—",14,Color.WHITE);val.setTypeface(Typeface.DEFAULT_BOLD);col.addView(val);row.addView(col,new LinearLayout.LayoutParams(0,-2,1));return val;}
 void calibration(){new AlertDialog.Builder(this).setTitle("Compass calibration").setMessage("Move away from vehicles, steel, magnets, and magnetic phone cases. Slowly rotate the phone in a figure-eight motion in several orientations, then hold it flat. Watch the Android sensor accuracy status. This action cannot force a calibration or guarantee angular accuracy.").setPositiveButton("Close",null).show();}
 void waypoint(){new AlertDialog.Builder(this).setTitle("Field waypoint").setItems(new String[]{"Enter destination coordinates","Mark current GPS position","Clear compass waypoint"},(d,i)->{if(i==2){targetLat=targetLon=Double.NaN;render();}else if(i==1){if(freshFix()){targetLat=fix.getLatitude();targetLon=fix.getLongitude();targetName="Marked position";render();}else{enableGps();Toast.makeText(this,"Wait for a GPS fix, then mark your position.",Toast.LENGTH_LONG).show();}}else enterWaypoint();}).setNegativeButton("Cancel",null).show();}
 void enterWaypoint(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setPadding(dp(12),0,dp(12),0);EditText name=new EditText(this),lat=new EditText(this),lon=new EditText(this);name.setHint("Name (optional)");name.setSingleLine(true);lat.setHint("Latitude");lon.setHint("Longitude");for(EditText t:new EditText[]{lat,lon})t.setInputType(android.text.InputType.TYPE_CLASS_NUMBER|android.text.InputType.TYPE_NUMBER_FLAG_SIGNED|android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);l.addView(name);l.addView(lat);l.addView(lon);if(hasTarget()){name.setText(targetName);lat.setText(String.valueOf(targetLat));lon.setText(String.valueOf(targetLon));}AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Destination").setView(l).setNegativeButton("Cancel",null).setPositiveButton("Set",null).create();dialog.setOnShowListener(v->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(b->{try{double a=Double.parseDouble(lat.getText().toString()),o=Double.parseDouble(lon.getText().toString());if(!Double.isFinite(a)||!Double.isFinite(o)||Math.abs(a)>90||Math.abs(o)>180)throw new IllegalArgumentException();targetLat=a;targetLon=o;targetName=name.getText().toString().trim();if(targetName.isEmpty())targetName="Waypoint";if(targetName.length()>48)targetName=targetName.substring(0,48);dialog.dismiss();if(!freshFix())enableGps();render();}catch(Exception ex){lat.setError("Enter valid coordinates");}}));dialog.show();}
 boolean freshFix(){return fix!=null&&SystemClock.elapsedRealtimeNanos()-fix.getElapsedRealtimeNanos()<30000000000L&&fix.hasAccuracy()&&fix.getAccuracy()<=100;}
 boolean hasTarget(){return Double.isFinite(targetLat)&&Double.isFinite(targetLon)&&Math.abs(targetLat)<=90&&Math.abs(targetLon)<=180;}
 void enableGps(){wantGps=true;if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION},42);return;}startGps();}
 void startGps(){if(!wantGps||registeredGps||gps==null||checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED)return;try{if(!gps.isProviderEnabled(LocationManager.GPS_PROVIDER))return;gps.requestLocationUpdates(LocationManager.GPS_PROVIDER,1000,0,listener,Looper.getMainLooper());registeredGps=true;}catch(Exception ignored){}}
 void stopGps(){if(gps!=null&&registeredGps)try{gps.removeUpdates(listener);}catch(Exception ignored){}registeredGps=false;}
 final LocationListener listener=new LocationListener(){@Override public void onLocationChanged(Location l){fix=new Location(l);render();}@Override public void onProviderDisabled(String p){fix=null;render();}@Override public void onProviderEnabled(String p){}@Override public void onStatusChanged(String p,int s,Bundle b){}};
 @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(r==42){if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED)startGps();else wantGps=false;render();}}
 @Override protected void onResume(){super.onResume();getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);valid=false;accuracy=SensorManager.SENSOR_STATUS_UNRELIABLE;gravity=null;field=null;useRotation=false;if(sensors!=null){if(rotation!=null)useRotation=sensors.registerListener(this,rotation,SensorManager.SENSOR_DELAY_UI);if(!useRotation&&accel!=null&&magnet!=null){sensors.registerListener(this,accel,SensorManager.SENSOR_DELAY_UI);sensors.registerListener(this,magnet,SensorManager.SENSOR_DELAY_UI);}}startGps();timer.removeCallbacks(tick);timer.post(tick);}
 @Override protected void onPause(){timer.removeCallbacks(tick);if(sensors!=null)sensors.unregisterListener(this);stopGps();fix=null;valid=false;getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);super.onPause();}
 @Override public void onAccuracyChanged(Sensor sensor,int a){if(sensor.getType()==Sensor.TYPE_ROTATION_VECTOR||sensor.getType()==Sensor.TYPE_MAGNETIC_FIELD)accuracy=a;}
 @Override public void onSensorChanged(SensorEvent e){int type=e.sensor.getType();if(type==Sensor.TYPE_ROTATION_VECTOR){accuracy=e.accuracy;SensorManager.getRotationMatrixFromVector(matrix,e.values);}else{if(type==Sensor.TYPE_ACCELEROMETER)gravity=e.values.clone();else if(type==Sensor.TYPE_MAGNETIC_FIELD){field=e.values.clone();accuracy=e.accuracy;}if(gravity==null||field==null||!SensorManager.getRotationMatrix(matrix,null,gravity,field))return;}
  int x=SensorManager.AXIS_X,y=SensorManager.AXIS_Y;switch(getWindowManager().getDefaultDisplay().getRotation()){case Surface.ROTATION_90:x=SensorManager.AXIS_Y;y=SensorManager.AXIS_MINUS_X;break;case Surface.ROTATION_180:x=SensorManager.AXIS_MINUS_X;y=SensorManager.AXIS_MINUS_Y;break;case Surface.ROTATION_270:x=SensorManager.AXIS_MINUS_Y;y=SensorManager.AXIS_X;break;}
  if(!SensorManager.remapCoordinateSystem(matrix,x,y,oriented))return;SensorManager.getOrientation(oriented,angles);float next=normalize((float)Math.toDegrees(angles[0]));pitch=(float)Math.toDegrees(angles[1]);roll=(float)Math.toDegrees(angles[2]);if(!Float.isFinite(next))return;
  magnetic=valid?normalize(magnetic+.25f*((next-magnetic+540)%360-180)):next;valid=true;lastHeading=SystemClock.elapsedRealtime();if(lastHeading-lastRender>=40){lastRender=lastHeading;render();}
 }
 float declination(){if(!freshFix())return Float.NaN;return new GeomagneticField((float)fix.getLatitude(),(float)fix.getLongitude(),(float)(fix.hasAltitude()?fix.getAltitude():0),System.currentTimeMillis()).getDeclination();}
 boolean live(){return valid&&SystemClock.elapsedRealtime()-lastHeading<3000;}
 void render(){if(dial==null)return;boolean fresh=live(),flat=Math.abs(pitch)<45&&Math.abs(roll)<45;float dec=declination();boolean corrected=trueMode&&Float.isFinite(dec);float shown=normalize(magnetic+(corrected?dec:0));boolean reliable=fresh&&flat&&accuracy>=SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM;
  heading.setText(fresh?String.format(Locale.US,"%03d°  %s",Math.round(shown)%360,direction(shown)):"—°");
  trueValue.setText(fresh&&Float.isFinite(dec)?String.format(Locale.US,"%03d°",Math.round(normalize(magnetic+dec))%360):"—");
  magValue.setText(fresh?String.format(Locale.US,"%03d°",Math.round(magnetic)%360):"—");
  gpsValue.setText(freshFix()?String.format(Locale.US,"±%.0f m",fix.getAccuracy()):"—");
  quality.setText(!fresh?(rotation==null&&(magnet==null||accel==null)?"Unavailable":"Awaiting sensor"):!flat?"Hold flat":accuracy>=SensorManager.SENSOR_STATUS_ACCURACY_HIGH?"High accuracy":accuracy>=SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM?"Medium accuracy":"Low / calibrate");quality.setTextColor(reliable?TEAL:AMBER);
  northButton.setText(trueMode?"True north":"Magnetic");gpsButton.setText(wantGps?"Stop GPS":"Enable GPS");
  details.setText(corrected?String.format(Locale.US,"TRUE • %+.1f° decl.",dec):trueMode?"MAG • GPS pending":"MAGNETIC");
  if(freshFix()){elevationValue.setText(fix.hasAltitude()?String.format(Locale.US,"%.0f m\n%.0f ft",fix.getAltitude(),fix.getAltitude()*3.28084):"—");coordinateValue.setText(String.format(Locale.US,"%.5f° %s\n%.5f° %s",Math.abs(fix.getLatitude()),fix.getLatitude()>=0?"N":"S",Math.abs(fix.getLongitude()),fix.getLongitude()>=0?"E":"W"));}else{elevationValue.setText("—");coordinateValue.setText(wantGps?"Awaiting GPS":"GPS off");}
  float arrow=Float.NaN;String target="No waypoint selected";if(hasTarget()){target=targetName;if(freshFix()){float[] results=new float[2];Location.distanceBetween(fix.getLatitude(),fix.getLongitude(),targetLat,targetLon,results);float bearing=normalize(results[1]);String dist=results[0]<1000?String.format(Locale.US,"%.0f m",results[0]):String.format(Locale.US,"%.2f km / %.2f mi",results[0]/1000,results[0]/1609.344);target+=" • "+dist+" • "+String.format(Locale.US,"%03d° true",Math.round(bearing)%360);if(reliable&&Float.isFinite(dec)&&results[0]>fix.getAccuracy())arrow=normalize(bearing-(magnetic+dec));else if(results[0]<=fix.getAccuracy())target+=" • within GPS uncertainty";else target+=" • arrow unavailable";}else target+=" • enable GPS";}
  waypointValue.setText(target);dial.heading=shown;dial.active=fresh;dial.reliable=reliable;dial.arrow=arrow;dial.invalidate();
 }
 final class Dial extends View{
  final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);float heading=0,arrow=Float.NaN;boolean active=false,reliable=false;
  Bitmap face,bezel;int cachedSize=0;
  Dial(){super(CompassActivity.this);setContentDescription("Compass rose. Numerical heading and waypoint bearing are shown separately.");}
  void ink(int color,float width,Paint.Style style){p.setShader(null);p.setColor(color);p.setStrokeWidth(width);p.setStyle(style);}
  void circle(Canvas c,float r,int color,float width){ink(color,width,Paint.Style.STROKE);c.drawCircle(200,200,r,p);}
  void radial(Canvas c,float r,int[] colors,float[] stops){ink(Color.WHITE,1,Paint.Style.FILL);p.setShader(new RadialGradient(200,200,r,colors,stops,Shader.TileMode.CLAMP));c.drawCircle(200,200,r,p);p.setShader(null);}
  void textAt(Canvas c,String s,float x,float y,float size,int color,boolean bold){ink(color,1,Paint.Style.FILL);p.setTypeface(Typeface.create("sans-serif-condensed",bold?Typeface.BOLD:Typeface.NORMAL));p.setTextSize(size);p.setTextAlign(Paint.Align.CENTER);c.drawText(s,x,y,p);}
  void build(int size){
   if(face!=null)face.recycle();if(bezel!=null)bezel.recycle();face=Bitmap.createBitmap(size,size,Bitmap.Config.ARGB_8888);bezel=Bitmap.createBitmap(size,size,Bitmap.Config.ARGB_8888);cachedSize=size;
   Canvas b=new Canvas(bezel);b.scale(size/400f,size/400f);
   ink(0xff01070b,1,Paint.Style.FILL);b.drawCircle(200,204,193,p);
   ink(Color.WHITE,1,Paint.Style.FILL);p.setShader(new SweepGradient(200,200,new int[]{0xff263039,0xffc4cbd0,0xff424c54,0xffa2a9ad,0xff222c33,0xffb0bdc3,0xff263039},null));b.drawCircle(200,200,190,p);p.setShader(null);
   for(int i=0;i<360;i+=3){b.save();b.rotate(i,200,200);ink(i%15==0?0xffc6d0d4:0xff39474e,i%15==0?1.4f:.7f,Paint.Style.STROKE);b.drawLine(200,11,200,19,p);b.restore();}
   circle(b,181,0xff0a1117,4);circle(b,177,0xffb8c3c6,1.4f);circle(b,173,0xff3e6c77,2);
   for(int i=0;i<4;i++){double a=Math.toRadians(45+i*90);float x=200+(float)Math.sin(a)*184,y=200-(float)Math.cos(a)*184;ink(0xff10171b,1,Paint.Style.FILL);b.drawCircle(x,y,4,p);ink(0xff9eabb1,1,Paint.Style.STROKE);b.drawCircle(x,y,4,p);b.drawLine(x-2,y,x+2,y,p);}
   Canvas f=new Canvas(face);f.scale(size/400f,size/400f);
   radial(f,172,new int[]{0xff173744,0xff0a1b23,0xff050e15},new float[]{0,.55f,1});
   // Fine engraved, decorative contours; not geographic data.
   f.save();Path clip=new Path();clip.addCircle(200,200,110,Path.Direction.CW);f.clipPath(clip);
   for(int k=0;k<14;k++){Path contour=new Path();for(int j=0;j<=100;j++){double a=j*Math.PI*2/100;double rr=18+k*8+5*Math.sin(a*3+k*.5)+3*Math.cos(a*5-k*.4);float x=200+(float)(Math.cos(a)*rr),y=200+(float)(Math.sin(a)*rr);if(j==0)contour.moveTo(x,y);else contour.lineTo(x,y);}contour.close();ink(0x403d8994,.55f,Paint.Style.STROKE);f.drawPath(contour,p);}f.restore();
   circle(f,164,0xff637c81,1);circle(f,148,0xff285763,1);circle(f,112,0xff48a7aa,1);circle(f,82,0xff234b55,.8f);circle(f,55,0xff234b55,.8f);
   for(int i=0;i<360;i++){if(i%1!=0)continue;f.save();f.rotate(i,200,200);boolean major=i%30==0,card=i%90==0;ink(card?AMBER:major?0xfff2f4f1:i%5==0?0xffa1b7be:0xff687d83,card?2.7f:major?1.7f:i%5==0?1:.5f,Paint.Style.STROKE);f.drawLine(200,39,200,major?54:i%5==0?49:44,p);f.restore();}
   for(int i=0;i<360;i+=30){double a=Math.toRadians(i);textAt(f,i+"°",200+(float)Math.sin(a)*138,204-(float)Math.cos(a)*138,11,i%90==0?AMBER:0xffd2e0e4,true);}
   String[] dirs={"N","NE","E","SE","S","SW","W","NW"};for(int i=0;i<8;i++){double a=Math.toRadians(i*45);textAt(f,dirs[i],200+(float)Math.sin(a)*116,206-(float)Math.cos(a)*116,i%2==0?21:12,i==0?AMBER:0xffe3edef,true);}
   for(int i=0;i<8;i++){f.save();f.rotate(i*45,200,200);float tip=i%2==0?102:74,w=i%2==0?16:10;Path a=new Path();a.moveTo(200,200-tip);a.lineTo(200-w,200);a.lineTo(200,200);a.close();ink(i==0?0xffd2ac62:0xff8fa8b2,1,Paint.Style.FILL);p.setShader(new LinearGradient(200-w,200,200,200,new int[]{0xff273b43,i==0?0xffe7bc73:0xffd3e0e4},null,Shader.TileMode.CLAMP));f.drawPath(a,p);p.setShader(null);Path z=new Path();z.moveTo(200,200-tip);z.lineTo(200+w,200);z.lineTo(200,200);z.close();ink(i==0?0xff69502c:0xff334c58,1,Paint.Style.FILL);f.drawPath(z,p);f.restore();}
  }
  @Override protected void onDraw(Canvas c){super.onDraw(c);int size=Math.max(1,Math.min(getWidth(),getHeight())-dp(4));if(size<dp(100))return;int resolution=Math.min(size,1440);if(cachedSize!=resolution)build(resolution);
   float x=(getWidth()-size)/2f,y=(getHeight()-size)/2f;c.save();c.translate(x,y);c.scale(size/400f,size/400f);RectF frame=new RectF(0,0,400,400);
   ink(Color.WHITE,1,Paint.Style.FILL);c.drawBitmap(bezel,null,frame,p);c.save();c.rotate(active?-heading:0,200,200);c.drawBitmap(face,null,frame,p);c.restore();
   // Fixed index: the number under this mark is the phone's heading.
   Path index=new Path();index.moveTo(200,33);index.lineTo(189,17);index.lineTo(211,17);index.close();ink(reliable?AMBER:0xff68757d,1,Paint.Style.FILL);c.drawPath(index,p);ink(0xfff3e6c4,1,Paint.Style.STROKE);c.drawPath(index,p);
   if(Float.isFinite(arrow)){c.save();c.rotate(arrow,200,200);ink(TEAL,2,Paint.Style.STROKE);p.setPathEffect(new DashPathEffect(new float[]{5,4},0));c.drawLine(200,200,200,79,p);p.setPathEffect(null);Path a=new Path();a.moveTo(200,72);a.lineTo(190,90);a.lineTo(200,85);a.lineTo(210,90);a.close();ink(TEAL,1,Paint.Style.FILL);c.drawPath(a,p);circle(c,12,0xfff2cc7d,1.5f);c.restore();}
   radial(c,17,new int[]{0xffc6d0d2,0xff536a74,0xff12232a},new float[]{0,.5f,1});circle(c,18,TEAL,1.8f);circle(c,21,0xff285c68,1);
   if(!active){ink(0xd0071118,1,Paint.Style.FILL);c.drawRoundRect(new RectF(72,175,328,225),6,6,p);textAt(c,"AWAITING SENSOR",200,205,15,AMBER,true);}
   c.restore();
  }
 }
}
