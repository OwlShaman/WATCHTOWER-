package org.watchtower.alert;

import java.util.Locale;
import java.util.regex.Pattern;

final class ScannerAudio {
    private static final Pattern NEGATIVE = Pattern.compile(
        "\\b(no|negative|not|disregard|cancel(?:led)?|unfounded|false alarm|training|drill|test|ruled out)\\b");
    private static final String[][] TYPES = {
        {"Gunfire / injury", "g s w|gsw|gun ?shots?(?: wound)?|shots fired|shooting"},
        {"Stabbing", "stabbing|stab wound|stabbed"},
        {"Fire", "structure fire|house fire|wild ?fire|vehicle fire|brush fire"},
        {"Collision", "injury (?:crash|accident)|fatal crash|vehicle rollover|collision with injuries"}
    };
    static String classify(String raw) {
        String s=raw.toLowerCase(Locale.US).replaceAll("[^a-z]+"," ").trim();
        if(NEGATIVE.matcher(s).find())return "";
        for(String[] type:TYPES)
            if(Pattern.compile("\\b(?:"+type[1]+")\\b").matcher(s).find())return type[0];
        return "";
    }

    // Preserve fractional sample position across MP3 frames, including 8 kHz radio.
    private int phase, previous, rate;
    int convert(short[] input,int length,int channels,int hz,short[] output) {
        if(hz<8000||hz>48000||channels<1||channels>2||length%channels!=0)
            throw new IllegalArgumentException();
        if(rate!=hz){phase=previous=0;rate=hz;}
        int n=0;
        for(int i=0;i<length;i+=channels){
            int sample=channels==1?input[i]:(input[i]+input[i+1])/2;
            phase+=16000;
            while(phase>=hz){
                phase-=hz;
                output[n++]=(short)(sample+(previous-sample)*phase/16000);
            }
            previous=sample;
        }
        return n;
    }
}
