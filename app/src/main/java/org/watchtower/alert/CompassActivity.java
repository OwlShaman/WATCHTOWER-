package org.watchtower.alert;

import android.Manifest;
import android.content.Intent;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;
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
 double targetLat=Double.NaN,targetLon=Double.NaN; Location fix,trendAnchor;
 String trend="Waiting for movement";long trendTime=0;float trendDistance=0;
 boolean day=false;int fg,muted,accent,gold,bg,cardTop,cardBottom,line,good,warn,lastCourseColor=0;
 TextView course,turn,trendValue,targetBearing,modeButton;Alignment alignment;static final int PICK_MAP=82;
 TextView heading,quality,details,trueValue,magValue,gpsValue,elevationValue,coordinateValue,waypointValue; Button northButton,gpsButton; Dial dial; String targetName="Map waypoint"; long lastRender=0;
 final Handler timer=new Handler(Looper.getMainLooper());
 final Runnable tick=new Runnable(){public void run(){render();timer.postDelayed(this,1000);}};
 int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
 static float normalize(float a){return CourseMath.normalize(a);}
 static String direction(float h){String[] names={"N","NNE","NE","ENE","E","ESE","SE","SSE","S","SSW","SW","WSW","W","WNW","NW","NNW"};return names[Math.round(normalize(h)/22.5f)%16];}
 TextView text(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setGravity(Gravity.CENTER);t.setPadding(dp(6),dp(6),dp(6),dp(6));return t;}
 Button button(String s,Runnable action){Button b=new Button(this);b.setAllCaps(false);b.setTextColor(accent);b.setText(s);b.setTextSize(13);b.setPadding(dp(5),dp(3),dp(5),dp(3));b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x3064e7ed),plate(cardTop,cardBottom,line),null));b.setOnClickListener(v->{TouchFeedback.play(this,v,TouchFeedback.TAP);action.run();});return b;}
 @Override public void onCreate(Bundle b){
  super.onCreate(b);targetLat=getIntent().getDoubleExtra("targetLat",Double.NaN);targetLon=getIntent().getDoubleExtra("targetLon",Double.NaN);
  String incoming=getIntent().getStringExtra("targetName");if(incoming!=null&&!incoming.isEmpty())targetName=incoming;
  day=Engine.prefs(this).getBoolean("compass_day",false);
  if(b!=null){targetLat=b.getDouble("lat",targetLat);targetLon=b.getDouble("lon",targetLon);targetName=b.getString("name",targetName);wantGps=b.getBoolean("gps");trueMode=b.getBoolean("true");}
  else wantGps=hasTarget()&&checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED;
  sensors=getSystemService(SensorManager.class);gps=getSystemService(LocationManager.class);
  if(sensors!=null){rotation=sensors.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);magnet=sensors.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD);accel=sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);}
  buildScreen();
 }
 @Override protected void onSaveInstanceState(Bundle b){b.putDouble("lat",targetLat);b.putDouble("lon",targetLon);b.putString("name",targetName);b.putBoolean("gps",wantGps);b.putBoolean("true",trueMode);super.onSaveInstanceState(b);}
 void palette(){bg=day?0xffeeeae0:0xff041016;fg=day?0xff102f32:0xfff3fbfc;muted=day?0xff4b6667:0xffa6c6cf;accent=day?0xff0c656b:0xff67f3f1;gold=day?0xff875300:0xffffc364;cardTop=day?0xfffbf9f1:0xff12323c;cardBottom=day?0xffe1e6dc:0xff06171f;line=day?0xff85aaa4:0xff478f98;good=day?0xff12733c:0xff76ee8a;warn=day?0xffa06400:0xffffc364;}
 void buildScreen(){
  lastCourseColor=0;palette();getWindow().setStatusBarColor(bg);getWindow().setNavigationBarColor(bg);getWindow().getDecorView().setSystemUiVisibility(day?View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR:0);
  LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setBackground(new Terrain(false));root.setPadding(dp(8),dp(7),dp(8),dp(7));setContentView(root);
  root.setOnApplyWindowInsetsListener((v,i)->{if(Build.VERSION.SDK_INT>=30){android.graphics.Insets q=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());root.setPadding(q.left+dp(8),q.top+dp(7),q.right+dp(8),q.bottom+dp(7));return WindowInsets.CONSUMED;}return i;});root.requestApplyInsets();
  ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);root.addView(scroll,new LinearLayout.LayoutParams(-1,-1));LinearLayout content=new LinearLayout(this);content.setOrientation(1);scroll.addView(content);
  LinearLayout bar=new LinearLayout(this);bar.setGravity(Gravity.CENTER_VERTICAL);bar.setBackground(new Terrain(true));bar.setPadding(dp(5),dp(6),dp(5),dp(8));bar.addView(button("‹ Back",this::finish),new LinearLayout.LayoutParams(dp(65),dp(45)));
  LinearLayout brand=new LinearLayout(this);brand.setOrientation(1);TextView logo=text("WATCHTOWER",19,Color.WHITE);logo.setTypeface(Typeface.create("sans-serif-condensed",Typeface.BOLD));logo.setLetterSpacing(.11f);brand.addView(logo);brand.addView(text("F I E L D   C O M P A S S",10,0xff83e4e8));bar.addView(brand,new LinearLayout.LayoutParams(0,-2,1));Button theme=button(day?"☾ Night":"☀ Day",()->{day=!day;Engine.prefs(this).edit().putBoolean("compass_day",day).apply();buildScreen();});theme.setContentDescription(day?"Switch to night mode":"Switch to day mode");bar.addView(theme,new LinearLayout.LayoutParams(dp(68),dp(45)));content.addView(bar);space(content,5);
  LinearLayout strip=strip(content,line);heading=metric(strip,"HEADING");targetBearing=metric(strip,"DEST BEARING");targetBearing.setTextColor(gold);gpsValue=metric(strip,"GPS ACCURACY");space(content,5);
  LinearLayout instrument=new LinearLayout(this);instrument.setGravity(Gravity.CENTER_VERTICAL);dial=new Dial();int width=getResources().getDisplayMetrics().widthPixels-dp(16);int size=Math.max(dp(155),(int)(width*.62f));instrument.addView(dial,new LinearLayout.LayoutParams(0,size,1.65f));
  LinearLayout rail=new LinearLayout(this);rail.setOrientation(1);rail.setPadding(dp(3),0,0,0);course=text("NO TARGET",14,accent);course.setTypeface(Typeface.DEFAULT_BOLD);course.setBackground(plate(cardTop,cardBottom,line));rail.addView(course);space(rail,4);turn=text("Select a destination",16,gold);turn.setTypeface(Typeface.DEFAULT_BOLD);turn.setBackground(plate(cardTop,cardBottom,line));rail.addView(turn);space(rail,4);
  LinearLayout alignBox=new LinearLayout(this);alignBox.setOrientation(1);alignBox.setBackground(plate(cardTop,cardBottom,line));alignBox.addView(text("ALIGNMENT",10,muted));alignment=new Alignment();alignBox.addView(alignment,new LinearLayout.LayoutParams(-1,dp(33)));rail.addView(alignBox);rail.addView(text("◆ Gold: north\n➤ Cyan: destination",10,muted));instrument.addView(rail,new LinearLayout.LayoutParams(0,-2,1));content.addView(instrument);space(content,5);
  LinearLayout target=strip(content,gold);waypointValue=metric(target,"SELECTED DESTINATION  ›");waypointValue.setTextColor(gold);waypointValue.setTextSize(16);target.setOnClickListener(v->openMaps());target.setContentDescription("Select destination from downloaded maps");target.setFocusable(true);waypointValue.setOnClickListener(v->openMaps());
  LinearLayout progress=strip(content,line);trendValue=metric(progress,"DISTANCE TREND");space(content,5);
  content.addView(button("▤  Open downloaded maps  ›",this::openMaps),new LinearLayout.LayoutParams(-1,dp(48)));space(content,5);
  LinearLayout position=strip(content,line);elevationValue=metric(position,"ELEVATION");coordinateValue=metric(position,"WGS84 COORDINATES");
  coordinateValue.setOnClickListener(v->{if(freshFix()){android.content.ClipboardManager cb=getSystemService(android.content.ClipboardManager.class);if(cb!=null){cb.setPrimaryClip(android.content.ClipData.newPlainText("GPS coordinates",String.format(Locale.US,"%.6f, %.6f",fix.getLatitude(),fix.getLongitude())));Toast.makeText(this,"Coordinates copied",Toast.LENGTH_SHORT).show();}}});
  space(content,5);LinearLayout sensor=strip(content,line);quality=metric(sensor,"SENSOR / CALIBRATION");details=metric(sensor,"REFERENCE");space(content,5);
  LinearLayout readings=strip(content,line);trueValue=metric(readings,"TRUE NORTH");magValue=metric(readings,"MAGNETIC");space(content,4);
  LinearLayout controls=new LinearLayout(this);northButton=button("Magnetic",()->{trueMode=!trueMode;if(trueMode&&!freshFix())enableGps();render();});Button wp=button("Destination options",this::waypoint);gpsButton=button("Enable GPS",()->{if(wantGps){wantGps=false;stopGps();fix=null;resetTrend();}else enableGps();render();});
  for(Button key:new Button[]{northButton,wp,gpsButton}){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(48),1);lp.setMargins(dp(2),dp(3),dp(2),0);controls.addView(key,lp);}content.addView(controls);space(content,4);content.addView(button("Calibration & sensor help",this::calibration),new LinearLayout.LayoutParams(-1,dp(45)));
  content.addView(text("Hold flat, away from magnets. Heading alignment is not route safety. Direct bearings are not safe routes; carry a physical backup compass.",11,muted));render();
 }
 void openMaps(){TouchFeedback.play(this,waypointValue,TouchFeedback.TAP);Intent i=new Intent(this,CompassMapActivity.class);startActivityForResult(i,PICK_MAP);}
 @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(request==PICK_MAP&&result==Activity.RESULT_OK&&data!=null){double a=data.getDoubleExtra("lat",Double.NaN),b=data.getDoubleExtra("lon",Double.NaN);if(Double.isFinite(a)&&Double.isFinite(b)&&Math.abs(a)<=90&&Math.abs(b)<=180){targetLat=a;targetLon=b;String n=data.getStringExtra("name");targetName=n==null||n.trim().isEmpty()?"Map destination":n;resetTrend();if(!wantGps)enableGps();render();}}}
 void resetTrend(){trendAnchor=null;trendTime=0;trend="Waiting for movement";}
 void updateTrend(Location l){if(!hasTarget()||!l.hasAccuracy()||l.getAccuracy()>25){resetTrend();return;}float[] d=new float[1];Location.distanceBetween(l.getLatitude(),l.getLongitude(),targetLat,targetLon,d);if(trendAnchor==null){trendAnchor=new Location(l);trendDistance=d[0];return;}long elapsed=l.getElapsedRealtimeNanos()-trendAnchor.getElapsedRealtimeNanos();if(elapsed<=0)return;if(elapsed>60000000000L){resetTrend();trendAnchor=new Location(l);trendDistance=d[0];return;}float diff=trendDistance-d[0],threshold=Math.max(8,trendAnchor.getAccuracy()+l.getAccuracy());if(elapsed>=3000000000L&&Math.abs(diff)>threshold){trend=diff>0?"Getting closer":"Getting farther";trendTime=SystemClock.elapsedRealtime();trendAnchor=new Location(l);trendDistance=d[0];}}
 final class Terrain extends Drawable{final Paint paint=new Paint(3);final boolean header;Terrain(boolean h){header=h;}@Override public void draw(Canvas c){Rect b=getBounds();float w=b.width(),h=b.height();if(w<=0||h<=0)return;c.save();c.translate(b.left,b.top);paint.setStyle(Paint.Style.FILL);paint.setShader(new LinearGradient(0,0,0,h,header?new int[]{day?0xff577c89:0xff112e48,0xff071d29}:new int[]{bg,day?0xffdfe6db:0xff071b23},null,Shader.TileMode.CLAMP));c.drawRect(0,0,w,h,paint);paint.setShader(null);
 if(header){paint.setColor(day?0xfff1d7a1:0xffd9edfa);c.drawCircle(w*.87f,h*.19f,h*.10f,paint);for(int k=0;k<3;k++){Path m=new Path();m.moveTo(0,h);for(int j=0;j<=16;j++){float x=w*j/16f,y=h*(.3f+k*.12f+(float)(.15*Math.sin(j*2.1+k)+.08*Math.cos(j*1.3)));m.lineTo(x,y);}m.lineTo(w,h);m.close();paint.setColor(k==0?0xff456474:k==1?0xff264b5b:0xff0b2734);c.drawPath(m,paint);}}else{paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(dp(.6f));paint.setColor(day?0x22688477:0x2630a5b1);for(int k=0;k<30;k++){Path q=new Path();for(int j=0;j<=48;j++){float x=w*j/48f,y=h*k/29f+(float)(Math.sin(j*.23+k*.47)*dp(16)+Math.cos(j*.52+k*.1)*dp(8));if(j==0)q.moveTo(x,y);else q.lineTo(x,y);}c.drawPath(q,paint);}}c.restore();}@Override public void setAlpha(int a){}@Override public void setColorFilter(ColorFilter f){}@Override public int getOpacity(){return PixelFormat.OPAQUE;}}
 final class Alignment extends View{final Paint p=new Paint(3);float delta=Float.NaN;Alignment(){super(CompassActivity.this);} @Override protected void onDraw(Canvas c){float w=getWidth(),h=getHeight(),pad=dp(8),y=h*.36f;p.setColor(line);p.setStrokeWidth(dp(1));c.drawLine(pad,y,w-pad,y,p);for(int i=-30;i<=30;i+=5){float x=pad+(w-2*pad)*(i+30)/60f;p.setColor(Math.abs(i)<=5?good:line);c.drawLine(x,y-dp(i%15==0?7:3),x,y+dp(i%15==0?7:3),p);}if(Float.isFinite(delta)){float x=pad+(w-2*pad)*(Math.max(-30,Math.min(30,delta))+30)/60f;p.setColor(Math.abs(delta)<=5?good:warn);c.drawRoundRect(x-dp(2),y-dp(10),x+dp(2),y+dp(10),dp(2),dp(2),p);}p.setColor(muted);p.setTextSize(dp(9));p.setTextAlign(Paint.Align.CENTER);c.drawText("−30°",pad+dp(9),h-dp(3),p);c.drawText("0°",w/2,h-dp(3),p);c.drawText("+30°",w-pad-dp(9),h-dp(3),p);}}
 GradientDrawable plate(int top,int bottom,int stroke){GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{top,bottom});d.setCornerRadius(dp(9));d.setStroke(dp(1),stroke);return d;}
 void space(LinearLayout l,int n){l.addView(new View(this),new LinearLayout.LayoutParams(1,dp(n)));}
 LinearLayout strip(LinearLayout parent,int stroke){LinearLayout l=new LinearLayout(this);l.setGravity(Gravity.CENTER_VERTICAL);l.setBackground(plate(cardTop,cardBottom,stroke));parent.addView(l,new LinearLayout.LayoutParams(-1,-2));return l;}
 TextView metric(LinearLayout row,String label){LinearLayout col=new LinearLayout(this);col.setOrientation(1);col.addView(text(label,10,muted));TextView val=text("—",14,fg);val.setTypeface(Typeface.DEFAULT_BOLD);col.addView(val);row.addView(col,new LinearLayout.LayoutParams(0,-2,1));return val;}
 void calibration(){new AlertDialog.Builder(this).setTitle("Compass calibration").setMessage("Move away from vehicles, steel, magnets, and magnetic phone cases. Slowly rotate the phone in a figure-eight motion in several orientations, then hold it flat. Watch the Android sensor accuracy status. This action cannot force a calibration or guarantee angular accuracy.").setPositiveButton("Close",null).show();}
 void waypoint(){new AlertDialog.Builder(this).setTitle("Field waypoint").setItems(new String[]{"Choose from downloaded maps","Enter destination coordinates","Mark current GPS position","Clear compass waypoint"},(d,i)->{if(i==0){openMaps();}else if(i==3){targetLat=targetLon=Double.NaN;resetTrend();render();}else if(i==2){if(freshFix()){targetLat=fix.getLatitude();targetLon=fix.getLongitude();targetName="Marked position";resetTrend();render();}else{enableGps();Toast.makeText(this,"Wait for a GPS fix, then mark your position.",Toast.LENGTH_LONG).show();}}else enterWaypoint();}).setNegativeButton("Cancel",null).show();}
 void enterWaypoint(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setPadding(dp(12),0,dp(12),0);EditText name=new EditText(this),lat=new EditText(this),lon=new EditText(this);name.setHint("Name (optional)");name.setSingleLine(true);lat.setHint("Latitude");lon.setHint("Longitude");for(EditText t:new EditText[]{lat,lon})t.setInputType(android.text.InputType.TYPE_CLASS_NUMBER|android.text.InputType.TYPE_NUMBER_FLAG_SIGNED|android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);l.addView(name);l.addView(lat);l.addView(lon);if(hasTarget()){name.setText(targetName);lat.setText(String.valueOf(targetLat));lon.setText(String.valueOf(targetLon));}AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Destination").setView(l).setNegativeButton("Cancel",null).setPositiveButton("Set",null).create();dialog.setOnShowListener(v->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(b->{try{double a=Double.parseDouble(lat.getText().toString()),o=Double.parseDouble(lon.getText().toString());if(!Double.isFinite(a)||!Double.isFinite(o)||Math.abs(a)>90||Math.abs(o)>180)throw new IllegalArgumentException();targetLat=a;targetLon=o;resetTrend();targetName=name.getText().toString().trim();if(targetName.isEmpty())targetName="Waypoint";if(targetName.length()>48)targetName=targetName.substring(0,48);dialog.dismiss();if(!freshFix())enableGps();render();}catch(Exception ex){lat.setError("Enter valid coordinates");}}));dialog.show();}
 boolean freshFix(){return fix!=null&&CourseMath.fresh(SystemClock.elapsedRealtimeNanos()-fix.getElapsedRealtimeNanos(),30000000000L)&&fix.hasAccuracy()&&fix.getAccuracy()<=100;}
 boolean hasTarget(){return Double.isFinite(targetLat)&&Double.isFinite(targetLon)&&Math.abs(targetLat)<=90&&Math.abs(targetLon)<=180;}
 void enableGps(){wantGps=true;if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION},42);return;}startGps();}
 void startGps(){if(!wantGps||registeredGps||gps==null||checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED)return;try{if(!gps.isProviderEnabled(LocationManager.GPS_PROVIDER))return;gps.requestLocationUpdates(LocationManager.GPS_PROVIDER,1000,0,listener,Looper.getMainLooper());registeredGps=true;}catch(Exception ignored){}}
 void stopGps(){if(gps!=null&&registeredGps)try{gps.removeUpdates(listener);}catch(Exception ignored){}registeredGps=false;}
 final LocationListener listener=new LocationListener(){@Override public void onLocationChanged(Location l){fix=new Location(l);updateTrend(l);render();}@Override public void onProviderDisabled(String p){fix=null;render();}@Override public void onProviderEnabled(String p){}@Override public void onStatusChanged(String p,int s,Bundle b){}};
 @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(r==42){if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED)startGps();else wantGps=false;render();}}
 @Override protected void onResume(){super.onResume();getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);valid=false;accuracy=SensorManager.SENSOR_STATUS_UNRELIABLE;gravity=null;field=null;useRotation=false;if(sensors!=null){if(rotation!=null)useRotation=sensors.registerListener(this,rotation,SensorManager.SENSOR_DELAY_UI);if(!useRotation&&accel!=null&&magnet!=null){sensors.registerListener(this,accel,SensorManager.SENSOR_DELAY_UI);sensors.registerListener(this,magnet,SensorManager.SENSOR_DELAY_UI);}}startGps();timer.removeCallbacks(tick);timer.post(tick);}
 @Override protected void onPause(){timer.removeCallbacks(tick);if(sensors!=null)sensors.unregisterListener(this);stopGps();fix=null;resetTrend();valid=false;getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);super.onPause();}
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
  quality.setText(!fresh?(rotation==null&&(magnet==null||accel==null)?"Unavailable":"Awaiting sensor"):!flat?"Hold flat":accuracy>=SensorManager.SENSOR_STATUS_ACCURACY_HIGH?"High accuracy":accuracy>=SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM?"Medium accuracy":"Low / calibrate");quality.setTextColor(reliable?good:warn);
  northButton.setText(trueMode?"True north":"Magnetic");gpsButton.setText(wantGps?"Stop GPS":"Enable GPS");
  details.setText(corrected?String.format(Locale.US,"TRUE • %+.1f° decl.",dec):trueMode?"MAG • GPS pending":"MAGNETIC");
  if(freshFix()){elevationValue.setText(fix.hasAltitude()?String.format(Locale.US,"%.0f m\n%.0f ft",fix.getAltitude(),fix.getAltitude()*3.28084):"—");coordinateValue.setText(String.format(Locale.US,"%.5f° %s\n%.5f° %s",Math.abs(fix.getLatitude()),fix.getLatitude()>=0?"N":"S",Math.abs(fix.getLongitude()),fix.getLongitude()>=0?"E":"W"));}else{elevationValue.setText("—");coordinateValue.setText(wantGps?"Awaiting GPS":"GPS off");}
  float arrow=Float.NaN,delta=Float.NaN;String target="Choose a destination  ›",courseText="NO TARGET",turnText="Pick a map point",trendText="—";int courseColor=accent;targetBearing.setText("—");
  if(hasTarget()){target=targetName;courseText="GPS NEEDED";turnText="Enable GPS";
   if(freshFix()){float[] results=new float[2];Location.distanceBetween(fix.getLatitude(),fix.getLongitude(),targetLat,targetLon,results);float bearing=normalize(results[1]),reference=corrected?bearing:normalize(bearing-dec);String dist=results[0]<1000?String.format(Locale.US,"%.0f m",results[0]):String.format(Locale.US,"%.2f km / %.2f mi",results[0]/1000,results[0]/1609.344);
   target+="\n"+dist+" • "+String.format(Locale.US,"%03d° true",Math.round(bearing)%360);targetBearing.setText(Float.isFinite(reference)?String.format(Locale.US,"%03d° %s",Math.round(reference)%360,corrected?"T":"M"):"—");
   trendText=fix.getAccuracy()>25?"GPS too uncertain":trendTime>0&&SystemClock.elapsedRealtime()-trendTime<25000?trend:"Waiting for movement";
   if(results[0]<=Math.max(8,fix.getAccuracy())){courseText="NEAR TARGET";turnText="Within GPS uncertainty";courseColor=warn;}
   else if(!reliable||!Float.isFinite(reference)||fix.getAccuracy()>50){courseText="CHECK SENSORS";turnText=!flat?"Hold phone flat":fix.getAccuracy()>50?"Improve GPS fix":"Calibrate compass";courseColor=warn;}
   else{delta=CourseMath.turn(reference,shown);arrow=normalize(delta);if(CourseMath.aligned(delta)){courseText="ON COURSE";turnText=String.format(Locale.US,"Aligned %.0f°",Math.abs(delta));courseColor=good;}else{courseText="ADJUST HEADING";turnText=String.format(Locale.US,"%s %.0f°\nTurn %s",delta<0?"←":"→",Math.abs(delta),delta<0?"left":"right");courseColor=warn;}}
   }else target+="\nAwaiting GPS fix";
  }
  course.setText(courseText);course.setTextColor(courseColor);if(lastCourseColor!=courseColor){course.setBackground(plate(cardTop,cardBottom,courseColor));lastCourseColor=courseColor;}turn.setText(turnText);turn.setTextColor(courseColor);alignment.delta=delta;alignment.invalidate();trendValue.setText(trendText);trendValue.setTextColor("Getting closer".equals(trendText)?good:"Getting farther".equals(trendText)?warn:fg);waypointValue.setText(target);dial.heading=shown;dial.active=fresh;dial.reliable=reliable;dial.arrow=arrow;dial.invalidate();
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
   circle(b,188,0xff84e5e6,1.1f);circle(b,170,0xff4ec6c9,1.2f);
   for(int i=0;i<8;i++){double a=Math.toRadians(22.5+i*45);float x=200+(float)Math.sin(a)*184,y=200-(float)Math.cos(a)*184;ink(0xff10171b,1,Paint.Style.FILL);b.drawCircle(x,y,4,p);ink(0xff9eabb1,1,Paint.Style.STROKE);b.drawCircle(x,y,4,p);b.drawLine(x-2,y,x+2,y,p);}
   Canvas f=new Canvas(face);f.scale(size/400f,size/400f);
   radial(f,172,new int[]{0xff1b555b,0xff0b2933,0xff031119},new float[]{0,.55f,1});
   // Fine engraved, decorative contours; not geographic data.
   f.save();Path clip=new Path();clip.addCircle(200,200,110,Path.Direction.CW);f.clipPath(clip);
   for(int k=0;k<14;k++){Path contour=new Path();for(int j=0;j<=100;j++){double a=j*Math.PI*2/100;double rr=18+k*8+5*Math.sin(a*3+k*.5)+3*Math.cos(a*5-k*.4);float x=200+(float)(Math.cos(a)*rr),y=200+(float)(Math.sin(a)*rr);if(j==0)contour.moveTo(x,y);else contour.lineTo(x,y);}contour.close();ink(0x7248a1a5,.65f,Paint.Style.STROKE);f.drawPath(contour,p);}f.restore();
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
   if(Float.isFinite(arrow)){c.save();c.rotate(arrow,200,200);Path shaft=new Path();shaft.moveTo(200,58);shaft.lineTo(184,88);shaft.lineTo(194,84);shaft.lineTo(196,193);shaft.lineTo(204,193);shaft.lineTo(206,84);shaft.lineTo(216,88);shaft.close();ink(0x773ff4ff,8,Paint.Style.STROKE);c.drawPath(shaft,p);ink(0xffa6ffff,1,Paint.Style.FILL);p.setShader(new LinearGradient(187,0,212,0,new int[]{0xff1b9ba9,0xffc6ffff,0xff3ce7ed},null,Shader.TileMode.CLAMP));c.drawPath(shaft,p);p.setShader(null);ink(0xffd8ffff,1.2f,Paint.Style.STROKE);c.drawPath(shaft,p);c.restore();}
   radial(c,17,new int[]{0xffc6d0d2,0xff536a74,0xff12232a},new float[]{0,.5f,1});circle(c,18,TEAL,1.8f);circle(c,21,0xff285c68,1);ink(0xffb9ffff,1.7f,Paint.Style.STROKE);Path peak=new Path();peak.moveTo(191,204);peak.lineTo(197,196);peak.lineTo(201,201);peak.lineTo(205,194);peak.lineTo(211,204);c.drawPath(peak,p);
   if(!active){ink(0xd0071118,1,Paint.Style.FILL);c.drawRoundRect(new RectF(72,175,328,225),6,6,p);textAt(c,"AWAITING SENSOR",200,205,15,AMBER,true);}
   c.restore();
  }
 }
}
