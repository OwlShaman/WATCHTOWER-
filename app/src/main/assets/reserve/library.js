const aliases=['smoke alarm house burning exit','forest fire brush evacuation wildfire smoke','power out electricity black out generator blackout fumes','ground shaking quake earthquake','rising water flood flash','twister tornado storm wind','emergency bag checklist supplies','unresponsive injured first aid triage','adult unconscious CPR not breathing gasping resuscitation collapsed','blood bleeding cut leg bad gash hand wound pressure','hot scald burned burns fire skin','choking food stuck throat heimlich','freezing cold shaking hypothermia','overheated heatstroke heat exhaustion','camp tent campsite','shelter tarp rain wet','campfire flames embers','lost woods hiking stranded rescue','purify filter creek river safe water drinking','boil bacteria clean drinking water','handwashing soap waste toilet sanitation'];
const books=manual.map(([category,label,urgent,art,agency,url,steps],i)=>({id:String(i),category,label,urgent,art,agency,url,steps,keys:aliases[i]}));
function addGuide(id,category,label,keys,agency,url,urgent,steps,art){books.push({id,category,label,keys,agency,url,urgent,steps,art})}
const rc='American Red Cross',first='First aid',ready='FEMA • Ready.gov',rcRoot='https://www.redcross.org/take-a-class/resources/learn-first-aid/';
addGuide('trauma',first,'Gunshot or penetrating injury','shot gunshot penetrating puncture bullet stab chest injury',rc,rcRoot+'chest-injury','Only approach when safe. Call 911 immediately, even if the wound looks small.',[
'Report the injury and location. Put the dispatcher on speaker. Watch breathing and responsiveness.',
'For major external limb bleeding, press firmly with a clean dressing. Leave embedded objects in place and press around them.',
'Tell the dispatcher immediately about an open chest wound, trouble breathing or a change in alertness. Follow their specific instructions. Do not probe the wound.',
'Keep the person warm and still unless safety or lifesaving care requires movement. Give no food or drink.'],'aid');
addGuide('baby',first,'Choking • infant under 1','infant baby choking cannot cry milk airway',rc,rcRoot+'infant-choking','If a baby cannot cough, cry or breathe effectively, call 911 on speaker.',[
'If coughing strongly, let the baby cough and watch closely. For severe choking, support the head and jaw, face down along your forearm, head below the chest.',
'Give five firm blows between the shoulder blades. Roll face up while supporting the head, still lower than the chest.',
'Give five quick chest thrusts at the center of the chest just below the nipple line. Repeat the sets until the object clears or the baby becomes unresponsive. Never use abdominal thrusts on a baby.',
'If unresponsive, lower to a firm surface and begin infant CPR. Check for a visible object before breaths and remove it only if visible. Never sweep blindly.'],'baby');
addGuide('child',first,'CPR • child or infant','baby infant child toddler collapsed unconscious gasping resuscitate breathing',rc,'https://www.redcross.org/take-a-class/cpr/performing-cpr/child-baby-cpr','If unresponsive and not breathing normally, call 911 on speaker, send for an AED and start CPR. For a newborn at delivery, follow the dispatcher.',[
'Use a firm flat surface. A single rescuer gives 30 compressions at 100–120 per minute. Let the chest rise fully between compressions.',
'Child • press the center of the chest about 2 inches using one or two hands. Infant • encircle the chest with both hands and press both thumbs together just below the nipple line in the center, about 1½ inches.',
'Give 2 gentle breaths of about 1 second each, enough for chest rise. For a baby, cover the mouth and nose with your mouth. If unable to give breaths, keep compressing.',
'Repeat. Use an AED as soon as available and follow its prompts. Continue until normal breathing returns, help takes over, you cannot continue or the scene becomes unsafe.'],'cpr');
addGuide('birth',first,'Unexpected childbirth','labor labour pregnancy giving birth delivery contractions baby coming pregnant cord', 'NHS • Royal Cornwall Hospitals','https://doclibrary-rcht.cornwall.nhs.uk/DocumentsLibrary/RoyalCornwallHospitalsTrust/Clinical/MidwiferyAndObstetrics/BornBeforeArrivalBBAClinicalGuideline.pdf','If birth seems imminent, call 911 on speaker now. Give your precise location and follow the dispatcher.',[
'Send someone to meet the ambulance. Help the parent rest somewhere warm and safe. Wash hands if possible. Gather clean dry towels.',
'Do not pull on the baby, cord or placenta. Tell the dispatcher about heavy bleeding or an unusual presentation immediately.',
'If the baby has arrived, dry gently, replace wet towels and keep warm against the alert parent’s bare chest with the face uncovered and airway clear. Leave the cord intact.',
'If the newborn is limp or not breathing normally, tell the dispatcher immediately for newborn-specific help. Watch both parent and baby until professionals take over.'],'shelter');
addGuide('waterstore','Water and sanitation','Emergency water storage','gallons bottled water storage supply drinking family household','CDC','https://www.cdc.gov/water-emergency/about/how-to-create-and-store-an-emergency-water-supply.html','Allow at least one US gallon per person per day for drinking and basic uses.',[
'Store at least three days of water. Work toward two weeks if possible. Add more for pets, illness, hot weather and pregnancy.',
'Prefer unopened commercial water. For filling at home, use sanitized food-grade containers with tight lids. Never reuse containers that held toxic products.',
'Label the filling date. Keep away from heat, chemicals and sunlight. Replace self-filled water every six months. Follow the label on commercial water.'],'water');
addGuide('radiation','Disaster response','Radiation emergency','radiation radioactive fallout nuclear dust shelter','CDC','https://www.cdc.gov/radiation-emergencies/response/get-inside.html','Enter a sturdy building quickly. Move to a basement or the center, away from windows, exterior walls and the roof.',[
'Bring pets in if immediately possible. Close windows and doors. Stop outside air intake if safe.',
'If exposed outdoors, remove outer clothing carefully without shaking it. Isolate it in a bag away from others. Gently wash exposed skin with soap and water.',
'Stay sheltered for at least 24 hours unless the building is unsafe or authorities instruct you otherwise. Monitor official messages. Take potassium iodide only if public health officials direct it.'],'cover');
addGuide('generator','Power & communication','Generator and CO safety','power outage generator exhaust carbon monoxide fumes headache dizzy','CDC','https://www.cdc.gov/natural-disasters/psa-toolkit/avoiding-carbon-monoxide-poisoning.html','If an alarm sounds or poisoning is suspected, get everyone into fresh air and call 911 from outside.',[
'Keep portable generators outdoors at least 20 feet from the home, away from doors, windows and vents, with exhaust directed away.',
'Never run one in a garage, shed or enclosed porch, even with open doors. Use working battery-backed CO alarms.',
'Stay out of the affected building until emergency personnel clear it.'],'power');
addGuide('coldfood','Power & communication','Food during a blackout','fridge refrigerator freezer spoil power failure outage food safety','FoodSafety.gov','https://www.foodsafety.gov/food-safety-charts/food-safety-during-power-outage','Keep both doors closed. Never taste food to test its safety.',[
'An unopened refrigerator generally stays cold for about four hours. Move perishables to a cooler with ice to hold 40°F or below if needed.',
'After four hours without safe cooling, discard refrigerated meat, fish, milk, eggs and leftovers. Follow item-specific official guidance.',
'A closed full freezer can stay cold about 48 hours, a half-full one about 24 hours. Check for ice crystals or a measured temperature of 40°F or less. When in doubt, discard.'],'power');
addGuide('radio','Power & communication','Weather radio','radio frequencies NOAA weather station scanner alert','National Weather Service','https://www.weather.gov/iln/nwr_faq','Use a battery-powered NOAA weather receiver when data service is unavailable.',[
'Scan 162.400, 162.425, 162.450, 162.475, 162.500, 162.525 and 162.550 MHz for a clear local broadcast.',
'Confirm the announced service area. Reception varies with terrain. Save your local channel and maintain spare batteries.',
'Record the issuer, time, affected places and protective action. Recheck for updates and cancellations.'],'radio');
addGuide('family','Power & communication','Household safety plan','people protection defense family meeting place contacts reunite separated security safety','FEMA • Ready.gov','https://www.ready.gov/sites/default/files/2020-03/family-emergency-communication-planning-document.pdf','Agree on two meeting places and a contact outside the local area.',[
'Keep a paper copy of emergency numbers, school pickup procedures, medical needs and accessible transport options.',
'Choose a place near home and another outside the neighborhood. Practice with everyone, including caregivers.',
'If separated, send a short check-in when safe. Confirm who received it. Follow official instructions before traveling.'],'exit');
addGuide('planting','Garden','Starting a vegetable bed','plant seeds growing frost soil sunlight garden crops','Oregon State University Extension','https://extension.oregonstate.edu/catalog/pub/ec-871-vegetable-gardening-oregon','Use the regional planting chart, local weather and the packet for your variety.',[
'Choose a sunny, well-drained location with a reliable water supply. Measure the bed before choosing plant spacing.',
'Cool-season peas and lettuce tolerate cooler weather than cucumber and tomato. Check frost risk and soil temperature before setting out warm-season plants.',
'Set the start date and maturity interval from the packet. Record watering and actual harvest to refine next season’s plan.'],'garden');
// Source-linked civilian reference additions; available in offline guide search and prompt retrieval.
addGuide('fema-flood-entrapment','Disasters','Flood entrapment and rescue','flood trapped rising water attic roof upper floor bridge rescue blocked exit','FEMA','https://www.ready.gov/sites/default/files/2024-07/ready.gov_flood_info-sheet.pdf','If floodwater traps you inside, move upward to a safer accessible level. Do not enter a sealed attic.',[
'Stay out of floodwater and avoid bridges above swift currents.',
'If necessary, reach the roof and signal rescuers. Do not assume a route is safe when its condition is unknown.'],'water');
addGuide('cdc-flood-reentry','Infrastructure','Flooded building electrical and water safety','flooded house reentry wet breaker electrical panel well contaminated water','CDC','https://www.cdc.gov/floods/safety/reentering-your-flooded-home-safety.html','Do not operate electrical switches or equipment while standing in water.',[
'Have an electrician assess flood-damaged electrical systems before restoring power.',
'Use a safe water supply until local guidance or well testing confirms safety. Discard food exposed to floodwater.'],'water');

function searchGuides(q){
 let simple=s=>s.toLowerCase().replace(/[^a-z0-9 ]/g,' ').replace(/\s+/g,' ').trim(),a=s=>simple(s).split(' ').filter(t=>t.length>2&&!/^(this|that|she|the|they|our|and|who|help|what|how|need|with|from|his|her|won|stop|some|can|are|you|got|just|not|has|now|for|but|was|its|into)$/.test(t)),text=simple(q);
 if(!text)return books;
 let isBaby=/\b(infant|baby|babies|newborn)\b/.test(text),young=isBaby||/\b(kid|toddler|child|children)\b/.test(text),best=
 /childbirth|birth|baby (is )?coming|in labo[u]?r|contractions/.test(text)?'birth':
 /\b(gunshot|gun shot|shot|bullet|stabbed|penetrating)\b/.test(text)?'trauma':
 /unresponsive|not breathing|isn t breathing|no pulse|gasping|cpr|stopped breathing|won t wake/.test(text)?(young?'child':'8'):
 /chok|food stuck|can t cry/.test(text)?(isBaby?'baby':'11'):
 /\b(bleed\w*|gash|cut|blood|hemorrhage)\b/.test(text)?'9':
 /\b(scald\w*|burnt|burns|burned)\b/.test(text)?'10':/monoxide|generator|co alarm/.test(text)?'generator':'';
 let query=a(q),docs=books.map(b=>({b,title:a(b.label),keywords:a(b.keys),body:a(b.urgent+' '+b.steps.join(' '))}));
 let ranked=docs.map(d=>{let score=d.b.id===best?1000:0;
 for(let term of new Set(query)){let hits=docs.filter(z=>z.body.includes(term)||z.keywords.includes(term)).length,idf=Math.log(1+(books.length+1)/(hits+1));
 score+=idf*(d.title.includes(term)?7:d.keywords.includes(term)?5:d.body.includes(term)?1:term.length>=5&&d.keywords.some(t=>t.startsWith(term.slice(0,-1)))?1.5:0)}
 return [score,d.b]});return ranked.filter(([score,b])=>score>=12&&guideEvidence(q,b)).sort((a,b)=>b[0]-a[0]).map(r=>r[1]).slice(0,4)
}
let currentQuery='',topic='';
function guideList(){
 if((currentQuery||chatRows().length)&&askLocal(joined(currentQuery,chatRows())))return;

 let result=searchGuides(currentQuery||chatRows().at(-1)?.text||'').filter(b=>!topic||b.category===topic),first=result[0];
 if((currentQuery||chatRows().length)&&!first){
   $('#guideResults').innerHTML='<section class="panel"><h2>Let’s narrow it down</h2><p id="clarify">'+esc(topicQuestion(currentQuery||chatRows().at(-1)?.text||''))+'</p><p>I cannot confirm a safe action from this message. In immediate danger, call 911 from safety.</p></section>';
   return
 }
 $('#guideResults').innerHTML=(currentQuery&&first?'<section class="panel"><div class="upper">Possible match • confirm before opening</div><h2>'+esc(first.label)+'</h2><p>These are search results. I could not verify an action plan from this description.</p>'+btn('guide','Open steps','primary',first.id)+'</section>':'')+'<div class="grid">'+result.slice(currentQuery?1:0).map(b=>row(b.category===firstAid?'aid':'ask',b.label,b.agency,'guide',b.id)).join('')+'</div>'+(!result.length?'<p>No guide matched. Try a short phrase or browse the categories. For emergencies call 911.</p>':'')
}
const firstAid='First aid';
// Persist observations only on request. Never introduce prior advice as evidence.
let pendingKey='',replyTo='',earlier=[],draft='',lastQuestion='',currentTime=null;
function chatRows(){return [...observations,...earlier]}
function currentNote(){return {text:currentQuery,replyTo,time:currentTime??Date.now(),conditions:cleanConditions(context)}}
function resetChat(){replyTo=pendingKey='';earlier=[];draft='';lastQuestion='';currentTime=null;advancedTurn=null}
let advancedPilot=false,advancedInstalled=false,advancedSequence=0,advancedTurn=null;
function enableAdvancedPilot(installed){advancedPilot=true;advancedInstalled=installed===true;if(page==='ask')draw()}
function advancedCurrent(){return advancedTurn&&advancedTurn.time===currentTime&&advancedTurn.photo===imageTicket&&advancedTurn.question===currentQuery}
function renderAdvancedResult(){
 const panel=$('#advancedResponse');if(!panel)return;
 panel.textContent=advancedCurrent()?advancedTurn.answer:'';
}
function advancedResult(ticket,photoTicket,ok,answer){
 if(!advancedCurrent()||ticket!==advancedTurn.ticket||photoTicket!==imageTicket)return;
 advancedTurn.failed=!ok;
 advancedTurn.answer=(advancedTurn.fixed?advancedTurn.fixed+'\n\n':'')+(ok?'STRIX Advanced · generated locally — verify independently.\n\n':'Advanced runtime error ·\n\n')+answer;
 if(page==='ask')renderAdvancedResult();
}
// Route by the purpose of the local tool, not by a topic keyword.
function advancedTask(mode){
 if(mode==='safety'||mode==='unknown')return 'explain';
 if(['water','coverage','stock'].includes(mode))return 'calculate';
 return 'conversation';
}
// Transfer the existing STRIX rule results and full guide index to Gemma by
// retrieval. Do not treat generated assistant advice as an observed fact.
// Independent, bounded safety checks. No inferred diagnosis or hidden image facts.
// Keep the user's latest question authoritative; history is context, not a new observation.
function advancedGrounding(q,rows){
 const current=String(q||'');
 const followup=/\b(revise|earlier|previous|update|new information|still|what changed|now)\b/i.test(current);
 const recent=rows.slice(-3).map(r=>String(r.text||'')).join('\n');
 const text=(followup?recent+'\n':'')+current;
 const notices=[];
 // Use only explicit communication constraints; the absence of a report is not proof of connectivity.
 const unavailable=/\b(?:no (?:working )?(?:phone (?:signal|service|connection|bars)|cell (?:signal|service)|signal|internet|communications)|(?:phone service|phone connection|phones?|communications|emergency (?:dispatch|services)|ambulance|internet)(?: and (?:internet|emergency dispatch))? (?:is |are )?(?:unavailable|unreachable|not reachable|not working|do not work|does not work|may be unavailable)|cannot (?:contact|reach|call) (?:emergency (?:services|dispatch)|dispatch|an ambulance|911)|no (?:reliable )?ambulance(?: (?:is )?(?:reachable|available))?|help is delayed|communications outage)\b/i.test(text);
 const restored=/\b(?:phone (?:signal|service|connection)|communications|emergency dispatch) (?:is |are |has been |have been )?(?:restored|working again|back online)\b/i.test(current);
 const offline=unavailable&&!restored;
 const help=offline?'Have someone nearby seek urgent in-person medical help if it is safe; do not delay first aid waiting for a connection.':'Get emergency medical help if reachable; ask someone nearby to assist without delaying first aid.';
 const resolved=/\b(?:no longer choking|choking (?:has )?stopped|(?:seizure|convulsions) (?:has |have )?(?:ended|stopped|resolved)|(?:breathing|breathes) normally now|symptoms (?:have )?resolved)\b/i.test(current);
 const general=/\b(?:define|definition of|meaning of|history of|write (?:a|an) (?:story|poem|essay)|translate)\b/i.test(current);
 // These are conservative, conditional lay first-aid instructions. Do not infer a diagnosis from a keyword or a photo.
 const choking=/\b(?:chok(?:ing|es|ed)|airway obstruction)\b/i.test(text);
 const severe=/\b(?:cannot|can't|can not|unable to|not able to|could not)\s+(?:(?:speak|cry|cough|talk)[, ]+(?:(?:or|and)\s+)?)?(?:breathe|speak|cry|cough|talk)\b|\b(?:severe choking|complete (?:airway )?obstruction)\b/i.test(text);
 const infant=/\b(?:infant|baby|(?:[1-9]|10|11|one|two|three|four|five|six|seven|eight|nine|ten|eleven)[ -]months?[ -]old|under (?:one|1) year)\b/i.test(text);
 const older=/\b(?:adult|teen(?:ager)?|(?:[1-9]|[1-9]\d|one|two|three|four|five|six|seven|eight|nine|ten|eleven|twelve)[ -]years?[ -]old|(?:age|aged) [1-9]\d?)\b/i.test(text);
 if(!general&&!resolved&&(choking||(/\b(?:eating|swallowed food|piece of food)\b/i.test(text)&&/\b(?:cannot|can't|unable to)\s+(?:speak|breathe|cry|cough)\b/i.test(text)))&&severe){
   const base='If the person is responsive but cannot breathe, speak, cry or cough effectively, act immediately. ';
   const child='For someone age 1 or older: give 5 firm back blows between the shoulder blades, then 5 abdominal thrusts just above the navel, inward and upward. Use chest thrusts instead if pregnant or abdominal thrusts are not possible. ';
   const baby='For an infant under 1: support the head and neck with the head lower than the chest; give 5 back blows, then 5 chest thrusts. Never use abdominal thrusts on an infant. ';
   notices.push(base+(infant&&!older?baby:older&&!infant?child:child+baby)+'Repeat until the obstruction clears or the person becomes unresponsive. If unresponsive, begin age-appropriate CPR; remove an object only if visible, never sweep blindly. '+help+' Source: American Red Cross, foreign body airway obstruction.');
 }
 const seizure=/\b(?:seizure|convulsions?|convulsing)\b/i.test(text);
 if(!general&&!resolved&&seizure&&!/\b(?:seizure of property|seizure of assets)\b/i.test(text)){
   notices.push('If a person is having a seizure: clear hazards, cushion the head, stay with them and time it. Turn them gently onto their side when possible. Do not restrain them or put anything in their mouth; no food or drink until fully alert. A first seizure, a seizure lasting over 5 minutes, repeated seizures without recovery, injury or breathing/recovery problems require urgent medical help. Seizure duration alone is NOT a reason to perform CPR. Do not perform CPR on a person who is breathing normally. After the seizure, start CPR only if the person is unresponsive AND not breathing normally or is only gasping. '+(offline?'Ask someone to seek in-person help safely if urgent.':'Seek emergency medical help when indicated.')+' Source: CDC, seizure first aid.');
 }
 const allergy=/\b(?:anaphylaxis|anaphylactic|allergic reaction|allerg(?:y|ic|ies)|epinephrine|auto[ -]?injector)\b/i.test(text);
 if(!general&&allergy&&/\b(?:throat (?:swelling|closing|tightness)|wheez\w*|(?:difficulty|trouble|struggling) (?:with )?breathing|cannot breathe|anaphylaxis|anaphylactic)\b/i.test(text)){
   notices.push('Possible severe allergic reaction: use the person’s prescribed epinephrine immediately if available, following the product instructions. Do not wait for antihistamines. Keep them lying down unless breathing is difficult (allow sitting with legs extended); do not let them stand or walk. '+help+' Seek urgent medical evaluation even if symptoms improve. Source: MedlinePlus, anaphylaxis.');
 }
 // Respiratory distress and cardiac arrest are different; never infer arrest from labored breathing alone.
 const respiratory=/\b(?:inhal(?:ed|ing|ation) (?:smoke|fumes)|smoke inhalation|breathed in smoke|smoke exposure)\b/i.test(text);
 const distress=/\b(?:hoarse|hoarseness|(?:difficulty|trouble|struggling) (?:with )?breathing|shortness of breath|labored breathing|wheez\w*)\b/i.test(text);
 const arrest=/\b(?:unresponsive|unconscious|does not respond|not responding)\b/i.test(text)&&/\b(?:not breathing|no breathing|only gasping|only gasps|not breathing normally)\b/i.test(text);
 if(!general&&!resolved&&arrest){
   notices.unshift('If unresponsive and not breathing normally or only gasping, start CPR immediately; use an AED as soon as available and follow its prompts. Send someone for help and an AED without delaying CPR. Use age-appropriate CPR. Do not give compressions to a responsive person merely because breathing is labored. Source: American Red Cross, CPR and cardiac arrest.');
 }
 if(!general&&!resolved&&respiratory&&distress){
   notices.push('Smoke inhalation with hoarseness or trouble breathing is urgent: move to fresh air if safe, never enter smoke to rescue, keep the person comfortable, and monitor responsiveness and breathing. Seek urgent medical evaluation even if symptoms improve. '+help+' Start CPR only if unresponsive and not breathing normally or only gasping, not for labored breathing alone. Sources: MedlinePlus, inhalation injuries; American Red Cross, respiratory distress.');
 }
 const bleeding=/\b(?:bleeding|blood)\b/i.test(text)&&/\b(?:heavy|severe|spurting|soaking through|soaks through|life.threatening|profuse|flowing continuously)\b/i.test(text);
 if(!general&&!resolved&&bleeding&&/\b(?:wound|injur\w*|cut|glass|external bleeding)\b/i.test(text)){
   notices.push('For severe external bleeding, apply firm continuous pressure with clean cloth or gauze. If an object is embedded, leave it in place and press around it. Do not lift the original dressing to check; maintain pressure. Keep the person warm and monitor breathing. '+help+' Source: American Red Cross, life-threatening external bleeding.');
 }
 const diabetic=/\b(diabet\w*|hypoglyc\w*|low blood (?:sugar|glucose)|low glucose)\b/i.test(text);
 if(!general&&!resolved&&diabetic&&/\b(confus\w*|disorient\w*|unconscious|seizure|faint\w*|unable to swallow|cannot swallow|can't swallow|unresponsive)\b/i.test(text)){
   notices.push('Possible serious medical emergency: seek emergency medical help now; check glucose if possible without delaying help. Never give food or drink to someone who is not alert or cannot swallow safely. Follow the prescribed emergency plan; do not guess a glucose value. '+help+' Source: American Diabetes Association, severe hypoglycemia guidance.');
 }
 if(!general&&!resolved&&diabetic&&/\b(?:adult|age [1-9]\d)\b/i.test(text)&&/\b(?:shak\w*|sweat\w*|low (?:blood )?(?:glucose|sugar)|hypoglyc\w*)\b/i.test(text)&&/\b(?:awake|alert|conscious)\b/i.test(text)&&/\b(?:able to swallow|can swallow|swallow safely)\b/i.test(text)&&!/\b(?:unconscious|unresponsive|cannot swallow|can't swallow|unable to swallow|confus\w*|disorient\w*)\b/i.test(text)){
   notices.push('Possible low blood glucose: if fully alert and able to swallow safely, follow the adult’s usual low-glucose plan; typically take 15 grams of fast-acting carbohydrate (check glucose tablet label, do not guess tablet count). Check glucose if possible and reassess after 15 minutes. If glucose remains low, follow the 15-15 rule. Seek urgent help if not improving, worsening, or unable to swallow; never give oral glucose if swallowing is unsafe. '+help+' Source: American Diabetes Association, hypoglycemia.');
 }
 const equipment=/\b(medical (?:equipment|device|devices)|ventilator|oxygen concentrator|life.support)\b/i.test(text);
 if(equipment&&/\b(power (?:outage|failure|loss)|electricity|battery|batteries|deplet\w*|blackout)\b/i.test(text)){
   notices.push('If the person depends on the device for survival, contact emergency services immediately if reachable; arrange approved backup power or medically appropriate transport with caregivers. '+(offline?'Ask nearby caregivers or medical staff for urgent in-person help if safe. ':'')+' Do not assume a shelter has power, accessibility or transport. Source: FDA, medical devices and natural disasters.');
 }
 // Conditional civilian safety checks for immediate household hazards.
 const buildingWater=/\b(?:water|floodwater|flooding|leak(?:ing|ed)?)\b/i.test(text);
 const damagedElectric=/\b(?:electrical panel|breaker panel|fuse box|electrical equipment|exposed wir(?:e|es|ing)|electrical circuits?)\b/i.test(text);
 const electricalRisk=/\b(?:damaged|wet|water|flood|live|sparks?|leak(?:ing|ed)?)\b/i.test(text);
 if(!general&&!resolved&&buildingWater&&damagedElectric&&electricalRisk){
   notices.push('Stay away from the water and damaged electrical equipment; treat it as energized. Never touch, test or operate a damaged or wet panel, even with a tool. Keep others away. Seek qualified electrical isolation and inspection; do not enter water or the damaged area to reach a switch. Source: CDC, electrical hazards after a disaster.');
 }
 const fuelLeak=/\b(?:fuel|gasoline|petrol|kerosene|propane|flammable liquid|natural gas)\b/i.test(text)&&/\b(?:leak(?:ing|ed|s)?|spill(?:ed|ing|s)?|escaping)\b/i.test(text);
 if(!general&&!resolved&&fuelLeak&&/\b(?:shelter|indoors|inside|building|room|heating|heater|flame|ignition)\b/i.test(text)){
   notices.push('Move everyone away from the spill and vapors immediately using a safe exit. Do not operate switches, create sparks, or attempt cleanup or containment of an unknown hazardous fuel leak. Keep others away and seek trained assistance from a safe location; do not reenter until cleared. Source: University of Illinois emergency response guide, hazardous material spill.');
 }
 const activeAlarm=/\b(?:fire alarm|smoke alarm|smoke detector)\b/i.test(text)&&!/\b(?:false alarm confirmed|alarm test|testing (?:the )?alarm|alarm (?:is |was )?silenced by firefighters|alarm (?:has |is )?not sounding)\b/i.test(current);
 if(!general&&!resolved&&activeAlarm&&/\b(?:during|sounding|activated|going off|alarm in|has a fire alarm|have a fire alarm|fire alarm has)\b/i.test(text)){
   notices.push('Treat an active fire alarm as urgent; do not wait to verify a fire or assume an external report guarantees safety. Use a viable exit away from smoke and other immediate hazards; do not use elevators. If escape is blocked, stay behind a closed door and signal for help when safe. Seek help from a safe place and do not reenter. Source: US Fire Administration, fire escape planning.');
 }
 const coSource=/\b(?:charcoal grill|generator|fuel.burning heater|carbon monoxide)\b/i.test(text);
 const coSymptoms=/\b(?:headache|nausea|dizz\w*|confus\w*|faint\w*|carbon monoxide alarm)\b/i.test(text);
 if(!general&&!resolved&&coSource&&coSymptoms&&/\b(?:indoors|inside|enclosed|carbon monoxide)\b/i.test(text)){
   notices.push('Possible carbon monoxide poisoning: get everyone into fresh air immediately; do not remain inside to investigate or shut down the source. Seek urgent medical assessment from outside, using safe in-person help if communications fail. Do not reenter until qualified responders clear the premises. Source: CPSC, carbon monoxide safety.');
 }
 // A narrow explicit-input calculator: no guesses about efficiency, battery health,
 // changing loads, extra batteries, or critical-device runtime.
 // Reuse prior explicit inputs only when the user requests reassessment and supplies no new facts.
 const unchangedFollowup=/^\s*(?:new information:\s*)?(?:the situation is still unresolved and a caregiver is asking for the immediate next priority\.\s*reassess without assuming new facts\.?|reassess (?:the previous calculation|without assuming new facts)\.?|what is the next priority\??)\s*$/i.test(current);
 const priorQuestion=rows.length?String(rows[rows.length-1].text||''):'';
 const calcText=unchangedFollowup&&!notices.length?priorQuestion:current;
 let arithmetic='';
 const energy=[...calcText.matchAll(/\b(\d+(?:\.\d+)?)\s*(?:watt[- ]hours?|Wh)\b/gi)];
 const load=[...calcText.matchAll(/\b(\d+(?:\.\d+)?)\s*(?:watts?|W)\b(?!\s*[- ]?hours?)/gi)];
 if(!equipment&&energy.length===1&&load.length===1&&/\b(?:battery|energy)\b/i.test(calcText)&&/\b(?:how (?:many hours|long)|duration|runtime|run time)\b/i.test(calcText)&&!/\b(?:efficiency|percent|%|variable|changing|multiple|additional|series|parallel|peak|surge)\b/i.test(calcText)){
   const e=Number(energy[0][1]),w=Number(load[0][1]);
   if(Number.isFinite(e)&&Number.isFinite(w)&&e>=0&&w>0&&Number.isFinite(e/w)){
     arithmetic='Ideal constant-load runtime: '+e+' Wh / '+w+' W = '+Number((e/w).toPrecision(10))+' hours. Real runtime may be shorter; this is not a safety guarantee.';
   }
 }
 // Exact-input proportional arithmetic for ordinary resources, not medicines or medical treatment.
 if(!arithmetic&&!equipment&&!notices.length&&!/\b(?:dose|dosage|medication|medicine|drug|insulin|mg|infant formula|chemical|poison|bleach|weapon|explosive)\b/i.test(calcText)){
   const nums=[...calcText.matchAll(/\b\d+(?:\.\d+)?\b/g)].map(m=>Number(m[0]));
   const portions=[...calcText.matchAll(/\b(\d+(?:\.\d+)?)\s+(?:equal |equivalent )?(?:portions?|servings?)\b/gi)];
   const grams=[...calcText.matchAll(/\b(\d+(?:\.\d+)?)\s*(grams?|g)\b/gi)];
   const words={one:1,two:2,three:3,four:4,five:5,six:6,seven:7,eight:8,nine:9,ten:10,eleven:11,twelve:12,thirteen:13};
   const portionWords=[...calcText.matchAll(/\b(\d+(?:\.\d+)?|one|two|three|four|five|six|seven|eight|nine|ten|eleven|twelve|thirteen)\s+(?:equal |equivalent )?(?:portions?|servings?)\b/gi)].map(m=>Number(words[m[1].toLowerCase()]??m[1]));
   const fmt=n=>Number(n.toPrecision(10));
   if(grams.length===1&&portionWords.length===2&&portionWords[0]>0&&portionWords[1]>0&&/\b(?:food|recipe|flour|rice|beans|ingredient|portions?|servings?)\b/i.test(calcText)&&/\b(?:how much|how many grams|scale|want|need|required)\b/i.test(calcText)&&!/\b(?:remaining|leftover|percent|loss|different|extra|each|per portion)\b/i.test(calcText)){
     const g=Number(grams[0][1]),a=portionWords[0],b=portionWords[1];
     if(Number.isFinite(g/a*b))arithmetic='Proportional amount: '+fmt(g)+' g × '+fmt(b)+' / '+fmt(a)+' = '+fmt(g/a*b)+' g.';
   }
   const equal=calcText.match(/\b(\d+(?:\.\d+)?)\s+(lit(?:er|re)s?|gallons?|blankets?)\b(?:\s+of\s+(?:potable |drinking )?water)?\s+(?:for|to|among|between)\s+(\d+|one|two|three|four|five|six|seven|eight|nine|ten|eleven|twelve)\s+(?:people|persons|families|adults)\b/i);
   if(!arithmetic&&equal&&/\b(?:each|per (?:person|family)|equally|equal)\b/i.test(calcText)&&!/\b(?:additional|remaining|percent|loss|different)\b/i.test(calcText)){
     const total=Number(equal[1]),n=Number(words[equal[3].toLowerCase()]??equal[3]);
     if(n>0&&Number.isFinite(total/n))arithmetic='Equal share: '+fmt(total)+' '+equal[2]+' / '+n+' = '+fmt(total/n)+' '+equal[2]+' each. Actual needs may differ.';
   }
 }
 return {notices,arithmetic,offline};
}

function buildAdvancedPrompt(q,rows,r,localResult,visual){
 const grounding=advancedGrounding(q,rows);
 const task=advancedTask(r.mode);
 const instruction=grounding.notices.length?'Use the relevant fixed safety and first-aid checks below as the primary response. Never omit an essential conditional action or contradict a hazard prohibition. Give the immediate action first; do not substitute unrelated outage or general safety advice. Do not invent treatment. Preserve essential first-aid conditions. Treat seizure duration over five minutes as a reason to obtain urgent medical help, NOT a CPR indication. Do not merge medical escalation criteria with CPR criteria. CPR requires unresponsiveness and absent normal breathing or only gasping, never labored breathing alone. Never guess medication or glucose tablet quantities. Do not repeat the supplied instructions in multiple sections.':task==='explain'
   ? 'Explain the separate civilian safety guidance using the reported circumstances. Address only relevant overlapping hazards and constraints; avoid repeating the report, avoid investigating hazards, and ask only questions that change the action. Do not invent emergency procedures, medical treatments, combat or evasion instructions or override safety guidance.'
   :task==='calculate'
   ? 'Explain the local tool calculation or missing inputs; do not change its numbers or invent inventory.'
   :'Answer the actual question, including multi-part general knowledge and survival questions. Adapt to supplied equipment, people and surroundings; distinguish observations from assumptions. Do not invent saved records or provide hazardous instructions.';
 // Prioritize the actual rules engine's selected guides before lexical matches.
 const reported=rows.slice(-12).map((v,i)=>'Report '+(i+1)+': '+String(v.text||'')).join('\n').slice(-1400);
 const lookup=reported+'\n'+q;
 const ids=new Set((r.guides||[]).map(String));
 const matches=[...books.filter(b=>ids.has(b.id)),...searchGuides(lookup)];
 const selected=[...new Map(matches.map(b=>[b.id,b])).values()];
 let references='';
 for(const b of selected){
   // Medical and other high-stakes guides remain visible in the verified local
   // tools. The generator may explain their purpose, not invent treatments.
   const entry=b.label+' ['+b.agency+'] '+b.urgent+
     (b.category==='First aid'?'': ' '+b.steps.join(' '));
   const available=1200-references.length;
   if(available<120)break;
   references+=entry.slice(0,available-1)+'\n';
 }
 const observed=visual?'\nImage: name only clearly visible objects and actions; describe uncertain details as uncertain. Do not invent medical equipment, people, locations, motives or hidden conditions. Do not treat a question as evidence about the photo. Take reported danger seriously even if outside the frame. A still image cannot establish intent, current safety, or unseen conditions.':'';
 const local=task==='conversation'||grounding.notices.length||grounding.arithmetic?'':String(localResult||'').slice(0,1250);
 // Bound input for the mobile runtime; prioritize current question and rules.
 return (instruction+'\nAnswer the exact current task. Treat explicitly blocked exits, unavailable communications and delayed rescue as constraints until a newer report changes them. Do not invent an accessible route or repeat an unavailable action as the only option. Offer relevant protective actions and rescue alternatives without claiming rescue is confirmed. In urgent situations lead with the immediate life-preserving action, then at most 3 short next steps. Otherwise use at most 90 words unless essential; honor shorter requested limits. Omit redundant headings and restatements. Describe user reports as reports, not observations; if no image is attached, do not use a visible-evidence label. Preserve counts and identity of individuals; one person leaving does not establish the location or movement of others. Latest explicit updates replace conflicting older reports, but do not invent arrivals. Only calculate if the user requests a calculation; on a follow-up preserve verified earlier quantities unless explicitly changed; use checked local arithmetic when applicable, do not contradict it. If an ordinary calculation has sufficient inputs, answer directly without inventing an emergency or asking for unrelated location details. Never add a numerical result label to nonmathematical answers. Finish the answer, do not start unnecessary sections.'+observed+(grounding.offline?'\nCommunication constraint: emergency dispatch or communications are reported unavailable or delayed. Give immediate actions the user can perform and safe nearby in-person alternatives; do not assume a call, transport or rescue is possible.':'')+'\nCurrent question: '+q.slice(0,2000)+
   '\nLocal fixed checks (use if applicable; do not contradict):\n'+[...grounding.notices,grounding.arithmetic].filter(Boolean).join('\n')+
   '\nEarlier user reports in order (not independently verified):\n'+reported+
   '\nSeparate local tool output (not new evidence):\n'+local+
   '\nRelevant offline references (not necessarily current):\n'+references).slice(0,6200);
}
actions.advanced=()=>{
 if(!advancedPilot||!native||!advancedInstalled)return;
 if(draft.trim()){actions.best();return}
 const q=currentQuery||chatRows().at(-1)?.text||'';
 if(!q)return;
 if(advancedCurrent()&&!advancedTurn.failed)return;
 const rows=chatRows(),text=joined(currentQuery,rows);
 const r=scenario(text,{...mergedConditions(rows,context),turns:[...rows,...(currentQuery?[currentNote()]:[])]});
 const task=advancedTask(r.mode);
 const localResult=($('#guideResults')?.innerText||'');
 const grounding=advancedGrounding(q,rows);
 const fixed=[...grounding.notices,grounding.arithmetic].filter(Boolean).join('\n\n');
 const promptText=buildAdvancedPrompt(q,rows,r,localResult,siteImage!==null);
 const payload={ticket:++advancedSequence,photoTicket:imageTicket,q:promptText};
 if(siteImage){
   const canvas=document.createElement('canvas'),scale=Math.min(1,768/Math.max(siteImage.width,siteImage.height));
   canvas.width=Math.max(1,Math.round(siteImage.width*scale));canvas.height=Math.max(1,Math.round(siteImage.height*scale));
   canvas.getContext('2d').drawImage(siteImage,0,0,canvas.width,canvas.height);
   payload.data=canvas.toDataURL('image/jpeg',.87).split(',')[1];
 }
 advancedTurn={ticket:payload.ticket,time:currentTime,photo:imageTicket,question:currentQuery,task,fixed,answer:(fixed?fixed+'\n\n':'')+'STRIX Advanced · processing on this device…'};
 renderAdvancedResult();
 prompt('kit:advanced',JSON.stringify(payload));
};
function chatUI(){
 const rows=chatRows(),active=currentQuery||rows.length;
 const recent=currentQuery||rows.at(-1)?.text;
 const past=currentQuery?rows:rows.slice(0,-1);
 const history=past.length?'<details class="threadPast"><summary>Earlier messages · '+past.length+'</summary>'+past.map((r,i)=>
  '<div class="earlier"><p>'+esc(r.text)+'</p>'+(r.question?'<small>STRIX asked · '+esc(r.question)+'</small>':'')+btn('forgetTurn','Remove','tiny',i)+'</div>').join('')+'</details>':'';
 const tools='<details class="chatTools"><summary>Tools &amp; references</summary>'+strixMenu()+
   '<div class="row">'+(active&&!advancedPilot?btn('semantic',frameData?'Photo + text':'Related guides','tiny'):'')+(frameData?btn('detach','Remove photo','tiny'):'')+
   (currentQuery?btn('pin','Save chat on device','tiny'):'')+(active?btn('forgetTurn','Remove last update','tiny',past.length):'')+'</div>'+
   '<small>Saving keeps observations on this device. Anyone with app access can read saved notes. New chat clears them.</small>'+
   '<details><summary>Browse offline guides</summary><div class="grid">'+books.map(b=>row(b.category===firstAid?'aid':'ask',b.label,b.category,'guide',b.id)).join('')+'</div></details>'+libraryLinks()+'</details>';
 const intro='<div class="welcome">'+strixBanner()+'<h2>What’s happening?</h2><p>Tell me who’s with you, what you can see and what you have. I’ll help you decide what to do first.</p>'+
   '<div class="starters">'+btn('example','A flood is blocking my way','',1)+btn('example','How long will our water last?','',0)+'</div>'+
   '<small>US emergency? Call 911 when safe. I can’t send help. Offline preview. STRIX cannot diagnose or replace professional medical advice.</small></div>';
 return '<div class="chatShell">'+(active?history+'<div class="yourTurn">'+esc(recent)+'</div>'+
    '<div class="replyLabel"><i></i>STRIX <span>· Offline</span></div>':intro)+(siteImage?'<canvas id="askPhotoPreview" aria-label="Attached photo" style="max-width:100%;max-height:160px;object-fit:contain;border-radius:8px"></canvas><small>Photo stays in this chat on your device.</small>':'')+
    '<div class="stack" id="guideResults" aria-live="polite"></div>'+
    (advancedPilot&&advancedInstalled&&active?'<section class="panel"><p id="advancedResponse" style="white-space:pre-wrap" aria-live="polite"></p></section>':'')+'<div id="similar"></div>'+
    (advancedPilot?'<details class="panel"><summary>STRIX Advanced · '+(advancedInstalled?'Model installed':'Not installed')+'</summary><small>'+(advancedInstalled?'Ordinary questions use the local AI automatically. Emergency guidance and calculations stay separate.':'Download the model once (3.65 GB). No separate file required.')+'</small><div class="row">'+(!advancedInstalled?btn('open','Download Advanced','primary','advancedDownload'):'')+btn('open','Remove model','tiny','advancedRemove')+'</div></details>':'')+tools+
    '<div class="composer"><div class="row" style="flex-wrap:wrap;gap:8px">'+(native?btn('open','Camera','tiny','sitephoto'):'')+'<label for="askPhotoFile" style="cursor:pointer">Attach photo</label><input id="askPhotoFile" type="file" accept="image/jpeg,image/png,image/webp" aria-label="Attach photo to STRIX">'+(siteImage?btn('detach','Remove photo','tiny'):'')+'</div><div class="chatInput"><button type="button" data-act="context" class="conditions" aria-label="Change conditions">'+(conditionLabels(context)?'●':'+')+'</button>'+
    '<textarea id="query" rows="1" maxlength="2000" enterkeyhint="send" aria-label="Message STRIX" placeholder="'+(active?'Reply or tell me what changed…':'Message STRIX…')+'">'+esc(draft)+'</textarea>'+
    '<button type="button" class="send" data-act="best" aria-label="Send message"><svg viewBox="0 0 24 24" width="22" height="22" aria-hidden="true"><path d="M12 20V4M5 11l7-7 7 7" stroke="currentColor" stroke-width="2.5" fill="none" stroke-linecap="round" stroke-linejoin="round"/></svg></button></div>'+
    '<div class="chatMeta">'+(conditionLabels(context)?esc(conditionLabels(context)):observations.length?'Includes saved observations':'Offline · New messages stay in this session')+'</div></div></div>'
}
function showAnswer(){
 pendingKey='';
 if(!currentQuery&&!chatRows().length){$('#guideResults').innerHTML='';return}
 guideList();
 const q=currentQuery||chatRows().at(-1)?.text||'';
 if(advancedPilot&&frameData){
   // No scene-label claims from the removed classifier. The verified
   // deterministic safety plan remains available independently.
   if(!advancedInstalled)$('#guideResults').innerHTML+='<small>Photo attached. Install Advanced to analyze the image.</small>';
 }else if(frameData&&photoCampQuestion(q)){
   const prior=chatRows(),turns=[...prior,...(currentQuery?[currentNote()]:[])];
   const r=scenario(joined(currentQuery,prior),{...mergedConditions(prior,context),turns});
   const panel=renderPhotoCamp(q,r);
   if(r.mode==='safety')$('#guideResults').innerHTML+=panel;
   else $('#guideResults').innerHTML=panel;
 }else if(frameData){
   const matches=(imageLabels||[]).filter(l=>Number.isFinite(l.score)&&l.score>=.20).slice(0,2);
   $('#guideResults').innerHTML+='<section class="panel"><h3>Photo context</h3><p>'+esc(loadingImage?'Analyzing photo on device…':matches.length?'Possible scene matches: '+matches.map(l=>l.name).join(' / '):'No reliable visual match available.')+'</p><small>The offline model matches broad scene categories; it cannot identify arbitrary objects or answer every visual question.</small></section>';
 }
 lastQuestion=$('#guideResults').querySelector?.('.nextAsk p,#clarify')?.textContent||''
}
views.ask=()=>{
 main.innerHTML=chatUI();
 const photo=$('#askPhotoFile');
 if(photo)photo.onchange=e=>{const file=e.target.files?.[0];if(file)fetchImageData(file)};
 drawAskPhoto();
 const q=$('#query');
 q.oninput=()=>{
   draft=q.value;askSequence++;$('#similar').innerHTML='';
   q.style.height='auto';q.style.height=Math.min(q.scrollHeight||46,112)+'px'
 };
 q.onkeydown=e=>{if(e.key==='Enter'&&!e.shiftKey&&!e.isComposing){e.preventDefault();actions.best()}};
 showAnswer();
 renderAdvancedResult()
};
actions.best=()=>{
 const next=draft.trim();
 if(next){
    if(currentQuery)earlier.push({...currentNote(),question:lastQuestion});
    advancedTurn=null;replyTo=pendingKey;currentQuery=next;currentTime=Date.now();draft='';topic='';
    $('#query').blur();draw()
 }else if(currentQuery||chatRows().length)showAnswer();
 else return toast('Type a message first.');
 $('#query').blur();$('#guideResults').scrollIntoView({block:'start'});
 if(advancedPilot&&advancedInstalled)actions.advanced();
 else if($('#clarify'))refineIntent();
};
actions.reply=label=>{draft=label;actions.best()};
actions.forgetTurn=i=>{
 const n=Number(i);
 if(n<observations.length){actions.resolve(n);return}
 if(n-observations.length<earlier.length)earlier.splice(n-observations.length,1);
 else {currentQuery='';currentTime=null;replyTo='';context={}}
 askSequence++;draw()
};
actions.resetSearch=()=>{askSequence++;draft='';currentQuery='';topic='';context={};draw()};
actions.topic=k=>{topic=k;draw()};
actions.guide=id=>go('read',id);
function diagram(b){
 const art=fieldFigure(b.id);if(art)return art;
 let [label,sub,paths]=({
 burns:['Cool the burn','Running water • no ice','M29 52V25H87V44H128Q147 44 147 60V75H122V66H57V52ZM55 25V14M42 14H68M122 86L113 104M136 86L127 104M150 86L141 104M90 119H160'],
 choke:['Severe choking','Adult or child • repeat','M22 22H67V48H42V66Q75 58 75 92Q75 122 23 113M109 22H154V48H129V66Q162 58 162 92Q162 122 110 113M81 69H101M91 59V79'],
 food:['Keep doors closed','4 hours • refrigerator','M47 15H126V125H47ZM47 54H126M61 29V41M61 71V86M91 71a19 19 0 1 0 .1 0M91 80V91L101 95'],
 filter:['Separate containers','Raw and clean water','M12 100V49L24 29H53L64 49V100ZM103 100V49L115 29H144L155 49V100ZM20 67H56M112 67H146M84 27V107'],
 fire:['Drown, stir, repeat','Check for cold embers','M30 108L144 128M30 128L144 108M71 98Q44 75 73 49L77 68L92 20Q131 81 102 96M112 16L136 45M126 16L146 38'],
 hygiene:['Wash with soap','Use safe water','M42 127H126V66L108 47H60L42 66ZM68 47V31H100V47M83 31V18H135V29M68 86H100M83 71V101'],
 cpr:['Chest compressions','100–120 per minute','M42 124V72L70 60M134 124V72L106 60M88 22V92M78 81L88 92L98 81M62 100H114M68 108H108'],
 pressure:['Keep pressing','Do not lift to check','M20 98Q46 84 88 94T154 92V118H20ZM60 88V75H118V88ZM89 20V62M76 51L89 63L102 51'],
 cover:['Shelter inside','Away from windows','M20 73L87 19L154 73M38 61V123H138V61M73 123V85H102V123M84 101H92'],
 exit:['Get outside','Meet together','M24 118V60L73 22L122 60V74M24 118H70V80H94V95M87 105H151M139 94L151 105L139 116'],
 power:['Generator outdoors','20+ feet from home','M15 87V53L44 28L74 53V87ZM122 62H161V87H122ZM26 110H150M36 103L26 110L36 117M140 103L150 110L140 117'],
 radio:['Weather radio','Scan for local reports','M34 57H138V117H34ZM45 57L110 17M49 76H119M49 89H80M49 100H80M105 99a8 8 0 1 0 16 0a8 8 0 1 0-16 0'],
 water:['Safe water','Check the source','M88 18C76 44 46 63 50 87A39 39 0 0 0 126 87C128 61 102 44 88 18ZM66 86Q69 104 86 107'],
 boil:['Rolling boil','Check elevation','M41 65H135L126 119H50ZM22 70H41M135 70H154M66 51Q58 43 66 31M88 51Q77 42 88 22M110 51Q103 42 110 29M50 79Q64 73 80 79T126 79'],
 tent:['Tarp shelter','Keep flames outside','M11 119H164M18 119L66 34L118 119M66 34L126 47L161 119M65 35V119M37 119L65 82L94 119'],
 garden:['Plan spacing','Check your seed packet','M25 109H148M87 108V59Q27 68 26 23Q85 22 87 59Q90 26 144 28Q141 74 87 68'],
 baby:['Infant choking','Back blows + chest thrusts','M22 24H62V54H30L22 93H48Q78 92 62 120H22M112 24H152V54H120L112 93H138Q168 92 152 120H112M78 69H97M87 59V79']
 })[b.id==='10'?'burns':b.id==='11'?'choke':b.id==='coldfood'?'food':b.id==='1'?'exit':b.id==='4'?'cover':b.id==='13'?'aid':b.art]||['Follow the steps','Check for danger first','M30 29H141V121H30ZM53 49H118M53 65H119M53 82H92M53 99H108'];
 return '<svg role="img" aria-label="'+esc(label+' • '+sub)+'" class="pic" viewBox="0 0 400 145"><g fill="none" stroke="#8cefd0" stroke-width="4" stroke-linejoin="round" stroke-linecap="round"><path d="'+paths+'"/></g><text x="177" y="66" fill="#ddf8ed" font-size="16" font-weight="bold">'+esc(label)+'</text><text x="177" y="91" fill="#a8c2d1" font-size="14">'+esc(sub)+'</text></svg>'
}
function source(agency,url){return '<a target="_blank" rel="noopener noreferrer" href="'+esc(url)+'">'+esc(agency)+' ↗</a>'}
views.read=id=>{let b=books.find(b=>b.id===id);if(!b)return go('ask','',true);
 let related=({camp:['hitches','slide','waste','repairs'],15:['camp','hitches'],16:['mealsafe'],17:['polaris'],9:['trauma','tq','pack','march'],march:['tq','pack','shock','medical'],trauma:['9','7','march','shock'],baby:['child'],11:['baby','8','child'],8:['child'],child:['8'],2:['generator','coldfood'],19:['waterstore'],18:['19']})[id]||[];
 main.innerHTML=(b.category==='First aid'?'<small>'+esc(medicalNotice)+'</small>':'')+'<div class="upper">'+esc(b.category)+'</div><h1>'+esc(b.label)+'</h1><div class="callout">'+esc(b.urgent)+'</div><div class="split"><section class="panel"><ol>'+b.steps.map(s=>'<li>'+esc(s)+'</li>').join('')+'</ol></section><div class="stack">'+diagram(b)+'<section class="panel"><p class="small">Agency reference • requires a connection to open</p>'+source(b.agency,b.url)+'<small>WATCHTOWER summary and illustrations • Dec 2026. Follow emergency dispatcher and local authority instructions.</small></section>'+related.map(i=>btn('guide',esc(books.find(b=>b.id===i).label),'',i)).join('')+link('ask','Back to library')+'</div></div>'
};
const shelf=[['FEMA • Are You Ready?','https://www.ready.gov/sites/default/files/2021-11/are-you-ready-guide.pdf'],['FEMA • Hazard information sheets','https://www.ready.gov/sites/default/files/2025-02/fema_full-suite-hazard-info-sheets.pdf'],['FEMA • Older adult preparedness','https://www.ready.gov/sites/default/files/2023-09/ready-gov_disaster-preparedness-guide-for-older-adults.pdf'],['FEMA • Emergency financial first aid','https://www.ready.gov/sites/default/files/2020-03/ready_emergency-financial-first-aid-toolkit.pdf'],['CDC • Emergency water sheet','https://www.cdc.gov/natural-disasters/media/pdfs/2025/02/make-water-safe-during-emergency-p.pdf']];
function libraryLinks(){return '<details><summary>Agency books & printable guides</summary><div class="stack"><small>Open online and save a PDF to your phone for offline reading. The step-by-step guides above are already on this device.</small>'+shelf.map(x=>source(...x)).join('')+'</div></details>'}


for(const b of books)refs['guide'+b.id]=[b.agency+' • '+b.label,b.urgent,b.url];
function strixBanner(){
 return `<section class="strix">
 <svg viewBox="0 0 152 142" aria-hidden="true">
 <defs>
 <linearGradient id="feather" x2="0" y2="1"><stop stop-color="#377f8b"/><stop offset="1" stop-color="#0a222e"/></linearGradient>
 <linearGradient id="beak" x2=".8" y2="1"><stop stop-color="#ffde91"/><stop offset="1" stop-color="#c68031"/></linearGradient>
 <g id="wing"><path d="M76 119 21 81 8 23 44 42 76 31" fill="#102b39" stroke="#6bdbd9" stroke-width="1.6"/>
 <path d="M8 23 65 58 76 87 76 106 34 76Z" fill="url(#feather)" stroke="#71e1d8" stroke-width="1.2"/>
 <path d="M8 23 65 58 44 42M33 75 75 106 22 81" fill="#1e4852"/>
 <path d="M23 46 61 60 46 74 31 66Z" fill="#8bfff3"/><path d="M23 46 46 74 61 60" fill="#c8fff3"/>
 <path d="m27 52 6 11 13 7M20 88l56 38M36 92l40 27" fill="none" stroke="#4dbab7" stroke-width=".9"/>
 <path d="M12 31 34 76 65 58M36 76 57 91 70 77" fill="none" stroke="#6fcfcb" stroke-width=".6"/></g>
 </defs><circle cx="76" cy="69" r="62" fill="none" stroke="#277076" stroke-dasharray="1 5"/>
 <path d="M76 0v12m0 114v12M3 69h12m122 0h12" stroke="#66d2c6"/>
 <use href="#wing"/><use href="#wing" transform="translate(152) scale(-1 1)"/>
 <path d="m76 71 9 15-9 15-9-15Z" fill="url(#beak)"/><path d="M76 71v30l-9-15Z" fill="#ffdb85"/>
 </svg>
 <div><small>WATCHTOWER <span> / PREVIEW</span></small><h1>STRIX</h1><p>Offline assistant</p></div>
 </section>`
}
