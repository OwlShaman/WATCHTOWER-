// Retain user observations, not prior advice or model guesses. Review and remove outdated details.
const sessionKey='watchtower.strix.observations.v1';
let observations=[],snapshot=null,askSequence=0;
const keptFlags={noCall:'No signal',noHeat:'No safe heat source',powerless:'Power out',infant:'Infant present',pets:'Pets'};
function cleanConditions(raw){
 const c={};
 for(const k of Object.keys(keptFlags))if(raw?.[k]===true)c[k]=true;
 if(['hot','cold'].includes(raw?.climate))c.climate=raw.climate;
 if(['high','low'].includes(raw?.land))c.land=raw.land;
 if(Number.isFinite(raw?.elev)&&raw.elev>=-1500&&raw.elev<=30000)c.elev=raw.elev;
 return c
}
function conditionLabels(c={}){
 return [...Object.keys(keptFlags).filter(k=>c[k]).map(k=>keptFlags[k]),
  c.climate==='hot'?'Hot':c.climate==='cold'?'Cold':'',c.land==='low'?'Low channel':c.land==='high'?'High terrain':'',
  c.elev!=null?num(c.elev)+' ft':''].filter(Boolean).join(' · ')
}
function loadKept(){
 let rows=JSON.parse(localStorage.getItem(sessionKey)||'[]');
 if(!Array.isArray(rows)||!rows.every(r=>typeof r?.text==='string'&&Number.isFinite(r.time)))throw Error('Invalid session');
 return rows.map(r=>({text:r.text,time:r.time,replyTo:typeof r.replyTo==="string"?r.replyTo:"",conditions:cleanConditions(r.conditions)}))
}
try{observations=loadKept()}catch(_){failed=true}
function mergedConditions(rows=observations,query=context){
 const all=[...rows.map(r=>r.conditions),query].map(cleanConditions);
 const values=k=>[...new Set(all.map(c=>c[k]).filter(v=>v!=null))];
 const climates=values('climate'),lands=values('land'),elevations=values('elev');
 const out={climate:climates[0],land:lands[0],elev:elevations[0],climates,lands,elevations};
 for(const k of Object.keys(keptFlags))out[k]=all.some(c=>c[k]);
 return out
}
function reconcileConditions(f,opt){
 const disputes=[];
 if(opt.climates?.includes('cold'))f.cold=true;
 if(opt.climates?.includes('hot'))f.hot=true;
 if(opt.lands?.includes('high'))f.exposed=true;
 if(opt.lands?.includes('low'))f.canyon=true;
 const heights=new Set(opt.elevations||[]);
 if(opt.elev!=null)heights.add(opt.elev);
 for(const m of f.text.matchAll(/(-?\d+(?:\.\d+)?)\s*(ft|feet|foot|meters?|metres?|m)\b/g))heights.add(+m[1]*(m[2][0]==='m'?1/.3048:1));
 if(heights.size>1){f.elev=null;f.altConflict=true;disputes.push('Different elevations supplied. Confirm the current elevation before using a timed treatment.')}
 if(f.hot&&f.cold)disputes.push('Both hot and cold conditions are recorded.');
 if(opt.lands?.length>1)disputes.push('A ridge and a low channel are both selected.');
 if(f.noCall&&/signal (?:is )?(?:back|restored)|can call now|phone works now/.test(f.text))disputes.push('The current phone connection is unclear.');
 if(f.powerless&&/power (?:is )?(?:back|restored)|electricity (?:is )?back/.test(f.text))disputes.push('Both loss and restoration of power are recorded.');
 if(f.noHeat&&/can boil now|stove works now/.test(f.text))disputes.push('Cooking equipment availability has changed.');
 return disputes
}
function joined(q,rows=observations){return [...rows.map(v=>v.text),q].filter(Boolean).join('. ')}
function sessionChange(next,keepDraft=false){
 if(joined('',next).length>12000)throw Error('Saved notes can hold 12,000 characters. Remove resolved observations first.');
 if(next.length)localStorage.setItem(sessionKey,JSON.stringify(next));else localStorage.removeItem(sessionKey);
 observations=next;if(!keepDraft){resetChat();currentQuery='';context={}}askSequence++;topic='';go('ask')
}
actions.pin=()=>{if(!currentQuery)throw Error('Describe a situation first.');sessionChange([...chatRows().map(({text,time,conditions,replyTo})=>({text,time,conditions,replyTo})),currentNote()]);$('#guideResults').scrollIntoView({block:'start'})};
actions.resolve=i=>sessionChange(observations.filter((_,j)=>j!==Number(i)),true);
actions.endSession=()=>{if(confirm('Start a new chat? This deletes the current chat, saved STRIX observations and the current photo.')){context={};snapshot=null;siteDraft=null;discardPhoto();sessionChange([])}};
function strixMenu(){
 return '<div class="chipbar">'+link('survey','Photo & site','tiny')+link('resources','Resources','tiny')+btn('sensors','Local conditions','tiny')+'</div>'
}
function guideTexts(){return books.map(b=>b.label+' '+(b.keys||''))}
actions.semantic=()=>{
 if(advancedPilot){if(advancedInstalled)actions.advanced();else toast('Install Advanced to use the local AI. Offline guides remain available.');return}
 const q=joined(currentQuery,chatRows());if(!q||q.length>1800)throw Error('Enter a short question or trim your observations.');
 $('#similar').textContent='Matching saved references on device…';
 prompt('kit:related',JSON.stringify({ticket:++askSequence,q,docs:guideTexts(),...(frameData?{data:frameData}:{})}))
};
function relatedResult(ticket,output){
 if(receiveIntent(ticket,output))return;
 const list=output?.guides;
 if(ticket!==askSequence||!$('#similar'))return;
 const hints=output?.labels?.filter(l=>l.score>=.20).slice(0,3).map(l=>esc(l.name)).join(' / ');
 $('#similar').innerHTML='<section class="panel"><h2>Possible matches</h2><small>'+(frameData?'Photo + text':'Text')+' · TinyCLIP · Compare titles before opening. These suggestions cannot change the action plan.</small>'+(frameData?'<p>Unverified photo suggestions · '+(hints||'No clear match')+'</p>':'')+(relevantEmbeddings(joined(currentQuery),list||[]).map(a=>{let b=books[a[0]];return row('ask',b.label,b.agency,'guide',b.id)}).join('')||'<p>No reliable match. Use the categories below.</p>')+'</section>'
}
actions.detach=()=>{askSequence++;discardPhoto();draw()};
actions.sensors=()=>launch('snapshot');
function displaySnapshot(d){
 snapshot=d;
 const recent=d.gps&&d.gps.age>=0&&d.gps.age<=120&&d.gps.error>0&&d.gps.error<=75;
 const met=d.weather,age=met?(Date.now()-Date.parse(met.checked))/60000:NaN;
 const info=[['Network',d.network],['GPS • last known',d.gps?(recent?'Recent fix':'Stale or imprecise')+' · '+d.gps.point+' · ±'+num(d.gps.error)+' m · '+num(d.gps.age,0)+' s old'+(d.gps.alt==null?'':' · altitude estimate '+num(d.gps.alt)+' m'):'Unavailable or permission off'],
 ['Weather • saved monitoring point',met?(age>=0&&age<=30?'Cached':'Stale or time unknown')+' · '+met.point+' · '+met.checked+' · '+(met.temp??'—')+' °F · wind '+(met.wind??'—')+' mph from '+(met.direction??'—')+'°':'No local weather record']];
 modal('Conditions on this phone',info.map(([title,line])=>'<div class="rule"><h3>'+title+'</h3><p>'+esc(line)+'</p></div>').join('')+'<p>STRIX works offline. A weather point may differ from your GPS fix. Check the terrain, compass accuracy and weather yourself. These readings are never treated as confirmed conditions.</p>'+btn('open','Open compass','','compass')+btn('open','Terrain maps','','field')+btn('context','Enter confirmed conditions','primary'))
}
const categoriesStrix=[
 ['invasion','Armed conflict',/\b(invasion|invaded|armed conflict|war zone|military attack|air raid|shelling|fighting nearby|under attack|crossfire)\b/],
 ['political','Political instability',/\b(coup|political (?:unrest|instability)|government (?:collapse|overthrow)|martial law)\b/],
 ['unrest','Civil unrest or violence',/\b(riots?|civil (?:unrest|war)|mob violence|gunfire|shots fired|mass violence|widespread violence|active shooter|shooting nearby|armed violence)\b/],
 ['natural','Natural disaster',/flood|wildfire|earthquake|aftershock|hurricane|tornado|tsunami|landslide|mudslide|avalanche/],
 ['radiological','Radiological hazard',/nuclear|radioactive|radiation (?:alert|emergency|leak)|fallout/],
 ['biological','Public health emergency',/biological (?:attack|hazard|event|emergency|exposure)|outbreak|epidemic|pandemic|infectious disease/],
 ['chemical','Chemical exposure',/(?:chlorine|ammonia|chemical) (?:release|attack|emergency|exposure|spill|leak|cloud|plume|burn)|toxic (?:gas|plume|cloud|spill)|hazmat/],
 ['grid','Infrastructure failure',/lost (?:power|electricity)|grid (?:failure|collapse|down|is down)|infrastructure (?:collapse|failure)|power (?:outage|failure|is out)|blackout|no electricity|no power|without (?:electricity|power)/],
 ['comms','Communications failure',/(?:comms|communications?|cell|phone|internet|network) (?:blackout|outage|down|is down|failure|collapse)|no (?:service|signal|reception|bars|phone|cell)/],
 ['scarcity','Supply disruption',/supply chain|economic (?:collapse|crisis)|shortages?|stores (?:are )?empty|no food|food (?:crisis|scarcity)|out of food/],
 ['wild','Wilderness',/\blost\b(?! (power|electricity))|wilderness|backcountry|stranded|hiking|trailhead/],
 ['exposure','Extreme exposure',/hypothermia|freezing|blizzard|winter|heat ?wave|heat stroke|extreme (?:weather|heat|cold)|frostbite|lightning|severe weather/],
 ['displaced','Displacement',/displaced|displacement|humanitarian|refugee|evacuation center|evacuation centre|no home|homeless|temporary shelter/]
];
function classify(t){
 const reports=t.replace(/\b(?:no|never|not|without|false report of|no reports of|no sign of|no evidence of) (?:an? |any )?(?:active shooter|shooting nearby|gunfire|gun shots?|gunshots?|shots fired|shooter)\b/g,'');
 const a=new Set(categoriesStrix.filter(([k,h,re])=>re.test(k==='unrest'?reports:k==='grid'?t.replace(/(?:communications?|phone|network|cell|comms|internet) (?:outage|blackout)/g,''):t)).map(x=>x[0]));
 if(/bank (?:is )?eroding|tree[s]? (?:are )?falling|falling trees|rockfall|unstable slope/.test(t))a.add('unstable');
 if(/site hazard marked|damaged limbs|leaning trees|cracking slope|damaged walls|exit or accessibility problem|channel, flood marks/.test(t))a.add('siteRisk');
 const violence=['invasion','unrest'].some(k=>a.has(k));
 const blocked=/blocked|impassable|washed out|bridge (?:out|collapsed)|roads? closed|closed road|no (?:fuel|transport|car|vehicle|gasoline|gas in (?:the |our |my )?car)|out of (?:fuel|gas)|stranded without/.test(t);
 const dependent=/wheelchair|elderly|senior|disabled|disability|limited mobility|cannot walk|cant walk|oxygen concentrator|dialysis|insulin|medical (?:device|condition)|ventilator/.test(t);
 const split=/separated|missing child|cant find (?:my|our) (?:child|son|daughter|family)|lost (?:my|our) (?:child|son|daughter)/.test(t);
 const badNav=/gps.{0,20}(wrong|inaccurate|stale|unreliable|drifting|broken|not working)|(?:bad|no|unreliable|inaccurate|wrong|stale) gps|(?:old|outdated|stale) maps?|map.{0,15}(old|outdated|stale)/.test(t);
 return {a,violence,blocked,dependent,split,badNav,unsafe:a.has('siteRisk')||a.has('unstable')||violence||a.has('chemical')||a.has('radiological')||/landslide|tsunami|earthquake|tornado|avalanche/.test(t)}
}
const extraRules={
 gasLeak:0,servicesPlan:4,accessReport:3,facility:3,violence:0,chemical:0,quake:0,storm:0,incident:0,birthbreath:1,blast:1,brain:1,bone:1,crush:1,shock:1,injury:1,dry:1,device:1,medical:1,
 route:3,conflict:3,split:4,care:4,political:4,illness:4,displaced:4,exposureWeather:4,nav:4,supply:5,network:5,grid:5
};
for(let [id,n] of Object.entries(extraRules)){tiers[n][1].push(id);guardIDs.add(id)}
function extendPlan(f,add,ids,guides){
 if(f.disputes?.length)add('conflict','Check changed conditions',[...f.disputes,'Remove outdated notes or correct Conditions. Keep active hazards in view.'],['radio']);
 const t=f.text,{a,violence,dependent,split,blocked,badNav}=f.risk;
 const guide=(id,g=id,critical=true)=>{let b=books.find(z=>z.id===g);add(id,b.label,[b.urgent,b.steps[0]],[g],[],critical)};
 if(a.has('siteRisk'))add('incident','Site hazard recorded',['Suspend the proposed layout. Confirm the hazard and any accessible exit from a safe position.'],['camp','slide'],[],true);
 if(a.has('unstable'))add('incident','Unstable ground or overhead hazards',['Avoid a failing bank, falling trees and the path of debris. Move away if a clear exit exists. Request help if blocked.'],['slide','camp'],[],true);
 if(f.incident.household?.facility&&!violence)add('facility','Local services disrupted',['Check official updates before relying on the affected '+f.incident.household.facility+'.'],[],['emergencyCall'],/under attack|on fire|attacked/.test(t));
 if(violence)add('violence','Immediate civilian protection',['Avoid confrontation. Leave only by a safe path away from danger. If no safe exit is available, seek protection. Contact 911 when safe.'],[],['civilianExit'],true);
 if(a.has('political'))add('political','Verify instructions before travel',['Avoid gatherings and confrontation. Check the time and source of instructions. Confirm independently when messages conflict. A political event alone does not establish that a particular route is safe or unsafe.'],['conflict','radio']);
 if(a.has('chemical')||f.incident.chemical){
   if(!ids.has('release'))guide('chemical');
   else add('chemical','Check where the release occurred',['If exposed inside, seek fresh air by a safe path. Report exposure to emergency responders. For an outdoor release, verify the current protective order.'],[],['rule_release'],true)
 }
 if(a.has('biological'))guide('illness','illness',false);
 if(a.has('radiological')&&!ids.has('nuclear'))add('nuclear','Possible radiological hazard',['If a radiation emergency is underway, get inside a safe sturdy building away from exterior walls. Avoid unsafe buildings and follow current radiation alerts.'],['radiation'],[],true);
 if(/earthquake|aftershock/.test(t)&&!f.incident.afterQuake)guide('quake');
 if(f.incident.tornado||/tsunami|hurricane|landslide|avalanche|mudslide/.test(t))add('storm','Check the specific hazard now',[/tsunami/.test(t)?'For a tsunami warning, move inland or to high ground by a safe path immediately.':f.incident.tornado?'During a tornado warning seek a sturdy interior room on the lowest safe level away from windows. Never enter a flooding basement.':'Keep away from damaged structures and unstable slopes. Follow the current hazard-specific alert. Never enter floodwater.','A general shelter plan cannot establish a safe route.'],['radio'],['disaster'],true);
 if(/blast (?:injury|injuries|nearby|exposure)|explosion|after a blast/.test(t))guide('blast');
 if(/\b(?:tbi|concussion|head injury|head trauma|hit (?:his|her|my|their) head)\b/.test(t))guide('brain');
 if(/\b(?:fracture\w*|broken (?:leg|arm|bone|ankle|wrist)|suspected break)\b/.test(t))guide('bone');
 if(/crush(?:ed)? (?:injury|leg|arm|chest)|pinned (?:under|by)/.test(t))guide('crush');
 if(/(?:in|medical|signs of|going into) shock\b/.test(t))guide('shock');
 if(/dehydrat|very little urine/.test(t))add('dry','Possible dehydration',['Get urgent help for confusion, fainting, inability to drink or severe symptoms. Do not force fluids. Never give drinks to someone with impaired alertness, suspected heat stroke or major injury.'],['dry'],[],true);
 if(/\b(injured|hurt badly|badly hurt|wounded)\b/.test(t)&&!/(?:not|no one is|no 1 is) injured/.test(t)&&!['bleed','trauma','bone','crush','brain'].some(k=>ids.has(k)))add('injury','Assess the injury from safety',['Check response, normal breathing and major bleeding now. Call for emergency help for serious injury or any change in alertness. I cannot determine severity from this description.'],['7','march','medical'],[],true);
 if(/\d+ casualties|multiple casualties|mass casualty|several injured|triage|march assessment/.test(t))guide('medical','march');
 if(ids.has('bleed'))['tq','pack','march'].forEach(g=>guides.add(g));
 if((f.powerless||/failing|stopped working|battery (?:is )?dead/.test(t))&&/oxygen concentrator|ventilator|medical device|life support|dialysis/.test(t))add('device','Power-dependent care',['If essential equipment is failing or backup is uncertain, seek emergency assistance now. Tell responders what device is needed. Follow the device-specific backup plan.'],['outage','access'],[],true);
 if(blocked&&(a.size||/evacuat|road|route|drive|vehicle|transport|bridge|highway/.test(t)))add('route','Travel constraint',['Do not rely on a blocked route or unavailable vehicle. Request accessible pickup and identify a verified alternative. If trapped, tell rescuers your location and what prevents movement.'],['access']);
 if(badNav)add('nav','Navigation data in doubt',['Do not rely on the indicated position or a route line. Cross-check a known landmark and a current map. Report uncertainty to responders.'],['17']);
 if(split)add('split','Family separation',['Report a missing child immediately to emergency services. Keep the rest of the group with a trusted caregiver. Do not reenter danger to search. Use a previously agreed contact or reunification service.'],['family','access']);
 if(a.has('displaced'))guide('displaced','access',false);
 if(!f.incident.household?.aloneNow&&(dependent||f.infant||f.infantInGroup||f.young)&&(a.size||ids.size)&&!ids.has('displaced')&&!ids.has('device')&&!/water (?:storage|for)|gallons?|liters?|boil|filter/.test(t))
  add('care','Dependents and access',['Keep each child with a caregiver. Account for mobility, medications, feeding and power needs. Confirm assistance and an accessible destination before planned movement.'],['access','family']);
 if(/no (?:safe |drinking )?water|out of water/.test(t)&&(ids.size||a.has('wild')))add('supply','No confirmed safe water',['Seek a verified safe supply and urgent assistance. Do not rely on untested sources. Never give fluids to someone with impaired alertness.'],['dry','waterstore']);
 if(a.has('scarcity'))add('supply','Count usable supplies',['Check intact safe water, ready-to-eat food, essential medicines and power separately. Set aside a reserve and compare daily use with reliable replenishment. Do not count an unconfirmed delivery.'],['waterstore','coldfood']);
 if(f.powerless&&!ids.has('power')&&!/boil|filter/.test(t)&&(ids.size||a.has('grid')&&!/water|food|boil|filter|cook|gallons?/.test(t))&&!ids.has('source')&&!ids.has('safe'))guide('grid','outage',false);
 if(f.noCall&&!ids.has('reach')&&![...ids].some(k=>tierOf(k)<2)&&!/water|food|calories|shelf|garden|boil|filter|lost|stranded/.test(t))add('network','Communication outage',['Check emergency calling if possible. Use a battery radio for official updates. Agree on a safe check-in time and contact. Offline drafts do not confirm delivery.'],['radio','family']);
 if(a.has('exposure')&&!ids.has('unclear')&&!ids.has('exposure')&&!ids.has('heat')&&!ids.has('hypothermia')&&!ids.has('lightning')&&!/water|food|gallons?|boil|filter/.test(t))add('exposureWeather','Check for exposure',[f.cold?'Seek dry layers and insulation from the ground where safe. Check for shivering, confusion and poor coordination.':'Confirm temperature, rain, wind and access to safe shelter. Watch for confusion or collapse and seek emergency help.'],f.cold?['12']:['13']);
 if((/shelter in place|stay put/.test(t)&&/evacuat|leave now/.test(t))||(f.noCall&&/no signal/.test(t)&&/signal restored|signal is back/.test(t))||(/road (?:is )?open/.test(t)&&blocked))add('conflict','Conflicting observations',['Confirm which report is current. Remove obsolete notes. Do not treat a reported reopening as clearance to enter danger.'],['radio']);
}
refs.disaster=['FEMA • Hazard information sheets','Different hazards require different shelter and evacuation actions. Use current local instructions.','https://www.ready.gov/sites/default/files/2025-02/fema_full-suite-hazard-info-sheets.pdf'];
