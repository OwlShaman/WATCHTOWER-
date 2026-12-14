// Recompute from user observations. A household count is not a count of
// available adults. Age ranges supply endpoints, never missing birthdays.
const homeRefs={
 civilianExit:['FBI • Active shooter event quick reference','Leave belongings. Move away if there is a safe path. If unable to leave, seek protection. Call 911 when safe.','https://www.fbi.gov/how-we-can-help-you/active-shooter-safety-resources/active-shooter-event-quick-reference-guide'],
 afterEscape:['US Fire Administration • Family fire safety','Once outside, stay out. Account for everyone and report missing people to firefighters.','https://www.usfa.fema.gov/downloads/pdf/publications/lets_have_fun_with_fire_safety.pdf'],
 familyPlan:['Ready.gov • Family communication plan','Keep children supervised. Agree on a contact who can relay a location and a request for help.','https://www.ready.gov/plan'],
 emergencyCall:['National 911 Program • Calling for help','Give location first. Text to 911 is not available everywhere. A sent message is not confirmation of help.','https://www.911.gov/calling-911/frequently-asked-questions/'],
 feedingPlan:['CDC • Infant feeding in emergencies','Continue breastfeeding if applicable. Ready-to-feed formula needs no mixing water. Never dilute formula.','https://www.cdc.gov/infant-feeding-emergencies-toolkit/php/faqs.html']
};
Object.assign(refs,homeRefs);
// Relate an action to a person or a nearby location. Check each clause
// independently so that an unrelated mention cannot hide a later alarm.
// One insertion, deletion, substitution or adjacent transposition.
// Small closed vocabulary and relation checks limit accidental corrections.
const criticalTerms=['shooting','shooter','gunshots','gunfire','bullets','people','children','family','months','outside','inside','getting','neighborhood','emergency','bleeding','breathing'];
function nearWord(w,k){
 if(w[0]!==k[0]||Math.abs(w.length-k.length)>1)return false;
 let i=0;
 while(i<w.length&&w[i]===k[i])i++;
 if(w.length!==k.length)return w.length>k.length?w.slice(i+1)===k.slice(i):w.slice(i)===k.slice(i+1);
 return w.slice(i+1)===k.slice(i+1)||w[i]===k[i+1]&&w[i+1]===k[i]&&w.slice(i+2)===k.slice(i+2)
}
function emergencyWords(t){
 return t.replace(/\bppl\b/g,'people').replace(/\b[a-z]{5,13}\b/g,w=>{
   if(criticalTerms.includes(w)||/^(?:shouting|shopping|shutting|shocking|shootings|shooters|beating|breeding|hitting|setting|sitting|letting)$/.test(w))return w;
   return criticalTerms.find(k=>nearWord(w,k))||w
 })
}
function immediateViolence(part){
 if(/\b(?:no|never|not|without|false report of|no reports of|no sign of|no evidence of) (?:an? |any )?(?:active shooter|shooting|gunfire|gun shots?|gunshots?|shots fired|shooter)\b/.test(part))return false;
 const c=part.replace(/\b(?:shooting|shot) (?:a |some |the )?(?:video|films?|movie|photos?|pictures?|hoops|stars?|pain|footage)\b/g,'');
 if(/\b(?:nobody|no 1|no one) (?:is |was |has been )?(?:shooting|shot|firing)|\b(?:not|isnt|arent|wasnt|werent) (?:being )?(?:shooting|shot|firing)|\b(?:movie scene|video game|film set|photo shoot|shooting drill|portraits?|vaccination|flu shot|camera crew)\b/.test(c))return false;
 const event=/\b(?:gunfire|gun ?shots?|shots? (?:(?:are|were|being|just|been|have) )*fired|active shooter|opened fire|under fire)\b/.test(c);
 const victim=/\b(?:people|families|kids|children|residents|neighbors|crowd|civilians?|someone|somebody|bystanders?|pedestrians?|us|me|them|him|her|everyone|anyone|folks|passersby|cars?|houses?|homes?|school|family|brother|sister|son|daughter|wife|husband|dad|mom)\b/.test(c);
 const action=/\b(?:shooting|fir(?:ing|ed) (?:at|into|on)|(?:being|been|was|were|got|just|getting|is) shot|shot (?:at|our|my|him|her|me|them))\b/.test(c);
 const local=/\b(?:here|nearby|outside|next door|on (?:our|my|the) (?:street|block)|in (?:our|my) (?:building|neighborhood)|at us|(?:into|at|through) (?:the |my |our )?(?:houses?|buildings?|windows?|apartments?|cars?|homes?|doors?))\b/.test(c);
 const reported=/\b(?:theres|there is|there was|we have|reports? of|reported|ongoing|mass|another) (?:an? )?shooting\b/.test(c)&&!/\b(?:range|sport|lesson|contest|practice|club|match|team|class|game|event|star|drill)\b/.test(c);
 const nearActor=/\b(?:shooters?|gunm[ae]n)\b/.test(c)&&/\b(?:here|outside|nearby|next door|at|inside|by|entered|coming|in|running|attacking)\b/.test(c)&&!/\b(?:range|tournament|sport|competition|team|match|drill)\b/.test(c);
 const impact=/\b(?:bullets?|rounds?)\b/.test(c)&&/\b(?:through|hitting|hit|struck|flying|coming|pierced|shattered)\b/.test(c)&&/\b(?:us|my|our|window|house|building|car|door|wall|home|here)\b/.test(c);
 return reported||nearActor||event||impact||action&&(victim||local)||/\b(?:i|we|they|he|she) (?:was|were|got|has been|have been) shot\b/.test(c)
}
function familyState(events){
 const h={threats:new Set(),objectives:new Set(),ages:[],uncertain:new Set(),history:[],changed:new Set()};
 for(const {text,turn} of events){
  let s=emergencyWords(text).replace(/(\d+)[ -](months?|mos?|years?|yrs?)[ -]old\b/g,'$1 $2 old');
  // Resolve short replies only for an unambiguous, previously asked question.
  const reply=events[turn]?.replyTo;
  if(reply&&/^(?:yes|yeah|yep|no|nope)[.! ]*$/.test(s)){
    const yes=/^y/.test(s);
    const map={escaped:['Someone missing','Everyone got outside'],ready:['No ready to feed formula','We have ready to feed formula'],danger:['We are safe inside','The threat is inside our building'],together:['We are not all together','We are all together'],hurt:['Nobody is injured','Someone is injured'],calls:['Cannot call','We can call now'],inside:['We are outside','We are inside'],exit:['No safe exit','We have a clear exit']};
    if(Object.hasOwn(map,reply))s=map[reply][Number(yes)].toLowerCase()
  }
  if(reply==='adults'&&/^\d+[.! ]*$/.test(s))s=parseInt(s,10)+' adults';
  // Household membership may persist while presence at this scene changes.
  const alone=/\b(?:im|i am) (?:here |now |actually |all )*(?:alone|by myself|on my own)\b(?! (?:with|except))/.test(s)&&!/\b(?:if|not|was|thought|might|maybe)\b/.test(s);
  const joined=/\b(?:with me now|now with me|joined me|back with me|arrived here|we are now together)\b/.test(s);
  if(alone||joined){
    h.aloneNow=alone;h.together=undefined;h.adults=undefined;
    h.history.push({turn,key:'aloneNow',value:alone})
  }
  const replace=/correction|actually|now|update|only|instead|just (?:arrived|left)|i meant|recounted|confirmed/.test(s);
  function set(k,v){
    if(v===undefined)return;
    const old=h[k];
    if(old!=null&&old!==v)h.changed.add(k);
    h[k]=v;h.history.push({turn,key:k,value:v});
  }
  function count(k,match){
    if(!match)return;
    const n=Number(match[1]);
    if(n>999||(!n&&k==='total')){h.uncertain.add(k);return}
    if(h[k]!=null&&n!==h[k]&&!replace)h.uncertain.add(k);
    if(replace)h.uncertain.delete(k);
    set(k,n)
  }
  // Counts after a reported attack are casualties, not household members.
  const group=s.replace(/\b(?:shot|hit|injured|killed|wounded|shooting|attacked|found|saw|hurt|rescuing) (?:at )?\d+ (?:people|persons|kids|children|adults)\b|\b\d+ (?:people|persons|kids|children|adults) (?:(?:were|are|have|been|got|being) )*(?:shot|hit|injured|killed|wounded|missing|hurt)\b/g,' ');
  count('total',group.match(/\b(?:family|household|group|party|team) (?:of |has |is |size )?(\d+)\b/)||group.match(/\b(\d+) (?:of us|people|persons|in (?:our|my) (?:family|group)|total people)\b/)||s.match(/\b(?:we are|were|there are|all) (\d+) (?:here|together|in total|total|inside|outside|at home)\b/));
  count('kids',group.match(/\b(\d+) (?:young |small |little |school age )?(?:children|kids|child|minors|toddlers?|boys|girls|daughters|sons)\b/));
  count('adults',group.match(/\b(\d+) (?:able |available )?(?:adults?|caregivers?|grown ups?)\b/));
  if(/\b(?:our|my|with the) twins\b/.test(group)&&h.kids==null){set('kids',2);set('hasKids',true)}
  if(/only (?:adult|caregiver|parent)|just me (?:and|with)|alone with (?:my|the) (?:kids|children)|no other adult/.test(s))set('adults',1);
  const age=(n,u)=>Number(n)*(/^(mo|month)/.test(u)?1:12);
  const ages=[];
  const range=s.match(/\b(\d+)\s*(months?|mos?|years?|yrs?)?\s*(?:to|through|-)\s*(\d+)\s*(months?|mos?|years?|yrs?)\b/);
  if(range&&/ages?|children|kids|youngest|oldest/.test(s)){
   ages.push(age(range[1],range[2]||range[4]),age(range[3],range[4]));
   h.range=true
  }else{
   for(const m of s.matchAll(/\b(\d+) *(months?|mos?|years?|yrs?)\b(?: old)?/g)){
    const ctx=s.slice(Math.max(0,m.index-25),m.index);
    if(!/old$/.test(m[0])&&!/age[sd]?|infant|baby|youngest|oldest|child|daughter|son/.test(ctx))continue;
    ages.push(age(m[1],m[2]));
   }
   const list=s.match(/\bage[ds]? +((?:\d+ *(?:,|and) *)+\d+)(?!\d| months?| mos?)/);
   if(list)ages.push(...list[1].match(/\d+/g).map(n=>12*Number(n)))
  }
  if(ages.length){
    if(replace&&/age|youngest|months? old/.test(s))h.ages=[];
    h.ages=[...new Set([...h.ages,...ages.filter(n=>n>=0&&n<216)])].sort((a,b)=>a-b);
    if(h.ages.length)set('hasKids',true)
  }
  if(/\b(?:kids|children|toddlers?|child|infants?|baby|babies|newborn|little girl|little boy|young daughter|young son)\b/.test(s))set('hasKids',true);
  if(/\b(?:infants?|baby|babies|newborn|formula fed|breastfed)\b/.test(s))set('baby',true);
  if(/no (?:baby|infant|babies)|(?:baby|infant) (?:is )?not (?:here|with us)/.test(s))set('baby',false);
  if(/no (?:children|kids|minors)|adults only/.test(s)){set('kids',0);set('hasKids',false);set('baby',false);h.ages=[]}
  for(const c of s.split(/[.!?;]|\bbut\b/)){
   const doubt=/might|unsure|rumou?r|someone says|neighbor says|possibly|not sure|heard that/.test(c);
   // Availability, successful contact and verified access are distinct.
   if(!doubt&&/\b(?:have|found|using|got) (?:a |our |my |the )?(?:working|charged) (?:cell |mobile )?phone\b/.test(c)&&!/\b(?:no|dont|do not|havent|wish|if|without)\b/.test(c.split(/working|charged/)[0]))set('handset',true);
   if(!doubt&&/\b(?:phone|handset) (?:is |now |still )*working\b/.test(c))set('handset',true);
   if(/\b(?:phone|handset) (?:is |went |just |has )*(?:dead|died|lost|gone|broken)\b/.test(c))set('handset',false);
   const routeMention=/\b(?:route|path|exit|way out|road)\b/.test(c);
   if(routeMention){
     if(doubt||/\b(?:no|nobody|not|unconfirmed|unclear|dont|hasnt|havent|cant|cannot|unverified|unknown|blocked|closed)\b/.test(c))set('routeStatus','unverified');
     else if(/\b(?:dispatch|officials|authorities)\b/.test(c)&&/\b(?:approved|confirmed|cleared|reopened)\b/.test(c))set('routeStatus','reported');
   }
   const active=c.split(/,|\b(?:then|however)\b/).some(immediateViolence);
   if(active){set('violence',true);set('shooting',true)}
   if(/\b(?:need|want|have|trying|plan|going) to (?:get (?:us |everyone |my family )?out|evacuate|leave|escape)|\b(?:how|should|can|could) (?:do |can |should )?(?:i|we) (?:get out|leave|escape|evacuate)|\b(?:evacuation|escape) route\b/.test(c))set('wantsExit',true);
   const specific=/\b(?:armed|violent|attacking)\b/.test(c)&&/\b(?:mob|crowd|people|group|men|protest\w*|individuals?|strangers?)\b/.test(c);
   if(specific&&!/unarmed|not armed|no armed|no violence/.test(c))set('violence',true);
   if((active||specific||/gunfire|shooting|violence|under attack|riots?|blocked|taken over|took over/.test(c))&&/\b(?:our|my|the|this) (?:street|block|road|neighborhood)|outside (?:my|our|the)|right outside/.test(c))set('street',true);
   const facility=c.match(/\b(police (?:station|department|dept|headquarters)|precinct|hospital|fire station|clinic|shelter|dispatch (?:center|centre))\b/);
   if(facility&&/attacked|attack|closed|overrun|damaged|unreachable|evacuated|on fire|unavailable|shut down|taken over/.test(c)&&!/not (?:under attack|closed)/.test(c))set('facility',facility[1]);
   if(facility&&h.facility===facility[1]&&!doubt&&/officials?|dispatch|confirmed/.test(c)&&/reopened|open again|operating again/.test(c))set('facility',null);
   // Distinguish the speaker's location from the event's location.
   const subject=/\b(?:we|i|were|im|everyone|everybody|our family|the kids|all of us|all \d+ of us)\b/;
   for(const loc of c.split(/,|\b(?:because|while|and|but|where)\b/)){
     const m=loc.match(subject);
     const desc=m?loc.slice(m.index+m[0].length).trim():loc.trim();
     const here=desc.replace(/^(?:(?:are|is|am|still|now|all|just|already|currently|safely|sheltering|together|safe|remaining|waiting|stuck|trapped|standing|sitting|back|staying|taking shelter|made it|ducked|ran|moved|got|went) )+/,'');
     if(/^(?:inside|indoors|home|at home)\b/.test(here)&&!/^inside (?:our|my|the) (?:car|truck|van)/.test(here)||
       m&&/^(?:in|into) (?:our|my|the|a|an) (?:house|apartment|building|home|shop|store|office|school|mall|restaurant|hotel|bedroom|room|library|church|clinic)\b/.test(here))set('place','inside');
     if(/^(?:outdoors|outside|on foot|on the sidewalk)\b/.test(here)&&!/^outside (?:our|the|my) (?:street|building|window)/.test(here))set('place','outside')
   }
   if(/(?:we|i|family|all).{0,16}\bin (?:a|the|our|my) (?:van|car|truck)\b/.test(c))set('place','vehicle');
   if(/(?:inside|entered|entering|in) (?:our|my|the) (?:building|apartment|house|home)/.test(c)&&/intruder|threat|attackers|armed|crowd|violence|they (?:are|got|came)/.test(c)&&!/no (?:one|1|danger|threat)|not inside/.test(c))set('insideDanger',true);
   if(/(?:unsafe|not safe|no longer safe) (?:here|inside|indoors)|(?:they|intruders?|attackers?|crowd) (?:just |have )*(?:entered|got into|came into) (?:the|our|my) (?:house|building|apartment|room)/.test(c)){
     set('insideDanger',true);set('insideSafe',false)
   }else if(!doubt&&/safe inside|no (?:danger|threat|fire) (?:here|inside)|building is safe/.test(c))set('insideSafe',true);
   // One person's escape cannot clear the rest of the household.
   const escaped=/\b(?:made it (?:out|outside)|got (?:out|outside)|escaped|left the (?:building|house)|(?:am|are|is|were|im|now) (?:all |safely |now )*outside)\b/.test(c);
   if(!doubt&&escaped&&!/\b(?:not|never|almost|if|except|trying|before|might|can|need to)\b/.test(c)){
     if(/\b(?:everyone|everybody|we all|all of us|all \d+ of us|whole family|all (?:made it|got|escaped|outside))\b/.test(c)){
       set('place','outside');set('escaped','all');set('together',true)
     }else if(/\b(?:i|im|we|were)\b/.test(c)){set('place','outside');set('escaped','partial')}
   }
   if(/(?:still|back) (?:trapped )?(?:inside|in the building)|(?:son|daughter|baby|child|kids) (?:is |are )?(?:stuck|trapped|left behind)/.test(c)){
     if(h.escaped){set('escaped','partial');set('together',false)}
   }
   if(/\b(?:we|i|everyone|family) (?:are |is |am |went |came )?back inside/.test(c))set('escaped',null);
   if(/(?:all (?:the |my |our |\d+ )?(?:kids|children) (?:are )?here)|(?:everyone|all|we|kids|children).{0,25}(?:accounted for|together|with me|with us)|(?:found|reunited with) (?:my|our|the) (?:son|daughter|child)/.test(c)&&!doubt)set('together',true);
   if(/\b(?:someone missing|missing (?:kid|child)|(?:kid|child|son|daughter|baby|toddler) (?:is )?missing|not (?:all )?together|still separated|cant find (?:our|my|the)|not accounted for)\b/.test(c))set('together',false);
   if(/\b(?:is|are|was|were|got|im|am) (?:badly )?(?:hurt|injured|wounded|bleeding|unresponsive|shot)\b/.test(c))set('unhurt',false);
   if(/(?:nobody|no 1|no one) (?:is )?(?:hurt|injured)|no injuries|everyone is ok/.test(c))set('unhurt',true);
   if(/(?:only adult|only parent|only caregiver)/.test(c))set('solo',true);
   if(/(?:no|without|lost|out of|dont have|cannot use) (?:a |our |the )?(?:working )?(?:vehicle|car|transport|van|fuel)|(?:van|car) (?:is )?(?:broken|dead|wont start)/.test(c))set('vehicle',false);
   else if(!doubt&&/(?:car|van|vehicle) (?:is )?(?:available|works|running|fixed)|have (?:a|our) (?:working )?(?:car|van|vehicle)/.test(c))set('vehicle',true);
   if(/(?:only |using |have |got |found |with |a )?(?:battery |weather |hand crank )?radio\b/.test(c))set('radio',!/no (?:\w+ )?radio|radio (?:is )?(?:dead|broken)/.test(c));
   if(/\b(?:no (?:phone |cell )?(?:signal|service|reception|bars)|(?:cant|cannot|unable to) (?:make (?:a |any )?)?calls?|phones? (?:is |are )?dead|calls? (?:wont|dont|will not) (?:connect|go through)|911 (?:is )?(?:down|unreachable|not answering))\b/.test(c))set('calls',false);
   if(!doubt&&/signal (?:is )?back|can call now|(?:phone|cell|service|signal) (?:is )?restored|calls? (?:work|connect)(?:s|ed)?(?: now)?/.test(c)&&!/no signal|cant call/.test(c))set('calls',true);
   if(/text(?:ing|s)? (?:still )?works?|can (?:only )?text|texts? (?:go through|only)/.test(c))set('sms',true);
   if(/no (?:texts?|sms)|cant text|texts? (?:also )?(?:fail|wont)/.test(c))set('sms',false);
   if(/\b(?:dispatch|911|operator)\b/.test(c)&&/answered|picked up|on the line|connected|sent help/.test(c)&&!doubt&&!/not |never |no 1 |hasnt |havent /.test(c)){set('answered',true);set('calls',true)}
   if(!doubt&&/\b(?:we|i) can call\b/.test(c))set('calls',true);
   if(h.answered&&h.calls===false&&/no (?:service|signal|bars)|lost (?:service|signal)|cant call/.test(c))set('answered',false);
   if(/\b(?:call|line|connection) (?:just |was |has )?(?:dropped|cut off|disconnected|went dead)|\b(?:lost contact with|disconnected from) (?:dispatch|911)\b/.test(c)){
     set('calls',false);set('answered',false)
   }
   if(/(?:no|without|out of|lost|dont have) (?:any )?(?:clean|safe|drinking|bottled|potable) water|water (?:is )?(?:unsafe|contaminated|cut off)/.test(c))set('water',false);
   else if(!doubt&&/have (?:sealed |safe |clean )?(?:bottled|drinking) water|found (?:sealed|bottled) water/.test(c))set('water',true);
   if(/\b(?:breastfeed\w*|breastfed|nursing the baby)\b/.test(c)&&!/not |isnt |cant /.test(c))set('feeding','breast');
   if(/\b(?:formula|formula fed|bottle fed)\b/.test(c)&&!/no formula|not formula/.test(c))set('feeding',/powder/.test(c)?'powder':'formula');
   if(/ready to feed|ready made formula|liquid infant formula/.test(c))set('ready',!/no |without |out of |dont have /.test(c));
   if(/out of (?:baby |infant )?formula|no (?:baby |infant )?formula|formula (?:is )?(?:gone|ran out)/.test(c)){set('feeding','formula');set('ready',false);set('noFeed',true)}
   if(h.ready&&/found|have|got/.test(c))set('noFeed',false);
   if(/wheelchair|(?:uses?|needs?|with) (?:a |my |her |his )?walker|limited mobility|trouble walking|difficulty walking|cannot walk|cant walk|needs help walking/.test(c))set('access',true);
   if(/(?:baby |infant )carrier\b/.test(c))set('carrier',!/no |without |lost /.test(c));
   if(/(?:cant|cannot|unable to) (?:get out|leave|escape)|trapped inside|no way out|only exit (?:is )?blocked|no safe exit|all exits (?:are )?blocked/.test(c))set('noExit',true);
   if(!doubt&&/we have a clear exit|exit is clear|exit (?:is )?now open/.test(c))set('noExit',false);
   if(/(?:street|road|bridge|exit|route|way out).{0,30}(?:blocked|closed|impassable|cut off)|no safe (?:exit|route)/.test(c))set('blocked',true);
   if(!doubt&&/dispatch|authorities|officials|county/.test(c)&&/route|exit|road/.test(c)&&/confirmed open|reopened|now open|safe to use/.test(c))set('blocked',false);
  }
 }
 if(h.insideDanger)h.threats.add('inside');
 if(h.aloneNow&&h.together!==false){
   h.homeRoster={total:h.total,kids:h.kids,ages:h.ages,baby:h.baby};
   h.total=1;h.adults=1;h.kids=0;h.ages=[];h.hasKids=false;h.baby=false;h.uncertain.clear()
 }
 if(h.shooting)h.threats.add('shooting');
 if(h.violence)h.threats.add('violence');
 if(h.wantsExit)h.objectives.add('evacuate');
 if(h.ages[0]<12&&h.baby!==false)h.baby=true;
 if(h.kids>0)h.hasKids=true;
 if(h.total&&h.kids>h.total||h.total&&h.kids!=null&&h.adults!=null&&h.adults+h.kids>h.total)h.uncertain.add('total');
 
 return h
}
function ageWords(n){
 const a=n<12||n%12?n:n/12,unit=n<12||n%12?'month':'year';
 return a+' '+unit+(a!==1?'s':'')
}
// First choose between protection, leaving a dangerous building, and
// requesting rescue. Then allocate care and communications to that choice.
function householdPlan(r){
 const st=r.f.incident,h=st.household,ids=new Set(r.cards.map(c=>c.id)),has=k=>ids.has(k);
 if(!h||!(h.access||has('gasLeak')||has('violence')||h.facility||h.total||h.kids||h.ages.length||h.baby||h.adults||h.hasKids&&h.history.length>1))return null;
 const hostile=has('violence'),street=hostile&&h.street,order=st.order&&!st.orderConflict&&!st.zoneUncertain?st.order:null;
 const smoke=st.indoorFire,escaped=(smoke||has('safe')||h.insideDanger)&&h.escaped,air=has('safe')||has('gasLeak'),escape=smoke||air||h.insideDanger||order==='evacuate';
 const blocked=h.blocked??r.f.risk.blocked;
 const exits=has('trapped')&&st.exitScope!=='partial'||h.noExit;
 const toddler=h.baby,young=h.hasKids||toddler,missing=h.together===false||h.together==null&&has('split');
 const group=h.uncertain.size?'your group':h.total===2?'both of you':h.total===1?'yourself':h.total?'all '+h.total+' of you':'everyone';
 const kids=h.uncertain.size?'the children':h.kids?(h.kids===1?'1 child':h.kids+' children'):'the children';
 const ageText=h.ages.length>1?(h.range?ageWords(h.ages[0])+' to '+ageWords(h.ages.at(-1)):h.ages.map(ageWords).join(', ')):h.ages.length?ageWords(h.ages[0]):'';
 const baby=h.ages[0]<12?'the '+h.ages[0]+'-month-old':'the baby';
 const contact=r.urgent||hostile||missing;
 const actions=[],questions=[],used=new Set(),refsToAdd=new Set(['familyPlan']);
 const use=(id,line)=>{if(line)actions.push({id,line});used.add(id)};
 let opening='';
 if(hostile){
  const unsafe=street?'the affected street':'the area of violence';
  if(escaped){
   opening='Stay away from '+unsafe+'. Do not go back into the unsafe building.';
  }else if(escape){
   opening=exits?'The building may be unsafe and the way out is blocked. Tell rescuers your exact room and what blocks you.':
    'Conditions have changed. Staying here may be unsafe. Use only an exit away from '+unsafe+' and any other immediate danger. If there is no safe path, request rescue at your exact location.';
  }else if(h.place==='outside'||h.place==='vehicle'){
   opening='Keep away from '+unsafe+'. If safely reachable, get '+group+' into a nearby safe building without crossing the danger. Do not return for supplies.';
  }else if(h.place==='inside'||h.insideSafe){
   opening='If the building is still safe, keep '+group+' inside, away from windows and '+unsafe+'. Do not go outside to investigate.';
  }else{
   opening='Keep '+group+' away from '+unsafe+'. If you are safe indoors, stay inside away from windows. If outside, seek a safe building without crossing the danger.';
  }
  if(h.threats.has('shooting')){
   refsToAdd.add('civilianExit');
   opening='Active shooting reported. '+opening;
  }
  if(!escaped&&!escape&&h.noExit){
   opening=(h.shooting?'Active shooting reported. ':'')+'Keep '+group+' away from '+unsafe+'. Do not force a blocked exit. Seek protection where you are if safe and tell rescuers exactly where you are trapped.'
  }else if(!escaped&&!escape&&(h.wantsExit||h.shooting)&&!has('flood')&&order!=='shelter'){
   opening=(h.shooting?'Active shooting reported. ':'')+
     'Move '+group+' away from '+unsafe+' only if you have a clear, safe way out. Leave belongings behind. '+
     (h.place==='outside'||h.place==='vehicle'?'If the way is blocked, seek nearby protection without crossing the danger.':
      'If there is no safe way out, stay in a safe room away from windows.'+(h.place?'':' If outside, seek nearby protection.'))
  }
  
  if(!escaped&&!escape&&!h.noExit&&!has('flood')&&h.routeStatus==='unverified'&&(h.place==='inside'||h.insideSafe)){
    opening=(h.shooting?'Active shooting reported. ':'')+'No safe route is confirmed. If the building remains safe, keep '+group+' inside away from windows. Do not go out to check the route. If danger reaches you, leave belongings and move away only along a clear, safe path.'
  }
  if(!escaped&&!escape&&has('flood'))opening=(h.shooting?'Active shooting reported. ':'')+'Keep '+group+' away from both the water and '+unsafe+'. Do not stay in rising water.';
  if(order==='shelter'&&!escape)opening+=' Follow the current shelter order for your address.';
  if(order==='evacuate')opening+=' Confirm an alternative with dispatch if the ordered route would take you through danger.';
  used.add('violence')
 }
 // Keep independent safety constraints. Never let the family summary bury
 // a blocked exit, contamination, urgent medical action or other hazard.
 if(h.aloneNow&&h.homeRoster?.kids)use('remoteFamily','You report being alone now. Confirm the children are safe with their caregiver by phone when safe. Do not cross danger to reunite.');
 if(escaped&&smoke){
   refsToAdd.add('afterEscape');
   used.add('trapped');
   use('fire','Stay outside the burning building. '+(escaped==='all'&&!missing?'Count everyone again at a safe meeting place.':'Tell firefighters immediately who might still be inside and their last known location. Do not reenter.'));
   if(!h.access&&h.vehicle!==false)used.add('route')
 }
 for(const c of displayActions(r)){
   if((tierOf(c.id)>1&&!['poison','exposure','doubleDose'].includes(c.id))||used.has(c.id))continue;
   if(c.id==='fire'&&hostile&&!smoke&&/evacuat/.test(r.f.text)&&!/wildfire|brush fire|forest fire/.test(r.f.text)){used.add(c.id);continue}
   if(c.id==='fire'&&has('trapped')){use('fire',c.lines[0]);continue}
   use(c.id,c.lines.join(' '))
 }
 if(h.unhurt===false&&!has('injury')&&!has('unresponsive')&&!has('bleed'))use('injuryCheck','Tell 911 about the injury. Check responsiveness, normal breathing and severe bleeding now if safe. Follow dispatcher instructions.');
 if(missing)use('split','Someone is unaccounted for. Tell emergency services who is missing, their age and last known location. Keep the others together. Do not go into danger to search.');
 if(h.together===true)used.add('split');
 if(st.exitScope==='partial'&&smoke&&!escaped)use('unverifiedExit','One exit is affected. Use another only if it is clear of all hazards. If none is safe, tell rescuers your room and floor.');
 if(h.access&&!young)use('care','Report mobility needs and request accessible help. Do not rely on stairs or routes you cannot use.');
 if(contact&&!has('gasLeak')){
   if(h.facility)used.add('facility');
   refsToAdd.add('emergencyCall');
   const channel=h.handset===false||h.calls===false||r.f.noCall;
   const affected=h.facility?'Avoid the affected '+h.facility+'. '+(/police|precinct/.test(h.facility)&&!h.answered?'Dispatch may still work. ':''):'';
   const relay='Ask a trusted contact to relay your location, '+(h.total&&!h.uncertain.size?(h.total===1?'1 person':h.total+' people'):'your headcount')+(toddler?' including an infant':'')+' and your needs. Confirm receipt.';
   let call=h.answered?'You reached dispatch. Give 911 any changes and follow their instructions.':
     (channel?'A call may fail. Try 911 from safety if possible. ':'Call 911 when safe. Give your location first. ')+
     (h.sms===false?'If you can safely reach another phone, ask for a call from there.':
     'If speaking is unsafe, text 911 where supported and connected. ')+
     (h.sms||!channel?'If that fails, '+relay[0].toLowerCase()+relay.slice(1):
     'Use an available emergency SOS device or another working connection if safe. '+relay);
   if(channel&&!h.answered)call+=' Do not assume a message got through.';
      if(h.objectives.has('evacuate')&&!escaped)call+=' Ask dispatch for a safe way out. I can’t verify a route or guarantee you won’t be seen.';
   if(h.handset&&!h.answered&&!channel)call='Use the phone you have when safe. '+call;
   if(hostile&&h.routeStatus==='unverified'&&!h.objectives.has('evacuate'))call+=' Ask dispatch about a safe route and report any changes.';
   if(h.radio)call+=' Listen to your radio for official updates.';
   use('nocall',affected+call);used.add('network')
 }
 if(h.uncertain.size)questions.push('The household counts conflict. How many people, children and available adults are with you right now?');
 if(young&&has('gasLeak')){use('care','Keep '+kids+' with an adult. Do not delay leaving for supplies.')}else if(young&&!contact&&has('poison')){used.add('care')}else if(young&&(missing||escaped==='partial')){
   use('care','Keep children who are with you supervised. Tell responders about '+kids+(ageText?' ('+ageText+')':'')+' and who may need help.');
 }else if(young){
   let line=h.together?'Stay together. ':'Count everyone now. ';
   line+='Keep '+kids+(ageText?' ('+ageText+')':'')+' with you. ';
   const connected=h.answered,canCall=h.calls!==false&&!r.f.noCall;
   const coordinate=connected?'stay in contact with dispatch':canCall&&contact?'call':'check who needs help';
   if(h.adults===1)line+='As the only available adult, keep the children together while you '+coordinate+'. Do not send a child for help.';
   else if(h.adults>=2)line+='Have one adult supervise '+(toddler?baby:'the children')+' while another checks the headcount'+(connected?' and updates dispatch.':canCall&&contact?' and calls for help.':'.');
   else line+=(toddler?'An adult should carry '+baby+'. ':'')+'If another adult is there, ask them to '+coordinate+' while you supervise.';
   if(toddler&&h.adults===1&&(air||smoke))line+=' Tell responders about '+baby+'.';
   if(h.ages.at(-1)>=48&&toddler)line+=' Ask the older child to stay beside you.'+(h.adults?' An adult should carry the baby.':'');
   if((!hostile||escape)&&h.total&&!h.uncertain.size)line='Account for '+group+'. '+line;
   use('care',line)
 }else if(!h.aloneNow&&h.total&&!h.uncertain.size)use('headcount','Account for '+group+' and check for injuries before any move.');
 if(toddler&&(air||smoke)&&!missing&&h.feeding==='breast'&&!['unresponsive','birthbreath','airway','exposure','unclear','shock'].some(has)){refsToAdd.add('feedingPlan');use('feeding','Prioritize immediate safety. Resume breastfeeding once you and '+baby+' are safe.')}
 if(toddler&&!air&&!smoke&&!missing&&escaped!=='partial'&&!['unresponsive','birthbreath','airway','exposure','unclear','shock'].some(has)){
   refsToAdd.add('feedingPlan');
   let need='For '+baby+', '+(h.carrier?'Use your infant carrier as directed if movement is necessary. ':h.carrier===false?'Plan who can safely carry the baby. ':'');
   if(h.noFeed)need+='Tell responders you need infant formula now. Do not improvise a substitute.';
   else if(h.feeding==='breast')need+='Continue breastfeeding as usual if safe.';
   else if(h.ready)need+='Use the sealed ready-to-feed formula as directed. Do not add water.';
   else if(h.feeding||h.water===false||st.waterBan||st.unsafeWater)
     need+=(h.water===false||st.waterBan||st.unsafeWater?'Do not mix formula with unsafe water. ':'')+(h.ready===false?'Request safe feeding supplies from responders. ':'For formula feeding, use ready-to-feed formula if available. Never dilute formula. ');
   else need+='Keep usual feeds and diapers close if within reach. Never delay leaving danger to pack.';
   use('feeding',need.replace(/, ([A-Z])/,(_,c)=>', '+c.toLowerCase()))
 }
 if(h.access||h.vehicle===false||blocked&&!escaped){
   const lines=[];
   if(blocked&&!escaped&&!has('trapped'))lines.push('Do not use the reported blocked route.');
   if(h.vehicle===false)lines.push('Do not count on driving.');
   if(h.access&&young)lines.push('Tell dispatch about mobility needs and request accessible assistance.');
   else if(!h.access&&!has('trapped'))lines.push('If you must leave and have no safe transport, request pickup at a location confirmed safe by responders.');
   if(lines.length)use('route',lines.join(' '));else used.add('route')
 }else if(h.vehicle&&hostile)use('route','A vehicle does not make the street safe. Use it only if departure is necessary and the route is confirmed safe.');
 if(h.blocked===false)used.add('route');
 if(young&&!air&&(r.f.powerless||st.power==='restored'))use('powerState',r.f.powerless?'With power out, check any essential medical equipment and backup power. Use a flashlight, not an open flame.':'Power is reported back. Confirm essential equipment works.');
 if(h.water===false&&(!toddler||h.feeding==='breast'))use('waterState','Keep suspect water out of drinking and food preparation. Ask for a safe supply for the group.');
 else if(h.water===true&&!st.waterBan)use('waterState','Keep your sealed drinking water accessible. Check how much is left before relying on it.');
 if(st.resources.stock&&st.resources.rate&&!has('poison')&&!has('advisory')){
   const supply=supplyDecision(st,r.f.text);
   if(supply?.mode==='coverage')use('waterEstimate',supply.volume+' usable US gallons at '+supply.rate+' gallons per day for the whole group cover '+supply.days+' full days. Recheck after a loss.')
 }else if(st.resources.invalidated!=null&&st.resources.rate)use('waterEstimate','Discard the earlier water estimate. Measure what remains before recalculating.');
 if(!h.uncertain.size){
   if(st.outside&&air)questions.push('Is anyone outside ill or having trouble breathing?');
   if(escaped==='partial'&&!missing)questions.push('Is everyone outside and accounted for?');
   if(missing)questions.push('Who is missing and where were they last seen?');
   if(h.unhurt===false&&!has('unresponsive')&&!has('birthbreath')&&!has('airway')&&!has('bleed'))questions.push('What injury can you see, and is the person awake and breathing normally?');
   if(hostile&&!h.place&&!escape&&!h.insideSafe)questions.push('Are you inside a building right now?');
   else if(escape&&!st.outside&&h.place!=='outside'&&!exits)questions.push('Is there an exit clear of the immediate hazards?');
   if(hostile&&h.routeStatus==='unverified'&&!escape&&!h.insideSafe&&h.place==='inside')questions.push('Has the danger reached your building?');
   if(contact&&young&&h.together==null&&!missing)questions.push('Are '+(h.kids===1?'you and the child':h.kids?'all '+kids:'all the children')+' accounted for?');
   if(hostile&&h.place==='inside'&&!escape&&!h.insideSafe)questions.push('Has the danger reached your building?');
   if(contact&&h.unhurt==null&&!has('injury')&&!has('unresponsive')&&!has('bleed'))questions.push('Is anyone hurt or having trouble breathing?');
   if(contact&&young&&h.adults==null)questions.push('How many adults are available to help with the children?');
   if(contact&&!h.answered&&h.calls==null)questions.push('Can you safely reach 911 by voice or text?');
   if(toddler&&h.feeding&&h.feeding!=='breast'&&h.water===false&&h.ready==null)questions.push('Do you have sealed ready-to-feed formula available?');
   if(toddler&&!h.feeding)questions.push('How is the baby fed, and do you have what you need for the next feed?');
 }
 if(!opening&&!actions.length)return null;
 // Keep supervision in view on small screens after any lifesaving steps.
 const care=actions.findIndex(a=>a.id==='care'),call=actions.findIndex(a=>a.id==='nocall');
 if(call>=0&&care>call&&!missing&&!h.facility&&!h.noExit&&!h.answered&&h.calls!==false)
    actions.splice(call,0,...actions.splice(care,1));
 const q=questions[0]||'';
 const pending=/ready-to-feed formula/.test(q)?'ready':/everyone outside/.test(q)?'escaped':/danger reached/.test(q)?'danger':/inside a building/.test(q)?'inside':/accounted for/.test(q)?'together':/anyone hurt/.test(q)?'hurt':/many adults/.test(q)?'adults':/reach 911/.test(q)?'calls':/an exit clear/.test(q)?'exit':'';
 return {opening,actions,questions:questions.slice(0,1),pending,used,refs:[...refsToAdd]}
}
function renderHousehold(r,p){
 const result=['<section class="familyReply">'];
 if(p.used.has('gasLeak'))result.push('<div class="callout triage">Possible gas leak. Leave the area before using a phone. Call 911 from well away.</div>');
 else if(r.urgent)result.push('<div class="callout triage">'+(r.f.incident.household.answered?'Update dispatch with any changes.':'US emergency · Contact 911 when safe.')+' STRIX cannot send help.</div>');
 for(const line of r.lead||[])result.push('<strong>'+esc(line)+'</strong>');
 if(p.opening)result.push('<p class="firstMove" data-rule="violence">'+esc(p.opening)+'</p>');
 result.push('<ol>');
 for(const {id,line} of p.actions)result.push('<li data-rule="'+id+'">'+esc(line)+'</li>');
 for(const c of r.cards)if(!p.used.has(c.id))result.push('<li data-rule="'+c.id+'">'+esc(c.lines.join(' '))+'</li>');
 result.push('</ol>');
 const ask=[...r.f.incident.unknown.filter(x=>!Object.values(topicPrompts).includes(x)),...p.questions].slice(0,2);
 if(ask.length){
    const key=ask.length===1&&ask[0]===p.questions[0]?p.pending:'';
    const choices={escaped:['Yes','No'],ready:['Yes','No'],danger:['Yes','No'],inside:['Inside','Outside'],together:['All together','Someone missing'],calls:['Calls work','No signal'],hurt:['Someone is hurt','No injuries']};
    const buttons=(choices[key]||[]).map(label=>btn('reply',label,'tiny',label)).join('');
    result.push('<div class="nextAsk" data-ask="'+key+'"><b>Tell me next</b><p>'+esc(ask.join(' '))+'</p>'+(buttons?'<div class="row">'+buttons+'</div>':'')+'</div>')
 }
 return result.join('')+'</section>'
}
