package org.watchtower.alert;
import java.time.Instant;
import java.util.Locale;
final class SosMessage {
 static boolean valid(double lat,double lon,float accuracy){return Double.isFinite(lat)&&Double.isFinite(lon)&&Math.abs(lat)<=90&&Math.abs(lon)<=180&&Float.isFinite(accuracy)&&accuracy>=0&&accuracy<=100;}
 static String coordinate(double lat,double lon){return String.format(Locale.US,"%.6f,%.6f",lat,lon);}
 static String directions(double lat,double lon){if(!valid(lat,lon,0))throw new IllegalArgumentException("Invalid coordinates");return "https://www.google.com/maps/dir/?api=1&destination="+coordinate(lat,lon).replace(",","%2C");}
 static String map(double lat,double lon){if(!valid(lat,lon,0))throw new IllegalArgumentException("Invalid coordinates");return "https://www.google.com/maps/search/?api=1&query="+coordinate(lat,lon).replace(",","%2C");}
 static String format(double lat,double lon,float accuracy,Instant time,String note){if(!valid(lat,lon,accuracy)||time==null)throw new IllegalArgumentException("Invalid SOS location");String message="WATCHTOWER SOS — sender requests emergency assistance.\n\nDirections to last reported location:\n"+directions(lat,lon)+"\n\nView exact reported point:\n"+map(lat,lon)+"\n\nWGS84 coordinates: "+coordinate(lat,lon)+"\nReported GPS accuracy: ±"+Math.round(accuracy)+" m\nFix time (UTC): "+time.toString();String n=note==null?"":note.trim();if(!n.isEmpty())message+="\nEmergency note: "+n.substring(0,Math.min(160,n.length()));return message+"\n\nThis is a single reported location, not continuous tracking. Route access and safety are not guaranteed. Contact the sender or emergency services.";}
}
