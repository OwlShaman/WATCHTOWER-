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
        words("mass shootings?|school shootings?|shootings?|active shooters?|gunfire|public safety emergenc(?:y|ies)|civil danger|shelter orders?|stabbings?|hostage crisis|crowd crush|stampede|terror attacks?|terror plots?|terror(?:ist)? attacks?|terrorism|armed conflict|civil unrest|military coup|coup attempt|deadly clashes|armed clashes|bombings?|air ?strikes?|shelling|missile strikes?|drone attacks?|attacks? (?:on|kills|leaves)|hostilities|gunmen|curfews?|riots?|explosions?|building collapse|deadly fire|apartment fire|evacuat(?:e|ed|ing|ions?)|shelter in place|lockdown|war zone"),
        words("(?:911|9 1 1) (?:service )?(?:outages?|disruptions?|down|offline|unavailable)|emergency (?:calls?|phone|dispatch) (?:system )?(?:outages?|down|offline|disrupted|unavailable)|water main breaks?|grid (?:collapse|failure)|power (?:failures?|cuts?|outages?|grid|blackouts?)|without (?:electricity|power|water)|blackouts?|water (?:shortage|outage|crisis|contamination)|(?:mobile|communications|internet|network|electricity|gas) outages?|(?:internet|telecom|mobile network) (?:shutdown|blackout|disruption)|grid collapse"),
        words("outbreaks?|public health (?:alert|warning|advisory)|dengue|listeria|salmonella|norovirus|hantavirus|cholera|ebola|measles|bird flu|avian flu|mpox|pandemic|health emergency|epidemic|food recall|contaminated (?:food|water)|boil water|drinking water advisory|hospitals? (?:shut|close|overwhelmed)"),
        words("(?:roads?|bridges?|rail|airports?|ports?|borders?|airspace|highways?|transit) (?:closures?|closed|closes|shut(?: down)?|collapse|disruptions?|restrictions?|(?:temporarily )?halt(?:s|ed)? (?:flights?|operations?)|suspend(?:s|ed)? (?:flights?|operations?))|(?:train|freight train|rail) (?:derailments?|derails?|crash)|(?:bridge|tunnel) (?:collapses?|blocked)|(?:freeway|motorway) closures?|shipping disruption|flights? (?:grounded|suspended|cancelled|canceled|halted|restricted|disrupted|diverted)|(?:halt(?:s|ed)?|suspend(?:s|ed)?|restrict(?:s|ed)?|cancel(?:s|led|ed)?) (?:all |commercial |incoming |outgoing )?flights?|flight restrictions?|(?:temporary |new )?restrictions? (?:on|for) (?:commercial |international |incoming |outgoing )?flights?|(?:arrival|departure|arrivals|departures) (?:and (?:arrivals|departures) )?(?:restricted|suspended|halted)|air traffic (?:suspended|halted|restricted)|(?:takeoffs|take offs|landings) (?:suspended|halted|restricted)|travel (?:ban|advisory|warning)|stranded passengers|plane crash|ferry sinks"),
        words("famine|starvation|food insecurity|acute hunger|humanitarian (?:crisis|emergency|disaster)|displaced|displacement|refugees|aid blockade|food shortages?|forced to flee"),
        words("hazardous materials? (?:spill|incident|emergency|leak|release|warning|accident)|hazmat|fire at (?:a |an |the )?(?:refinery|factory|warehouse|plant)|chemical plant (?:fire|explosion|blast|incident|accident|leak|spill)|chemical (?:leaks?|spills?|releases?|fires?|cloud)|toxic (?:fumes?|plume|cloud|leak|spill|gas)|gas (?:leaks?|explosion)|(?:oil|fuel) spills?|radiation (?:leak|emergency|release)|radiological emergency|industrial (?:accident|explosion|fires?)|pipeline (?:burst|rupture|explosion)|(?:refinery|factory|warehouse|plant) (?:blast|explosion|fires?)|mine collapse|ammonia leak"),
        words("cyber ?attacks?|cyber ?security (?:incidents?|breaches?)|cyber incidents?|ransomware|data (?:breaches?|theft|leaks?|stolen|exposed|exfiltrated|compromised)|(?:breach|theft|leak) of (?:[a-z0-9]+ ){0,7}(?:data|records|passport details|personal information)|(?:passport details|personal information|customer records|passenger records) (?:stolen|exposed|leaked|compromised)|(?:hackers?|attackers?) (?:stole|steal|stolen|breach|breached|compromise|compromised)|unauthori[sz]ed access|(?:network|systems?|database) (?:breach|compromised|hacked)|(?:denial of service|ddos) attacks?|(?:passport|customer|patient|passenger) data (?:stolen|exposed|leaked)|hospital systems? down|emergency systems? (?:offline|down)|telecom (?:outage|disruption)|(?:payment|banking|cellular|broadband) (?:systems? )?(?:outages?|disruption|down)"),
        words("armed conflict|armed clashes|bombings?|air ?strikes?|shelling|missile strikes?|drone attacks?|drone strikes?|drone raids?|drone threats?|aerial attacks?|missile attacks?|military invasion|military offensive|military coup|coup attempt|armed uprising|hostilities|war zone|border clashes|ceasefire|fighting erupts|civil war|cross border fighting"),
        words("(?:food|product|drug|medicine|infant formula|safety|vehicle|consumer) recalls?|recalls? .* (?:due to|over) .* (?:risk|hazard|contamination|allergen)|undeclared allergen|choking hazard|fire hazard")
    };
    private static final Pattern IGNORE=words("shooting night|shooting accuracy|shooting slump|shooting streak|shooting performance|shooting guard|shooting for|photo shooting|shooting a film|shooting practice|penalty shootout|rumour debunked|debunked claim|shooting drill|lockdown drill|active shooter drill|training exercise|tabletop exercise|simulation exercise|movie review|film review|box office|video game|anniversary|earthquake drill|emergency drill|mock evacuation|storm the field|flood of (?:fans|messages|orders|offers|complaints)|shooting stars?|photo shoot|film shooting|shooting percentage|nba playoffs|power outage drill|active shooter exercise|mock lockdown|evacuation exercise|live fire exercise");
    private static final Pattern UPDATE=words("stand down|ruled out|hoax|unfounded|debunked|(?:warning|watch|alert|order|advisory|lockdown|curfew|evacuation) (?:has been |is |was |now )?(?:cancelled|canceled|withdrawn|over|expired|lifted|rescinded|ends)|(?:cancelled|canceled|lifted) (?:the )?(?:warning|watch|alert|advisory|lockdown|order)|(?:says?|reports?|rumors?|rumours?|claims?) (?:were |are |is )?false|(?:is|are|was|were) (?:false|a hoax|untrue)|no (?:evidence of |reports of |sign of )?(?:an? )?(?:active shooter|shooting|lockdown|threat|explosion|outage|shelter in place|tsunami|evacuation|danger)|orders? (?:withdrawn|cancelled|canceled)|lifted|reopened|reopens|resumed flights?|flights? resum(?:e|ed|es)|restrictions? (?:removed|lifted|ended)|ended|all clear|restored|cancelled warning|false alarm|no longer|no evacuation|returns? home|under control|rescinded|drills?");
    private static final Pattern ACTION=words("evacuation (?:orders?|ordered|mandatory)|ordered to evacuate|evacuate now|mandatory evacuation|shelter in place|boil water|tsunami warning|flash flood warning|emergency declared|curfew imposed|lockdown");
    private static final Pattern IMPACT=words("shuts? down|cancels? operations|services? (?:halted|suspended|disrupted)|halt(?:s|ed)? flights?|flight restrictions?|restrictions? (?:on|for) (?:commercial |international |incoming |outgoing )?flights?|flight cancellations?|data (?:stolen|exposed|exfiltrated|compromised)|data breaches?|(?:breach|theft|leak) of (?:[a-z0-9]+ ){0,7}(?:data|records|passport details|personal information)|(?:passport details|personal information|customer records|passenger records) (?:stolen|exposed|leaked|compromised)|unauthori[sz]ed access|overwhelmed|declares? (?:a )?(?:public health )?emergency|killed|kills|dead|injured|trapped|stranded|forced to flee|missing|evacuat(?:e|ed|ing|ions?)|displaced|closed|closure|outages?|blackout|without (?:power|water|electricity)|shutdown|warning|destroyed|hospitalized|disrupted|grounded|collapsed?|suspended|mass shooting|active shooter|school shooting|terrorist attack|injuries|derailment|disruption|service disrupted|famine");
    private static final Pattern SPECIFIC=words("mass shooting|school shooting|active shooter|terrorist attack");
    private static final Pattern RETROSPECTIVE=words("volunteers? (?:give|bring|deliver|offer)|fundraiser|rebuilding after|looking back|years later|documentary|remembering|how i survived|survivors? (?:recalls?|remember)|in (?:19[0-9]{2}|20[01][0-9]|202[0-4])");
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
        // Strong named public safety events should not disappear behind a service disruption.
        if(SPECIFIC.matcher(headline).find())id=2;
        boolean body=id==0;
        if(body&&IGNORE.matcher(context).find())return null;
        if(body)id=topic(context);
        if(id==0)return null;
        java.util.regex.Matcher m=MATCH[id].matcher(body?context:headline);
        String evidence=m.find()?m.group():"";
        if(evidence.length()>80)evidence=evidence.substring(0,80)+"…";
        String combined=headline+" "+context;
        if((RETROSPECTIVE.matcher(headline).find()||FOLLOWUP.matcher(headline).find())&&!ACTION.matcher(headline).find())return new SafetySignals(id,0,"Background",evidence,body);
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
    /** Preserve related consequences in a brief without counting one article several times. */
    static java.util.Map<String,String> additional(String title,String summary,String primary){
        java.util.Map<String,String> matches=new java.util.LinkedHashMap<>();
        String both=clean(title)+" "+clean(summary);
        for(int i=1;i<TOPICS.length;i++){
            if(TOPICS[i].equals(primary))continue;
            java.util.regex.Matcher m=MATCH[i].matcher(both);
            if(!m.find())continue;
            String phrase=m.group();
            int primaryIndex=java.util.Arrays.asList(TOPICS).indexOf(primary);
            if(primaryIndex>0&&MATCH[primaryIndex].matcher(phrase).find())continue;
            matches.put(TOPICS[i],phrase.substring(0,Math.min(80,phrase.length())));
        }
        return matches;
    }
    private static int topic(String text) {
        for(int i:new int[]{7,10,1,4,5,3,6,8,9,2})if(MATCH[i].matcher(text).find())return i;
        return 0;
    }
}
