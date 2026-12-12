package org.watchtower.alert;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.hardware.*;
import android.location.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.Locale;

public final class CompassActivity extends Activity implements SensorEventListener {
 static final int TEAL=0xff64e7ed, AMBER=0xffffbf69, MUTED=0xffa4bdc9;
 SensorManager sensors; Sensor rotation,magnet,accel; LocationManager gps;
 final float[] matrix=new float[9],oriented=new float[9],angles=new float[3];
 float[] gravity,field; boolean useRotation=false,valid=false,wantGps=false,registeredGps=false,trueMode=false;
 int accuracy=SensorManager.SENSOR_STATUS_UNRELIABLE; float magnetic=0,pitch=0,roll=0; long lastHeading=0;
 double targetLat=Double.NaN,targetLon=Double.NaN; Location fix;
 TextView heading,quality,details; Button northButton,gpsButton; Dial dial;
 final Handler timer=new Handler(Looper.getMainLooper());
 final Runnable tick=new Runnable(){public void run(){render();timer.postDelayed(this,1000);}};
 int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
 static float normalize(float a){return (a%360+360)%360;}
 static String direction(float h){String[] names={"N","NNE","NE","ENE","E","ESE","SE","SSE","S","SSW","SW","WSW","W","WNW","NW","NNW"};return names[Math.round(normalize(h)/22.5f)%16];}
 TextView text(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setGravity(Gravity.CENTER);t.setPadding(dp(6),dp(6),dp(6),dp(6));return t;}
 Button button(String s,Runnable action){Button b=new Button(this);b.setAllCaps(false);b.setTextColor(TEAL);b.setText(s);b.setOnClickListener(v->action.run());return b;}
 @Override public void onCreate(Bundle b){
  super.onCreate(b);targetLat=getIntent().getDoubleExtra("targetLat",Double.NaN);targetLon=getIntent().getDoubleExtra("targetLon",Double.NaN);
  sensors=getSystemService(SensorManager.class);gps=getSystemService(LocationManager.class);
  if(sensors!=null){rotation=sensors.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);magnet=sensors.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD);accel=sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);}
  LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setBackgroundColor(0xff071018);root.setPadding(dp(10),dp(8),dp(10),dp(8));setContentView(root);
  root.setOnApplyWindowInsetsListener((v,i)->{if(Build.VERSION.SDK_INT>=30){android.graphics.Insets z=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());root.setPadding(z.left+dp(10),z.top+dp(8),z.right+dp(10),z.bottom+dp(8));return WindowInsets.CONSUMED;}return i;});root.requestApplyInsets();
  LinearLayout bar=new LinearLayout(this);bar.addView(button("‹ Back",this::finish),new LinearLayout.LayoutParams(dp(88),dp(48)));bar.addView(text("FIELD COMPASS",19,TEAL),new LinearLayout.LayoutParams(0,dp(48),1));root.addView(bar);
  heading=text("—°",34,Color.WHITE);root.addView(heading);quality=text("Awaiting compass sensor",13,AMBER);root.addView(quality);dial=new Dial();root.addView(dial,new LinearLayout.LayoutParams(-1,0,1));
  details=text("Magnetic north • GPS optional",13,MUTED);root.addView(details);LinearLayout controls=new LinearLayout(this);
  northButton=button("Magnetic north",()->{trueMode=!trueMode;if(trueMode&&!freshFix())enableGps();render();});gpsButton=button("Enable GPS",()->{if(wantGps){wantGps=false;stopGps();fix=null;}else enableGps();render();});controls.addView(northButton,new LinearLayout.LayoutParams(0,dp(48),1));controls.addView(gpsButton,new LinearLayout.LayoutParams(0,dp(48),1));root.addView(controls);
  root.addView(text("Hold the phone flat, away from metal, magnets and vehicles. If accuracy is low, move it in a figure eight. Use a separate compass as a backup.",12,MUTED));
  render();
 }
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
  magnetic=valid?normalize(magnetic+.25f*((next-magnetic+540)%360-180)):next;valid=true;lastHeading=SystemClock.elapsedRealtime();render();
 }
 float declination(){if(!freshFix())return Float.NaN;return new GeomagneticField((float)fix.getLatitude(),(float)fix.getLongitude(),(float)(fix.hasAltitude()?fix.getAltitude():0),System.currentTimeMillis()).getDeclination();}
 boolean live(){return valid&&SystemClock.elapsedRealtime()-lastHeading<3000;}
 void render(){if(dial==null)return;boolean fresh=live(),flat=Math.abs(pitch)<45&&Math.abs(roll)<45;float dec=declination();boolean corrected=trueMode&&Float.isFinite(dec);float shown=normalize(magnetic+(corrected?dec:0));boolean reliable=fresh&&flat&&accuracy>=SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM;
  heading.setText(fresh?String.format(Locale.US,"%03d°  %s",Math.round(shown)%360,direction(shown)):"—°");
  quality.setText(!fresh?(rotation==null&&(magnet==null||accel==null)?"Compass sensors unavailable":"Waiting for sensor data"):!flat?"Hold the phone flat • heading unreliable":accuracy>=SensorManager.SENSOR_STATUS_ACCURACY_HIGH?"Sensor accuracy: high":accuracy>=SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM?"Sensor accuracy: medium":"Low / unknown accuracy • calibrate");
  quality.setTextColor(reliable?TEAL:AMBER);
  northButton.setText(trueMode?"True north":"Magnetic north");gpsButton.setText(wantGps?"Stop GPS":"Enable GPS");
  String info=corrected?String.format(Locale.US,"TRUE NORTH • declination %+.1f°",dec):trueMode?"MAGNETIC NORTH • waiting for GPS correction":"MAGNETIC NORTH";
  if(freshFix())info+=String.format(Locale.US,"\nGPS ±%.0f m • %.5f, %.5f",fix.getAccuracy(),fix.getLatitude(),fix.getLongitude());else if(wantGps)info+="\nWaiting for a usable GPS fix";
  float arrow=Float.NaN;if(hasTarget()){if(freshFix()){float[] results=new float[2];Location.distanceBetween(fix.getLatitude(),fix.getLongitude(),targetLat,targetLon,results);float bearing=normalize(results[1]);info+=String.format(Locale.US,"\nWaypoint %.0f m • %03d° true",results[0],Math.round(bearing)%360);if(reliable&&Float.isFinite(dec)&&results[0]>fix.getAccuracy())arrow=normalize(bearing-(magnetic+dec));}else info+="\nWaypoint loaded • enable GPS for direction";}
  details.setText(info);dial.heading=shown;dial.active=fresh;dial.arrow=arrow;dial.invalidate();
 }
 final class Dial extends View{
  final Paint p=new Paint(3);float heading=0,arrow=Float.NaN;boolean active=false;
  Dial(){super(CompassActivity.this);setContentDescription("Compass rose. Read the numerical heading above.");}
  void ink(int color,float width,Paint.Style style){p.setColor(color);p.setStrokeWidth(dp(width));p.setStyle(style);}
  @Override protected void onDraw(Canvas c){super.onDraw(c);float cx=getWidth()/2f,cy=getHeight()/2f,r=Math.max(1,Math.min(cx,cy)-dp(13));if(r<dp(25))return;
   ink(0xff102632,1,Paint.Style.FILL);c.drawCircle(cx,cy,r,p);ink(0xff366273,2,Paint.Style.STROKE);c.drawCircle(cx,cy,r,p);c.save();c.rotate(active?-heading:0,cx,cy);
   for(int i=0;i<360;i+=5){c.save();c.rotate(i,cx,cy);ink(i%90==0?TEAL:i%30==0?0xffd5e8ef:0xff577684,i%30==0?2:1,Paint.Style.STROKE);c.drawLine(cx,cy-r+dp(5),cx,cy-r+dp(i%30==0?18:11),p);c.restore();}
   p.setStyle(Paint.Style.FILL);p.setTypeface(Typeface.DEFAULT_BOLD);p.setTextSize(dp(22));p.setTextAlign(Paint.Align.CENTER);
   String[] card={"N","E","S","W"};for(int i=0;i<4;i++){double a=Math.toRadians(i*90);float tx=cx+(float)Math.sin(a)*(r-dp(37)),ty=cy-(float)Math.cos(a)*(r-dp(37));p.setColor(i==0?0xffff705f:Color.WHITE);c.drawText(card[i],tx,ty+dp(8),p);}c.restore();
   ink(TEAL,2,Paint.Style.FILL);Path pointer=new Path();pointer.moveTo(cx,cy-r+dp(1));pointer.lineTo(cx-dp(8),cy-r-dp(9));pointer.lineTo(cx+dp(8),cy-r-dp(9));pointer.close();c.drawPath(pointer,p);
   if(Float.isFinite(arrow)){c.save();c.rotate(arrow,cx,cy);ink(AMBER,3,Paint.Style.STROKE);c.drawLine(cx,cy,cx,cy-r*.65f,p);c.drawLine(cx,cy-r*.65f,cx-dp(9),cy-r*.65f+dp(15),p);c.drawLine(cx,cy-r*.65f,cx+dp(9),cy-r*.65f+dp(15),p);c.restore();}
   ink(TEAL,2,Paint.Style.STROKE);c.drawCircle(cx,cy,dp(6),p);
  }
 }
}
