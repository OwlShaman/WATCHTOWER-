package org.watchtower.alert;
public final class SafetySignalsTest {
    static void expect(String title,String body,int topic,int rank){
        SafetySignals s=SafetySignals.read(title,body);
        if(topic==0?s!=null:s==null||s.topic!=topic||s.rank!=rank)throw new AssertionError(title);
    }
    public static void main(String[] args){
        expect("Wildfire prompts mandatory evacuation","",1,3);
        expect("Evacuation order lifted after wildfire","",1,0);
        expect("Rail service returns","bridge closure stranded passengers",5,2);
        expect("Boil-water notice in effect","",4,3);
        expect("Tropical storm makes landfall","",1,1);
        expect("Cyberattack leaves thousands without power","",3,2);
        expect("Mass shooting reported","",2,2);
        expect("Thousands displaced by fighting","",6,2);
        expect("Shooting stars in the sky","",0,0);
        expect("Flood of fans celebrate","",0,0);
        expect("Power outage drill","",0,0);
        expect("Senate debates new bill","",0,0);
        System.out.println("SafetySignalsTest passed");
    }
}
