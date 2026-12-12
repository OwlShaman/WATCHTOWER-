package org.watchtower.alert;
import android.content.Context;
import android.os.*;
import android.media.AudioAttributes;
import android.view.HapticFeedbackConstants;
import android.view.View;
final class TouchFeedback {
 static final int TAP=0,HOLD=1,ACCEPT=2,REJECT=3;
 static void play(Context context,View v,int kind){
  if(!Engine.prefs(context).getBoolean("haptics",true))return;
  try{
   Vibrator motor;
   if(Build.VERSION.SDK_INT>=31){VibratorManager manager=context.getSystemService(VibratorManager.class);motor=manager==null?null:manager.getDefaultVibrator();}
   else motor=context.getSystemService(Vibrator.class);
   if(motor!=null&&motor.hasVibrator()){
    long duration=kind==HOLD?36:kind==ACCEPT?45:kind==REJECT?52:22;
    int amplitude=motor.hasAmplitudeControl()?(kind==TAP?150:210):VibrationEffect.DEFAULT_AMPLITUDE;
    VibrationEffect effect=kind==REJECT?VibrationEffect.createWaveform(new long[]{0,26,65,26},-1):VibrationEffect.createOneShot(duration,amplitude);
    if(Build.VERSION.SDK_INT>=33)motor.vibrate(effect,new VibrationAttributes.Builder().setUsage(VibrationAttributes.USAGE_TOUCH).build());
    else motor.vibrate(effect,new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build());
    return;
   }
  }catch(RuntimeException ignored){}
  if(v!=null){int feedback=kind==HOLD?HapticFeedbackConstants.LONG_PRESS:kind==ACCEPT&&Build.VERSION.SDK_INT>=30?HapticFeedbackConstants.CONFIRM:kind==REJECT&&Build.VERSION.SDK_INT>=30?HapticFeedbackConstants.REJECT:HapticFeedbackConstants.KEYBOARD_TAP;v.setHapticFeedbackEnabled(true);v.performHapticFeedback(feedback);}
 }
}
