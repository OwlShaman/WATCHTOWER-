package org.watchtower.alert;
import android.app.*;
import android.widget.*;
final class LocalReset {
 static void show(Activity a){
   EditText confirm=new EditText(a);confirm.setSingleLine(true);confirm.setHint("Type RESET");
   AlertDialog d=new AlertDialog.Builder(a).setTitle("Reset WATCHTOWER local data").setMessage("Removes this app's local settings, downloaded maps, cached intelligence and navigation records. It does not erase the phone, shared messages, or copies elsewhere. Ordinary Android app reset, not a forensic erasure guarantee.").setView(confirm).setNegativeButton("Cancel",null).setPositiveButton("Reset app",null).create();
   d.setOnShowListener(v->d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(b->{if(!"RESET".equals(confirm.getText().toString())){confirm.setError("Type RESET to confirm");return;}ActivityManager manager=a.getSystemService(ActivityManager.class);if(manager==null||!manager.clearApplicationUserData()){Toast.makeText(a,"Reset could not be started. Use Android App info > Storage > Clear storage.",Toast.LENGTH_LONG).show();}}));d.show();
 }
}
