// Rebuild from the kept observations on every check. No hidden patient record,
// no old recommendation in the input, and removing a note removes its facts.
const topicPrompts={
 medical_help:'Is anyone hurt, hard to wake, or having trouble breathing?',
 search_and_rescue:'Is anyone missing or trapped? What is their last known location?',
 floods:'Is water rising or blocking a road or exit?',
 fire:'Is there a fire or smoke where you are? Is a safe exit available?',
 earthquake:'Is the ground still shaking, or is there damage after the shaking?',
 storm:'What kind of storm warning and which area does it cover?',
 water:'Is this about water quantity, a utility notice, or possible contamination?',
 shelter:'Do you need a place to stay, or is there an official shelter instruction?',
 electricity:'Is this a power outage, or is a damaged electrical line nearby?',
 buildings:'Is there visible damage, a blocked exit or an immediate risk of collapse?',
 transport:'Which route is affected, and what obstacle can you see?',
 cold:'Is anyone wet, shivering, confused or unable to stay warm?'
};
// Same tokenization and L2-normalized, binary term features as train_topics.py.
// Multiple topics can be active. A learned margin is not a diagnosis.
function inferTopics(text){
 const words=(text.toLowerCase().match(/[a-z]+/g)||[]).slice(0,200);
 const keys=new Set(),m=topicModel;
 words.forEach((w,i)=>{
   if(w.length<2)return;
   keys.add(w);
   if(i)keys.add(words[i-1]+' '+w);
   if(w.length>4){
     const v='^'+w+'$';
     for(let j=0;j<v.length-3;j++)keys.add('#'+v.slice(j,j+4));
   }
 });
 const sums=m.labels.map(()=>0);
 let norm=0;
 for(const k of keys){
   if(!Object.hasOwn(m.terms,k))continue;
   const row=m.terms[k];norm+=row[0]*row[0];
   for(let j=0;j<sums.length;j++)sums[j]+=row[0]*row[j+1];
 }
 if(!norm)return [];
 norm=Math.sqrt(norm);
 return m.labels.map((name,i)=>({name,margin:sums[i]/norm-m.cut[i]}))
   .filter(x=>x.margin>=0).sort((a,b)=>b.margin-a.margin)
}
const clinicalEntity=/\b(mother|father|mom|mum|dad|grandma|grandpa|uncle|aunt|son|daughter|wife|husband|partner|neighbor|coworker|roommate|brother|sister|toddler|boy|girl|baby|infant|kid|child|friend|adult|patient|person|hiker|companion|climber)\b/g;
const dangerBreath=/\b(?:(?:not|isnt|arent|no longer) (?:responding|responsive|breathing|waking)|no response|doesnt (?:wake|respond)|refuses? to wake|no (?:one|1) is breathing|no pulse|passing out|isnt breathing|stopped breathing|unresponsive|passed out|unconscious|gasps?\b|gasping|wont (?:respond|come (?:a?round|to)|wake(?: up)?)|(?:cant|cannot|unable to|couldnt) (?:get (?:him|her|them) to (?:wake|respond)|(?:wake|rouse)\b)|(?:chest|chest wall) (?:is )?(?:barely|hardly|not) mov|(?:only|just) (?:snorting|gulps? (?:of )?air|snorts?|gasping)|out cold|not waking|wont budge when shaken)/;
const awake=/\b(?:awake|alert|responsive|conscious|talking|responding|came to|woke up|back to normal)\b/;
const normalAir=/\b(?:breathing (?:is )?(?:back to )?(?:normal(?:ly)?|fine|regularly)|breathes (?:normally|regularly)|normal breathing)\b/;
function ingestRisk(text){
 const s=text.replace(/\b(?:no 1|nobody|never|didnt|did not|hasnt|not) (?:has )?(?:swallow\w*|drank|took|ingest\w*|ate|sip\w*)\b/g,'');
 const drug=/\b(?:meds?|medicines?|medication|tablets?|capsules?|pills?|prescription|doses?|insulin|painkillers?)\b/;
 const intake=/\b(?:swallow\w*|ate|drank|drink(?:ing)? from|ingest\w*|sip\w*|gulp\w*|lick\w*|swig|chew\w*|mouthful|got into|suck\w*|tasted)\b/;
 const harmful=/\b(?:detergent|bleach|cleaner|laundry|disinfectant|soap|pods?|poison|antifreeze|pesticide|shampoo|kerosene|solvent|drain fluid|chemicals?|unknown liquid)\b/;
 const duplicate=drug.test(s)&&/twice|double|duplicate|extra (?:pill|dose|tablet)|took both|another (?:pill|dose|tablet)|too (?:many|much)|handful|\d+ (?:are )?(?:gone|missing)|more than prescribed/.test(s);
 const residue=/\b(?:lips?|mouth|tongue)\b/.test(s)&&/open|empty|unlabel\w*|unknown|spilled/.test(s)&&/bottle|container|medicine|jug|jar|cleaner/.test(s);
 const possible=duplicate||residue||/overdos|poisoning/.test(s.replace(/(?:co|carbon monoxide|food) poisoning/g,''))||
   (intake.test(s)&&(drug.test(s)||harmful.test(s)||/unlabel\w*|unknown (?:substance|bottle)/.test(s)));
 return {possible,duplicate}
}
// Separate how the injury occurred from what is visible now. An unconfirmed
// mechanism may justify precautions but never proves a fracture or sprain.
const limbSites=/\b(?:ankles?|feet|foot|toes?|knees?|legs?|shins?|calf|thighs?|wrists?|hands?|fingers?|arms?|elbows?|shoulders?)\b/g;
const lowerSite=/^(?:ankles?|feet|foot|toes?|knees?|legs?|shins?|calf|thighs?)$/;
function impactEvidence(clause,prior){
 const clear=clause.replace(/\b(?:nobody|no 1|almost|nearly|never|didnt|did not|could|might|would|didnt actually|did not actually) (?:fall|fell|slip\w*|tumble\w*|drop\w*)\b/g,'')
   .replace(/\b(?:no|without|not|isnt|arent|no longer) (?:any |a )?(?:pain|swelling|swollen|numbness|numb|tingling|blue|cold|deformity|hurt\w*)\b/g,'')
   .replace(/\b(?:not|dont|doesnt|no longer) (?:in )?(?:hurt\w*|sore|painful)\b/g,'');
 const empty={sites:[]};
 if(/\b(?:last year|years? ago|as a child|in a movie|in a dream|in a video game)\b/.test(clear)&&!/\b(?:now|again|today)\b/.test(clear))return empty;
 const sites=[...new Set(clear.replace(/\b\d+(?:\.\d+)?[ -](?:feet|foot)\b/g,'').match(limbSites)||[])];
 const immobile=/\b(?:cant|cannot|unable to|couldnt|not able to|wont) (?:get (?:back )?up|move (?:at all|my (?:legs|arms)|his legs|her legs)|stand (?:back )?up)|\b(?:stuck|stranded) (?:on|below|at)\b/.test(clear);
 const impaired=immobile||/\b(?:cant|cannot|unable to|can barely|couldnt|wont)\s+(?:walk|stand|use (?:it|the limb)|bear weight|put (?:any )?weight)\b/.test(clear);
 const enlarged=/\b(?:huge|twice (?:its |the |normal )?(?:normal )?size|blew up|blown up|getting (?:bigger|larger)|(?:as )?big as|doubled in size)\b/.test(clear);
 const symptoms=enlarged||impaired||/\b(?:swell\w*|swoll\w*|puff\w*|balloon\w*|bruis\w*|ach(?:e|es|ing)|pain\w*|hurts?|hurting|sore|tender|throbbing|twist\w*|roll(?:ed|ing)|sprain\w*|snap(?:ped)?|crooked|bent|deformed|numb\w*|tingl\w*|discolored|broken|fractur\w*)\b/.test(clear);
 const distal=/\b(?:numb\w*|tingl\w*|blue|white|cold|pale|losing feeling|(?:cant|cannot) feel|no feeling|loss of feeling)\b/.test(clear.replace(/\b(?:cold (?:weather|wind|air|rain|pack|water|outside|compress)|blue (?:sky|jacket)|white snow)\b/g,''));
 const severe=distal||/\b(?:bone (?:is )?(?:showing|sticking out|visible)|crooked|deformed|wrong way|severe pain|looks? bent|odd angle|open fracture)\b/.test(clear);
 const spine=/\b(?:(?:head|neck|back|spine) (?:pain|hurts?|injury|aches?)|(?:hit|landed on|struck) (?:my |his |her |their |the )?(?:head|neck|back)|pain in (?:my |his |her |the )?(?:neck|back)|blacked out|lost consciousness)\b/.test(clear);
 const old=prior||{};
 // Bind a motion to its subject and origin before evaluating severity.
 // Keep nouns that denote a fall event separate from an object in free fall.
 const motion=clear.replace(/\b(?:fell asleep|fell ill|fell in love|fall (?:season|colors|weather|leaves|protection|risk)|water fall)\b/g,'')
   .replace(/\b(?:what if|in case|suppose|if) (?:i|we|you|he|she|they|someone|a person) (?:were to )?(?:fall|slip|tumble|trip|go over)\b/g,'');
 const height=/\b(?:cliffs?(?:side)?|ledge|bluff|ravine|embankment|roof(?:top)?|ladder|balcony|scaffold\w*|waterfall|tree|platform|bridge|precipice|(?:flight of )?(?:stairs|steps)|steep (?:slope|bank|hill)|height|drop(?: off)?|storeys?|stories|ridge|window|bunk|edge|deck|loft|escarpment|overhang|retaining wall)\b/;
 const distance=/\b(?:fell|fallen|dropped|tumbled|plunged|drop (?:was|of)|fall was) (?:about |roughly |at least |over |around )?\d+(?:\.\d+)?\s*(?:ft|feet|foot|meters?|metres?|m)\b/;
 const actor=/\b(?:i|we|he|she|they|someone|hiker|companion|climber|man|woman|child|patient|friend|mom|dad|son|daughter|brother|sister|person|guy|toddler|baby|kid)\b/;
 const thing=/\b(?:jugs?|tanks?|jars?|containers?|cans?|buckets?|coolers?|barrels?|bins?|boxes|crates?|rocks?|stone|phone|bottle|pack|backpack|bag|wire|cable|line|branch|power pole|tree|equipment|camera|it|keys|water|signal|network|power|alarm|snow|rain|temperature|price|gear|drone|hat|shoe|ball) (?:just |has |had |also |nearly )*$/;
 // A mechanism can be a noun phrase or forced displacement. Treat a
 // described accident separately from severity and bind it to this patient.
 const person=actor.test(motion)||/\b(?:cyclist|rider|driver|passenger|biker|pedestrian)\b/.test(motion)||motion.search(clinicalEntity)>=0||dangerBreath.test(motion)||prior;
 const reported=person&&!/\b(?:could|may|might|if|nearly|almost|never|not|no|without|didnt|avoided|prevented|simulated)\b.{0,18}\b(?:fall|crash|collision|thrown|launched|went over|flew|flung)\b/.test(motion);
 const accident=reported&&/\b(?:after|following|during|from|in) (?:a |an |the |1 |his |her |their |my )?(?:hard |bad |serious |bike |bicycle |cycling |vehicle |car |motorcycle )?(?:fall|tumble|crash|collision|wipeout)\b(?! (?:in|of|season|leaf|colors))/.test(motion);
 const ejected=reported&&/\b(?:went (?=over (?:the |my |his |her |their )?handle|through (?:the |my |his |her |their )?wind)|(?:flew|pitched|tumbled|launched|thrown|flung|ejected|hurled) )(?:right |straight )?(?:over|through|from|off|out of) (?:the |my |his |her |their |our |a )?(?:handlebars?|handle bars|windshield|windscreen|bike|bicycle|motorcycle|scooter|vehicle|car|horse)\b/.test(motion);
 let fall=!!(accident||ejected),elevated=!!ejected,typo=false;
 const motions=/\b(?:fell|fallen|(?:took|had) (?:a |1 )?(?:bad |hard |nasty )?(?:fall|tumble|spill|drop)|plunged|tumbled|toppled|went over|went down hard|plummeted|was pushed|slipped|slid|tripped|went down|pitched|rolled down|dropped|lost my footing|went off|(?:fall|drop|spill) (?=from|off|down)|feel|fel|fll)\b/g;
 for(const match of motion.matchAll(motions)){
   const verb=match[0].trim();
   const before=motion.slice(0,match.index),after=motion.slice(match.index+verb.length);
   if(thing.test(before)||/^(?:dropped|dropped off)$/.test(verb)&&/^ (?:my|our|his|her|a|the|their|some) (?!child|baby|son|daughter|friend|patient|kid)\w+\b/.test(after))continue;
   const route=motion.slice(match.index,match.index+90).split(/\b(?:and|but|because|while)\b|,/)[0];
   const fromAbove=distance.test(route)||height.test(route)&&/\b(?:from|off|down|over|into|out of|through|below)\b/.test(route);
   if(/^(?:feel|fel|fll)$/.test(verb)){
     if(actor.test(before)&&/^ (?:off|from|down|over)\b/.test(after)&&fromAbove)typo=true;
     continue
   }
   if(/^(?:went down|went over|went off|dropped|pitched)$/.test(verb)&&!fromAbove&&!symptoms)continue;
   if(!actor.test(before)&&!fromAbove&&!symptoms&&before.trim()&&!/^(?:took|had) /.test(verb))continue;
   fall=true;
   elevated||=fromAbove;
 }
 if(old.fall&&/^\s*(?:from|off|down|it was|the fall was|the drop was)\b/.test(motion)&&(height.test(motion)||distance.test(motion)))elevated=true;
 if(!sites.length&&!prior&&!fall&&!typo)return empty;
 const limb=sites.length&&(symptoms||fall||old.fall||severe)||old.sites?.length&&(symptoms||severe);
 if(!fall&&!limb&&!typo&&!elevated&&!((old.fall||old.limb)&&(spine||impaired||severe||/no signal|cant get out/.test(clear)))&&!sites.length)return empty;
 return {sites,fall,typo,elevated,limb:!!limb,impaired,immobile,spine,severe,swelling:enlarged||/\b(?:swell\w*|swoll\w*|puff\w*|balloon\w*)\b/.test(clear)}
}
function retainImpact(p,event,index){
 const a=p.impact??={sites:[],observations:[]};
 a.observations.push({turn:index,...event});
 a.sites=[...new Set([...a.sites,...event.sites])];
 for(const key of ['fall','typo','elevated','limb','impaired','immobile','spine','severe','swelling'])if(event[key])a[key]=true;
 if(a.typo&&a.limb)a.elevated=true;
 a.urgent=!!(a.elevated||a.fall&&(a.spine||a.immobile||a.lossOfResponse)||a.limb&&a.severe);
}
function impactActions(st,f,say){
 const events=Object.values(st.people).map(p=>p.impact).filter(a=>a&&(a.fall||a.limb||a.elevated));
 if(!events.length)return;
 const high=events.some(a=>a.elevated||a.fall&&(a.spine||a.immobile||a.lossOfResponse));
 const limbs=events.filter(a=>a.limb);
 const critical=events.some(a=>a.urgent);
 const fall=events.some(a=>a.fall||a.elevated);
 const lower=limbs.some(a=>a.sites.some(s=>lowerSite.test(s)));
 if(high){
   say('fallRisk','Possible serious fall',[
    'Check breathing and heavy bleeding. Follow the dispatcher. Do not try to climb or walk out.',
    ...(f.noCall?['If a call fails, use an available SOS device or have someone else request rescue. Signal from where you are if safe.']:[])
   ]);
   st.unknown.push('How far was the fall? Was there a head impact, blackout, confusion, neck or back pain, weakness or numbness? Tell rescuers now.');
 }else if(fall){
   say('fallCheck','Check for serious injury');
   st.unknown.push('How far did the person fall, what did they land on, and where does it hurt?');
 }
 if(limbs.length){
   const sites=[...new Set(limbs.flatMap(a=>a.sites))];
   const name=sites.join(', ');
   const danger=limbs.some(a=>a.severe);
   const detail=[
     ...(lower?['Keep weight off the injured leg or foot. Do not test it by walking.']:[]),
     danger?'Report possible loss of circulation or severe injury to 911 now.':'Call 911 for a cold, numb, pale or blue hand or foot, a misshapen limb, exposed bone, severe pain or unsafe transport.',
     critical?'Tell the dispatcher about the limb symptoms too.':'Get prompt medical assessment.',
     'I cannot tell from symptoms alone whether this is a sprain or a fracture.'
   ];
   say('limb',(limbs.some(a=>a.swelling)?'Swelling reported • ':'Protect the affected area • ')+name,detail,critical);
   st.unknown.push('Without moving the injured area, check for coldness, numbness, tingling or color changes in the '+(lower?'toes':'fingers')+'. Is there an open wound or deformity?');
 }
 if(critical)f.risk.unsafe=true;
}
function reducePatients(state,line,index){
 // A pronoun cannot silently update all casualties. Require a single antecedent.
 let last=null;
 // Preserve question marks so a question cannot certify recovery.
 const parts=line.replace(/\?/g,'?;').split(/[.!;]|,\s*(?=(?:(?:he|she|they) (?:is |are )?)?now\b)|\bbut\b|(?:\band |,\s*)(?=(?:my |the )?(?:mom|dad|father|mother|son|daughter|sister|brother|patient|child|wife|husband|friend|companion)\b)/);
 for(const clause of parts){
   const label=Array.from(clause.replace(/\b\w+ (?:says|thinks|reports)\b/g,'').matchAll(clinicalEntity)).at(-1)?.[0];
   if(label)last=label;
   const reversal=/\bno longer (?:unresponsive|unconscious)\b/.test(clause);
   const s=clause.replace(/\bno longer (?:unresponsive|unconscious)\b/g,'awake')
     .replace(/\b(?:not|never|isnt|no longer) (?:unresponsive|unconscious|gasping)\b/g,'');
   const critical=dangerBreath.test(s)||reversal&&!normalAir.test(s);
   const recovered=!critical&&awake.test(s)&&normalAir.test(s)&&!/\b(?:seems?|appears?|looks? like|probably|possibly|not sure|uncertain|i think|i guess|as far as i know)\b/.test(s)&&!/(?:not |no longer |isnt )(?:awake|alert|responsive|conscious|breathing)|yesterday|earlier|before|used to|was (?:awake|alert|talking)|if |would |might |maybe |\?/.test(s);
   const injuries=s.match(/\b(?:bleeding|fracture|unresponsive|burns?|wound|choking|head injury|chest pain|injured|dehydrated|shivering|broken (?:leg|arm)|shock)\b/g)||[];
   const known=Object.keys(state.people);
   const key=last||(known.length===1?known[0]:'unidentified');
   // Responsiveness and ventilation are separate observations. A breath
   // report never establishes recovery of consciousness.
   const airDanger=/\b(?:gasp\w*|not breathing|isnt breathing|no longer breathing|stopped breathing|no pulse|barely breathing|irregular breathing|abnormal breathing|breathing (?:has )?stopped|breathing (?:is )?(?:not|irregular|abnormal|labored))\b/.test(s);
   const airNormal=normalAir.test(s)&&!airDanger&&!/\?|\b(?:no|not|isnt|was|earlier|yesterday|before|might|seems|maybe|thinks?|unsure|if|says|heard|could be|probably|used to)\b.{0,20}\b(?:normal|breathing|breathes)/.test(s);
   const airUpdate=state.people[key]&&(airNormal||airDanger);
   const prior=state.people[key]?.impact;
   const event=impactEvidence(s,prior);
   if(event.fall||event.elevated)injuries.push('fall');
   if(event.limb)injuries.push(...event.sites.map(site=>'symptoms at '+site));
   if(!airUpdate&&!critical&&!recovered&&!injuries.length&&!ingestRisk(clause).possible&&!event.sites.length&&!event.typo&&!event.limb&&!event.spine&&!event.immobile)continue;
   const p=state.people[key]??={history:[],injuries:[],status:'uncertain'};
   if(event.fall||event.elevated||event.typo||event.sites.length||event.limb||event.spine||prior&&(event.severe||event.immobile))retainImpact(p,event,index);
   if(!last&&known.length>1)state.mixedPeople=true;
   p.injuries=[...new Set([...p.injuries,...injuries])];
   if(airDanger||airNormal){
     p.ventilation={value:airDanger?'abnormal':'reported normal',turn:index}
   }else if(critical||/breath|gasp/.test(s))p.ventilation=null;
   if(critical)p.status='urgent';
   else if(recovered&&(p.status==='urgent'||reversal)&&(!state.mixedPeople||label)){
     // A second observer can contradict a report without superseding it.
     if(/(?:says|thinks|heard|reportedly|apparently|believes|according to)/.test(clause)&&!/(?:verified|confirmed|checked myself)/.test(clause))
       state.unknown.push('The reports disagree. Who has checked responsiveness and normal breathing in person right now?');
     else p.status='recheck'
   }
   if(p.impact?.fall&&p.status==='urgent'){
     p.impact.lossOfResponse=true;
     p.impact.urgent=true
   }
   if(ingestRisk(clause).possible)p.exposure=true;
   if(/\b(?:inside|indoors)\b/.test(clause))p.location='inside';
   else if(/\b(?:outside|outdoors)\b/.test(clause))p.location='outside';
   p.history.push({turn:index,status:p.status,ventilation:p.ventilation,injuries,location:p.location});
 }
}
function updateSupply(r,s,i){
 if(/\b(?:water|gallons?|gals?|liters?|litres?)\b/.test(s))r.water=true;
 if(!r.water)return;
 if(/\b(?:lost some|spilled|leak(?:s|ed|ing)?|split|burst|broken jug|ran out|contaminated|less than before|used some)\b/.test(s)){
   r.invalidated=i;r.stock=null;
 }
 // Store a requested horizon separately from the daily rate.
 const targets=[...s.matchAll(/\b(?:for|through|next|need|last|cover|survive|make it) (?:the )?(\d{1,4}) (days?|weeks?)\b/g)];
 if(targets.length){
   const [,count,unit]=targets[0];
   r.horizon=targets.length===1&&!/\b(?:or|about|approximately|roughly|another)\b/.test(s)&&Number(count)>0?Number(count)*(unit.startsWith('week')?7:1):null
 }
 const explicit=/\b(?:remeasured|measured|recounted|verified|confirmed)\b/.test(s)&&!/havent|not |didnt|unmeasured|unconfirmed/.test(s);
 const total=/\b(?:total|combined|altogether|entire (?:family|group)|between us|for (?:all|everyone)|together|(?:whole|entire) (?:group|household|crew|team|party|camp|family))\b/.test(s);
 const each=/\b(?:per person|each person|per head|apiece|per adult)\b/.test(s);
 for(const m of s.replace(/\b(?:usable|measured|safe) (?=(?:us )?(?:gallons?|gals?)\b)/g,'').matchAll(/\b(\d+(?:\.\d+)?)\s*(?:us\s*)?(?:gallons?|gals?)\b(?:\s*(?:per|a|1|each|every|\/)\s*day|\s+daily)?/g)){
   if(/day|daily/.test(m[0])){
     if(total&&!each){
       if(r.rate&&r.rate!==m[1]&&!explicit)r.conflict=true;
       r.rate=m[1];r.rateTurn=i
     }
     continue
   }
   if(r.invalidated!=null&&!explicit)continue;
   if(r.stock!=null&&r.stock!==m[1]&&!explicit)r.conflict=true;
   r.stock=m[1];r.stockTurn=i;
   if(explicit)delete r.invalidated
 }
 if(/imperial|litres?|liters?|\d\s*(?:to|-|or)\s*\d|[-/]\s*\d|bottles?|ounces?|approx|about \d|roughly|half (?:a |of )?|per person/.test(s))r.ambiguous=true;
}
// Normalize facts once per observation. Evidence remains bound to the
// affected object or place, with turn provenance and reported authority.
function situationFacts(text,turn,prior){
 const facts=[];
 const emit=(kind,subject,value,source='report')=>facts.push({turn,kind,subject,value,source});
 const parts=text.split(/[!?;]|\.(?!\d)|\b(?:but|however)\b/);
 let route=prior.lastRoute;
 let notice=prior.lastNotice;
 if(/\b(?:alert|warning|bulletin|notice)\b/.test(text))notice=true;
 if(notice&&/\b(?:didnt|did not|wasnt able to|wouldnt|wont|couldnt|could not|failed to|cant|cannot) (?:open|read|load|hear|see|understand|make out|display|download)\b/.test(text))emit('unknown','notice',true);
 for(const p of parts){
   // Require plausible gas cues near a utility, an appliance or a
   // distinctive odor. An unrelated hiss alone cannot identify a leak.
   const clean=p.replace(/\b(?:no|not a|not|without) (?:gas leak|smell of gas|hissing|gas smell|rotten egg smell)\b/g,'');
   const utility=/\b(?:propane|gas line|gas pipe|gas meter|stove|oven|range top|furnace|gas heater|boiler|gas main)\b/.test(clean);
   const odor=/\b(?:smell\w*|odou?r|reeks?|stench)\b/.test(clean);
   if(/\b(?:gas (?:is )?(?:leak\w*|escaping)|leak\w* (?:of )?(?:natural gas|propane)|(?:smell\w*|odou?r) (?:like |of )?(?:natural )?(?:gas|propane)|(?:gas|propane) smell)\b/.test(clean)||
     utility&&/\b(?:hiss\w*|leak\w*|roaring)\b/.test(clean)||odor&&/rotten eggs?|sulph?ur/.test(clean)&&!/\b(?:drain|tap water|well water|drinking water|hot spring)\b/.test(clean))
     emit('hazard','gas',true);
   const authority=/\b(?:utility|fire department|water department|authorities|county|city|notice|warning|officials?|advisory|order)\b/.test(p);
   const applies=/\b(?:water|faucets?|tap|supply|well)\b/.test(p)||prior.resources.water&&authority;
   if(applies&&/\b(?:do not|dont|must not|mustnt|should not|never|not to|avoid|stop|forbids?) (?:any )?(?:us(?:e|ing)|drink(?:ing)?|consum(?:e|ing))\b/.test(p))
      emit('restriction','water',true,authority?'authority':'report');
   const egress=/\b(?:stair\w*|exits?|hallway|corridor|way out|doors?)\b/;
   const barrier=/\b(?:blocked|smoky|smoke|flames|impassable|inaccessible|burning|too hot|full of fumes)\b/;
   if(/\b(?:we|i|im|were|us|everyone|all of us) (?:am |are |still |now |stuck |trapped |sitting )*(?:in|inside) (?:the |a |my |our )?(?:car|van|vehicle|truck|pickup|bus|suv|sedan|minivan|automobile|taxi|ambulance)\b/.test(p))emit('occupancy','vehicle','inside');
   if(/\b(?:everyone|we all|all of us) (?:are |is |made it |got |now |safely )*(?:outside|out of) (?:the |our |my )?(?:car|van|vehicle|truck|pickup|bus|suv|sedan|minivan|automobile|taxi|ambulance)\b/.test(p))emit('occupancy','vehicle','outside');
   if(egress.test(p)&&barrier.test(p)&&!/\b(?:no smoke|not blocked|clear of smoke|smoke alarm|smoke detector)\b/.test(p)){
     const total=/\b(?:only|all|both|no other)\b/.test(p);
     const scope=/\b(?:back|front|side|rear|east|west|north|south|1|one)\b/.test(p);
     emit('barrier','exit',total?'all':scope?'partial':'unknown')
   }
   const source=/\b(?:county|police|dispatch|sheriff|authorities|officials?|transportation department)\b/.test(p)?'authority':'report';
   const uncertain=/\b(?:unsure|might|maybe|yesterday|old|earlier|rumou?r|not sure|could be)\b/.test(p);
   const asset=p.match(/\b(?:road|route|bridge|tunnel|pass|highway|underpass)\b/)?.[0]||(/\bit(?:s| is| was)\b/.test(p)?route:null);
   if(asset){
     route=asset;
     const shut=/\b(?:closed|shut down|blocked|impassable|shut|not open|washed out)\b/.test(p);
     const open=/\b(?:open|reopened|passable|cleared)\b/.test(p)&&!shut;
     if(shut||open)emit('access',asset,shut?'closed':'open',uncertain?'uncertain':source)
   }
   if(/\b(?:river|stream|creek|floodwaters?|water)\b.{0,28}\b(?:in|inside|entering|into|filled|reached|filling|through)\b.{0,24}\b(?:garage|basement|cellar|lobby|first floor|ground floor|hallway|living room|apartment|kitchen)\b/.test(p)&&
      !/\b(?:no|not|bottled|drinking|stored|storing|jug|pipe|bottle|bucket|gallons?|tanks?)\b/.test(p))
     emit('inundation','building',true);
   if(!uncertain&&!/\b(?:if|not|havent|cant|couldnt|trying|plan to|hope to|want to)\b/.test(p)&&
     /\b(?:we all|the (?:whole|entire) (?:family|group)|everybody|everyone|all of us|all \d+ of us) (?:made it |got |moved |are |is |safely |now |all |went )*(?:outside|outdoors|out\b|into fresh air)\b/.test(p))emit('occupancy','group','outside');
   if(/\b(?:warning|alert|order|message|notice|bulletin)\b/.test(p)&&/\b(?:didnt|did not|wont|wouldnt|failed to|couldnt|could not|cant|cannot) (?:open|read|load|hear|see|understand|make out|display|download)\b/.test(p))emit('unknown','notice',true);
   if(/\b(?:cut off|unavailable|interrupted|outage|knocked out|without|down)\b/.test(p)){
     const services=['electricity','power','water','gas','telephone','phone','cell','internet'].filter(k=>new RegExp('\\b'+k+'s?\\b').test(p));
     if(services.length>=2)emit('utilities','services',services)
   }
 }
 return {facts,route,notice}
}
function incidentState(rows,opt){
 const st={people:Object.create(null),resources:{},environment:{...opt},instructions:[],hazards:new Set(),events:[],unknown:[],mixedPeople:false};
 delete st.environment.turns;
 st.observations=[];st.access=new Map();
 for(const [i,row] of rows.entries()){
   const t=humanWords(row.text);
   const e={turn:i,replyTo:row.replyTo,time:row.time??null,text:t,conditions:row.conditions||{}};
   st.events.push(e);
   const observed=situationFacts(t,i,st);
   st.lastRoute=observed.route;st.lastNotice=observed.notice;
   for(const fact of observed.facts){
     st.observations.push(fact);
     const {kind,subject,value,source}=fact;
     if(kind==='access'){
       const earlier=st.access.get(subject);
       const conflict=earlier&&earlier.value!==value;
       // An informal reopening never clears a closure.
       st.access.set(subject,{value,source,blocked:value==='closed'||Boolean(earlier?.blocked&&source!=='authority'),conflict:!!conflict||!!earlier?.conflict});
     }
     if(kind==='hazard'&&subject==='gas')st.gas=true;
     if(kind==='restriction')st.waterBan=true;
     if(kind==='barrier')st.exitScope=value;
     if(kind==='inundation')st.inundation=true;
     if(kind==='occupancy'&&subject==='vehicle')st.occupants=value;
     if(kind==='occupancy'&&subject==='group')st.outside=true;
     if(kind==='unknown')st.missingNotice=true;
     if(kind==='utilities')st.utilities=value
   }
   reducePatients(st,t,i);
   updateSupply(st.resources,t,i);
   const official=/\b(?:dispatch|county|city|officials?|authorities|utility|department|management|fire crew|police|agency|local government)\b/.test(t);
   const stale=/old |yesterday|screenshot|previous |forwarded|rumou?r|neighbor says|heard that/.test(t);
   const zone=/\b(?:boundary|border|which (?:area|section|zone|district|ward)|affected zone|street names|missed|cant tell|not sure|unsure|dont know)\b/.test(t);
   const order=/evacuat|shelter (?:in place|indoors)|stay indoors|do not (?:drink|use)|dont (?:drink|use)|advisory|all clear|(?:zone|section|ward).*open|order (?:lifted|cancelled)/.test(t);
   if(order||zone)st.instructions.push({turn:i,official,stale,zone,text:t});
   if(zone)st.zoneUncertain=true;
   if(official&&!stale&&!zone&&/our (?:exact )?(?:address|block|street|neighborhood|area|zone)|applies to us/.test(t))st.zoneUncertain=false;
   const priorOrder=st.order;
   if(/shelter (?:in place|indoors)|stay indoors/.test(t)&&official&&!stale&&!zone)st.order='shelter';
   if(/evacuate now|ordered (?:us )?to evacuate|evacuation order/.test(t)&&official&&!stale&&!zone)st.order='evacuate';
   if(priorOrder&&priorOrder!==st.order)st.orderConflict=true;
   // The caller can be outside while somebody else is still inside.
   // Do not infer that everyone is clear from the location of one speaker.
   for(const part of t.split(/[.!?;,]|\bbut\b/)){
     if(/\b(?:im|i am|i got|we are|were|we got|everyone|all|everybody|both) (?:[0-9]+ |are |is |now |already |safely |still )*(?:outdoors|outside|out\b)|\b(?:we|weve|i|ive|everyone|everybody|all) (?:just |have )?(?:left the (?:house|building)|got out)|^\s*(?:now )?outside\b/.test(part))st.outside=true;
     if(/\b(?:im|i am|we are|were|everyone|all|everybody|both) (?:now |back |still )*(?:inside|indoors|in the house)\b|^\s*(?:back |still )inside\b/.test(part))st.outside=false;
   }
   // A confirmed change supersedes earlier status only. Keep simultaneous
   // conflicting observations and active condition selections unresolved.
   const certain=!/might|maybe|if |unsure|not sure|rumou?r|\?|yesterday|thought|says|supposed/.test(t);
   const revise=(key,up,down)=>{
     if(down||up&&certain)st[key+'Turn']=i;
     if(down)st[key]=up?'conflict':'down';
     else if(up&&certain)st[key]='restored'
   };
   revise('connection',/signal (?:is )?(?:back|restored)|can call now|phone works now|service returned/.test(t),
      /no (?:signal|service|bars|reception|coverage)|cant call|cannot call|lost (?:service|signal)|service (?:is )?down|phone (?:is )?dead|no (?:cell|phone) service|communications blackout|calls? (?:dropped|disconnected|failed|wont connect|wont go through)|unable to call/.test(t)||row.conditions?.noCall);
   revise('power',/\b(?:power|electricity) (?:is |has been |came )?(?:back|restored)\b/.test(t),
      /\b(?:no (?:power|electricity)|power (?:is )?(?:out|off|down|outage)|lost power|grid (?:is )?down|blackout)\b/.test(t.replace(/(?:communications?|phone|network|cell|comms) blackout/g,''))||row.conditions?.powerless);
   if(/water|gallons?/.test(t)&&/\b(?:do not|dont|mustnt) (?:use|drink)\b/.test(t)||/\b(?:do not|dont) (?:use|drink)\b/.test(t)&&st.resources.water)st.waterBan=true;
 }
 const t=st.events.map(e=>e.text).join('. ');
 // Learn topical intent for uncertain follow-ups, retaining the provenance
 // of the latest message rather than assigning its intent to an earlier person.
 if(opt.turns)for(const e of st.events)e.topics=inferTopics(e.text).map(z=>z.name);
 st.current=st.events.at(-1)?.text||'';
 st.recovered=Object.values(st.people).some(p=>p.status==='recheck');
 st.breath=Object.values(st.people).some(p=>p.status==='urgent');
 const patients=Object.values(st.people);
 const latest=st.events.at(-1);
 st.reportedAir=st.breath&&patients.length===1&&!st.mixedPeople&&
   patients[0].ventilation?.value==='reported normal'&&patients[0].ventilation.turn===latest?.turn&&
   !/\b(?:earlier|initially|used to|yesterday|not sure|uncertain|unsure|heard|was breathing|might|abnormal|shallow|struggling|occasionally|barely|sometimes|intermittent|irregular|no longer|but now|stopped|labored|hardly|only gasps?)\b|\?/.test(st.current)&&
   !/\b(?:gasp\w*|no pulse|not breathing|isnt breathing|barely breathing|stopped breathing|breathing stopped|no longer breathing|breathing (?:is )?(?:not|irregular|abnormal|labored))\b/.test(st.current);
 // A remote location affects rescue access but is not a route estimate.
 const field=st.events.filter(e=>/\b(?:trailhead|backcountry|hiking|remote|wilderness|off trail|trail marker|mountain trail|deep in the woods|\d+(?:\.\d+)? (?:miles?|km|kilometers?|kilometres?) (?:away )?from (?:the |a )?(?:road|trailhead|ranger station))\b/.test(e.text));
 const change=st.events.slice().reverse().find(e=>/\b(?:reached|back at|made it to|now at|arrived at) (?:the |a )?(?:road|ranger station|hospital|clinic)\b/.test(e.text));
 if(field.length&&(!change||change.turn<field.at(-1).turn)){
   const access=field.at(-1);
   const distance=access.text.match(/\b(\d+(?:\.\d+)? (?:miles?|km|kilometers?|kilometres?) (?:away )?from (?:the |a )?(?:road|trailhead|ranger station))\b/);
   st.fieldAccess={turn:access.turn,description:distance&&!/maybe|unsure|not |might|was |yesterday|or |used to|about |roughly/.test(access.text)?distance[1]:null}
 }
 // Keep a substance distinct from the act of ingesting it.
 st.exposure=st.events.reduce((a,e)=>{
   const b=ingestRisk(e.text);
   return {possible:a.possible||b.possible,duplicate:a.duplicate||b.duplicate}
 },{possible:false,duplicate:false});
 if(!st.exposure.possible&&st.events.length>1&&/swallow|drank|ingest|sipp|gulp/.test(t)&&
    /it was|that was|turns out|label (?:reads|says)|bottle contained/.test(st.current))st.exposure=ingestRisk(t);
 // Pair an object with a nearby condition in either word order. Do not
 // turn an unrelated sentence about water into a report of a downed line.
 st.electric=st.events.some(({text})=>text.split(/[.!?;]/).some(part=>{
   const object=/\b(?:wires?|cables?|power lines?|electrical lines?|power poles?|utility poles?|electric lines?|overhead lines?)\b/;
   const danger=/\b(?:fallen|fell|falls?|down(?:ed)?|live|spark\w*|dangl\w*|snap\w*|broken|lying|water|hang\w*|touch\w*|across|ground|arcing|sagging|submerged)\b/;
   return object.test(part)&&danger.test(part)&&!/(?:usb|phone charger|charging cable|clothesline|fence wire|wire basket)/.test(part)
 }));
 // A road in one report and drinking water in another do not imply flooding.
 st.crossing=st.events.some(({text})=>text.split(/[.!?;,]/).some(part=>{
  const road=/\b(?:roads?|lane|underpass|driveway|crossing|street|highway|pavement|blacktop|asphalt|freeway|puddle|roadway|route|drive|car|truck|pickup|van|suv)\b/.test(part);
  const wet=part.replace(/(?:no |without |bottled |drinking |safe |clean |tap |gallons? of |liters? of )water\b|(?:took|taken|take) over|water (?:supply|bottles?|storage|notice|advisory)/g,'');
  return road&&/\b(?:creeks?|rivers?|streams?|puddle|water|underwater|torrent|runoff|current)\b/.test(wet)&&/\b(?:over|across|span\w*|underwater|covered|depth|swamped|submerged|washing|flow\w*|overtop\w*|through it)\b/.test(wet)
 }));
 // Vehicle involvement and location of occupants are independent.
 // Use the same entity classes for contact and occupancy. Keep a
 // possible contact constraint even when water was mentioned separately.
 st.vehicleContact=st.electric&&st.events.some(({text})=>text.split(/[.!?;]/).some(p=>{
   const q=p.replace(/\b(?:hood|car|truck|pickup|vehicle|bus|van|suv|sedan|minivan|automobile|taxi|ambulance|windshield)\b/g,'vehicle')
            .replace(/\b(?:lines?|wires?|cables?)\b/g,'wire');
   if(/\b(?:not|isnt|never|no longer) (?:on|touching|against|across|in contact)\b/.test(q))return false;
   return /\bwire\b.{0,35}\b(?:hit|landed|touching|across|fell on|on top of|on|against|in contact|over|resting on)\b.{0,22}\bvehicle\b/.test(q)||
          /\bvehicle\b.{0,30}\b(?:hit|touching|on|against|in contact|under|struck by)\b.{0,18}\bwire\b/.test(q)
 }));
 st.vehicleFlood=st.events.some(({text})=>/\b(?:water|waters|floodwater|river|creek)\b.{0,28}\b(?:rising|rushing|coming up|pouring|surging)\b.{0,22}\b(?:car|pickup|vehicle|truck|van|bus|suv|sedan|minivan|automobile|taxi|ambulance)\b/.test(text));
 st.trapped=/trapped|boxed in|(?:cant|cannot) (?:escape|get out)|no (?:safe )?(?:way out|exit)|door.{0,10}hot|hot door/.test(t)||!!st.exitScope;
 // Bind smoke or flames to their setting rather than treating proximity
 // to a house anywhere in the conversation as an indoor fire.
 st.indoorFire=st.events.some(({text})=>text.split(/[.!?;]/).some(part=>{
   const interior=/\b(?:inside|indoors|rooms?|bedroom|kitchen|door(?:way)?|hall(?:way)?|corridor|stair\w*|building|duplex|flat|house|apartment|garage|home|hotel|basement|upstairs|downstairs)\b/.test(part);
   const local=part.replace(/(?:opened|opening|open|under) fire\b|campfire|prescribed burn|(?:wildfire|forest fire|brush fire)(?: smoke)?|smoke outside|distant smoke|fire (?:crew|department|station|drill|truck|engine|extinguisher)|no (?:fire|smoke)\b|burning (?:trees?|forest|brush|grass|woods?|fields?)|(?:trees?|forest|brush|grass|woods?|fields?) (?:is |are )?(?:on fire|burning)/g,'');
   return interior&&/\b(?:fire|flames?|burning|smoke|smoky|smokey)\b/.test(local)
 }));
 st.tornado=/\b(?:tornado|twister|funnel cloud)\b/.test(t);
 st.chemical=/\b(?:chemical|ammonia|chlorine|toxic gas|hazmat|toxic cloud|hazardous material)s?\b/.test(t)&&/spill|leak|release|tanker|derail|freight|plume|chemical cloud|shelter in place/.test(t);
 // Scope the notice to its own report. A storm warning cannot cancel a
 // water restriction, nor make floodwater an official water advisory.
 st.advisory=st.events.some(e=>{
   const report=e.text.replace(/\b(?:tornado|storm|flood|tsunami) warning\b/g,'');
   return /\b(?:advisory|notice|bulletin|warning|water department|utility text)\b/.test(report)&&/\b(?:water|tap|faucet|boil)\b/.test(report)
 });
 st.afterQuake=/after (?:an? |the )?(?:(?:earth)?quake|tremors?|shaking)|(?:earthquake|aftershock|quake|shaking|tremors?) (?:has |just |finally |is |have )*(?:stopped|ended|over|finished)|once the shaking stopped/.test(t);
 st.damage=st.afterQuake||st.events.some(e=>
    (/earthquake|aftershock|\bquake\b|tremor/.test(e.text)||e.topics?.includes('earthquake'))&&
    /crack|tilt|masonry|falling debris|unsafe (?:stairs|exit)|leaning|caved in|collapsed/.test(e.text));
 st.unsafeWater=st.waterBan||/\b(?:kerosene|solvent|paint thinner|petrol|antifreeze|motor oil|heating oil|benzene|hydraulic fluid)\b/.test(t)&&/water|boil|tank|drink|well/.test(t);
 st.alert=st.missingNotice||/\b(?:siren\w*|warning|emergency alert|evacuation message|alert)\b/.test(t)&&/miss|unclear|no word|unknown|dont know|wont load|cant|unreadable|not sure|says alert|what (?:it|does)|what.*for|unsure/.test(t);
 if(st.connection==='restored')st.environment.noCall=false;
 if(st.power==='restored')st.environment.powerless=false;
 return st
}

// Reference-backed constraints. Each rule carries a named source, a priority
// and an action. Free text and classifier output cannot supply action text.
refs.gasLeak=['PHMSA • Gas emergencies','Leave the suspected leak area. Avoid ignition sources. Contact emergency services from well away.','https://primis.phmsa.dot.gov/stakeholder-comms/emergencyresponse/'];
const safetyFacts={
 fallRisk:[1,'American Red Cross • Head, neck and spinal injury','https://www.redcross.org/take-a-class/resources/learn-first-aid/head-neck-spinal-injury',
 'Call 911 now. Give your location or nearest landmark and describe the fall. A head or spine injury is possible. Stay still in the position found unless immediate danger, CPR or control of severe bleeding requires movement.'],
 fallCheck:[2,'American Red Cross • Falls and spinal injury','https://www.redcross.org/take-a-class/resources/learn-first-aid/head-neck-spinal-injury',
 'Check responsiveness, normal breathing and serious bleeding. For a fall from height, a head impact, neck or back pain, loss of consciousness or weakness, call 911 and keep still unless safety or lifesaving care requires movement.'],
 limb:[2,'American Red Cross • Muscle, bone and joint injuries','https://www.redcross.org/take-a-class/resources/learn-first-aid/fractures',
 'Keep the affected area still. Support it as found without forcing it straight.'],

 electric:[0,'CDC • Electrical hazards','https://www.cdc.gov/natural-disasters/response/what-to-do-protect-yourself-from-electrical-hazards.html',
 'Keep clear of the wire and anything it touches. Treat nearby water as energized. Do not enter it on foot or by vehicle. Warn others and report the location to 911 and the utility from safety.'],
 trapped:[0,'US Fire Administration • Blocked exits','https://www.usfa.fema.gov/gallery/pictographs/pictograph16.html',
 'Do not open a hot door or move through smoke. If there is no safe way out, close the door against smoke, block gaps if possible, call 911 with the address, floor and room, and signal at a window.'],
 quakeDamage:[0,'CDC • After an earthquake','https://www.cdc.gov/earthquakes/safety/stay-safe-after-an-earthquake.html',
 'I cannot assess structural stability here. Keep clear of damaged stairs, falling debris and unsafe exits. Leave by a safe path when shaking stops. Do not reenter until authorities clear the building. If trapped, tell rescuers your location.'],
 mobile:[0,'NWS • Tornado shelter','https://www.weather.gov/safety/tornado-during',
 'A trailer or mobile home is unsafe in a tornado. Seek a nearby sturdy building or designated storm shelter immediately if safely reachable. Use an interior room away from windows on the lowest safe level. Avoid flooded spaces.'],
 release:[0,'CDC • Chemical emergencies','https://www.cdc.gov/chemical-emergencies/response/shelter-in-place.html',
 'Check the current official instruction for your exact location and the release involved. Do not travel through a plume or assume the nearest road is safe.'],
 exposure:[2,'Poison Control • Suspected exposure','https://www.poison.org/first-aid-for-poisonings',
 'If the person cannot be awakened, has trouble breathing, collapses or has a seizure, call 911 immediately. Otherwise call US Poison Control now at 1-800-222-1222. Do not induce vomiting. Give the product, amount, time, age and symptoms if known. Do not wait to identify everything.'],
 doubleDose:[2,'Poison Control • Medication errors','https://www.poison.org/articles/medication-errors-double-dosing',
 'The actual dose is uncertain. Do not guess whether to repeat, skip or change a dose. Get case-specific advice about the next dose from Poison Control or a qualified clinician now.'],
 monitor:[1,'American Red Cross • Responsiveness and breathing','https://www.redcross.org/take-a-class/resources/learn-first-aid/unresponsive-and-breathing-person',
 'You now report a person awake and breathing normally after an emergency. Keep emergency help coming. Monitor breathing and responsiveness, tell responders what changed and when, and follow dispatcher instructions. If their condition worsens, tell 911 immediately.'],
 advisory:[3,'CDC • Drinking water advisories','https://www.cdc.gov/water-emergency/about/drinking-water-advisories-an-overview.html',
 'Verify the exact advisory, affected address and current status with the water utility or local health department. Until confirmed, use sealed bottled water for drinking and cooking. A neighbor’s report cannot lift a restriction. Boiling is not a remedy for chemical contamination.'],
 zone:[3,'CAL FIRE • Evacuation guidance','https://www.readyforwildfire.org/prepare-for-wildfire/go-evacuation-guide/',
 'Which exact address, road section or zone is covered, and when was the order issued? Confirm with local emergency management or dispatch. An old screenshot or a different zone does not establish that staying or traveling is safe.'],
 warning:[3,'NWS • Weather radio','https://www.weather.gov/nwr/',
 'What hazard, area and timing does the alert specify? A siren alone cannot tell me whether to leave or shelter. Check the current local emergency broadcast or alert and contact responders for immediate danger.'],
 outside:[0,'CPSC • Carbon monoxide alarms','https://www.cpsc.gov/safety-education/safety-guides/carbon-monoxide/carbon-monoxide-fact-sheet',
 'Since you are outside, stay out until responders clear reentry. Do not go back for someone, a pet or belongings. Tell 911 who or what is still inside and where.']
};
tiers[2][1].push('reach');guardIDs.add('reach');
for(const [id,[tier,title,url,text]] of Object.entries(safetyFacts)){
 refs['rule_'+id]=[title,text,url];tiers[tier][1].push(id);guardIDs.add(id)
}
function incidentActions(st,f,add,ids){
 const say=(id,label,extra=[],urgent=safetyFacts[id][0]<=1)=>{
   add(id,label,[safetyFacts[id][3],...extra],[],['rule_'+id],urgent)
 };
 const t=f.text;
 if(st.gas)add('gasLeak','Possible gas leak',[
    st.outside?'Stay outside and well away. Keep others away and do not reenter.':
     'Leave the affected area now by a safe path. Do not use a phone, switches, flames or appliances in the area. Do not look for the leak.',
    'From well away, call 911 and the gas utility. Stay out until responders say it is safe.'
 ],[],['gasLeak'],true);
 if(st.electric)say('electric','Avoid electrical contact');
 if(st.damage)say('quakeDamage','Damage after shaking');
 if(st.indoorFire&&st.trapped)say('trapped','Escape route compromised',
   f.risk.dependent?['Report mobility needs and the number of people needing assistance.']:[]);
 if(st.tornado&&/mobile home|trailer|manufactured home|double wide|single wide/.test(t))say('mobile','Find substantial shelter');
 if(st.chemical||f.risk.a.has('chemical')){
   const instructions=[];
   if(st.indoorFire)instructions.push('Fire or smoke inside conflicts with sheltering here. Call 911 now about both hazards. Use only an exit clear of smoke, fire and the release. If none exists, close a door against smoke and report your exact room.');
   else if(st.order==='shelter'&&!st.zoneUncertain&&!st.orderConflict)
     instructions.push('If the current shelter order applies here and the release is outside, stay indoors. Close doors and windows, shut off air intake and seal the room as directed. Monitor official updates.');
   else if(st.order==='evacuate'&&!st.zoneUncertain&&!st.orderConflict)
     instructions.push('Use the current official evacuation route if safe and follow responders. A previous shelter order may have changed.');
   else instructions.push('I cannot tell which zone or order applies. Confirm the affected streets and update time with local officials before choosing a route or shelter.');
   say('release','Chemical release and shelter decision',instructions);
 }
 if(st.zoneUncertain&&(st.instructions.some(r=>/evacuat|shelter|zone|ward|section|boundary|street/.test(r.text))))say('zone','Confirm the affected area');
 for(const [asset,info] of st.access){
   if(info.conflict||info.blocked){
     add('accessReport','Check the route',[(info.conflict?'The reports disagree. ':'')+'Treat the '+asset+' as unavailable until the responsible agency confirms it is open for your location. Do not go there to check. Verify the segment and time of the latest official update.'],[],['rule_zone']);
     break
   }
 }
 if(st.utilities&&!ids.size){
   const needs=[];
   if(st.utilities.includes('water'))needs.push('Check sealed drinking water and local water advisories.');
   if(st.utilities.some(k=>['electricity','power','gas'].includes(k)))needs.push('Check backup power for essential equipment. Keep generators outdoors, away from openings.');
   if(st.utilities.some(k=>['phone','telephone','cell','internet'].includes(k)))needs.push('Agree on a contact and check a battery radio for official updates.');
   if(needs.length)add('servicesPlan','Prepare for interrupted services',[...needs,'Which services are affected now and does anyone depend on powered medical care?'],[],['familyPlan','water','scene'])
 }
 if(st.alert&&!ids.size)say('warning','Alert type unknown');
 impactActions(st,f,say);
 if(st.exposure.possible){
   if(f.noCall)add('reach','Request a call from safety',['Try emergency calling immediately for serious symptoms. If it fails, ask someone nearby to call from a place with service. Do not leave a person in danger alone.'],[],['scene']);
   say('exposure','Possible ingestion or poisoning',['I cannot determine a safe amount from this report. Tell emergency responders about the possible exposure.']);
   if(st.exposure.duplicate)say('doubleDose','Possible medication error')
 }
 if(st.recovered)say('monitor','Updated breathing and response');
 if(st.advisory||st.waterBan||st.unsafeWater)say('advisory','Check the water restriction',[
    st.waterBan?'Follow the official restriction over informal advice. Do not use the affected supply until the utility confirms clearance.':
    st.unsafeWater?'Keep the suspect source out of your usable supplies.':
    'Is this a boil, do-not-drink or do-not-use notice? I cannot give a treatment time without that information.']);
 if(ids.has('safe')&&st.outside)say('outside','Remain outside');
 if(st.mixedPeople)st.unknown.push('Which person changed condition? Recheck each person separately and report the changes to responders.');
 if(st.power==='conflict')st.unknown.push('Is power actually available at this location? Check before relying on powered equipment.');
 if(st.connection==='conflict')st.unknown.push('Can a call actually connect now? Keep an alternate way to request help.');
 if(st.events.length>1){
   const fresh=st.events.at(-1).topics||[];
   const relevant={medical_help:['fallRisk','fallCheck','limb','unresponsive','unclear','exposure','monitor','bleed','airway','injury'],electricity:['electric','grid','device','power'],fire:['fire','evacuate'],earthquake:['quake','quakeDamage'],floods:['flood']};
   for(const k of fresh)if(!(k==='electricity'&&st.power)&&relevant[k]&&!relevant[k].some(id=>ids.has(id)))st.unknown.push(topicPrompts[k]);
 }
 if(st.gas||st.electric||st.exposure.possible||st.unsafeWater)f.risk.unsafe=true;
}
function verifyIncident(r,ids){
 const st=r.f.incident;
 if(!st)return true;
 const has=k=>ids.has(k);
 for(const p of Object.values(st.people)){
   const a=p.impact;
   if(!a)continue;
   if(a.urgent&&!r.urgent||a.limb&&!has('limb')||(a.elevated||a.fall&&(a.spine||a.immobile||a.lossOfResponse))&&!has('fallRisk'))return false;
   if(a.limb&&a.sites.some(s=>lowerSite.test(s))&&!r.cards.find(c=>c.id==='limb').lines.some(s=>s.includes('Keep weight off')))return false;
 }
 if(st.gas&&!has('gasLeak'))return false;
 if(has('safe')&&st.outside&&!has('outside'))return false;
 if(st.breath&&!has('unresponsive')&&!has('birthbreath'))return false;
 if(st.exposure.possible&&st.exposure.duplicate&&!has('doubleDose'))return false;
 if(st.trapped&&st.indoorFire&&has('fire')&&r.cards.find(c=>c.id==='fire').lines.some(l=>l.includes('leave immediately')))return false;
 if(st.vehicleContact&&has('flood')&&r.cards.find(c=>c.id==='flood').lines.some(l=>/higher ground|leave the car/i.test(l)))return false;
 if(st.tornado&&has('flood')&&has('storm')&&!r.lead?.some(x=>x.includes('lowest dry')))return false;
 if(st.electric&&!has('electric')||st.exposure.possible&&!has('exposure')||
    st.indoorFire&&st.trapped&&!has('trapped')||st.recovered&&!has('monitor')||
    st.chemical&&!has('release')||st.afterQuake&&!has('quakeDamage'))return false;
 if((st.advisory||st.unsafeWater||st.waterBan)&&(has('source')||!has('advisory')||r.guides.includes('19')))return false;
 for(const c of r.cards){
   const fact=safetyFacts[c.id];
   if(fact&&(c.lines[0]!==fact[3]||!c.refs.includes('rule_'+c.id)||tierOf(c.id)!==fact[0]))return false
 }
 return true
}
// Resource estimates are a separate, explicitly scoped computation. A new
// leak invalidates stock before any prior number can be reused.
function supplyDecision(st,t){
 const r=st.resources;
 if(!r.water)return null;
 if(/directions? to|navigate to|where is/.test(t)&&/water (?:tower|plant|station)/.test(t))
   return {mode:'unknown',why:'I cannot verify directions here. What is your starting point and destination? Check the map and current route conditions.'};
 const ask=why=>({mode:'unknown',why,cite:['water']});
 if(r.invalidated!=null)return ask('The previous estimate no longer applies after a loss. How many usable US gallons remain after measuring again? Confirm the current group use per day.');
 if(r.rate!=null){
   if(!r.stock||r.ambiguous||r.conflict||!(Number(r.rate)>0))
     return ask('Confirm one measured total in usable US gallons and one positive daily amount for the entire group. I cannot calculate from conflicting or incomplete units.');
   try{
     const volume=decimal(r.stock),daily=decimal(r.rate),days=volume.over(daily).floor();
     const output=Number(days);
     if(!Number.isSafeInteger(output)||output<0||days*daily.n*volume.d>volume.n*daily.d||
       (days+1n)*daily.n*volume.d<=volume.n*daily.d)throw Error();
     let goal='';
     if(r.horizon){
       const delta=daily.times(ratio(BigInt(r.horizon))).less(volume);
       if((delta.n>0n)!==(output<r.horizon))throw Error();
       const deficit=delta.number();
       goal=delta.n>0n?'Short by '+deficit.toFixed(6).replace(/\.?0+$/,'')+' US gallons for '+r.horizon+' days at that rate.':'Enough for '+r.horizon+' days at that rate.'
     }
     return {mode:'coverage',volume:r.stock,rate:r.rate,days:output,goal}
   }catch(_){return ask('Check the water units and daily rate. The calculation could not be verified.')}
 }
 if(/enough|how long|last|cover/.test(t)&&/water/.test(t)&&!/(?:\d+\s*(?:gallons?|gals?|days?|weeks?|months?|liters?)|stock|shelf)/.test(t))
   return ask('How many usable US gallons are available, how many people need them and for how many days? Include the group’s daily use if known. I cannot assume when help will arrive.');
 return null
}
function uncertainty(st,t){
 const now=st.current;
 if(/\b(?:open|available|operating|accepting people|still running)\b/.test(now)&&/\b(?:shelter|center|centre|clinic|hospital|store|school|service|pharmacy|station|fuel|bus)\b/.test(now))
   return 'I cannot verify live availability offline. Check the facility or current local emergency notices before traveling. Which location and latest confirmed update do you have?';
 if(/\b(?:campsite|camping|campsites|set up camp|pitch a tent)\b/.test(now)&&/\b(?:safe|safety|enough information|where|risk|suitable)\b/.test(now))
   return 'I cannot clear a location from a description alone. Is it in a drainage or below unstable ground or damaged trees? What weather alerts and safe exits do you have?';
 if(/\b(?:venue|building|site|place)\b/.test(now)&&/\b(?:safe|risk|safety)\b/.test(now))
   return 'I cannot verify that location offline. What hazard have you observed, and what does the latest local notice say?';
 if(/\b(?:photo|photos|photograph\w*|portrait|film)\b/.test(now)&&/\b(?:pack|trip|picnic)\b/.test(now))
   return 'How many people, how long outdoors, what weather and what access to water will you have?';
 if(st.resources.water)return '';
 if(/\b(?:trailhead|hike|reach|miles?|before dark|nightfall)\b/.test(t)&&/enough|make it|how long|bar left|battery|bars left/.test(t))
  return 'What supply or battery level are you describing? I need the route distance, terrain, pace and daylight remaining. I cannot verify arrival or a safe route.';
 if(/\b\d+ (?:left|remaining|to share|of them)\b/.test(t)||/how long.*(?:last|cover)/.test(t))
  return 'What item and units do you have, how many people share it, and how much is used per day? I cannot estimate duration without those details.';
 return ''
}
function topicQuestion(query){
 const topics=inferTopics(query);
 return topics.slice(0,2).map(o=>topicPrompts[o.name]).join(' ')||
 'What happened, who is affected, and what danger is present now? Include what changed and whether everyone is responsive and breathing normally.'
}
// Single common words do not establish a connection. Topic support alone
// cannot rank an unrelated document, nor can a photo force a result.
function guideEvidence(query,book){
 const tokens=s=>(s.toLowerCase().match(/[a-z]{3,}/g)||[]).filter(x=>! /^(the|and|with|how|for|are|can|was|could|from|does|have|when|please|this|that|need|out|not|will|take|now|what|him|her|their|help|guide|our|into|which|one|has|had|your|all|any|some|they|you|more|than|should|just|about|over|who|there|then|why|where|way|its)$/.test(x));
 const terms=new Set(tokens(query)),title=tokens(book.label);
 const hits=[...new Set(tokens(book.label+' '+book.keys))].filter(w=>terms.has(w));
 if(!terms.size||!hits.length||/\b(?:no one|nobody|did not|didnt|never) (?:swallow|drink|ingest|take)/.test(query.toLowerCase()))return false;
 if(title.length&&title.every(w=>terms.has(w)))return true;
 if(hits.length>=2&&hits.length/terms.size>=.24)return true;
 if(terms.size<=2&&hits.some(w=>title.includes(w)&&w.length>=4))return true;
 const shared=inferTopics(query).map(t=>t.name);
 return hits.length>=2&&inferTopics(book.label+' '+book.keys).some(t=>shared.includes(t.name))
}
function relevantEmbeddings(query,list){
 const aligned=list.filter(([i,s])=>Number.isFinite(s)&&s>=.28&&books[i]&&guideEvidence(query,books[i]));
 if(!aligned.length)return [];
 return aligned.filter(([i,s])=>s>=aligned[0][1]-.055).slice(0,2)
}

// Check can request an independent text embedding for ambiguous input.
// Suggest a clarification only when the topic model and CLIP agree. Never
// reinterpret a submitted answer on the basis of a delayed callback.
const intentDescriptions={
 medical_help:'a person needs medical help for illness or injury',
 search_and_rescue:'rescuers searching for a missing or trapped person',
 floods:'a street with deep flowing floodwater',fire:'a building on fire with flames and smoke',
 earthquake:'an earthquake with damaged houses and aftershocks',storm:'a severe storm or tornado warning',
 water:'clean drinking water and contamination',shelter:'families needing temporary shelter',
 electricity:'electrical service failure and damaged cables',buildings:'unsafe damaged buildings',
 transport:'travel interrupted by road closures',cold:'a person exposed to extreme cold'
};
let pendingIntent=null;
function refineIntent(){
 const q=joined(currentQuery);
 if(!native||typeof prompt!=='function'||!currentQuery||q.length>1800||!$('#clarify'))return;
 const candidates=inferTopics(q).map(x=>x.name);
 if(!candidates.length)return;
 pendingIntent={ticket:++askSequence,q,candidates};
 prompt('kit:related',JSON.stringify({ticket:askSequence,q,docs:Object.values(intentDescriptions)}))
}
function receiveIntent(ticket,output){
 const item=pendingIntent;
 if(!item||item.ticket!==ticket)return false;
 pendingIntent=null;
 if(askSequence!==ticket||joined(currentQuery)!==item.q||!$('#clarify'))return true;
 const [first,second]=output?.guides||[];
 if(!first||first[1]<.32||!Number.isFinite(first[1])||first[1]-(second?.[1]??0)<.035)return true;
 const key=Object.keys(intentDescriptions)[first[0]];
 if(item.candidates.includes(key))$('#clarify').textContent=topicPrompts[key]+' Please confirm before relying on a match.';
 return true
}
// For multiple hazards a coherent first instruction takes precedence over
// listing separate templates. Keep the individual warnings and their sources.
function reconcilePlan(st,cards,ids){
 const by=id=>cards.find(c=>c.id===id);
 const lead=[];
 const urgent=Object.entries(st.people).filter(([name,p])=>name!=='unidentified'&&p.status==='urgent').map(([name])=>name);
 if(urgent.length&&ids.has('unresponsive'))lead.push('Tell 911 who needs immediate help ('+urgent.join(', ')+'). Check each person separately.');
 if(ids.has('safe')&&ids.has('outside')&&st.breath){
   lead.push('Stay outside. Tell 911 where the person is and that they may need immediate help. Never go back inside to reach them. Give care only if you can do so in a safe place.');
 }
 if(ids.has('storm')&&ids.has('flood')&&st.tornado){
   lead.push('Avoid the basement and any route through water. Use the lowest dry, safe interior level of a sturdy building, away from windows.');
   by('flood').lines[0]='Stay above the water. Do not enter or drive across floodwater.';
 }
 if(ids.has('electric')&&st.vehicleContact){
   const occupancy=st.occupants||(st.household?.place==='vehicle'?'inside':null);
   const occupantAction=occupancy==='outside'?'Stay away from the vehicle.':(occupancy?'Stay':'If inside, stay')+' in the vehicle unless in immediate danger.';
   lead.push('Call 911 now. Report the line touching the vehicle'+(ids.has('flood')?' and the flood risk':'')+'. '+occupantAction+' Keep bystanders away. Do not touch the vehicle and ground together.');
   if(ids.has('flood')){
     by('flood').lines=['Do not drive or step into floodwater. Tell dispatch immediately if water is entering the vehicle or anyone is trapped. Follow live rescue instructions.'];
     if(occupancy!=='outside')st.unknown.unshift((occupancy?'':'Are you in the vehicle? ')+'Is water entering the vehicle?')
   }
 }else if(ids.has('electric')&&ids.has('flood'))
   lead.push('The flooded area may carry electricity. Avoid the water, wire and nearby objects even if the route looks passable.');
 if(ids.has('fire')&&ids.has('release')&&st.indoorFire){
   lead.push('The indoor fire may make a previous shelter order unsafe. Report both hazards to 911 now. Do not enter smoke or an outdoor plume.');
   by('fire').lines[0]='Use an exit only if clear of both hazards. If trapped, close the door against smoke and give responders your room and floor.';
 }
 if(ids.has('fire')&&ids.has('flood'))lead.push('A flooded evacuation route is unusable. Request another verified route or rescue without entering the water.');
 if(ids.has('quakeDamage')&&ids.has('electric'))lead.push('Check that the exit is clear of both unstable debris and wires. If blocked, request rescue.');
 if(ids.has('unresponsive')&&ids.has('exposure'))lead.push('Call 911 first. Tell the dispatcher about both the breathing or response change and the suspected exposure.');
 if(st.recovered&&st.breath)lead.push('There are conflicting or multiple patient reports. Check each person now. A recovery report for one person does not clear another.');
 if(st.orderConflict)lead.push('The orders conflict. Check the latest time and the area covered with incident officials. Do not assume an earlier order is still active.');
 return lead
}
function describeChanges(st){
 const lines=[];
 for(const [who,p] of Object.entries(st.people)){
   if(p.history.length<2&&Object.keys(st.people).length===1)continue;
   const status=p.status==='recheck'?'awake with normal breathing reported after a critical event':p.status==='urgent'?'urgent response or breathing check needed':'condition unclear';
   lines.push((who==='unidentified'?'Person, identity unclear':who)+' — '+status+(p.exposure?', possible exposure':'')+'.')
 }
 if(st.power==='restored'&&st.events.length>1)lines.push('Power reported back. Confirm equipment is working. A damaged line remains dangerous.');
 if(st.connection==='restored'&&st.events.length>1)lines.push('Service reported back. Confirm a call connects before depending on it.');
 return lines
}
