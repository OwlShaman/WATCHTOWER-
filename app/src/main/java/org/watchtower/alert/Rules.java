package org.watchtower.alert;
import java.time.*;
import java.util.*;
final class Rules {
    static boolean validAlert(String status,String type,String expiry,Instant now) {
        try { return status.equals("Actual") && (type.equals("Alert")||type.equals("Update")) && Instant.parse(expiry).isAfter(now); }
        catch(Exception e) { return false; }
    }
    static boolean security(String name) {return name.toLowerCase(Locale.ROOT).matches(".*(terror|shoot|bomb threat|civil danger|law enforcement|lockdown|armed|hostile|civil emergency).*" );}
    static double km(double a,double b,double c,double d) {
        double x=Math.toRadians(c-a),y=Math.toRadians(d-b);
        double h=Math.pow(Math.sin(x/2),2)+Math.cos(Math.toRadians(a))*Math.cos(Math.toRadians(c))*Math.pow(Math.sin(y/2),2);
        return 6371*2*Math.asin(Math.sqrt(Math.min(1,h)));
    }
    static double percentile(List<Double> values,double p) {
        if(values.isEmpty()||p<0||p>1) throw new IllegalArgumentException();
        ArrayList<Double> a=new ArrayList<>(values); Collections.sort(a); double idx=(a.size()-1)*p; int i=(int)idx; return a.get(i)+(a.get(Math.min(i+1,a.size()-1))-a.get(i))*(idx-i);
    }
    static int seasonalDistance(LocalDate a,LocalDate b) {
        int delta=Math.abs(a.withYear(2000).getDayOfYear()-b.withYear(2000).getDayOfYear()); return Math.min(delta,366-delta);
    }
}
