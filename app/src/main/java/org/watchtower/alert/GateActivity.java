package org.watchtower.alert;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.view.Gravity;
public abstract class GateActivity extends androidx.activity.ComponentActivity {
 private TextView shield;
 @Override protected void onCreate(Bundle b){super.onCreate(b);applyScreenProtection();}
 void applyScreenProtection(){WatchtowerApp.screenPolicy(this);}
 private void content(boolean visible){View v=findViewById(android.R.id.content);if(!(v instanceof FrameLayout))return;FrameLayout frame=(FrameLayout)v;
 if(shield==null){shield=new TextView(this);shield.setText("WATCHTOWER\nSECURE ACCESS\n\nOpening password keypad…");shield.setTextColor(0xff64e7ed);shield.setTextSize(20);shield.setGravity(Gravity.CENTER);shield.setBackgroundColor(0xff071018);shield.setOnClickListener(w->{if(!allowed())openLock();});}
 if(!visible){for(int i=0;i<frame.getChildCount();i++){View child=frame.getChildAt(i);if(child!=shield)child.setVisibility(View.INVISIBLE);}if(shield.getParent()==null)frame.addView(shield,new FrameLayout.LayoutParams(-1,-1));shield.setVisibility(View.VISIBLE);}
 else{if(shield.getParent()==frame)frame.removeView(shield);for(int i=0;i<frame.getChildCount();i++)frame.getChildAt(i).setVisibility(View.VISIBLE);}
 }
 private boolean allowed(){return !new PasscodeStore(this).configured()||WatchtowerApp.unlocked();}
 private boolean opening=false;
 private void openLock(){if(opening||isFinishing()||isDestroyed()||allowed())return;opening=true;startActivity(new Intent(this,LockActivity.class));}
 @Override protected void onStart(){super.onStart();applyScreenProtection();content(allowed());}
 @Override protected void onResume(){super.onResume();opening=false;applyScreenProtection();boolean open=allowed();content(open);if(!open)openLock();}
 @Override protected void onPause(){content(false);super.onPause();}
}
