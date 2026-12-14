// Offline decision support. The text matcher never decides quantities or alters stored inventory.
const refs={
 water:['CDC • Emergency water supply','Plan at least 1 US gallon per person each day for drinking and other basic uses. Add for heat, illness, pregnancy and pets.','https://www.cdc.gov/water-emergency/about/how-to-create-and-store-an-emergency-water-supply.html'],
 fema:['FEMA • Emergency supply checklist','The emergency kit checklist also allows one gallon per person per day. Longer planning horizons here are arithmetic extensions of the daily minimum.','https://www.ready.gov/sites/default/files/documents/files/checklist3.pdf'],
 oregon:['Oregon OEM • Be 2 Weeks Ready, p. 65','Local planning also accounts for cleanup, activity, diet, pets, medical needs and climate.','https://www.oregon.gov/oem/Documents/B2WR-Complete-Tool-Kit-EN.pdf#page=65'],
 boil:['CDC • Make water safe','Cloudiness needs settling or straining. Boiling addresses germs only. Above 6,500 ft use three minutes instead of one.','https://www.cdc.gov/water-emergency/about/'],
 infant:['CDC • Infant feeding in emergencies','Ready-to-feed formula needs no mixing water. Never dilute formula to stretch supplies.','https://www.cdc.gov/infant-feeding-emergencies-toolkit/php/faqs.html'],
 heat:['CDC / NIOSH • Heat illnesses','Confusion and collapse in high heat warrant emergency help and immediate cooling.','https://www.cdc.gov/niosh/heat-stress/about/illnesses.html'],
 cold:['CDC • Hypothermia','Wet clothes and cold increase heat loss. Shelter, dry layers and gentle warming of the trunk are priorities.','https://www.cdc.gov/winter-weather/prevention/index.html'],
 lightning:['National Weather Service • Lightning','A tent or tree is inadequate shelter. A substantial building or enclosed hardtop vehicle offers protection.','https://www.weather.gov/safety/lightning-safety-overview'],
 flood:['National Weather Service • Flash floods','Move to higher ground and stay out of flooded roads and moving water.','https://www.weather.gov/pub/pnsfloodsafety'],
 lost:['National Park Service • Outdoor emergency plan','Remaining findable is important unless staying where you are is dangerous.','https://www.nps.gov/articles/gtgemergencyplan.htm'],
 food:['FDA • Calories on the Nutrition Facts label','2,000 calories is a label reference. Actual needs vary. Use daily values suited to each person.','https://www.fda.gov/food/nutrition-facts-label/calories-nutrition-facts-label']
};
function dayOK(s){
 if(!/^(19|20|21)\d\d-\d\d-\d\d$/.test(s))return false;
 const d=new Date(s+'T00:00:00Z');return Number.isFinite(+d)&&d.toISOString().slice(0,10)===s
}
function endMonth(s,m){
 let [y,n,d]=s.split('-').map(Number);
 return new Date(Date.UTC(y,n-1+m,Math.min(d,new Date(Date.UTC(y,n+m,0)).getUTCDate()))).toISOString().slice(0,10)
}
function humanWords(q){
 let t=q.toLowerCase().slice(0,12000).replace(/\b(?:an?|one) (adult|parent|child|kid|baby|infant|newborn|teen|toddler|son|daughter)\b/g,'1 $1').replace(/[’']/g,'').replace(/\b(\d{1,3}),(\d{3})\b/g,'$1$2').replace(/(\d)[- ](day|month|week|person|gallon)/g,'$1 $2').replace(/(\w)-(?=\w)/g,(s,c)=>/\d/.test(c)?s:c+' ');
 const nums='zero one two three four five six seven eight nine ten eleven twelve thirteen fourteen fifteen sixteen seventeen eighteen nineteen'.split(' '),tens='zero ten twenty thirty forty fifty sixty seventy eighty ninety'.split(' ');
 t=t.replace(/\b(?:twenty|thirty|forty|fifty|sixty|seventy|eighty|ninety)(?: (?:one|two|three|four|five|six|seven|eight|nine))?\b/g,a=>{let [b,c]=a.split(' ');return tens.indexOf(b)*10+(c?nums.indexOf(c):0)});
 return t.replace(/\b[a-z]+\b/g,w=>nums.includes(w)?String(nums.indexOf(w)):w).replace(/\b(?:a|an)\s+(day|week|month|year)\b/g,'1 $1').replace(/\s+/g,' ').trim()
}
function facts(q,opts={}){
 let t=humanWords(q),a={text:t,hot:/\b(hot|desert|heat|heatwave|heat wave|scorching|arid)\b/.test(t)||opts.climate==='hot',cold:/\b(snow|cold|chilled|hypothermia|blizzard|shivering|freezing|frost|ice storm|winter)\b/.test(t)||opts.climate==='cold',
 infant:/\b(baby|babies|newborns?|infants?|formula)\b/.test(t),infantInGroup:!!opts.infant,
 young:/\b(toddler|kids?|child|children|boy|girl)\b/.test(t),pets:/\b(pets?|cats?|dogs?|animals?)\b/.test(t)&&!/\bno pets?\b/.test(t)||!!opts.pets,
 extra:/\b(pregnan\w*|sick|ill|nursing|strenuous|elderly|seniors?|hiking|climbing|altitude|mountains?)\b/.test(t),
 exposed:/\b(ridge|peak|summit|treeline|mountain\w*)\b/.test(t)||opts.land==='high',
 canyon:/\b(canyon|gully|ravine|wash|creek bed|low ground)\b/.test(t)||opts.land==='low',
 powerless:/\b((?:no|without) (power|electricity|electric)|power (is )?(out|off|failure)|blackout|outage)\b/.test(t.replace(/(?:communications?|phone|network|cell|comms) (?:outage|blackout)/g,''))||!!opts.powerless,
 noCall:/\b(no (cell|service|signal|reception|phone|coverage|bars|way to call)|cant call|without (cell|signal|phone)|off grid)\b/.test(t)||/cannot call|phone (?:is )?dead/.test(t)||!!opts.noCall,
 noHeat:/\b(no (heat source|stove|firewood|pot|fuel|fire|burner|gas to boil|way to boil)|without (a )?(stove|pot|fire|fuel)|cant boil|cannot boil|unable to boil)\b/.test(t)||!!opts.noHeat};
 let temp=t.match(/(-?\d+(?:\.\d+)?)\s*°?\s*(?:degrees?\s*)?(f|c|fahrenheit|celsius)\b/);
 if(temp){let f=+temp[1]*(temp[2].startsWith('c')?1.8:1)+(temp[2].startsWith('c')?32:0);a.hot||=f>=90;a.cold||=f<=40}
 let alt=t.match(/\b(\d+(?:\.\d+)?)\s*(ft|feet|foot|meters?|metres?|m)\b/);
 a.elev=alt?+alt[1]*(alt[2][0]==='m'?1/.3048:1):opts.elev==null?null:Number(opts.elev);
 if(a.elev!=null&&a.elev>6500)a.exposed=true;
 return a
}
// Keep dates in UTC calendar days, independent of daylight saving time.
function parseWater(q,now=today(),house=null){
 let t=humanWords(q),issues=[],heads=null,duration=null,quantity=null,unit='day',rate=1,start=now;
 let dates=t.match(/\b\d{4}-\d\d-\d\d\b/g)||[];
 if(dates.length){if(!dates.every(dayOK)||dates.length>2)issues.push('Check the dates. Use YYYY-MM-DD.');else start=dates[0]}
 let rest=t.replace(/\b\d{4}-\d\d-\d\d\b/g,' ');
 if(/\b(?:jan(?:uary)?|feb(?:ruary)?|march|april|may \d|june|july|august|sept?\.?|september|october|november|december|tomorrow|next month)\b|\d\/\d/.test(rest))issues.push('Enter start and end dates as YYYY-MM-DD or use the date controls.');
 if(/(?:^|\s)-\s*\d|\d\s*(?:-|to|or)\s*\d|\bhalf\b|\b(?:hundred|thousand|dozen)\b|\b\d+\.\d+\s*(?:people|adults?|kids?|children|persons?|days?|weeks?|months?)\b/.test(rest))issues.push('Use one exact head count and one whole duration. Check ranges, fractions and negative numbers.');
 let explicit=[...rest.matchAll(/\b(?:family|group|party|household|crew|team)\s+(?:of\s+)?(\d+)\b|\b(\d+)\s*(?:people|persons?|of us|members?|humans?)\b/g)].map(m=>+(m[1]||m[2]));
 let groups=[...rest.matchAll(/\b(\d+)\s*(?:adults?|parents?|child(?:ren)?|kids?|babies|baby|infants?|newborns?|sons?|daughters?|toddlers?|seniors?|teens?)\b/g)].map(m=>+m[1]);
 if(explicit.length>1||explicit.length&&groups.length&&groups.reduce((a,b)=>a+b,0)!==explicit[0])issues.push('Multiple or conflicting group counts. Enter one total including children and infants.');
 if(explicit.length)heads=explicit[0];else if(groups.length)heads=groups.reduce((a,b)=>a+b,0);
 else if(/\b(just me|myself alone|only me|me alone)\b/.test(rest))heads=1;
 else{let m=rest.match(/\bfor\s+(\d+)\s+(?:of us|for|over|during|living|in a)\b/);if(m)heads=+m[1]}
 if(/\b(and me|plus me|myself and|(?:my|our) (?:son|daughter|newborn|infant|toddler|baby|kids|children|parents|family members)|me and|and (?:my|an? (?:baby|infant|adult|child))|plus (?:my|an? |the )|my (?:wife|husband|spouse) and)\b/.test(rest))issues.push('Please confirm the total number of people, including yourself.');
 if(/\b(?:year|month|week|day)s? old\b/.test(rest))issues.push('An age could be read as a duration. Confirm the actual planning period below.');
 if(/quarter (?:year|of a year)|fortnight|season|all summer|all winter/.test(rest))issues.push('Confirm the planning period as a number of days, weeks or months.');
 let periods=[...rest.matchAll(/\b(\d+)\s*(days?|weeks?|months?|years?|wks?|mos?|yrs?)\b/g)];
 if(periods.length>1||periods.length&&dates.length===2)issues.push('I found more than one duration. Confirm a single period.');
 if(periods.length){let m=periods[0];quantity=+m[1];unit=({w:'week',m:'month',y:'year',d:'day'})[m[2][0]]}
 if(dates.length===2&&dates.every(dayOK)){quantity=diff(dates[1],dates[0]);unit='day'}
 if(/\b(?:family|group|household) (?:of )?\d+\.\d+|(?:^|\s)\.\d+\s*(?:gal|l\b)|\b\d+\s*(?:adults?|children|kids?) and (?:baby|infant|child)\b/.test(rest))issues.push('Confirm the quantities. Write fractions as decimals with a leading zero.');
 let foundRate=false;
 let clean=rest.replace(/\b(\d+(?:\.\d+)?)\s*(?:us\s*)?(?:gallons?|gals?)\s*(?:(?:per|a|\/|each)\s*(?:person|adult|head)(?:\s*(?:per|a|\/|each)\s*day)?|(?:per|a|\/)\s*day\s*(?:per|a|\/)\s*person)\b/g,(_,r)=>{if(foundRate)issues.push('Please confirm one daily rate.');foundRate=true;rate=+r;return ' '});
 let volumes=[...clean.matchAll(/\b(\d+(?:\.\d+)?)\s*(?:us\s*)?(gallons?|gals?|liters?|litres?|l)\b/g)];
 let stock=null;
 if(/\b(?:per|each) (?:month|day|week|person)\b/.test(clean))issues.push('Is that amount for each person or the entire household? Confirm the total below.');
 if(/\b(?:in|over|for) (?:a few|several|some|a couple of)\b/.test(clean))issues.push('Enter the exact number of days.');

 if(/\b(?:fuel|diesel|gasoline|chemical|bleach|seawater|salt water|contaminated|dirty|unsafe|spoiled)\b/.test(clean))issues.push('Exclude suspect supplies before calculating.');
 if(volumes.length>1||/\b(oz|ounces?|ml|bottles?|cases?|packs?|jugs?|containers?|imperial|uk)\b|\d\s*[×x]\s*\d|(?:gallons?|gal|liters?)\s*(?:\/|a |per |each )\s*(?:day|week|month|person)\b/.test(clean)){
   issues.push('Confirm the combined amount in US gallons. Use Supplies for cases, bottles or mixed units.');
 }else if(volumes.length){let m=volumes[0];stock=+m[1]/(m[2][0]==='l'?3.785411784:1)}
 if(/\b(?:water|gallons?)\s+(?:is )?(?:unsafe|poisoned|contaminated)|\b(?:contamination|unusable|greywater|graywater|sewage|saltwater|ocean water)\b/.test(t))issues.push('Only count usable safe water. Confirm a safe amount first.');
 let saved=false;
 if(house&&/\b(my|our|saved|on hand|shelf|stored)\b/.test(t)){
    if(heads===null&&!groups.length){heads=house.heads;saved=true}
    if(quantity===null&&dates.length!==2){quantity=house.days;saved=true}
 }
 if(heads===null)issues.push('How many people, including children and infants?');
 if(quantity===null&&stock===null)issues.push('For how long? Enter days, weeks, months, or two dates.');
 return {heads,quantity,unit,start,rate,stock,issues,saved}
}
function solveWater(p){
 if(p.issues?.length)throw Error('Unresolved input conflict.');
 let {heads,quantity,unit,start,rate=1,stock,extra=0}=p;
 if(!Number.isInteger(heads)||heads<1||heads>10000)throw Error('Enter 1–10,000 people.');
 if(!dayOK(start))throw Error('Enter a valid start date.');
 if(quantity!==null&&(!Number.isInteger(quantity)||quantity<1||quantity>3650))throw Error('Enter a positive whole period up to 3,650 days.');
 if(!['month','day','week','year'].includes(unit)||!(extra>=0&&extra<=10000&&rate>=0&&rate<=100)||!Number.isFinite(extra)||!Number.isFinite(rate))throw Error('Check daily amounts.');
 if(stock!==null&&(!Number.isFinite(stock)||stock<0||stock>1e9))throw Error('Check available water.');
 if(quantity===null&&stock===null)throw Error('Enter a planning period or safe water on hand.');
 if([rate,extra].some(n=>Math.abs(n*1000-Math.round(n*1000))>1e-7))throw Error('Use up to three decimal places for daily amounts.');
 let end=quantity===null?null:unit==='day'||unit==='week'?plus(start,quantity*(unit==='week'?7:1)):endMonth(start,quantity*(unit==='year'?12:1));
 let days=end===null?null:diff(end,start);
 if(end!==null&&(!dayOK(end)||days<1||days>3650))throw Error('Choose a period of 1–3,650 days.');
 let below=rate<1,per=Math.max(1,rate),daily=(heads*Math.round(per*1000)+Math.round(extra*1000))/1000,base=days===null?null:heads*days;
 let goal=days===null?null:Math.round(daily*1000)*days/1000;
 let balance=stock===null||days===null?null:Math.max(0,goal-stock),complete=stock===null?null:Math.floor(stock/daily+1e-10);
 let result={heads,days,per,daily,base,goal,stock,balance,complete,start,end,extra,below};
 if(!verifyWater(result))throw Error('Cross-check failed. Recheck the values before using this estimate.');
 return result
}
function verifyWater(r){
 let eq=(a,b)=>Number.isFinite(a)&&Number.isFinite(b)&&Math.abs(a-b)<1e-6;
 if(!Number.isInteger(r.heads)||r.heads<1||!dayOK(r.start)||r.days!==null&&(!Number.isInteger(r.days)||r.days<1||!dayOK(r.end))||r.stock!==null&&(!Number.isFinite(r.stock)||r.stock<0))return false;
 if(r.daily<r.heads||r.per<1||r.extra<0||!eq(r.daily,r.per*r.heads+r.extra))return false;
 if(r.days!==null){
  let day=86400000;
  if(!eq(Date.parse(r.start)/day+r.days,Date.parse(r.end)/day)||r.goal<r.base||!eq(r.base/r.heads,r.days))return false;
  if(!eq(r.goal-r.extra*r.days,r.base*r.per))return false;
  if(r.stock!==null&&!eq(r.balance+Math.min(r.goal,r.stock),r.goal))return false;
 }
 if(r.stock!==null&&(!Number.isInteger(r.complete)||r.complete*r.daily>r.stock+1e-6||(r.complete+1)*r.daily<=r.stock-1e-6))return false;
 return true
}

refs.cloth=['MedlinePlus • Bleeding','Direct pressure with a clean cloth is an option for external bleeding. Avoid pressing on an embedded object.','https://medlineplus.gov/ency/article/000045.htm'];
refs.heatFirst=['CDC • Heat emergencies','Call for emergency help and cool a suspected heat stroke victim. Do not give drinks.','https://www.cdc.gov/extreme-heat/media/pdf/Heat_Related_Illness.pdf'];
const guardIDs=new Set(['safe','evacuate','poison','unresponsive','flood','fire','lightning','bleed','hypothermia','heat','traffic','airway','trauma','temperatureConflict','delivery','source','nocall','unclear','lost','power','coldfood','burn','nuclear']);
// Only remove the non-person event. A second collapse or symptom in the
// same report must still reach the heat rule.
function possibleCollapse(text){
 if(!text.includes('collaps'))return false;
 const other=/\b(?:economic|financial|political|societal|structural|infrastructure|government|economy|market|supply chain|grid|internet|network|communications?|comms|phone|cell|bank|bridge|road|tunnel|building|house|roof|wall|dam|floor|ceiling|tower|structure|power|system|shelter|tent)s?\s+(?:(?:has|have|had|is|are|was|were|just|partially|completely|suddenly|now|already|may|might|could)\s+)*collaps(?:e[ds]?|ing)\b/g;
 const reversed=/\bcollapsed (?:bridge|road|tunnel|building|house|roof|wall|dam|floor|ceiling|tower|structure|grid|network|economy|shelter|tent)s?\b/g;
 return /\bcollaps(?:e[ds]?|ing)\b/.test(text.replace(other,' ').replace(reversed,' '))
}
// Emergency preflight is independent of intent scoring, search and guides.
// Pass the same state to synthesis or the restricted safety path. Never
// turn a failed action check into denial that the reported danger exists.
function scenario(q,opt={}){
 const turns=opt.turns?.length?opt.turns:[{text:q}];
 const scan=opt.turns||/\b(?:family|household|armed|police|adults|caregivers|ages|sho\w{1,8}|gun\w*|bul\w+|rounds?|fir(?:e|ing|ed)|violence)\b/i.test(q);
 const h=scan?familyState(turns.map((row,turn)=>({turn,text:humanWords(row.text),replyTo:row.replyTo}))):null;
 if(!h?.violence)return decideScenario(q,opt,h);
 let answer;
 try{answer=decideScenario(q,opt,h)}
 catch(error){console.warn('Emergency plan limited',error.name)}
 if(answer?.mode==='safety'&&answer.urgent&&answer.household?.used.has('violence'))return answer;
 return protectiveMinimum(h,turns,opt)
}
function protectiveMinimum(h,turns,opt){
 const text=turns.map(row=>humanWords(row.text)).join('. ');
 const smoke=turns.some(row=>/\b(?:fire|flames|smoke|burning)\b/.test(humanWords(row.text).replace(/(?:under|opened) fire/g,'')));
 const st={household:h,unknown:[],indoorFire:smoke,resources:{}};
 const f={incident:st,risk:{blocked:h.blocked},noCall:!!opt.noCall,text};
 const cards=[{id:'violence',lines:[],refs:['civilianExit']}];
 const lead=['I can’t verify the full plan. Tell 911 about every hazard and anyone who needs help.'];
 if(smoke)lead.push('Avoid fire and smoke. If trapped, tell dispatch your exact location.');
 const result={mode:'safety',limited:true,urgent:true,cards,lead,f,guides:[],citations:['civilianExit','emergencyCall']};
 result.household=householdPlan(result);
 // Never show unverified feeding or travel details from a rejected plan.
 result.household.actions=result.household.actions.filter(a=>['care','nocall','split','fire','injuryCheck'].includes(a.id));
 return result
}
function decideScenario(q,opt,h){

 if(q.length>12000){
   if(opt.turns?.length>1){
      const last=opt.turns.at(-1);
      const immediate=scenario(last.text,{...last.conditions,turns:[last]});
      if(immediate.mode==='safety'){immediate.lead.unshift('Chat limit reached. Only the last message was checked. Restate all current hazards in a new chat.');return immediate}
   }
   return {mode:'unknown',why:'Chat limit reached. Restate all current hazards and injuries in a new chat. For emergencies call 911.'}
 }
 const f=facts(q,opt),t=f.text;
 const st=f.incident=incidentState(opt.turns?.length?opt.turns:[{text:q}],opt);
 if(st.connection==='restored'&&opt.turns?.length>1&&!opt.turns.at(-1).conditions?.noCall)f.noCall=false;
 if(st.power==='restored'&&opt.turns?.length>1)f.powerless=false;
 // Interpret loss of possessions separately from loss of orientation.
 const navigation=t.replace(/\blost (?:some|all|a few|\d+(?:\.\d+)?|(?:our |my |his |her |the )?(?:power|phone|water|supplies|electricity|signal|reception|service|connection|contact|consciousness|balance|footing|backpack|bottles?|gallons?))\b/g,'');
 f.disputes=reconcileConditions(f,opt);f.risk=classify(t);
 if(!/\blost\b|wilderness|backcountry|stranded|hiking|trailhead/.test(navigation))f.risk.a.delete('wild');
 if(st.connection!=='restored')f.noCall||=f.risk.a.has('comms');else f.risk.a.delete('comms');if(st.power==='restored')f.risk.a.delete('grid');else f.powerless||=f.risk.a.has('grid');
 if(st.gas)f.risk.unsafe=true;
 if(h){
   st.household=h;
   if(h.violence){f.risk.a.add('unrest');f.risk.violence=f.risk.unsafe=true}
   if(h.together!=null)f.risk.split=!h.together;
   // Reconcile access by observation time, not by module execution order.
   const callTurn=h.history.slice().reverse().find(e=>e.key==='calls')?.turn??-1;
   if(st.connection==='restored'&&st.connectionTurn>callTurn)h.calls=null;
   if(st.connection==='restored'&&h.calls===false&&callTurn>=st.connectionTurn)st.connection='down';
   if(st.connection==='conflict'||st.connection==='down'&&st.connectionTurn>callTurn)h.calls=false;
   if(h.calls!=null){
     f.noCall=!h.calls||!!opt.turns?.at(-1)?.conditions?.noCall;
     if(f.noCall)f.risk.a.add('comms');else f.risk.a.delete('comms')
   }
   if(h.baby)f.infant=true;
   if(h.hasKids)f.young=true;
 }
 let cards=[], ids=new Set(),guides=new Set(),citations=new Set(),urgent=false;
 function add(id,h,lines,g=[],s=[],emergency=false){
    if(ids.has(id))return;
    ids.add(id);cards.push({id,h,lines,refs:[...s,...g.map(k=>"guide"+k)]});if(emergency)urgent=true;
    g.forEach(v=>guides.add(v));s.forEach(v=>citations.add(v))
 }
 const wellFlood=/\bwell\b/.test(t)&&/\bflood\w*/.test(t),
 flood=st.vehicleFlood||st.inundation||st.crossing||/(?:basement|cellar|road|street|route|underpass).{0,38}(?:to flood|underwater|taking on water)|water (?:is )?(?:pouring|rushing|coming) into (?:the |our )?(?:basement|cellar)/.test(t)||/flash flood|flood ?waters?|flooded|flooding|rising (water|river|creek)|(?:river|creek|stream|water) (is |keeps )?(rising|coming up)|(?:road|bridge|route|exit|street) (?:is )?under ?water|flood warning/.test(t.replace(/flooded well\b/g,'')),
 distress=/(?:barely breathing|breathing is labored|cannot breathe|cant breathe|trouble breathing|difficulty (?:in )?breathing|(?:struggling|struggles|unable|hard|difficult) to breathe|(?:cant|cannot) catch (?:my|his|her|their) breath|shortness of breath|turning blue|blue (?:lips|and limp)|chest pain|seizure|swallowed poison|overdose|fainted|slurred speech|stroke symptoms|severe injury)/.test(t),
 fire=st.indoorFire||/evacuat\w* order|(?:ordered|told) to evacuate|wildfire|forest fire|brush fire|(?:apartment|home|house) (is )?(burning|on fire)|building (is )?on fire|smoke alarm|smoke (?:is )?(?:in|inside|filling|fills) (?:my |our |a |the )?(?:home|house|apartment|building|room)/.test(t),
 lightning=/lightning|thunder/.test(t),
 co=/co detector|carbon monoxide|co alarm|(?:garage|indoors|basement|inside|tent).{0,35}generator|generator.{0,45}(garage|apartment|porch|tent|basement|inside|indoors)|fumes (inside|indoors)|(?:grill|charcoal|camp stove).{0,26}(?:indoors|inside|tent|garage)/.test(t),
 lost=/\b(?:no (?:idea|clue) where (?:we are|i am|the trail|the trailhead)|(?:cant|cannot|unable to) (?:find|locate) (?:the |our |my )?(?:trail|path|trailhead)|(?:lost|lose) (?:the |our )?trail)\b/.test(navigation)||/\blost\b(?! (power|electricity|my phone|water))|stranded|cant find (my|our) way/.test(navigation.replace(/\b(?:not|never|arent|isnt|no longer) (?:lost|stranded)\b/g,'')),
 noBreath=st.breath,
 coughing=/chok\w+|food stuck (in |down )?(the |his |my |her )?throat|cant cry/.test(t.replace(/\b(?:not|no|never|isnt|no longer) (?:choking|choked)\b/g,'')),
 blood=/bleed\w*|blood (wont stop|pouring|spurting)|deep cut|gash|cut (?:his|her|their|my) (?:leg|arm|hand|finger)/.test(t.replace(/\b(?:no|not|isnt|without|no 1 is|no one is|no longer) (?:any )?(?:bleeding|blood)\b/g,"")),
 puncture=/\b(?:gun ?shot (?:wound|injury)|stabbed|bullet wound|penetrating injury|(?:was|got|been) shot (?:in|through) (?:my|his|her|the) (?:leg|head|arm|chest|back|stomach))\b/.test(t.replace(/(?:no|without|not) (?:a )?gun ?shot (?:wound|injury)/g,'')),
 birth=/birth|baby (is )?coming|in labo[u]?r|contractions/.test(t)&&!/birth date|birthday/.test(t),
 heat=(f.hot&&(/confus|dizz|faint|disorient|unconscious|weak|vomit|stagger|delirious|slurring/.test(t)||possibleCollapse(t)))||/heat ?stroke|heat exhaustion/.test(t),
 cold=(f.cold&&/shiver|wet|confus|slur|drows|unconscious|numb|soaked|stranded|lost/.test(t))||/hypothermia/.test(t),
 contam=st.unsafeWater||wellFlood||/(?:gasoline|diesel|chemical|pesticide|toxic|industrial|fuel (?:spill|leak|in|contamination)|oil spill|radioactive|sewage|saltwater|ocean water|smells? (?:like|of) (?:gas|fuel|oil)|flood ?water)/.test(t)&&/\b(?:water|wells?|drink\w*|purif\w*|boil\w*|filter\w*|river|creek|floodwater)\b/.test(t),
 treatment=/\b(boil\w*|purif\w*|disinfect\w*|filter\w*|drinkable|untreated|unsafe|safe to drink|clean water from|safe water from)\b/.test(t)&&/water|drink|well|river|pond|lake|stream|creek/.test(t)||/(?:drink|water from).{0,16}(?:river|pond|lake|creek|stream)/.test(t);
 
 if(contam&&st.household)st.household.water=false;
 if(distress&&!coughing&&!noBreath&&!birth)add('unclear','Possible medical emergency',['Call 911 immediately. Report responsiveness and breathing. Follow the dispatcher. I cannot diagnose these symptoms offline.','If the person becomes unresponsive and is not breathing normally or only gasping, begin CPR when safe. Follow the dispatcher.'],['7'],['breathing'],true);
 if(st.electric) add('electric','Avoid electrical contact',[safetyFacts.electric[3]],[],['rule_electric'],true);
 if(co)add('safe','Possible carbon monoxide exposure',[st.outside?'Remain outside in fresh air. Call 911 and wait for clearance.':'If an alarm sounds or exhaust exposure is possible, get everyone into fresh air now. Call 911 from outside and stay out until cleared.','Never use a generator inside, even with open doors. Run it outdoors at least 20 ft from the home, exhaust facing away from openings.'],['generator'],[],true);
 if(flood&&f.risk.violence)add('flood','Rising water and violence',['Avoid floodwater and immediate violence. Move toward higher ground only by a clear, dry exit. If blocked, request rescue when safe.'],['4','conflict'],['flood'],true);
 else if(flood)add('flood','Rising water changes the plan',[f.canyon?'Leave the low channel for higher ground if a safe dry path exists. Never cross floodwater. If trapped, signal for rescue.':'Move to higher ground by a safe dry path. Do not enter or drive across floodwater.','If trapped, signal for rescue and contact emergency services. A route line cannot confirm a safe crossing.'],['4'],['flood'],true);
 if(st.indoorFire){
   add('fire','Fire or smoke inside',[st.trapped?'Call 911 now. Do not force a route through smoke or flames.':
     'If fire is inside, leave immediately by a safe exit away from smoke and flames. Call 911 from safety. Do not reenter.',
     'Report your exact location and anyone who cannot leave without help.'],['0'],['rule_trapped'],true);
 }
 else if(fire&&!/fire|burning|smoke/.test(t))add('evacuate','Evacuation order',['Follow current official evacuation directions. Do not cross floodwater or enter an unsafe building. If the route is blocked, tell emergency services where you are and what blocks the exit.'],flood?['4']:[],['scene'],true);
 else if(fire)add('fire','Fire or evacuation reported',[/smoke alarm/.test(t)?'If the building is on fire, leave immediately by a safe exit. Stay outside and call 911.':'Follow evacuation orders promptly. Use an open route confirmed by local officials. Do not delay to collect supplies.','I cannot verify a route, a fire perimeter or current orders offline.'],[/smoke alarm/.test(t)?'0':'1'],[],true);
 if(lightning)add('lightning','Find lightning shelter',[f.exposed?'Leave exposed ridges and summits if you can do so safely.':'Do not rely on a tent, tree or open shelter.','If safely reachable, use a substantial enclosed building or enclosed hardtop vehicle. Stay sheltered for at least 30 minutes after the last thunder. No outdoor spot is safe during lightning.'],[],['lightning'],true);
 if(birth&&noBreath)add('birthbreath','Birth and breathing emergency',['Call 911 immediately and report who is not breathing. A newborn just delivered needs newborn-specific help. Follow the dispatcher now.','If this is a separate person who is unresponsive and not breathing normally, start age-appropriate CPR when safe. Ask a second helper to stay with the person giving birth.'],['birth','8','child'],[],true);
 if(birth)add('delivery','Birth may be imminent',['Call 911 on speaker. Use the childbirth guide and follow the dispatcher. Newborn resuscitation requires specific instructions.'],['birth'],[],true);
 if(noBreath&&!birth){
  let age=f.infant?'child':f.young?'child':/\b(adult|man|woman|husband|wife|dad|mom)\b/.test(t)?'adult':'unknown';
  if(st.reportedAir){
    add('unresponsive','Unresponsive with normal breathing reported',[
      'Call 911 now. If safe, recheck breathing immediately for no more than 10 seconds. While breathing remains normal, monitor continuously. Do not start CPR while breathing is normal.',
      'If unresponsive and not breathing normally or only gasping, begin CPR now. Follow the dispatcher and send for an AED. Never give food or drink to an unresponsive person.'
    ],age==='adult'?['8']:age==='child'?['child']:['child','8'],['rule_monitor'],true)
  }else add('unresponsive','Check response and breathing now',['If safe to approach, check responsiveness and normal breathing for no more than 10 seconds. Call 911 on speaker and send for an AED.','If unresponsive and not breathing normally or only gasping, begin CPR now. Follow the dispatcher. Never give food or drink to an unresponsive person.',age==='unknown'?'Age is unclear. Choose the correct age-specific guide immediately.':'Use the age-specific guide below.'],age==='unknown'||age==='child'&&/\b(adult|man|woman|dad|mom|husband|wife)\b/.test(t)?['child','8']:age==='adult'?['8']:['child'],[],true)
 }
 if(coughing&&!noBreath&&!birth)add('airway','Choking can block breathing',['If unable to breathe, speak, cry or cough effectively, call 911 now. If coughing strongly, encourage coughing and monitor.','For babies under one, never use abdominal thrusts. Select the correct age guide.'],f.infant?['baby']:['11','baby'],[],true);
 if(puncture)add('trauma','Penetrating injury',['Approach only when safe. Call 911 immediately. Leave embedded objects in place. Report chest wounds and any breathing changes.'],['trauma'],[],true);
 if(blood&&!birth)add('bleed','Control severe external bleeding',['Call 911 for heavy or uncontrolled bleeding. For a bleeding limb, press firmly and continuously over the wound with a dressing or clean cloth.','Do not pull out an embedded object or push on it. Apply pressure around it. Keep the person warm.'],['9'],['cloth'],true);
 if((f.hot&&f.cold)&&(heat||cold))add(ids.has('unclear')?'temperatureConflict':'unclear','Conflicting temperature clues',['Heat and cold exposure are both described. Get urgent medical help. Report the current setting, responsiveness and breathing before choosing a warming or cooling plan.'],['7'],['heat','cold'],true);
 else if(heat)add('heat','Possible heat emergency',['Confusion, collapse or altered alertness in heat can indicate heat stroke. Call 911 and begin cooling immediately.','Move to shade if safe. Remove excess outer layers. Wet the skin or apply cool wet cloths and fan air over it. Do not force fluids or give drinks for suspected heat stroke.'],['13'],['heat','heatFirst'],true);
 else if(cold)add('hypothermia','Cold and wet exposure',['Seek medical help for suspected hypothermia. Handle gently and get out of the wind and wet if safe.','Replace wet layers with dry ones. Insulate from the ground and warm the trunk gently. Avoid intense direct heat and rubbing. Do not give anything by mouth if alertness is impaired.'],['12'],['cold'],true);
 if(/\b(burns?|scalded|burned|burnt)\b/.test(t)&&!/burn ban|controlled burn|burn pile|sunburn/.test(t)&&!fire)add('burn','Check the type of burn',['Stop exposure if safe. Call 911 for serious burns, electrical injuries or breathing trouble. Use the cooling steps only for thermal burns.'],['10'],[],true);
 if(/nuclear (?:blast|explosion|fallout)|radiation emergency|radioactive fallout/.test(t))add('nuclear','Radiation emergency',['If safe, go inside a sturdy building, away from outside walls and windows. Follow emergency broadcasts. Do not remain inside a burning or unsafe building.'],['radiation'],[],true);
 if(wellFlood)add('poison','Keep flooded well water out of your supply',['Use sealed drinking water or another confirmed safe source. Do not drink from the affected well or rely on boiling.','Contact the local health department for inspection, treatment and testing before using the well again.'],[],['well','boil'],true);
 else if(contam)add('poison','Do not count this water as safe',['Boiling or ordinary filtering cannot establish safety for fuel, toxic chemicals, radioactive material or other hazardous contamination. Do not use a suspect source.','Use an intact sealed supply or a source confirmed safe by local authorities. I cannot test the water.'],[],['boil'],st.exposure.possible);
 incidentActions(st,f,add,ids);
 extendPlan(f,add,ids,guides);
 if(urgent&&/stay inside|stay indoors|stay in (?:the |our )?(?:house|building|garage)|keep driving|cross (?:the )?(?:water|river)|ignore (?:the )?(?:warning|evacuation|danger)|do not call|dont call|skip (?:the )?(?:911|emergency)|drive (?:across|through)|stay (?:here|put)|remain (?:in place|here)/.test(t))add('traffic','Conflicting directions',['I cannot validate the proposed shortcut. Follow current emergency instructions. Do not ignore immediate danger to follow a generic plan.'],['7']);
 if(urgent&&f.noCall&&f.risk.violence)add('nocall','Communication interrupted',['Ask for emergency assistance only when safe. Avoid drawing attention to yourself during immediate violence. STRIX has not sent a message.'],['conflict']);
 else if(urgent&&f.noCall)add('nocall','No phone connection',['Try emergency calling if possible. Ask a nearby person to summon help if safe. Signal rescuers with a whistle, light or visible marker. Do not delay immediate lifesaving actions. This app has not sent a distress call.'],[],['lost']);
 if(lost&&!f.risk.unsafe&&!f.risk.split&&!flood&&!fire&&!lightning&&!co&&!ids.has('nuclear')&&!noBreath&&!birth){
   const extremes=f.cold||f.hot||urgent;
   if(extremes)add('lost','Make yourself findable',['Prioritize immediate care and protection from exposure. Only remain where you are if it is safe. Mark your position and do not wander looking for a route.',f.noCall?'Use a visible marker, flashlight or whistle to signal for help.':'Share your last known position and condition with rescuers if possible.',...(f.hot&&!heat?['Seek shade, reduce exertion and watch for confusion or fainting. Those signs require emergency help.']:[])],['17'],f.hot?['lost','heat']:['lost']);
   else add('lost','Stay findable unless in danger',['Stop wandering and assess immediate hazards. If it is safe to stay, shelter where rescuers can find you.',f.noCall?'Signal with a whistle, flashlight or a visible marker. This app cannot summon help by itself.':'Tell rescuers your location, last known position and condition if possible.'],['17','15'],['lost']);
 }
 if(treatment&&!st.advisory&&!st.exposure.possible&&!contam&&!urgent&&!f.risk.unsafe&&!f.altConflict){
   let warnings=['The source and contamination type matter. If fuel, chemicals, radioactive contamination or a do-not-use order are possible, do not use the water. Boiling does not fix those hazards.'];
   if(f.noHeat||f.powerless)warnings.push('Without safe heating equipment, use sealed drinking water or a source confirmed safe. Cloth removes sediment only. I cannot validate a filter or treatment product without its specifications.');
   else{
    warnings.push('For germs only, settle or strain cloudy water first. Use a safe heat source. Never use a grill or camp stove indoors.');
    warnings.push(f.elev===null?'Elevation unknown. Bring clear water to a rolling boil for 1 minute at or below 6,500 ft, or 3 minutes above 6,500 ft. Confirm your elevation.':f.elev>6500?'Above 6,500 ft, maintain a rolling boil for 3 minutes.':'At or below 6,500 ft, maintain a rolling boil for 1 minute.');
    warnings.push('Cool and keep in a clean, covered container. Follow local water advisories.')
   }
   add('source','Water treatment depends on the hazard',warnings,f.noHeat||f.powerless?['waterstore']:['19','18'],['boil'])
 }
 if(f.powerless&&!urgent&&!treatment&&!lost&&!/\b(?:water|gallons?|litres?|liters?|food|kcal|calories|supplies|pantry)\b/.test(t))add('power','Power outage',['Keep refrigerator and freezer doors closed. Use battery lighting. Never use a generator, grill or camp stove inside a building or garage.'],['2','coldfood','generator']);
 let blocked=ids.has('poison')&&ids.has('source')||ids.has('lost')&&(flood||fire||co||lightning)||ids.has('heat')&&ids.has('hypothermia')||birth&&ids.has('unresponsive')||cards.some(c=>!guardIDs.has(c.id)||!c.lines.length)||[...guides].some(g=>!books.some(b=>b.id===g))||[...citations].some(k=>!refs[k]);
 if(blocked)return {mode:'unknown',why:'Conflicting guidance. Get emergency help for immediate danger and verify the situation.'};
 if(cards.length){
   for(const id of ids)st.hazards.add(id);
   cards.sort((a,b)=>tierOf(a.id)-tierOf(b.id));
   if(urgent)citations.add('scene');
   if(st.fieldAccess&&urgent){
     const aid=cards.find(c=>['unresponsive','bleed','impact','fallRisk','unclear','trauma','hypothermia','heat'].includes(c.id));
     if(aid){
       const access=st.fieldAccess.description;
       const via=f.noCall?'If a call cannot connect, ask a nearby person to relay a 911 request if safe. ':'';
       aid.lines.push(via+'Give rescuers your trail name, nearest marker or GPS location'+(access?' and report being '+access:' and any limits on access')+'. Do not delay care to look for coordinates.');
       if(!st.unknown.length)st.unknown.push('What landmark or location can you give rescuers from where you are?');
       citations.add('lost')
     }
   }
   const answer={mode:'safety',lead:reconcilePlan(st,cards,ids),cards,guides:[...guides],citations:[...citations],urgent,f,notes:connect(cards,f,lost)};
   // Recheck selected actions independently of the dispatch order above.
   if(!verifyScenario(answer))return {mode:'unknown',why:'I could not reconcile the safety rules. Call 911 for immediate danger. Confirm instructions with responders.'};
   if(st.household)answer.household=householdPlan(answer);
   return answer
 }

 if(/(?:no|not|isnt|without) (?:any )?(?:bleeding|blood)\b/.test(t))return {mode:'unknown',why:'I cannot determine the injury from this description. Check responsiveness and breathing. Call 911 for serious symptoms.'};
 if(q.length>1800)return {mode:'unknown',why:'I cannot verify a long report for estimates or search. Summarize the current situation, injuries and immediate threats first. Call 911 for emergencies.'};
 if(st.power==='restored'&&st.events.length>1&&!/water|food|stock|supplies|gallons?/.test(t))
   return {mode:'unknown',why:'Power reported back. Is any equipment still affected? Keep clear of damaged wires and confirm critical devices are working.'};
 const estimate=supplyDecision(st,t);
 if(estimate)return estimate;
 const missing=uncertainty(st,t);
 if(missing)return {mode:'unknown',why:missing};
 if(/\b(water|drink\w*|fluids?|formula|hydrat\w*)\b/.test(t)){
    if(/how (?:long|many days|many hours).{0,60}(?:survive|without (?:water|drinking)|go without)|\bno (?:drinking |safe )?water\b|out of (?:drinking )?water|dehydrat/.test(t))
      return {mode:'unknown',why:'I cannot predict a safe time without water. Seek a safe supply and help now. Severe confusion, collapse or inability to respond are emergencies. Call 911 for severe symptoms.'};
    if(/(?:should|can|must|need to|supposed to|safe to).{0,48}(?:drink\b|give .{0,15}(?:water|fluid))|how (?:much|many).{0,38}(?:to drink|do i drink|to give)|fluid restriction|(?:dilute|stretch|water down).{0,20}formula|(?:feed|give).{0,22}(?:infant|baby).{0,20}water|water (?:dose|intake)|(?:month|day|week|year)s? old/.test(t)&&!/\b(store|storage|stockpile|put away|set aside|pack for)\b/.test(t))
      return {mode:'unknown',why:'A storage target cannot tell you how much a person should drink. Ask a qualified clinician for individual fluid or infant feeding guidance. Never dilute infant formula to stretch it.',cite:['water','infant']};
 }
 if(/(?:water|gallons?|gals?|liters?|litres?|bottles?)/.test(t)&&!/garden|irrigat|plant|cucumber|seedling/.test(t)&&/how much|how many|supply|stored|storage|last|gallons?|gals?|liters?|litres?|bottles?|enough|days?|months?|weeks?|need|people|family|plan|stock|calculate/.test(t))return {mode:'water',f};
 if(/what can (i|we) (cook|make|eat)|recipe|pantry meal/.test(t))return {mode:'meals',f};
 if(/garden|seedling|harvest|water (the |my )?plants|cucumber/.test(t))return {mode:'garden',f};
 if(/food|supplies|pantry|calories?|kcal/.test(t)&&/left|last|coverage|how much|how many|enough|stored|inventory|count/.test(t))return {mode:'stock',f};

 if(/\b(no|not|never|isnt|isn t|without)\s+(?:a |any )?(?:fire|choking|injury|burns|earthquake|tsunami)\b/.test(t))return {mode:'unknown',why:'I cannot reliably match that description. Describe the actual danger or browse the saved guides.'};
 return {mode:'lookup',f}
}


let context={},response=null;
function verifyScenario(r){
 const ids=new Set(r.cards.map(c=>c.id)),has=k=>ids.has(k),g=k=>r.guides.includes(k),txt=r.f.text;
 if(!r.cards.length||!r.citations.length&&!r.guides.length||r.guides.some(id=>!books.find(b=>b.id===id)))return false;
 if(ids.size!==r.cards.length||r.cards.some((c,i)=>tierOf(c.id)<0||(i&&tierOf(r.cards[i-1].id)>tierOf(c.id))||!c.refs?.length||c.refs.some(k=>!refs[k]||(!r.citations.includes(k)&&!r.guides.some(id=>'guide'+id===k)))))return false;
 if(r.cards.some(c=>tierOf(c.id)<=1)&&!r.urgent)return false;
 if(/flash flood|rising water|water is rising|flooded road/.test(txt)&&!has('flood'))return false;
 if(/co alarm|carbon monoxide/.test(txt)&&!has('safe'))return false;
 if((r.f.incident?r.f.incident.breath:/no 1 is breathing|not breathing|isnt breathing|stopped breathing|unresponsive/.test(txt))&&!has('unresponsive')&&!has('birthbreath')&&!has('monitor'))return false;
 if(/bleeding badly|severe bleeding|wont stop bleeding/.test(txt)&&!has('bleed')&&!has('delivery'))return false;
 if(has('poison')&&has('source'))return false;
 if(r.f.altConflict&&(has('source')||g('19')))return false;
 if(r.f.disputes?.length&&!has('conflict'))return false;
 if(r.f.risk.unsafe&&(has('lost')||has('source')))return false;
 if(r.f.risk.violence&&!has('violence')||r.f.risk.a.has('chemical')&&!has('chemical')||r.f.risk.a.has('radiological')&&!has('nuclear'))return false;
 if(has('lost')&&['nuclear','evacuate','safe','flood','fire','lightning'].some(has))return false;
 if((r.f.noHeat||has('poison'))&&(g('18')||g('19')))return false;
 if(has('source')&&/\bwell\b/.test(txt)&&/flood/.test(txt))return false;
 if(has('source')&&/(?:gasoline|diesel|radioactive|chemical|pesticide|fuel spill)/.test(txt))return false;
 if(has('airway')&&r.f.infant&&!g('baby'))return false;
 if(has('unresponsive')&&(r.f.young||r.f.infant)&&!g('child'))return false;
 if(has('heat')&&has('hypothermia'))return false;
 if(r.urgent&&r.f.noCall&&!has('nocall'))return false;
 return verifyIncident(r,ids)&&!r.cards.some(c=>!guardIDs.has(c.id)||!c.lines.length)
}
const medicalNotice='General information only. STRIX cannot diagnose or replace professional medical advice. Follow emergency dispatcher instructions.';
function careReferences(r){
 // Cite the actions selected for this turn. Never search the prompt for
 // medical words or cite an unrelated search result as supporting evidence.
 const keys=new Set();
 let care=false;
 for(const c of r.cards){
   const firstAid=tierOf(c.id)===1||['exposure','doubleDose','fallCheck','limb','device','illness','dry','injury'].includes(c.id)||
     c.refs.some(k=>books.some(b=>b.category==='First aid'&&k==='guide'+b.id));
   if(!firstAid)continue;
   care=true;
   for(const k of c.refs)keys.add(k)
 }
 if(r.household?.refs.includes('feedingPlan')){care=true;keys.add('feedingPlan')}
 if(!care)return '';
 if(r.f.incident?.fieldAccess&&r.citations.includes('lost'))keys.add('lost');
 const urls=new Set(),links=[];
 for(const key of keys){
   const [title,,url]=refs[key]||[];
   if(!title||!/^https:\/\//.test(url)||urls.has(url))continue;
   links.push(source(title,url));urls.add(url)
 }
 return '<aside class="careSources"><strong>Medical information</strong><p>'+esc(medicalNotice)+'</p>'+
    (links.length?'<small>References for this reply · Links open online</small>'+links.join(''):'<small>No specific reference available for this reply. Check with a clinician.</small>')+
    '<small>Offline summary by STRIX. This reply has not been clinically reviewed.</small></aside>'
}
function citations(keys){
 return '<details><summary>Sources & assumptions • offline</summary><div class="stack">'+[...new Set(keys)].filter(k=>refs[k]).map(k=>{let [name,line,url]=refs[k];return '<div class="rule"><h3>'+esc(name)+'</h3><p>'+esc(line)+'</p>'+source('Original online',url)+'</div>'}).join('')+'<small>Offline reference notes • December 2026. A source link needs a connection. These summaries and calculations run locally.</small></div></details>'
}
function waterNotes(f){
 let notes=[];
 if(f.hot||f.extra||f.exposed)notes.push('Heat, activity, illness, pregnancy or difficult travel can increase needs. The human minimum alone may fall short. Enter an extra daily allowance.');
 if(f.cold)notes.push('Plan for access to liquid water in freezing conditions. Do not count inaccessible or unusable stock.');
 if(f.pets)notes.push('Pets are separate. Oregon’s general preparedness example uses about one gallon per pet per day. Species and care needs vary. Enter your own combined amount in extra gallons.');
 if(f.infant||f.infantInGroup)notes.push('The storage estimate is not a drinking or feeding dose. Never dilute formula to make it last. Ready-to-feed infant formula avoids mixing water.');
 if(f.noHeat||f.powerless)notes.push('Do not assume you can boil additional water. Count only safe water you can actually use. Avoid relying on foods that require cooking without a safe heat source.');
 return notes.map(n=>'<p class="callout">'+esc(n)+'</p>').join('')
}
function waterOutput(p,f){
 let r=solveWater(p),gap=r.balance,coverage=r.complete,issues=waterNotes(f);
 let notes=r.below?'<div class="callout">Rate conflict. The proposed daily amount is below the emergency storage minimum. I used 1 gallon per person instead.</div>':'';
 let warning=gap>1e-8,headline=r.days===null?coverage+' full days':num(r.goal,3)+' US gal',badge=warning?'Short by '+num(Math.ceil(gap*1000-1e-8)/1000,3)+' gal':r.days===null?'Coverage':r.stock===null?'Minimum plan':'Volume target met';
 return '<section class="panel waterAns"><div class="row between"><span class="upper">Water • offline calculation</span><b class="'+(warning?'red':'blue')+'">'+badge+'</b></div><div class="num">'+headline+'</div>'+
 (r.days===null?'':'<p>'+esc(date(r.start))+' through '+esc(date(plus(r.end,-1)))+' • '+r.days+' days</p>')+
 '<div class="rule"></div><div>'+num(r.heads)+' people × '+num(r.per,3)+' gal per person per day'+(r.extra?' + '+num(r.extra,3)+' extra gal/day':'')+' = <b>'+num(r.daily,3)+' gal/day</b></div>'+
 (r.days?'<div>'+r.days+' days × '+num(r.daily,3)+' gal/day = '+num(r.goal,3)+' gal • '+num(r.goal*3.785411784)+' L</div>':'')+
 (r.days&&r.base!==r.goal?'<small>Human baseline • '+num(r.base)+' gal. Extra allowance • '+num(r.goal-r.base,3)+' gal.</small>':'')+
 (r.stock===null?'<small>No stock amount supplied. No deduction made.</small>':'<p><b>'+num(r.stock,3)+' US gal</b> '+(p.fromShelf?'from your usable inventory':'from this scenario')+' covers <b>'+num(coverage)+' full days</b>.</p>'+(r.days?'<div class="bar"><i style="width:'+Math.min(100,r.stock/r.goal*100)+'%"></i></div>':'')+(warning?'<div class="callout">You need '+num(Math.ceil(gap-1e-9))+' more whole 1-gallon containers. Do not lower the daily allowance to make the stock last.</div>':''))+
 (warning&&r.days?'<div class="rule"><b>'+num(r.days-coverage)+' days left uncovered</b><p>Target '+num(r.goal,3)+' gal − available '+num(r.stock,3)+' gal = '+num(Math.ceil(gap*1000-1e-8)/1000,3)+' gal still needed.</p><small>Shortfalls round up to the next 0.001 gallon. Coverage counts complete days only.</small></div>':'')+
 notes+'<small>Storage for basic uses, not a prescribed drinking amount. Add for unmet needs. Dates start on the selected day. Month intervals end before the matching day or the last day of a shorter month.</small>'+
 (p.saved?'<small>Used your saved household for missing plan values. Explicit quantities replace shelf values for this comparison only.</small>':'')+issues+'</section>'+citations(['water','fema','oregon',...(f.infant||f.infantInGroup?['infant']:[])])
}
function waterForm(p,f){
 return '<details '+(p.issues?.length?'open':'')+'><summary>Check inputs or change the plan</summary><div class="two">'+
 field('People • all ages','wh',p.heads??'','number')+field('Start day','ws',p.start,'date')+
 field('Duration','wn',p.quantity??'','number')+select('Unit','wu',[['day','Days'],['week','Weeks'],['month','Calendar months'],['year','Calendar years']],p.unit)+
 field('Gal / person / day','wr',p.rate,'number','step="0.1"')+field('Extra gal / day • total','wx',p.extra||0,'number','step="0.1"')+
 field('Safe water • US gal','wg',p.stock??'','number','step="any"')+'<div class="stack compact">'+btn('useStock','Use shelf','tiny')+btn('waterAgain','Calculate','primary')+'</div></div><small>Use a combined extra allowance for pets, heat, health and other needs. The what-if calculation leaves saved settings unchanged.</small></details>'
}
function waterUI(p,f){
 let h='';
 try{if(!p.issues.length)h=waterOutput(p,f)}catch(e){p.issues=[e.message]}
 if(p.issues.length)h='<section class="panel"><h2>Check these details</h2>'+p.issues.map(t=>'<p>'+esc(t)+'</p>').join('')+'<small>No estimate until the inputs are confirmed.</small></section>';
 $('#guideResults').innerHTML=h+waterForm(p,f)+link('stores','Edit saved household & shelf')+btn('guide','Storage guide','','waterstore');
 actions.useStock=()=>{$('#wg').value=totals().gal;$('#wg').dataset.shelf='yes'};
 $('#wg').oninput=()=>delete $('#wg').dataset.shelf;
 actions.waterAgain=()=>{
   let v={heads:+get('wh'),quantity:get('wn')?+get('wn'):null,unit:get('wu'),start:get('ws'),stock:get('wg')?+get('wg'):null,fromShelf:$('#wg').dataset.shelf==='yes',rate:get('wr')?+get('wr'):1,extra:+get('wx'),issues:[]};
   waterUI(v,f);$('#guideResults').scrollIntoView({block:'start'})
 }
}
function askLocal(s){
 const prior=chatRows(),turns=[...prior,...(currentQuery?[currentNote()]:[])];
 let r=scenario(s,{...mergedConditions(prior,context),turns}),box=$('#guideResults');
 if(r.mode==='coverage'){
    box.innerHTML='<section class="panel"><h2>'+r.days+' full days</h2>'+(r.goal?'<p>'+esc(r.goal)+'</p>':'')+'<p>'+esc(r.volume)+' usable US gallons divided by '+esc(r.rate)+' gallons per day for the whole group. Partial days are excluded.</p><p>Estimate only. Recheck the amount after any loss. This is not an individual drinking recommendation.</p></section>'+citations(['water']);
    return true
 }
 if(r.mode==='lookup')return false;
 if(r.mode==='water'){
   let v=totals(),p=parseWater(s,today(),state.confirmed?{...v,days:state.days}:null);
   p.extra=state.confirmed&&(p.saved||/\b(my|our|shelf|on hand)\b/.test(r.f.text))&&p.heads===v.heads?state.extra:0;
   if(p.stock===null&&(p.saved||/\b(my|our|stored|shelf|left|on hand)\b/.test(r.f.text))&&v.gal>0){p.stock=v.gal;p.fromShelf=true}
   waterUI(p,r.f);return true
 }
 if(r.mode==='unknown'){box.innerHTML='<div class="callout">'+esc(r.why)+'</div>'+btn('guide','Emergency assessment','danger','7')+(r.cite?citations(r.cite):'');return true}
 if(r.mode==='safety'){
   if(r.household){
      pendingKey=r.f.incident.unknown.some(x=>!Object.values(topicPrompts).includes(x))?'':r.household.pending;
      box.innerHTML=renderHousehold(r,r.household)+careReferences(r)+citations([...r.household.refs,...r.citations,...r.guides.map(k=>'guide'+k)]);
      return true
   }
   box.innerHTML=renderPlan(r)+careReferences(r)+
    r.guides.map(k=>{let b=books.find(v=>v.id===k);return row('ask',b.label,b.agency+' • open steps','guide',k)}).join('')+
    citations([...r.citations,...r.guides.map(k=>'guide'+k)]);return true
 }
 let v=totals();
 if(r.mode==='stock')box.innerHTML=(r.f.powerless||r.f.noHeat?'<div class="callout">No reliable cooking heat reported. The energy total may include foods you cannot prepare. Check the ready-to-eat portion separately.</div>':'')+'<section class="panel"><h2>Saved household only</h2>'+(state.confirmed?'<p>'+v.heads+' people • '+state.days+' days • '+num(v.need)+' kcal per day</p><p>'+num(v.energy)+' kcal stored. '+Math.floor(v.food)+' full days of food by energy and '+Math.floor(v.water)+' full days of water. Remaining energy gap • '+num(v.gap)+' kcal.</p><div class="rule">'+state.people.map(p=>'<p>'+esc(p.name||'Group')+' · '+p.count+' × '+num(p.kcal)+' kcal/day</p>').join('')+'<p>Daily water · '+v.heads+' people × 1 gal + '+num(state.extra,3)+' extra gal</p><p>'+num(v.gal,3)+' US gal usable · '+num(Math.ceil(v.waterGap*1000)/1000,3)+' gal still needed.</p><small>'+state.stock.filter(i=>!active(i)).length+' past review and excluded. Water and energy are checked separately.</small></div>':'<p>Set your household size, needs by age and planning period in Supplies first. I will not assume one calorie target fits everyone.</p>')+'<small>This reads the saved plan only. Review dates, dietary needs, infant feeding and cooking resources separately.</small>'+link('stores','Review plan & stock','primary')+'</section>'+citations(['food','water']);
 if(r.mode==='meals')box.innerHTML='<div class="panel"><h2>Cook from your shelf</h2><p>'+(r.f.noHeat||r.f.powerless?'No safe heat source indicated. Do not rely on recipes requiring cooking. Check labels for ready-to-eat food and use sealed safe water.':'Use the On my shelf filter to match main ingredients. Check amounts and allergies.')+'</p>'+link('meals','Pantry kitchen')+link('stores','Review supplies')+'</div>';
 if(r.mode==='garden')box.innerHTML='<div class="panel"><h2>Garden records</h2>'+(state.beds.map(b=>row('garden',b.name,'Last watered • '+(b.water||'unknown')+' / estimate • '+date(harvest(b)),'gotoBed',b.id)).join('')||'<p>No beds logged yet.</p>')+link('garden','Review garden')+'</div>';
 return true
}
actions.context=()=>{
 const opt=(k,text)=>'<label class="row nowrap"><input id="f'+k+'" type="checkbox" '+(context[k]?'checked':'')+'>'+text+'</label>';
 modal('Scenario details','<p class="small">Conditions are saved only when you keep this note. Remove older notes to clear their conditions. No live sensors or network lookup.</p><div class="two">'+select('Conditions','climate',[['','Unknown'],['hot','Hot'],['cold','Cold']],context.climate)+select('Terrain','land',[['','Unknown'],['high','Mountain / ridge'],['low','Low channel']],context.land)+'</div>'+field('Elevation in feet, if known','elev',context.elev??'','number')+opt('pets','Pets to supply')+opt('infant','An infant is present')+opt('noCall','No signal')+opt('noHeat','No safe way to boil')+opt('powerless','Power is out')+btn('useContext','Apply to question','primary')+btn('clearContext','Remove conditions'))
};
actions.useContext=()=>{context={climate:get('climate'),land:get('land'),elev:get('elev')?amount('elev',-1500,30000):null};for(let k of ['pets','infant','noHeat','noCall','powerless'])context[k]=$('#f'+k).checked;closeBox();draw();if(currentQuery)showAnswer()};
actions.clearContext=()=>{context={};closeBox();draw()};
actions.example=i=>{if(observations.length)throw Error('Remove kept observations before trying an example.');context={};resetChat();currentQuery=['Is 56 gallons enough for a family of four for three months?','I am lost in a canyon and water is rising. No signal.','Can I boil creek water at 7,000 feet?','We are lost in a canyon. Water is rising. My friend’s leg is bleeding badly. No signal. Should we stay put?'][i];topic='';draw();actions.best()};


// Tiers are display priorities. Actions in the same tier can proceed together.
refs.well=['CDC • Wells after an emergency','Switch sources after flooding until the well is checked, treated and tested.','https://www.cdc.gov/water-emergency/about/how-to-disinfect-wells-after-an-emergency.html'];
refs.breathing=['MedlinePlus • Breathing difficulty','Sudden or serious difficulty breathing requires emergency help.','https://medlineplus.gov/ency/article/003075.htm'];
refs.scene=['American Red Cross • First aid steps','Check scene safety. Get emergency help and provide care within your training.','https://www.redcross.org/take-a-class/first-aid/performing-first-aid/first-aid-steps'];
const tiers=[
 ['Scene safety',['safe','evacuate','fire','flood','nuclear','lightning']],
 ['Immediate aid',['unresponsive','airway','bleed','delivery','trauma','unclear','temperatureConflict','heat','hypothermia','burn']],
 ['Get help',['nocall']],['Conflicting advice',['traffic']],['Protection',['poison','lost']],['Resources',['source','power','coldfood']]
];
const tierOf=id=>tiers.findIndex(a=>a[1].includes(id));
function connect(cards,f,lost){
 const has=id=>cards.some(c=>c.id===id);
 const scene=cards.filter(c=>tierOf(c.id)===0);
 const aid=cards.filter(c=>tierOf(c.id)===1);
 const notes=[];
 if(f.risk.violence&&lost)notes.push('Violence changes a wilderness plan. Avoid confrontation and do not expose yourself to signal or return to a meeting place.');
 if(f.risk.blocked&&scene.length)notes.push('An evacuation order does not make an obstructed route passable. Request a verified alternative from safety.');
 if(has('dry')&&(has('injury')||has('hypothermia')))notes.push('Assess the injury and alertness before considering fluids. Keep the person protected from further heat loss.');
 if(has('chemical')&&has('nuclear'))notes.push('I cannot resolve the direction of a release or the safest building. Use current instructions for both hazards, avoiding exposed or damaged areas.');
 if(scene.length&&aid.length)notes.push('Help from a safe position. Have someone else call for rescue while you give care if possible.');
 if(scene.length&&lost&&!f.risk.violence)notes.push('Staying put only applies in a safe location. Reassess where rescuers can reach you after leaving danger.');
 if(scene.length>1&&!f.risk.violence&&has('flood'))notes.push('Consider every hazard together. Exclude unsafe buildings and flooded routes. If no safe path is clear, signal for rescue and report what blocks you.');
 if(has('flood')&&f.canyon)notes.push('Low channels can fill quickly. A saved route across the wash may be unusable.');
 if(has('poison')&&(f.powerless||f.noHeat))notes.push('Restoring heat would not make this source safe. Exclude it from usable inventory.');
 if(f.powerless&&aid.length)notes.push('Tell responders about the outage and any medical equipment that has lost power.');
 if(has('lost')&&has('hypothermia'))notes.push('Shelter and visibility both matter. Signal from a protected spot if you can.');
 if(has('bleed')&&/no (?:gauze|bandage|dressing)|without (?:a )?(?:bandage|gauze|dressing)/.test(f.text))notes.push('No dressing available? Use a clean cloth for external pressure. Avoid pressing on embedded objects.');
 if(has('unresponsive')&&(f.young||f.infant)&&/\b(adult|man|woman|dad|mom|wife|husband)\b/.test(f.text))notes.push('More than one age is mentioned. Match each casualty to their own age-specific guide.');
 if(f.risk.a.has('grid')&&f.risk.a.has('comms'))notes.push('Use a battery radio if available. Preserve backup power for medical equipment and essential communication.');
 if(has('traffic'))notes.push('A suggested shortcut in the question does not override immediate hazards.');
 return notes
}
// Keep immediate scene constraints ahead of care. With a time-critical
// casualty, defer prevention material and repeated explanations until
// after the immediate response. Do not mutate the validated decisions.
function displayActions(r){
 const acute=r.cards.some(c=>['unresponsive','birthbreath','airway','bleed','trauma','unclear'].includes(c.id));
 if(!acute)return r.cards;
 const deferOutside=r.f.incident?.outside&&r.cards.some(c=>c.id==='safe')&&
   r.f.incident.breath;
 const later=[],first=[];
 for(const card of r.cards){
   if(card.id==='outside'&&deferOutside)later.push(card);
   else if(card.id==='safe')first.push({...card,lines:card.lines.slice(0,1)});
   else first.push(card)
 }
 return first.concat(later)
}
function renderPlan(r){
 const has=id=>r.cards.some(c=>c.id===id);
 let alert=has('gasLeak')?'<div class="callout triage">Possible gas leak. Leave the area before using a phone. Call 911 from well away.</div>':r.urgent?'<div class="callout triage"><b>US emergency · Call 911 from safety.</b> '+(has('nocall')&&!has('violence')?'No signal reported. Signal for rescue or ask someone nearby to get help if safe. ':'')+'STRIX cannot send help.</div>':'';
 let first=true;
 const plan=displayActions(r).map((c,i)=>{
    const tier=tierOf(c.id),sources=c.refs.map(k=>refs[k][0]).join(' · ');
    const linked=first&&r.notes.length?'<small>'+esc(r.notes[0])+'</small>':'';
    first=false;
    return '<section class="panel strixResult" data-rule="'+c.id+'" data-step="'+tier+'"><div class="upper">'+String(i+1).padStart(2,'0')+' / '+tiers[tier][0]+'</div><h2>'+esc(c.h)+'</h2>'+c.lines.map(s=>'<div>'+esc(s)+'</div>').join('')+linked+'<small>'+esc(sources)+'</small></section>'
 }).join('');
 let limits=[...(r.f.incident?.unknown||[])];
 if(has('flood')&&!r.f.incident.vehicleContact)limits.push('Can you reach higher ground without crossing water? I cannot confirm current routes or orders.');
 else if(has('fire')||has('trapped'))limits.push('Is there a clear exit away from smoke and flames?');
 else if(has('safe'))limits.push('Is everyone accounted for in fresh air?');
 if(r.cards.some(c=>tierOf(c.id)===1))limits.push('For each person, report age, responsiveness, normal breathing and major bleeding to responders. Multiple people may need different care.');
 if(has('poison')||has('source'))limits.push('What is the suspected contaminant? Is there an official advisory or an intact sealed supply?');
 if(has('nocall')||has('lost'))limits.push('What location, landmark or last known position can you give rescuers?');
 const labels=categoriesStrix.filter(([k])=>r.f.risk.a.has(k)).map(a=>a[1]);
 const tags=labels.length?'<small>Reported or inferred · '+labels.join(' / ')+'</small>':'';
 const summary=(r.lead||[]).map(x=>'<p class="callout">'+esc(x)+'</p>').join('');
 const changes=describeChanges(r.f.incident).map(x=>'<p>'+esc(x)+'</p>').join('');
 return alert+summary+tags+plan+changes+(r.notes.length>1?'<section class="panel"><h2>How the risks interact</h2>'+r.notes.slice(1).map(t=>'<p>'+esc(t)+'</p>').join('')+'</section>':'')+
 (limits.length?'<section class="panel"><h2>What to confirm</h2>'+limits.map(t=>'<p>'+esc(t)+'</p>').join('')+'<small>Do not delay urgent care to answer. Recheck the plan when conditions change.</small></section>':'')
}
