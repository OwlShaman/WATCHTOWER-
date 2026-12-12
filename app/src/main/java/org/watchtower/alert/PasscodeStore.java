package org.watchtower.alert;
import android.content.*;
import android.util.Base64;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import java.security.*;
import javax.crypto.*;
import javax.crypto.spec.PBEKeySpec;
import java.util.Arrays;
final class PasscodeStore {
 static final int ROUNDS=600000;
 static final String ALIAS="watchtower_lock_verifier_v1";
 final SharedPreferences p;
 PasscodeStore(Context c){p=c.getSharedPreferences("app_lock",Context.MODE_PRIVATE);}
 boolean disable(){return p.edit().remove("verifier").remove("salt").remove("failures").remove("retry_at").commit();}
 boolean configured(){return p.contains("verifier")&&p.contains("salt");}
 long waitMs(){long until=p.getLong("retry_at",0);return Math.min(60000,Math.max(0,until-System.currentTimeMillis()));}
 void fail(){int n=Math.min(20,p.getInt("failures",0)+1);long delay=n<3?0:Math.min(60000L,1000L*(1L<<Math.min(6,n-3)));p.edit().putInt("failures",n).putLong("retry_at",System.currentTimeMillis()+delay).commit();}
 void success(){p.edit().remove("failures").remove("retry_at").commit();}
 static SecretKey key(boolean create)throws Exception{
  KeyStore k=KeyStore.getInstance("AndroidKeyStore");k.load(null);java.security.Key existing=k.getKey(ALIAS,null);if(existing instanceof SecretKey)return (SecretKey)existing;
  if(!create)throw new GeneralSecurityException("Lock key missing");
  KeyGenerator gen=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_HMAC_SHA256,"AndroidKeyStore");gen.init(new KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_SIGN|KeyProperties.PURPOSE_VERIFY).setDigests(KeyProperties.DIGEST_SHA256).build());return gen.generateKey();
 }
 static byte[] derive(char[] password,byte[] salt,boolean create)throws Exception{
  PBEKeySpec spec=new PBEKeySpec(password,salt,ROUNDS,256);byte[] raw=null;
  try{raw=SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();Mac mac=Mac.getInstance("HmacSHA256");mac.init(key(create));return mac.doFinal(raw);}finally{spec.clearPassword();if(raw!=null)Arrays.fill(raw,(byte)0);}
 }
 boolean set(char[] password)throws Exception{
  if(configured())return false;byte[] salt=new byte[32];new SecureRandom().nextBytes(salt);byte[] verifier=derive(password,salt,true);
  try{return p.edit().putString("salt",Base64.encodeToString(salt,Base64.NO_WRAP)).putString("verifier",Base64.encodeToString(verifier,Base64.NO_WRAP)).commit();}finally{Arrays.fill(verifier,(byte)0);}
 }
 boolean verify(char[] password)throws Exception{
  if(!configured())return false;byte[] salt=Base64.decode(p.getString("salt",""),Base64.NO_WRAP),expected=Base64.decode(p.getString("verifier",""),Base64.NO_WRAP),actual=derive(password,salt,false);
  try{return MessageDigest.isEqual(expected,actual);}finally{Arrays.fill(actual,(byte)0);Arrays.fill(expected,(byte)0);}
 }
}
