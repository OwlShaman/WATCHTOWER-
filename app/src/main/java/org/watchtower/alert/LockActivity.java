package org.watchtower.alert;
import android.app.*;
import android.os.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import java.util.Arrays;
import java.util.concurrent.*;
public final class LockActivity extends Activity {
 static final int TEAL=0xff64e7ed,AMBER=0xffffbf69,MUTED=0xffa6beca;
 static final String[] LETTERS={"","", "ABC","DEF","GHI","JKL","MNO","PQRS","TUV","WXYZ"};
 static final String[] SYMBOLS={" ",".,!?@'\"-","_+=()[]","/:;\\","$%&","<>|","{}","^~","@#","!?*"};
 final char[] entered=new char[64];int length=0;char[] first;boolean busy=false,resumed=false;
 PasscodeStore store;TextView title,masked,status;Button submit;final ExecutorService executor=Executors.newSingleThreadExecutor();final Handler h=new Handler(Looper.getMainLooper());
 final Runnable countdown=new Runnable(){public void run(){if(!busy&&store.waitMs()>0){status.setText("Retry in "+((store.waitMs()+999)/1000)+" seconds");submit.setEnabled(false);}else if(!busy){submit.setEnabled(true);}h.postDelayed(this,500);}};
 int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
 GradientDrawable plate(int top,int bottom,int stroke){GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{top,bottom});d.setCornerRadius(dp(13));d.setStroke(dp(1),stroke);return d;}
 TextView text(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setGravity(Gravity.CENTER);t.setPadding(dp(5),dp(5),dp(5),dp(5));return t;}
 Button key(String label){Button b=new Button(this);b.setAllCaps(false);b.setText(label);b.setTextColor(Color.WHITE);b.setTextSize(18);b.setPadding(dp(4),dp(3),dp(4),dp(3));b.setBackground(plate(0xff203d48,0xff09161e,0xff367988));return b;}
 @Override public void onCreate(Bundle b){super.onCreate(b);getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);store=new PasscodeStore(this);ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(0xff071018);LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setGravity(Gravity.CENTER_HORIZONTAL);root.setPadding(dp(18),dp(10),dp(18),dp(12));scroll.addView(root);setContentView(scroll);
 root.setOnApplyWindowInsetsListener((v,i)->{if(Build.VERSION.SDK_INT>=30){android.graphics.Insets z=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());root.setPadding(z.left+dp(18),z.top+dp(10),z.right+dp(18),z.bottom+dp(12));return WindowInsets.CONSUMED;}return i;});root.requestApplyInsets();
 ImageView logo=new ImageView(this);logo.setImageResource(R.mipmap.ic_launcher);logo.setContentDescription("WATCHTOWER emblem");root.addView(logo,new LinearLayout.LayoutParams(dp(72),dp(72)));TextView brand=text("WATCHTOWER",25,TEAL);brand.setTypeface(Typeface.DEFAULT_BOLD);brand.setLetterSpacing(.10f);root.addView(brand);root.addView(text("SECURE ACCESS",12,AMBER));
 title=text(store.configured()?"Enter your password":"Create your password",21,Color.WHITE);root.addView(title);masked=text("—",23,Color.WHITE);masked.setBackground(plate(0xff152e39,0xff08141b,0xff448d9b));root.addView(masked,new LinearLayout.LayoutParams(-1,dp(58)));
 status=text(store.configured()?"Tap for a number • hold for letters or symbols":"At least 8 characters • enter twice to confirm",12,MUTED);root.addView(status);
 for(int row=0;row<4;row++){LinearLayout line=new LinearLayout(this);for(int col=0;col<3;col++){int pos=row*3+col;String ch=pos<9?String.valueOf(pos+1):pos==9?"*":pos==10?"0":"#";int digit=Character.isDigit(ch.charAt(0))?ch.charAt(0)-'0':-1;String legend=digit==1?"SYMBOLS":digit==0?"SPACE / +":digit>=2?LETTERS[digit]:"SYMBOLS";Button k=key(ch+"\n"+legend);k.setContentDescription(ch+", hold for "+legend);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(64),1);lp.setMargins(dp(4),dp(4),dp(4),dp(4));line.addView(k,lp);k.setOnClickListener(v->append(ch.charAt(0)));k.setOnLongClickListener(v->{if(!busy)choose(ch,digit);return true;});}root.addView(line);}
 LinearLayout actions=new LinearLayout(this);Button erase=key("⌫ Delete"),clear=key("Clear");submit=key(store.configured()?"Unlock":"Continue");submit.setTextColor(TEAL);for(Button k:new Button[]{erase,clear,submit}){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(52),1);lp.setMargins(dp(4),dp(4),dp(4),dp(4));actions.addView(k,lp);}root.addView(actions);erase.setOnClickListener(v->{if(!busy&&length>0){entered[--length]=0;update();}});clear.setOnClickListener(v->{if(!busy)clearEntry();});submit.setOnClickListener(v->submit());
 root.addView(text("Offline password • no account or network required. If forgotten, clearing app storage removes saved data. This is an access lock, not full app-data encryption.",11,MUTED));}
 void append(char c){if(busy||length>=entered.length)return;entered[length++]=c;update();}
 void update(){char[] dots=new char[Math.min(length,24)];Arrays.fill(dots,'•');masked.setText(length==0?"—":new String(dots)+(length>24?" +"+(length-24):""));masked.setContentDescription(length+" password characters entered");}
 void clearEntry(){Arrays.fill(entered,(char)0);length=0;update();}
 void choose(String ch,int digit){String letters=digit>=0?LETTERS[digit]:"";String symbols=digit>=0?SYMBOLS[digit]:ch.equals("*")?"*+-=~^_":"#@%&$!";String options=letters+letters.toLowerCase(java.util.Locale.ROOT)+symbols;String[] labels=new String[options.length()];for(int i=0;i<labels.length;i++){char c=options.charAt(i);labels[i]=c==' '?"Space":Character.isUpperCase(c)?c+"  (uppercase)":Character.isLowerCase(c)?c+"  (lowercase)":String.valueOf(c);}new AlertDialog.Builder(this).setTitle("Key "+ch+" • select character").setItems(labels,(d,i)->append(options.charAt(i))).setNegativeButton("Cancel",null).show();}
 void submit(){if(busy||store.waitMs()>0)return;if(length<8){status.setText("Enter at least 8 characters.");return;}char[] value=Arrays.copyOf(entered,length);clearEntry();boolean setup=!store.configured();
  if(setup&&first==null){first=value;title.setText("Confirm your password");status.setText("Re-enter the same password.");submit.setText("Confirm");return;}
  if(setup){boolean same=Arrays.equals(first,value);Arrays.fill(first,(char)0);first=null;if(!same){Arrays.fill(value,(char)0);title.setText("Create your password");status.setText("Passwords did not match. Start again.");submit.setText("Continue");return;}}
  busy=true;submit.setEnabled(false);status.setText("Verifying locally…");executor.execute(()->{boolean ok=false;String error=null;try{ok=setup?store.set(value):store.verify(value);if(ok)store.success();else if(!setup)store.fail();}catch(Exception e){error="Lock verification unavailable. Retry or use Android app storage reset if necessary.";}finally{Arrays.fill(value,(char)0);}final boolean accepted=ok;final String failure=error;runOnUiThread(()->{if(isDestroyed()||isFinishing())return;busy=false;if(accepted&&resumed){WatchtowerApp.unlock();finish();return;}if(accepted){title.setText("Enter your password");submit.setText("Unlock");status.setText("Enter password to resume.");}else{status.setText(failure!=null?failure:setup?"Could not save password. Try again.":"Incorrect password.");if(setup){title.setText("Create your password");submit.setText("Continue");}}submit.setEnabled(store.waitMs()==0);});});
 }
 @Override protected void onResume(){super.onResume();resumed=true;h.removeCallbacks(countdown);h.post(countdown);}
 @Override protected void onPause(){resumed=false;h.removeCallbacks(countdown);clearEntry();if(first!=null){Arrays.fill(first,(char)0);first=null;title.setText("Create your password");submit.setText("Continue");}super.onPause();}
 @Override public void onBackPressed(){moveTaskToBack(true);}
 @Override protected void onDestroy(){h.removeCallbacksAndMessages(null);Arrays.fill(entered,(char)0);if(first!=null)Arrays.fill(first,(char)0);executor.shutdown();super.onDestroy();}
}
