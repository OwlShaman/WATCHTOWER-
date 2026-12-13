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
        expect("Chemical spill prompts shelter-in-place","",7,3);
        expect("Police report active shooter at station","",2,2);
        expect("Terrorist attack reported","",2,2);
        expect("School shooting trial begins","",2,0);
        expect("Power grid failure leaves city without electricity","",3,2);
        expect("911 outage across the county","",3,2);
        expect("Hospital hit by ransomware","",8,1);
        expect("Telecom outage hits capital","",8,2);
        expect("Airstrikes near border","",9,1);
        expect("Product recall due to choking hazard","",10,1);
        expect("Regional update","Toxic plume reported",7,1);
        expect("Active shooter drill in town","",0,0);
        expect("Shooting guard leads team","",0,0);
        expect("Routine update","Power outage drill",0,0);
        SafetySignals x=SafetySignals.read("Regional update","Emergency crews report ammonia leak");
        if(!x.fromSummary||!"ammonia leak".equals(x.match))throw new AssertionError("Missing evidence");
        System.out.println("SafetySignalsTest passed");
    }
}
