package org.watchtower.alert;
import java.time.*;
import java.util.*;
final class Atmosphere {
    static final double PERIOD=29.530588853;
    static final Instant EPOCH=Instant.parse("2000-01-06T18:14:00Z");
    static double phase(Instant t){double cycles=(t.toEpochMilli()-EPOCH.toEpochMilli())/86400000.0/PERIOD;return cycles-Math.floor(cycles);}
    static String phaseName(double p){return new String[]{"New Moon","Waxing Crescent","First Quarter","Waxing Gibbous","Full Moon","Waning Gibbous","Last Quarter","Waning Crescent"}[(int)Math.floor(p*8+.5)%8];}
    static double illumination(double p){return 50*(1-Math.cos(2*Math.PI*p));}
    static String direction(double degrees){if(!Double.isFinite(degrees))return "—";int idx=(int)Math.floor((((degrees%360)+360)%360+11.25)/22.5)%16;return new String[]{"N","NNE","NE","ENE","E","ESE","SE","SSE","S","SSW","SW","WSW","W","WNW","NW","NNW"}[idx];}
    static String weatherName(int code){if(code<0)return "Unavailable";if(code==0)return "Clear";if(code==1||code==2)return "Partly cloudy";if(code==3)return "Overcast";if(code==45||code==48)return "Fog";if(code>=51&&code<=57)return "Drizzle";if(code>=61&&code<=67)return "Rain";if(code>=71&&code<=77)return "Snow";if(code>=80&&code<=82)return "Showers";if(code==85||code==86)return "Snow showers";if(code>=95&&code<=99)return "Thunderstorm";return "Weather code "+code;}
}
