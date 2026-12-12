package org.watchtower.alert;
import org.json.JSONObject;
final class ThreatPriority {
 // Priority is a display heuristic, never an official alert or prediction.
 static int level(JSONObject item,boolean stale){
  if(stale)return 0;
  if(item.optBoolean("mediaReport"))return 1;
  String gd=item.optString("gdacsLevel").toLowerCase(java.util.Locale.ROOT);
  if(gd.equals("red"))return 4;if(gd.equals("orange"))return 3;if(gd.equals("green"))return 1;
  String severity=item.optString("severity");
  if("Extreme".equalsIgnoreCase(severity))return 4;if("Severe".equalsIgnoreCase(severity))return 3;if("Moderate".equalsIgnoreCase(severity))return 2;
  String impact=item.optString("alert");
  if("red".equalsIgnoreCase(impact))return 4;if("orange".equalsIgnoreCase(impact))return 3;if("yellow".equalsIgnoreCase(impact))return 2;
  double mag=item.optDouble("magnitude",Double.NaN);
  if(Double.isFinite(mag))return mag>=7?3:mag>=5?2:1;
  return 1;
 }
 static String name(int p){switch(p){case 4:return "LEVEL 4 • CRITICAL SOURCE ALERT";case 3:return "LEVEL 3 • HIGH PRIORITY";case 2:return "LEVEL 2 • ELEVATED";case 1:return "LEVEL 1 • MONITOR";default:return "STALE / UNKNOWN";}}
 static int color(int p){switch(p){case 4:return 0xffff6969;case 3:return 0xffffa760;case 2:return 0xffffd078;case 1:return 0xff79efea;default:return 0xff98a9b0;}}
}
