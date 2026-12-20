package org.watchtower.alert;
class ScannerAudioTest {
    public static void main(String[] args){
        for(String s:new String[]{"GSW","g. s. w.","possible shots fired","stab wound","structure fire","collision with injuries"})
            if(ScannerAudio.classify(s).isEmpty())throw new AssertionError(s);
        for(String s:new String[]{"no shots fired","disregard shooting","training drill structure fire","fire station","testing","negative for gunshot wound"})
            if(!ScannerAudio.classify(s).isEmpty())throw new AssertionError(s);
        for(int hz:new int[]{8000,11025,16000,22050,44100,48000})for(int channels=1;channels<=2;channels++){
            ScannerAudio converter=new ScannerAudio();
            short[] out=new short[2304],in=new short[1152*channels];
            int total=0;
            for(int i=0;i<hz;i+=1152)total+=converter.convert(in,Math.min(1152,hz-i)*channels,channels,hz,out);
            if(total!=16000)throw new AssertionError(hz);
        }
        System.out.println("Scanner audio fixtures passed");
    }
}
