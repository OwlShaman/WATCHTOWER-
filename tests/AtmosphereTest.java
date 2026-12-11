package org.watchtower.alert;
import java.time.*;
public class AtmosphereTest{
 static void check(boolean v){if(!v)throw new AssertionError();}
 public static void main(String[] args){check(Atmosphere.direction(0).equals("N"));check(Atmosphere.direction(45).equals("NE"));check(Atmosphere.direction(359).equals("N"));check(Atmosphere.direction(270).equals("W"));check(Atmosphere.direction(Double.NaN).equals("—"));check(Atmosphere.phaseName(0).equals("New Moon"));check(Atmosphere.phaseName(.5).equals("Full Moon"));check(Atmosphere.phaseName(.75).equals("Last Quarter"));check(Math.abs(Atmosphere.illumination(.5)-100)<1e-8);check(Atmosphere.phase(Atmosphere.EPOCH)==0);check(Atmosphere.weatherName(95).equals("Thunderstorm"));System.out.println("11 atmosphere checks passed");}
}
