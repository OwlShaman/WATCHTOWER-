package org.watchtower.alert;

import java.util.Locale;
import java.util.regex.Pattern;

/** English-language editorial filters. Never used by WatchPolicy, alerts or map geometry. */
final class SafetySignals {
    static final String[] TOPICS={"All", "Hazards", "Public safety", "Utilities", "Health", "Transport", "Humanitarian"};
    private static Pattern words(String alternatives) {
        return Pattern.compile("\\b(?:"+alternatives+")\\b");
    }
    private static final Pattern[] MATCH={
        null,
        words("earthquakes?|aftershocks?|quakes?|wildfires?|brush fires?|forest fires?|bushfires?|flood(?:ing|s|ed)?|tsunamis?|hurricanes?|cyclones?|typhoons?|tornado(?:es)?|volcan(?:o(?:es)?|ic eruptions?)|landslides?|mudslides?|avalanches?|severe storms?|storm surge|tropical storm|winter storm|drought|heat ?waves?|extreme heat|extreme cold|blizzards?|dam (?:failure|burst|collapse)|ice storm|dust storm|hazardous air|toxic smoke"),
        words("mass shootings?|school shootings?|shootings?|terror(?:ist)? attacks?|terrorism|armed conflict|civil unrest|deadly clashes|armed clashes|bombings?|air ?strikes?|shelling|missile strikes?|drone attacks?|attacks? (?:on|kills|leaves)|hostilities|gunmen|curfews?|riots?|explosions?|building collapse|deadly fire|apartment fire|evacuat(?:e|ed|ing|ions?)|shelter in place|lockdown|war zone"),
        words("power (?:failures?|cuts?|outages?|grid|blackouts?)|without (?:electricity|power|water)|blackouts?|water (?:shortage|outage|crisis|contamination)|(?:mobile|communications|internet|network|electricity|gas) outages?|chemical (?:leaks?|spills?|releases?)|toxic (?:leak|spill|gas)|gas leak|hazmat|oil spill|radiation leak|industrial fire|pipeline rupture|cyber ?attacks?|ransomware"),
        words("outbreaks?|cholera|ebola|measles|bird flu|avian flu|mpox|pandemic|health emergency|epidemic|food recall|contaminated (?:food|water)|boil water|drinking water advisory|hospitals? (?:shut|close|overwhelmed)"),
        words("(?:road|bridge|rail|airport|port|border|airspace|highway|transit) (?:closures?|closed|closes|shut|collapse|disruptions?)|train derailment|flights (?:grounded|suspended|cancelled|canceled)|travel (?:ban|advisory|warning)|stranded passengers|plane crash|ferry sinks"),
        words("famine|starvation|food insecurity|acute hunger|humanitarian (?:crisis|emergency|disaster)|displaced|displacement|refugees|aid blockade|food shortages?|forced to flee")
    };
    private static final Pattern IGNORE=words("movie review|film review|box office|video game|anniversary|earthquake drill|emergency drill|mock evacuation|storm the field|flood of (?:fans|messages|orders|offers|complaints)|shooting stars?|photo shoot|film shooting|shooting percentage|nba playoffs|power outage drill");
    private static final Pattern UPDATE=words("lifted|reopened|reopens|ended|all clear|restored|cancelled warning|false alarm|no longer|no evacuation|returns? home|under control|rescinded|drills?");
    private static final Pattern ACTION=words("evacuation (?:orders?|ordered|mandatory)|ordered to evacuate|evacuate now|mandatory evacuation|shelter in place|boil water|tsunami warning|flash flood warning|emergency declared|curfew imposed|lockdown");
    private static final Pattern IMPACT=words("killed|kills|dead|injured|trapped|stranded|forced to flee|missing|evacuat(?:e|ed|ing|ions?)|displaced|closed|closure|outage|blackout|without (?:power|water|electricity)|shutdown|warning|destroyed|hospitalized|disrupted|grounded|collapsed?|suspended|mass shooting|famine");
    final int topic, rank;
    final String reason;
    private SafetySignals(int topic,int rank,String reason){
        this.topic=topic;this.rank=rank;this.reason=reason;
    }
    static String clean(String text) {
        return text.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]+"," ").trim();
    }
    static SafetySignals read(String title,String summary) {
        String headline=clean(title);
        if(IGNORE.matcher(headline).find())return null;
        String context=clean(summary);
        int id=topic(headline);
        if(id==0)id=topic(context);
        if(id==0)return null;
        String combined=headline+" "+context;
        if(UPDATE.matcher(combined).find())return new SafetySignals(id,0,"Status update");
        if(ACTION.matcher(combined).find())return new SafetySignals(id,3,"Protective action mentioned");
        if(IMPACT.matcher(combined).find())return new SafetySignals(id,2,"Reported impact");
        return new SafetySignals(id,1,"Safety coverage");
    }
    private static int topic(String text) {
        for(int i:new int[]{1,4,5,3,6,2})if(MATCH[i].matcher(text).find())return i;
        return 0;
    }
}
