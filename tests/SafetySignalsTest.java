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
        if(!"Eugene".equals(SafetySignals.placeMention("Eugene, Oregon","Water outage in Eugene","")))throw new AssertionError("City mention");
        if(!SafetySignals.placeMention("York, UK","Outage in Yorkshire","").isEmpty())throw new AssertionError("Partial place name");
        if(!SafetySignals.placeMention("Saved location","saved location","").isEmpty())throw new AssertionError("Placeholder location");
        if(!SafetySignals.similar("Oregon freight train derailment blocks road","Road blocked in Oregon after freight train derailment"))throw new AssertionError("Related headline");
        if(SafetySignals.similar("Two injured after factory explosion in Germany","Three injured after factory explosion in Mexico"))throw new AssertionError("Unrelated incident");
        if(!SafetySignals.impact("Evacuation order lifted after wildfire","").endsWith("lifted"))throw new AssertionError("Don't treat lifted orders as new");
        expect("Flash flood warning canceled","",1,0);
        expect("Reports of a lockdown are false","",2,0);
        expect("No evidence of an active shooter","",2,0);
        expect("911 outages impact county","",3,2);
        expect("9-1-1 service outage reported","",3,2);
        expect("Fire at warehouse forces residents to shelter in place","",7,3);
        expect("Chemical plant adds 15 jobs this year","",0,0);
        expect("Basketball team enjoys perfect shooting night","",0,0);
        expect("Transit disruption after mass shooting","",2,2);
        expect("No evacuation order after chemical leak","",7,0);
        expect("Hospital cancels operations after ransomware attack","",8,2);
        java.util.Map<String,String> links=SafetySignals.additional("Freight train derailment after chemical spill","Nearby road closed, boil water advisory issued","Industrial");
        if(!links.containsKey("Health")||!links.containsKey("Transport")||links.containsKey("Industrial"))throw new AssertionError("Missing cascading impacts");
        expect("Volunteers give food to displaced families","Families have been forced to flee",6,0);
        expect("How refugees rebuilt their lives in 2021","",6,0);
        // Previously unseen editorial phrasing, not hardcoded incident names.
        expect("Four airports halt flights amid drone threats","",5,2);
        expect("Air traffic suspended after drone strikes","",5,2);
        expect("Flight restrictions lifted at two airports","",5,0);
        expect("Passenger data stolen after unauthorized access","",8,2);
        expect("Airport operator reports cybersecurity incident","",8,1);
        expect("Military coup reported","",9,1);
        expect("Basketball shooting percentage improves","",0,0);
        if(!SafetySignals.additional("Airports halt flights amid drone threats","","Transport").containsKey("Conflict"))throw new AssertionError("Cross-topic conflict context");
        // Paraphrased from independently reported December 2026 civilian disruptions.
        expect("Agency imposes temporary restrictions on flights at three international airports","",5,2);
        expect("Airport investigates breach of 1.7 million passengers data","",8,2);
        expect("Passport details stolen in airport incident","Flights are continuing as normal",8,2);
        expect("Airport opens a new passenger terminal","",0,0);
        expect("Company announces new cybersecurity training course","",0,0);
        System.out.println("SafetySignalsTest passed");
    }
}
