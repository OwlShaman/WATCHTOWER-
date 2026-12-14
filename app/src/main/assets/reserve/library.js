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
 if((currentQuery||observations.length)&&askLocal(joined(currentQuery)))return;

 let result=searchGuides(currentQuery).filter(b=>!topic||b.category===topic),first=result[0];
 if(currentQuery&&!first){
   $('#guideResults').innerHTML='<section class="panel"><h2>I need more information</h2><p id="clarify">'+esc(topicQuestion(currentQuery))+'</p><p>I cannot confirm a safe action from this message. In immediate danger, call 911 from safety.</p></section>';
   return
 }
 $('#guideResults').innerHTML=(currentQuery&&first?'<section class="panel"><div class="upper">Possible match • confirm before opening</div><h2>'+esc(first.label)+'</h2><p>These are search results. I could not verify an action plan from this description.</p>'+btn('guide','Open steps','primary',first.id)+'</section>':'')+'<div class="grid">'+result.slice(currentQuery?1:0).map(b=>row(b.category===firstAid?'aid':'ask',b.label,b.agency,'guide',b.id)).join('')+'</div>'+(!result.length?'<p>No guide matched. Try a short phrase or browse the categories. For emergencies call 911.</p>':'')
}
const firstAid='First aid';
views.ask=()=>{
 main.innerHTML=strixBanner()+strixMenu()+'<section class="panel">'+'<label>Question or situation<textarea id="query" rows="3" maxlength="2000" placeholder="What happened? Include injuries, location and supplies.">'+esc(currentQuery)+'</textarea></label>'+(conditionLabels(context)?'<small class="mint">'+esc(conditionLabels(context))+'</small>':'')+'<div class="row">'+btn('best','Check','primary')+btn('context',Object.values(context).some(Boolean)?'Conditions • on':'Conditions','tiny')+btn('resetSearch','Clear')+'</div><small>Check the match. STRIX cannot diagnose, see your surroundings or call for you. In a US emergency call 911.</small></section>'+sessionUI()+'<div class="chipbar">'+btn('example','Water math','tiny','0')+btn('example','Multiple risks','tiny','3')+btn('example','Lost in a flood','tiny','1')+btn('example','Boiling water','tiny','2')+'</div><div class="chipbar">'+['',...new Set(books.map(b=>b.category))].map(k=>btn('topic',k||'All',k===topic?'on':'',k)).join('')+'</div><div class="stack" id="guideResults"></div>'+libraryLinks()+'<details><summary>About STRIX</summary><p>Survival, Tactical Reasoning, Intelligence &amp; eXecution</p><p>Powered by WATCHTOWER</p><p>When civilization goes silent, intelligence survives.</p><small>Local rules, reference material inside the signed app, an on-device guide matcher and photo classifier. No emergency dispatch. No clinical validation. Source links open online.</small></details>';
 $('#query').oninput=()=>{currentQuery=get('query');askSequence++;$('#similar').innerHTML='';if(topic){topic='';document.querySelectorAll('.chipbar + .chipbar button').forEach((e,i)=>e.classList.toggle('on',i===0))}guideList()};$('#query').onkeydown=e=>{if(e.key==='Enter')actions.best()};guideList()
};
actions.resetSearch=()=>{askSequence++;context={};currentQuery='';topic='';draw()};
actions.topic=k=>{topic=k;currentQuery='';draw()};
actions.best=()=>{if(currentQuery||observations.length){if(askLocal(joined(currentQuery))){$('#query').blur();$('#guideResults').scrollIntoView({block:'start'});return}let b=searchGuides(currentQuery)[0];if(b)$('#guideResults').scrollIntoView({block:'start'});else {$('#guideResults').scrollIntoView({block:'start'});refineIntent()}}else toast('Describe what happened.')};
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
 main.innerHTML=(b.category==='First aid'?'<small>Preview · Independent medical review pending. Follow emergency dispatch instructions.</small>':'')+'<div class="upper">'+esc(b.category)+'</div><h1>'+esc(b.label)+'</h1><div class="callout">'+esc(b.urgent)+'</div><div class="split"><section class="panel"><ol>'+b.steps.map(s=>'<li>'+esc(s)+'</li>').join('')+'</ol></section><div class="stack">'+diagram(b)+'<section class="panel"><p class="small">Agency reference • requires a connection to open</p>'+source(b.agency,b.url)+'<small>WATCHTOWER summary and illustrations • Dec 2026. Follow emergency dispatcher and local authority instructions.</small></section>'+related.map(i=>btn('guide',esc(books.find(b=>b.id===i).label),'',i)).join('')+link('ask','Back to library')+'</div></div>'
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
 <div><small>WATCHTOWER <span> / PREVIEW</span></small><h1>STRIX</h1><p>Offline field assistant</p><small>${books.length} guides · Local calculations</small></div>
 </section>`
}
