package org.watchtower.alert;

import java.util.Locale;
import java.util.regex.Pattern;

/** English-language editorial filters. Never used by WatchPolicy, alerts or map geometry. */
final class SafetySignals {
    static final String[] TOPICS={"All", "Hazards", "Public safety", "Utilities", "Health", "Transport", "Humanitarian", "Industrial", "Digital services", "Conflict", "Recalls"};
    private static Pattern words(String alternatives) {
        return Pattern.compile("\\b(?:"+alternatives+")\\b");
    }
    private static final Pattern[] MATCH={
        null,
        words("earthquakes?|aftershocks?|quakes?|wildfires?|brush fires?|forest fires?|bushfires?|flood(?:ing|s|ed)?|tsunamis?|hurricanes?|cyclones?|typhoons?|tornado(?:es)?|volcan(?:o(?:es)?|ic eruptions?)|landslides?|mudslides?|avalanches?|severe storms?|storm surge|tropical storm|winter storm|drought|heat ?waves?|extreme heat|extreme cold|blizzards?|dam (?:failure|burst|collapse)|ice storm|dust storm|hazardous air|toxic smoke"),
        words("mass shootings?|school shootings?|shootings?|active shooters?|gunfire|public safety emergencies|civil danger|shelter orders?|stabbings?|hostage crisis|crowd crush|stampede|terror attacks?|terror plots?|terror(?:ist)? attacks?|terrorism|armed conflict|civil unrest|deadly clashes|armed clashes|bombings?|air ?strikes?|shelling|missile strikes?|drone attacks?|attacks? (?:on|kills|leaves)|hostilities|gunmen|curfews?|riots?|explosions?|building collapse|deadly fire|apartment fire|evacuat(?:e|ed|ing|ions?)|shelter in place|lockdown|war zone"),
        words("911 (?:outage|disruption|down)|emergency (?:call|phone|dispatch) system|water main break|grid (?:collapse|failure)|power (?:failures?|cuts?|outages?|grid|blackouts?)|without (?:electricity|power|water)|blackouts?|water (?:shortage|outage|crisis|contamination)|(?:mobile|communications|internet|network|electricity|gas) outages?"),
        words("outbreaks?|public health (?:alert|warning|advisory)|dengue|listeria|salmonella|norovirus|hantavirus|cholera|ebola|measles|bird flu|avian flu|mpox|pandemic|health emergency|epidemic|food recall|contaminated (?:food|water)|boil water|drinking water advisory|hospitals? (?:shut|close|overwhelmed)"),
        words("(?:road|bridge|rail|airport|port|border|airspace|highway|transit) (?:closures?|closed|closes|shut|collapse|disruptions?)|(?:train|freight train|rail) (?:derailments?|derails?|crash)|(?:bridge|tunnel) (?:collapses?|blocked)|(?:freeway|motorway) closures?|shipping disruption|flights (?:grounded|suspended|cancelled|canceled)|travel (?:ban|advisory|warning)|stranded passengers|plane crash|ferry sinks"),
        words("famine|starvation|food insecurity|acute hunger|humanitarian (?:crisis|emergency|disaster)|displaced|displacement|refugees|aid blockade|food shortages?|forced to flee"),
        words("hazardous materials?|hazmat|chemical (?:plant|leaks?|spills?|releases?|fires?|cloud)|toxic (?:fumes?|plume|cloud|leak|spill|gas)|gas (?:leaks?|explosion)|(?:oil|fuel) spills?|radiation (?:leak|emergency|release)|radiological emergency|industrial (?:accident|explosion|fires?)|pipeline (?:burst|rupture|explosion)|(?:refinery|factory|warehouse|plant) (?:blast|explosion|fires?)|mine collapse|ammonia leak"),
        words("cyber ?attacks?|ransomware|data breach|hospital systems? down|emergency systems? (?:offline|down)|telecom (?:outage|disruption)|(?:payment|banking|cellular|broadband) (?:systems? )?(?:outages?|disruption|down)"),
        words("armed conflict|armed clashes|bombings?|air ?strikes?|shelling|missile strikes?|drone attacks?|hostilities|war zone|border clashes|ceasefire|fighting erupts|civil war|cross border fighting"),
        words("(?:food|product|drug|medicine|infant formula|safety|vehicle|consumer) recalls?|recalls? .* (?:due to|over) .* (?:risk|hazard|contamination|allergen)|undeclared allergen|choking hazard|fire hazard")
    };
    private static final Pattern IGNORE=words("shooting guard|shooting for|photo shooting|shooting a film|shooting practice|penalty shootout|rumour debunked|debunked claim|shooting drill|lockdown drill|active shooter drill|training exercise|tabletop exercise|simulation exercise|movie review|film review|box office|video game|anniversary|earthquake drill|emergency drill|mock evacuation|storm the field|flood of (?:fans|messages|orders|offers|complaints)|shooting stars?|photo shoot|film shooting|shooting percentage|nba playoffs|power outage drill");
    private static final Pattern UPDATE=words("stand down|ruled out|hoax|orders? (?:withdrawn|cancelled|canceled)|lifted|reopened|reopens|ended|all clear|restored|cancelled warning|false alarm|no longer|no evacuation|returns? home|under control|rescinded|drills?");
    private static final Pattern ACTION=words("evacuation (?:orders?|ordered|mandatory)|ordered to evacuate|evacuate now|mandatory evacuation|shelter in place|boil water|tsunami warning|flash flood warning|emergency declared|curfew imposed|lockdown");
    private static final Pattern IMPACT=words("killed|kills|dead|injured|trapped|stranded|forced to flee|missing|evacuat(?:e|ed|ing|ions?)|displaced|closed|closure|outage|blackout|without (?:power|water|electricity)|shutdown|warning|destroyed|hospitalized|disrupted|grounded|collapsed?|suspended|mass shooting|active shooter|school shooting|terrorist attack|injuries|derailment|disruption|service disrupted|famine");
    private static final Pattern FOLLOWUP=words("trial|convicted|sentencing|charged in|indicted|memorial|years after|anniversary|sentenced|suspect arrested");
    private static final java.util.Set<String> STOP=new java.util.HashSet<>(java.util.Arrays.asList(
        "with","from","have","that","said","will","near","after","into","over","amid","kills","killed","dead","death","deaths","injured","injures","injuries","more","again","today","yesterday","many","this","officials","official","authorities","says","reported","reports","report","people","thousands","several","dozens","emergency","safety","warning","issued","told","city","state","country","regional","area","across","police","under","least","following","leaves","leave","could","shelter","place","residents","ordered","evacuate","evacuation","order","breaking","news","live","updates","update"));
    // A text match can move a story up the reading list. It never becomes a map coordinate.
    static String placeMention(String saved,String title,String excerpt){
        if(saved==null)return "";
        String candidate=saved.split(",",2)[0].trim(),city=clean(candidate);
        if(city.length()<4||city.equals("saved location")||city.equals("current device location")||STOP.contains(city))return "";
        String phrase=" "+city+" ";
        return (" "+clean(title)+" ").contains(phrase)||(" "+clean(excerpt)+" ").contains(phrase)?candidate:"";
    }
    static java.util.Set<String> keywords(String title){
        java.util.Set<String> result=new java.util.HashSet<>();
        for(String word:clean(title).split(" ")){
            if(word.length()>=4&&!STOP.contains(word)&&word.matches("[a-z]+"))result.add(word);
        }
        return result;
    }
    static boolean similar(String a,String b){
        java.util.Set<String> first=keywords(a),second=keywords(b);
        int min=Math.min(first.size(),second.size());
        first.retainAll(second);
        return first.size()>=3&&first.size()*2>=min;
    }
    final int topic, rank;
    final String reason,match;
    final boolean fromSummary;
    private SafetySignals(int topic,int rank,String reason,String match,boolean fromSummary){
        this.match=match;this.fromSummary=fromSummary;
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
        boolean body=id==0;
        if(body&&IGNORE.matcher(context).find())return null;
        if(body)id=topic(context);
        if(id==0)return null;
        java.util.regex.Matcher m=MATCH[id].matcher(body?context:headline);
        String evidence=m.find()?m.group():"";
        if(evidence.length()>80)evidence=evidence.substring(0,80)+"…";
        String combined=headline+" "+context;
        if(UPDATE.matcher(combined).find() || FOLLOWUP.matcher(headline).find())return new SafetySignals(id,0,"Status update",evidence,body);
        if(ACTION.matcher(combined).find())return new SafetySignals(id,3,"Protective action mentioned",evidence,body);
        if(IMPACT.matcher(combined).find())return new SafetySignals(id,2,"Reported impact",evidence,body);
        return new SafetySignals(id,1,"Safety coverage",evidence,body);
    }
    static String impact(String title,String excerpt){
        String combined=clean(title)+" "+clean(excerpt);
        for(Pattern p:new Pattern[]{UPDATE,FOLLOWUP,ACTION,IMPACT}){
            java.util.regex.Matcher m=p.matcher(combined);
            if(m.find())return m.group();
        }
        return "";
    }
    private static int topic(String text) {
        for(int i:new int[]{7,10,1,4,5,3,6,8,9,2})if(MATCH[i].matcher(text).find())return i;
        return 0;
    }
}
