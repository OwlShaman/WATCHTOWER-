package org.watchtower.alert;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import android.text.*;
import java.util.Locale;

public final class ManualActivity extends GateActivity {
 static final int BG=0xff06141c,TEAL=0xff78efec,MUTED=0xffabc3ce,AMBER=0xffffc06c,TEXT=0xffedf6f8;
 LinearLayout root,content;ScrollView scroll;EditText search;String selected="";int opened=-1;boolean updating=false;
 int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
 LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);return l;}
 GradientDrawable plate(int a,int b,int stroke){GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{a,b});d.setCornerRadius(dp(13));d.setStroke(dp(1),stroke);return d;}
 TextView label(String s,int size,int c,boolean bold){TextView v=new TextView(this);v.setText(s);v.setTextSize(size);v.setTextColor(c);v.setPadding(dp(8),dp(6),dp(8),dp(6));if(bold)v.setTypeface(Typeface.DEFAULT_BOLD);return v;}
 Button button(String s,Runnable action){Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setTextColor(TEAL);b.setBackground(plate(0xff1a404b,0xff0a1b25,0xff45858e));b.setMinHeight(dp(48));b.setOnClickListener(v->{TouchFeedback.play(this,v,TouchFeedback.TAP);action.run();});return b;}
 void add(LinearLayout l,View v){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(0,dp(4),0,dp(4));l.addView(v,p);}
 @Override public void onCreate(Bundle state){super.onCreate(state);root=col();root.setBackground(plate(0xff0c2934,BG,0xff224c5a));setContentView(root);root.setOnApplyWindowInsetsListener((v,i)->{if(android.os.Build.VERSION.SDK_INT>=30){android.graphics.Insets z=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()|WindowInsets.Type.ime());root.setPadding(z.left+dp(10),z.top+dp(6),z.right+dp(10),z.bottom+dp(6));return WindowInsets.CONSUMED;}root.setPadding(dp(10),dp(6),dp(10),dp(6));return i;});root.requestApplyInsets();
 LinearLayout bar=new LinearLayout(this);bar.setGravity(Gravity.CENTER_VERTICAL);bar.addView(button("‹ Back",this::onBackPressed),new LinearLayout.LayoutParams(dp(76),dp(46)));TextView title=label("FIELD MANUAL",22,TEAL,true);bar.addView(title,new LinearLayout.LayoutParams(0,-2,1));root.addView(bar);root.addView(label("OFFLINE • EMERGENCY RESPONSE & SURVIVAL",11,AMBER,true));search=new EditText(this);search.setSingleLine(true);search.setTextColor(TEXT);search.setHintTextColor(MUTED);search.setHint("Find a guide: fire, CPR, water…");search.setBackground(plate(0xff193946,0xff071821,0xff58b6bf));search.setPadding(dp(12),dp(8),dp(12),dp(8));search.setTextSize(15);root.addView(search);
 scroll=new ScrollView(this);scroll.setFillViewport(true);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));content=col();scroll.addView(content);search.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int st,int count,int after){}public void onTextChanged(CharSequence s,int st,int before,int count){if(!updating){opened=-1;selected="";library();}}public void afterTextChanged(Editable e){}});
 if(state!=null){opened=state.getInt("opened",-1);selected=state.getString("group","");}else{String q=getIntent().getStringExtra("quick");if(q!=null){if(q.equals("Fire"))opened=0;else if(q.equals("Blackout"))opened=2;else if(q.equals("First aid"))selected="First aid";else if(q.equals("Water"))selected="Water and sanitation";else if(q.equals("Shelter"))selected="Wilderness survival";}}if(opened>=0&&opened<FieldManual.TOPICS.length)detail(opened);else library();
 }
 @Override protected void onSaveInstanceState(Bundle b){b.putInt("opened",opened);b.putString("group",selected);super.onSaveInstanceState(b);}
 void library(){opened=-1;search.setVisibility(View.VISIBLE);content.removeAllViews();String q=search.getText().toString().trim().toLowerCase(Locale.ROOT);
 if(q.isEmpty()){add(content,label("QUICK ACCESS",13,AMBER,true));String[] groups={"Disaster response","First aid","Wilderness survival","Water and sanitation"};String[] icons={"⚠","✚","△","≈"};for(int i=0;i<groups.length;i+=2){LinearLayout r=new LinearLayout(this);for(int j=i;j<i+2;j++){String g=groups[j];Button b=button(icons[j]+"\n"+g,()->{selected=selected.equals(g)?"":g;library();});b.setTextSize(13);b.setMinHeight(dp(68));if(selected.equals(g))b.setBackground(plate(0xff275b66,0xff0c2e38,TEAL));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(68),1);lp.setMargins(dp(2),0,dp(2),0);r.addView(b,lp);}add(content,r);}}
 int found=0;String last="";for(int i=0;i<FieldManual.TOPICS.length;i++){FieldManual.Topic t=FieldManual.TOPICS[i];if(q.isEmpty()&&!selected.isEmpty()&&!selected.equals(t.group))continue;String words=t.title+" "+t.group+" "+t.urgent+" "+String.join(" ",t.steps);if(!q.isEmpty()&&!words.toLowerCase(Locale.ROOT).contains(q))continue;if(!last.equals(t.group)){add(content,label(t.group.toUpperCase(Locale.ROOT),13,TEAL,true));last=t.group;}final int idx=i;LinearLayout tile=new LinearLayout(this);tile.setGravity(Gravity.CENTER_VERTICAL);tile.setBackground(plate(0xff17313c,0xff091923,0xff3d8994));Diagram mini=new Diagram(t.art);mini.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);tile.addView(mini,new LinearLayout.LayoutParams(dp(96),dp(78)));LinearLayout copy=col();copy.addView(label(t.title+"  ›",17,TEXT,true));copy.addView(label(t.urgent,13,MUTED,false));tile.addView(copy,new LinearLayout.LayoutParams(0,-2,1));tile.setFocusable(true);tile.setOnClickListener(v->{TouchFeedback.play(this,v,TouchFeedback.TAP);detail(idx);});add(content,tile);found++;}
 if(found==0)add(content,label("No matching guide. Try another term.",15,MUTED,false));add(content,label("All instructions stored on this device. Reference guidance, not a substitute for emergency responders or practical first-aid training.",12,MUTED,false));scroll.scrollTo(0,0);}
 void detail(int index){opened=index;FieldManual.Topic t=FieldManual.TOPICS[index];search.setVisibility(View.GONE);content.removeAllViews();add(content,label(t.group.toUpperCase(Locale.ROOT),12,TEAL,true));add(content,label(t.title,24,TEXT,true));TextView urgent=label(t.urgent,17,AMBER,true);urgent.setBackground(plate(0xff3b2b20,0xff211c1b,0xffb27e40));add(content,urgent);
 Diagram pic=new Diagram(t.art);pic.setContentDescription("Illustrated reference: "+t.title+". Read the numbered instructions below.");content.addView(pic,new LinearLayout.LayoutParams(-1,dp(195)));
 for(int j=0;j<t.steps.length;j++){LinearLayout step=col();step.setBackground(plate(0xff15313b,0xff0a1922,0xff32616f));step.addView(label(String.format(Locale.US,"%02d  /  ACTION",j+1),13,TEAL,true));step.addView(label(t.steps[j],16,TEXT,false));add(content,step);}
 if(t.group.equals("First aid")||t.group.equals("Disaster response"))add(content,button("Open emergency dialer (911)",()->{try{startActivity(new Intent(Intent.ACTION_DIAL,android.net.Uri.parse("tel:911")));}catch(Exception e){Toast.makeText(this,"Dialer unavailable",Toast.LENGTH_SHORT).show();}}));
 add(content,label("REFERENCE • "+t.source+"\\nOffline reference summary. Online source has further details.".replace("\\n","\n"),12,MUTED,false));add(content,button("Read source online ↗",()->{try{startActivity(new Intent(Intent.ACTION_VIEW,android.net.Uri.parse(t.url)));}catch(Exception e){Toast.makeText(this,"Browser unavailable",Toast.LENGTH_SHORT).show();}}));add(content,button("Return to field manual",this::library));scroll.post(()->scroll.scrollTo(0,0));}
 @Override public void onBackPressed(){if(opened>=0){library();return;}if(!selected.isEmpty()||search.length()>0){updating=true;search.setText("");updating=false;selected="";library();return;}finish();}
 final class Diagram extends View {
 final String type;final Paint p=new Paint(3);Diagram(String s){super(ManualActivity.this);type=s;}
 void ink(int c,float w){p.setColor(c);p.setStrokeWidth(w);p.setStyle(Paint.Style.STROKE);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);}
 void line(Canvas c,float a,float b,float d,float e,int color){ink(color,2.7f);c.drawLine(a,b,d,e,p);}
 void rect(Canvas c,float a,float b,float d,float e,int color){ink(color,2.5f);c.drawRoundRect(a,b,d,e,4,4,p);}
 void circle(Canvas c,float x,float y,float r,int color){ink(color,2.5f);c.drawCircle(x,y,r,p);}
 void txt(Canvas c,String s,float x,float y,int color){p.setStyle(Paint.Style.FILL);p.setColor(color);p.setTextSize(10);p.setTypeface(Typeface.DEFAULT_BOLD);p.setTextAlign(Paint.Align.CENTER);c.drawText(s,x,y,p);}
 void arrow(Canvas c,float x,float y,float end,int color){line(c,x,y,end,y,color);line(c,end,y,end-7,y-5,color);line(c,end,y,end-7,y+5,color);}
 void pot(Canvas c,float x,float y){rect(c,x-25,y-4,x+25,y+20,TEAL);line(c,x-30,y-4,x+30,y-4,TEAL);for(int j=-1;j<=1;j++){line(c,x+j*12,y-12,x+j*12+3,y-20,AMBER);}}
 void tent(Canvas c){p.setStyle(Paint.Style.FILL);p.setColor(0xff1b5861);Path fly=new Path();fly.moveTo(89,26);fly.lineTo(206,39);fly.lineTo(247,91);fly.lineTo(130,91);fly.close();c.drawPath(fly,p);p.setColor(0xff12313a);Path end=new Path();end.moveTo(48,91);end.lineTo(89,26);end.lineTo(130,91);end.close();c.drawPath(end,p);line(c,35,91,143,91,MUTED);line(c,48,91,89,26,TEAL);line(c,89,26,130,91,TEAL);line(c,89,26,206,39,TEAL);line(c,130,91,247,91,TEAL);line(c,206,39,247,91,TEAL);line(c,89,26,89,91,MUTED);line(c,48,91,25,102,AMBER);line(c,247,91,271,102,AMBER);line(c,89,26,89,17,AMBER);txt(c,"RIDGELINE",146,18,AMBER);txt(c,"ANCHOR",31,118,MUTED);txt(c,"DRY INSULATED FLOOR",164,118,TEAL);}
 @Override protected void onDraw(Canvas c){super.onDraw(c);float scale=Math.min(getWidth()/300f,getHeight()/138f);c.save();c.translate((getWidth()-300*scale)/2,(getHeight()-138*scale)/2);c.scale(scale,scale);p.setStyle(Paint.Style.FILL);p.setColor(0xff081d27);c.drawRoundRect(2,2,298,136,12,12,p);ink(0xff1d414c,.5f);for(int i=20;i<300;i+=20)c.drawLine(i,8,i,130,p);for(int j=20;j<135;j+=20)c.drawLine(8,j,292,j,p);
 switch(type){
 case "campsite": {
   p.setStyle(Paint.Style.FILL);p.setColor(0xff1a4550);Path hills=new Path();hills.moveTo(0,110);hills.lineTo(0,75);hills.lineTo(62,25);hills.lineTo(110,65);hills.lineTo(158,43);hills.lineTo(220,88);hills.lineTo(300,60);hills.lineTo(300,138);hills.lineTo(0,138);hills.close();c.drawPath(hills,p);
   p.setColor(0xff1c5961);Path stream=new Path();stream.moveTo(0,95);stream.cubicTo(110,80,135,122,300,107);stream.lineTo(300,121);stream.cubicTo(130,137,92,98,0,112);stream.close();c.drawPath(stream,p);
   for(int i=0;i<3;i++){float x=24+i*20;line(c,x,49,x,84,MUTED);line(c,x,53,x-9,67,TEAL);line(c,x,53,x+9,67,TEAL);}
   p.setStyle(Paint.Style.FILL);p.setColor(0xff80d2b0);Path tarp=new Path();tarp.moveTo(156,72);tarp.lineTo(183,36);tarp.lineTo(217,72);tarp.close();c.drawPath(tarp,p);line(c,183,36,231,46,TEAL);line(c,217,72,263,72,TEAL);line(c,231,46,263,72,TEAL);circle(c,197,57,36,AMBER);
   txt(c,"HIGH, DRY GROUND",211,22,TEAL);txt(c,"AVOID DRAINAGE",150,132,AMBER);break;
 }
 case "hygiene": {
   rect(c,25,34,81,91,TEAL);rect(c,38,24,68,34,TEAL);line(c,39,65,68,65,TEAL);
   rect(c,122,50,178,91,TEAL);rect(c,134,36,166,50,TEAL);line(c,124,70,176,70,AMBER);
   rect(c,224,35,276,91,MUTED);line(c,222,33,278,33,AMBER);line(c,234,45,234,83,MUTED);line(c,265,45,265,83,MUTED);
   line(c,102,20,102,101,AMBER);line(c,199,20,199,101,AMBER);txt(c,"SAFE WATER",53,114,TEAL);txt(c,"FOOD / HANDS",150,114,TEAL);txt(c,"WASTE",250,114,AMBER);break;
 }
 case "tent":case "shelter":tent(c);break;
 case "filter":rect(c,20,35,78,86,MUTED);for(int j=0;j<3;j++)line(c,26,58+j*6,72,58+j*6,MUTED);arrow(c,83,60,110,TEAL);rect(c,118,28,174,93,TEAL);for(int j=0;j<5;j++)line(c,125,48+j*7,167,48+j*7,AMBER);arrow(c,182,60,212,TEAL);rect(c,220,35,278,86,TEAL);line(c,230,71,268,71,TEAL);txt(c,"SOURCE",49,110,MUTED);txt(c,"FILTER",146,110,TEAL);txt(c,"THEN DISINFECT",250,110,AMBER);break;
 case "boil":pot(c,64,62);arrow(c,104,65,139,TEAL);circle(c,168,59,24,AMBER);line(c,168,59,168,42,AMBER);line(c,168,59,180,63,AMBER);arrow(c,199,65,228,TEAL);rect(c,238,39,278,89,TEAL);line(c,235,35,281,35,TEAL);txt(c,"ROLLING BOIL",64,112,TEAL);txt(c,"1 OR 3 MIN",168,112,AMBER);txt(c,"COOL & COVER",258,112,TEAL);break;
 case "fire":for(int j=0;j<5;j++)line(c,26+j*4,78,48+j*4,54,AMBER);arrow(c,76,66,110,TEAL);for(int j=0;j<4;j++)line(c,123+j*9,83,142,42,TEAL);arrow(c,180,66,209,TEAL);rect(c,221,39,268,83,MUTED);line(c,219,39,271,39,MUTED);for(int j=0;j<3;j++)line(c,235+j*9,88,235+j*9,99,TEAL);txt(c,"DRY TINDER",51,116,AMBER);txt(c,"KINDLING",148,116,TEAL);txt(c,"DROWN & STIR",247,116,AMBER);break;
 case "power":rect(c,20,45,91,89,AMBER);circle(c,42,65,10,AMBER);line(c,60,58,78,58,TEAL);line(c,60,70,78,70,TEAL);line(c,101,69,199,69,AMBER);txt(c,"20 FT MIN.",150,60,AMBER);rect(c,211,52,279,97,TEAL);line(c,206,52,245,23,TEAL);line(c,245,23,284,52,TEAL);txt(c,"GENERATOR",55,115,AMBER);txt(c,"BUILDING",245,115,TEAL);break;
 case "exit":rect(c,24,28,102,102,TEAL);rect(c,49,48,82,102,AMBER);arrow(c,109,65,173,AMBER);circle(c,206,43,9,TEAL);line(c,206,53,206,80,TEAL);line(c,206,80,193,101,TEAL);line(c,206,80,219,101,TEAL);circle(c,252,43,9,TEAL);line(c,252,53,252,80,TEAL);line(c,252,80,239,101,TEAL);line(c,252,80,265,101,TEAL);txt(c,"LEAVE",63,120,AMBER);txt(c,"MEET OUTSIDE",229,120,TEAL);break;
 case "cover":line(c,52,53,248,53,TEAL);line(c,64,53,64,108,TEAL);line(c,236,53,236,108,TEAL);circle(c,118,75,10,AMBER);line(c,131,80,169,90,AMBER);line(c,169,90,181,105,AMBER);line(c,132,78,143,62,AMBER);line(c,143,62,120,65,AMBER);txt(c,"PROTECT HEAD & NECK",150,122,TEAL);break;
 case "cpr":case "pressure":case "aid":rect(c,30,41,270,98,MUTED);circle(c,56,69,13,MUTED);line(c,70,69,205,69,MUTED);if(type.equals("cpr")){circle(c,134,69,14,TEAL);line(c,134,28,134,53,AMBER);line(c,127,46,134,53,AMBER);line(c,141,46,134,53,AMBER);txt(c,"CENTER OF CHEST",150,115,TEAL);}else if(type.equals("pressure")){rect(c,133,56,163,82,AMBER);line(c,148,29,148,53,AMBER);txt(c,"CONTINUOUS PRESSURE",150,115,TEAL);}else{txt(c,"CHECK • CALL • CARE",150,115,TEAL);}break;
 case "water":for(int j=0;j<3;j++){line(c,35+j*19,28,30+j*19,50,TEAL);circle(c,30+j*19,58,3,TEAL);}line(c,24,89,276,89,MUTED);txt(c,"SAFE WATER / COOLING",150,116,TEAL);break;
 default:rect(c,107,30,193,110,TEAL);rect(c,125,17,175,35,TEAL);line(c,107,57,193,57,MUTED);line(c,126,75,175,75,AMBER);txt(c,"ESSENTIAL SUPPLIES",150,124,TEAL);break;
 }c.restore();}
 }
}
