package org.watchtower.alert;
import java.time.Instant;
public final class SosMessageTest{
 static void check(boolean ok,String name){if(!ok)throw new AssertionError(name);}
 public static void main(String[] args){
  String msg=SosMessage.format(45,-120,10,Instant.parse("2026-12-12T05:00:00Z"),"Help");
  check(msg.contains("https://www.google.com/maps/dir/?api=1&destination=45.000000%2C-120.000000"),"directions URL");
  check(msg.contains("https://www.google.com/maps/search/?api=1&query=45.000000%2C-120.000000"),"exact map point");
  check(msg.contains("±10 m")&&msg.contains("2026-12-12T05:00:00Z")&&msg.contains("Help"),"metadata");
  check(!SosMessage.valid(Double.NaN,0,5)&&!SosMessage.valid(91,0,5)&&!SosMessage.valid(0,0,-1),"invalid fixes");
  System.out.println("SosMessageTest passed");
 }
}
