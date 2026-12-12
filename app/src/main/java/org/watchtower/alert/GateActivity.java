package org.watchtower.alert;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;
public abstract class GateActivity extends androidx.activity.ComponentActivity {
 @Override protected void onCreate(Bundle b){super.onCreate(b);getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);}
 private void content(boolean visible){View v=findViewById(android.R.id.content);if(v!=null)v.setVisibility(visible?View.VISIBLE:View.INVISIBLE);}
 @Override protected void onStart(){super.onStart();content(WatchtowerApp.unlocked());}
 @Override protected void onResume(){super.onResume();boolean open=WatchtowerApp.unlocked();content(open);if(!open){Intent i=new Intent(this,LockActivity.class);startActivity(i);}}
 @Override protected void onPause(){content(false);super.onPause();}
}
