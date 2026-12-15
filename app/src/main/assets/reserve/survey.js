// The classifier sees a resized frame. Only the user locates features.
let attachedSite='',frameData=null,siteMatches=[],siteImage=null,marks=[],imageLabels=null,imageTicket=0,loadingImage=false;
let siteDraft=null;
function rememberSite(){
 if(!$('#siteEvent'))return;
 siteDraft={event:get('siteEvent'),gear:get('siteGear'),group:get('siteGroup'),days:get('siteDays'),
    flags:hazardsSite.filter(([k])=>$('#site_'+k).checked).map(([k])=>k)}
}
function terrainQuestions(labels,flags){
 const top=(labels||[]).filter(l=>Number.isFinite(l.score)&&l.score>=.2).slice(0,2);
 const topics=[
  [/forest|tall trees/i,'tree','Inspect overhead branches and leaning trees.'],
  [/cliff|rock|mountain/i,'rock','Check uphill for loose material and the slope below for debris.'],
  [/lake|river|waterfall|coast|beach/i,'drain','Check for channels, high-water marks and rising water.'],
  [/snow/i,'wet','Check ground moisture and insulation.'],
  [/building|city street/i,'structure','Look for structural damage and overhead lines from a safe location.'],
  [/field|desert/i,'wind','Check wind, weather exposure and shelter options.']
 ];
 return topics.filter(([re,k])=>!flags.includes(k)&&top.some(l=>re.test(l.name))).map(x=>x[2])
}
const siteZones={shelter:['Tent candidate','#93f2d4'],hazard:['Exclude','#ff937b'],water:['Unverified water','#6ccaff'],waste:['Toilet check','#ffc870'],kit:['Equipment','#d8baff'],exit:['Exit check','#fff']};
const hazardsSite=[
 ['drain','Channel, flood marks or low ground','Rule out the drainage path and areas below high-water marks. Check upstream flood alerts.'],
 ['tree','Damaged limbs or leaning trees','Move the candidate beyond falling limbs and trees. Check from the side as well as overhead.'],
 ['rock','Loose rock, slide debris or cracking slope','Exclude the slope and its runout. Soil stability cannot be inferred from a photo.'],
 ['structure','Damaged walls or overhead lines','Avoid the structure and debris. A visual check cannot establish structural safety.'],
 ['wet','Wet or cold ground','Use a dry insulating pad and barrier below bedding. If you cannot stay dry, seek another option when safe.'],
 ['wind','Exposed to wind or weather','Check actual wind direction. Keep the lower tarp edge into wind, runoff outside and a clear exit. A tent is inadequate in lightning.'],
 ['access','Exit or accessibility problem','Check the entire exit for obstacles, usable width and mobility assistance. Do not commit to a site with no verified exit.']
];
function sitePlan({notes,flags,pins,labels,people,days,gear}){
 const risk=classify(humanWords(notes)),checks=hazardsSite.filter(([k])=>flags.includes(k));
 const stop=risk.unsafe||risk.blocked||pins.some(p=>p.k==='hazard')||/rising water|water is rising|no clear exit|exit blocked|dead trees?|damaged limbs|leaning trees|cracking slope|high water marks|damaged walls|hanging limbs|rockfall|unstable slope|structural damage|tree damage|thunder|storm warning|hurricane|wildfire|flood|evacuat|lightning|fire nearby|tornado|toxic|contaminat|carbon monoxide/.test(notes.toLowerCase());
 const excluded=checks.some(([k])=>['drain','tree','rock','structure','access'].includes(k));
 let lines=checks.map(c=>c[2]);
 if(stop)lines.unshift('Suspend campsite planning. Confirm immediate danger, evacuation or shelter instructions first.');
 if(pins.some(p=>p.k==='water')||labels?.slice(0,2).some(l=>l.score>=.2&&/lake|river|shore|seaside|coast|waterfall|coral reef|pond/i.test(l.name)))lines.push('Possible water nearby. Check flood history and drainage in person. Do not count it as potable or assume boiling removes contamination.');
 if(!stop&&!excluded){
    lines.push('Check a durable, dry and permitted patch with a usable exit. Verify ground slope by walking around it. Check wind before orienting the entrance.');
    if(!/tarp|tent/i.test(gear)||/no (tent|tarp)/i.test(gear))lines.push('No confirmed shelter kit. Check an accessible established shelter before relying on improvised materials.');
    else lines.push('Confirm adequate anchor points, rain protection and ground insulation. Keep packs dry beside the entrance without blocking it.');
    if(days>1)lines.push('For repeated use, arrange toilet access and waste removal before committing. Recheck conditions daily.');
    if(people>1)lines.push('Allow dry sleeping space for every person. Keep a clear path to the exit for everyone, including those needing assistance.');
 }
 return {questions:terrainQuestions(labels,flags),status:stop?'Immediate hazards first':excluded?'Reconsider this location':'Requires a ground check',lines,stop:stop||excluded}
}
function discardPhoto(){
 ++imageTicket;attachedSite='';frameData=null;siteMatches=[];imageLabels=null;loadingImage=false;marks=[];
 if(siteImage&&siteImage.close)siteImage.close();siteImage=null;
 let canvas=$('#siteCanvas');if(canvas){canvas.width=1;canvas.height=1}
}
actions.resetSite=()=>{if(confirm('Clear this survey, its photo and all marks?')){siteDraft=null;discardPhoto();go('survey',null,true)}};
actions.clearPhoto=()=>{rememberSite();discardPhoto();go('survey',null,true)};
function cameraPreview(url){if(page==='survey'||page==='ask')fetchImageData(url)}
async function fetchImageData(source){
 discardPhoto();let ticket=imageTicket,origin=page;
 try{
   if(typeof source!=='string'&&(!/^image\/(jpeg|png|webp)$/.test(source.type)||source.size>12582912))throw Error();
   const im=new Image(),url=typeof source==='string'?source:URL.createObjectURL(source);
   try{im.src=url;await im.decode()}finally{if(typeof source!=='string')URL.revokeObjectURL(url)}
   if(ticket!==imageTicket||page!==origin||!['ask','survey'].includes(origin))return;
   if(im.naturalWidth*im.naturalHeight>50000000)throw Error();
   const c=document.createElement('canvas'),scale=Math.min(1,1100/Math.max(im.naturalWidth,im.naturalHeight));
   c.width=Math.max(1,Math.round(im.naturalWidth*scale));c.height=Math.max(1,Math.round(im.naturalHeight*scale));
   c.getContext('2d').drawImage(im,0,0,c.width,c.height);siteImage=c;
   let small=document.createElement('canvas');small.width=small.height=224;small.getContext('2d').drawImage(c,0,0,224,224);
   loadingImage=!advancedPilot;
   frameData=small.toDataURL('image/jpeg',.92).split(',')[1];
   if(origin==='survey'){drawSite();actions.siteCheck()}else draw();
   if(!advancedPilot)prompt('kit:classify',JSON.stringify({ticket,data:frameData,q:(origin==='survey'?joined(get('siteEvent')):(draft||currentQuery)).slice(0,1800)||'outdoor camp shelter',docs:guideTexts()}))
 }catch(_){if(ticket===imageTicket){discardPhoto();toast('Choose a smaller JPEG, PNG or WebP photo.');if(page==='survey'||page==='ask')draw()}}
}
function imageResult(ticket,list){
 if(ticket!==imageTicket||!siteImage)return;loadingImage=false;imageLabels=list?.labels;siteMatches=list?.guides||[];
 if(page==='survey')try{actions.siteCheck()}catch(e){$('#siteResults').textContent=e.message}
 if(page==='ask')showAnswer()
}

 // The shared classifier provides whole-frame similarity, not object localization.
 // Answer camp questions directly with conditional recommendations, never a site clearance.
function photoCampQuestion(q){
 return /\b(?:camp(?:site|ing)?|tent|tarp|shelter|sleeping (?:area|spot|place)|pitch|bivouac)\b/i.test(q)
}
function photoCampAdvice(labels){
 const top=(labels||[]).filter(l=>Number.isFinite(l.score)&&l.score>=.20).slice(0,2);
 const has=re=>top.some(l=>re.test(l.name));
 const lines=[];
 if(has(/forest|trees/i))lines.push('If the wooded match is correct, look for an established opening beside the vegetation rather than bedding down in dense brush. Check for dead or hanging branches, leaning trees and a clear walking exit.');
 if(has(/river|lake|waterfall|beach|coast/i))lines.push('If water is nearby, choose dry ground outside the drainage channel and above high-water marks; check flood risk before setting up.');
 if(has(/mountain|cliff|rocks/i))lines.push('If the scene includes a slope or rock face, avoid the base, loose rock and debris runout; look for stable level ground elsewhere.');
 if(has(/grass field|desert/i))lines.push('If this is open ground, check exposure to wind, sun and storms. Select durable ground with an accessible exit and verified shelter anchors.');
 if(has(/snow/i))lines.push('If snow is present, check avalanche terrain, cold exposure and ground insulation before choosing a site.');
 if(has(/road|trail|city street|building/i))lines.push('If a path or road is nearby, keep camp off the travel corridor and check permission, access and overhead hazards.');
 if(!lines.length)lines.push('The image does not provide a reliable terrain match. Start with an established, permitted, dry and level site with a clear exit.');
 lines.push('For a tent or tarp, choose a dry level sleeping area, keep gear out of the exit path, and orient the shelter after checking actual wind and runoff. Keep cooking and sanitation separate from sleeping and water.');
 lines.push('I cannot locate a safe patch, assess overhead hazards, drainage, slope, distance or water quality from this photo. Confirm these in person before setting up.');
 return {hints:top.map(l=>l.name),lines}
}
function renderPhotoCamp(q,answer){
 const a=photoCampAdvice(imageLabels);
 return '<section class="panel"><h2>Camp setup from your photo</h2>'+
 '<small>'+(loadingImage?'Analyzing photo on device…':a.hints.length?'Possible scene matches (unverified): '+esc(a.hints.join(' / ')): 'No reliable visual match available')+'</small>'+
 (answer&&answer.mode==='safety'&&answer.urgent?'<p>Address the reported emergency first. Camp recommendations are suspended.</p>':a.lines.map(l=>'<p>'+esc(l)+'</p>').join(''))+
 '<p><strong>To refine this:</strong> How many people, what shelter equipment, and what weather or ground conditions are you dealing with?</p>'+
 btn('guide','Site selection & tarps','','camp')+'</section>'
}
function drawAskPhoto(){
 const c=$('#askPhotoPreview');if(!c||!siteImage)return;
 c.width=siteImage.width;c.height=siteImage.height;c.getContext('2d').drawImage(siteImage,0,0)
}

function drawSite(){
 const c=$('#siteCanvas');if(!c)return;c.hidden=!siteImage;if(!siteImage)return;
 c.width=siteImage.width;c.height=siteImage.height;const g=c.getContext('2d');g.drawImage(siteImage,0,0);
 g.scale(c.width/400,c.width/400);
 marks.forEach(({x,y,k},i)=>{let color=siteZones[k][1],cx=400*x,cy=y*c.height*400/c.width;
 g.beginPath();g.arc(cx,cy,12,0,Math.PI*2);g.fillStyle='#07151e';g.fill();g.strokeStyle=color;g.lineWidth=2;g.stroke();
 g.fillStyle=color;g.textAlign='center';g.font='bold 13px sans-serif';g.fillText(i+1,cx,cy+5)})
}
actions.combine=()=>{
 rememberSite();
 const flags=hazardsSite.filter(([k])=>$('#site_'+k).checked).map(c=>c[1]);
 attachedSite=[get('siteEvent'),get('siteGear'),...flags,marks.some(m=>m.k==='hazard')?'Site hazard marked':'',marks.some(m=>m.k==='water')?'Unverified water source':''].filter(Boolean).join('. ');
 const q=joined(attachedSite);if(q.length>1800)throw Error('Shorten the situation first.');
 currentQuery=attachedSite||'campsite and shelter';topic='';go('ask');
 if(advancedPilot){currentTime=Date.now();advancedTurn=null;actions.advanced()}else if(!loadingImage)actions.semantic();
 $('#guideResults').scrollIntoView({block:'start'})
};
actions.undoMark=()=>{marks.pop();drawSite();actions.siteCheck()};
actions.siteCheck=()=>{
 rememberSite();
 const gear=get('siteGear'),notes=joined(get('siteEvent')),flags=hazardsSite.filter(c=>$('#site_'+c[0]).checked).map(c=>c[0]);
 const people=get('siteGroup')?amount('siteGroup',1,10000,true):null,days=get('siteDays')?amount('siteDays',1,3650,true):null;
 const plan=sitePlan({notes,gear,flags,people,days,pins:marks,labels:imageLabels});
 const guesses=(imageLabels||[]).filter(l=>l.score>=.20).slice(0,3);
 $('#siteResults').innerHTML='<section class="panel"><div class="upper">Photo evidence</div><p>'+(siteImage?'Scaled frame · '+siteImage.width+' × '+siteImage.height:'No photo loaded')+'</p>'+
 '<small>'+(advancedPilot?'Advanced edition · Review with STRIX to analyze the photo. Manual site checks below remain available.':'Model suggestions · '+(loadingImage?'Processing on phone…':!siteImage?'None':!imageLabels?'Model unavailable':guesses.map(l=>esc(l.name)+' · '+num(l.score,2)).join(' / ')||'No strong labels')+'. These are similarity scores for the whole image. Check each suggestion in person.')+'</small>'+
 (plan.questions.length?'<div class="rule"><h3>Check in person</h3><small>Prompts from the photo. No hazard has been confirmed by the model.</small>'+plan.questions.map(t=>'<p>'+esc(t)+'</p>').join('')+'</div>':'')+
 '<h3>Your marks</h3>'+(marks.map((p,i)=>'<span style="color:'+siteZones[p.k][1]+'">'+(i+1)+' · '+siteZones[p.k][0]+(plan.stop&&p.k==='shelter'?' — suspended':'')+'</span>').join('')||'<small>Choose a marker and tap the photo. Locations and distances are unverified.</small>')+
 '<h2>'+esc(plan.status)+'</h2>'+plan.lines.map(x=>'<p>'+esc(x)+'</p>').join('')+
 '<small>Set sanitation apart from water, food and camp. Use approved facilities. This image cannot establish water purity, radiation, contamination, soil or structural stability, distance, hidden hazards or a safe route.</small>'+
 btn('combine','Review with STRIX','primary')+btn('guide','Site selection & tarps','','camp')+btn('guide','Sanitation rules','','waste')+'</section>'+arrangement(plan,people,days,gear)
};
views.survey=()=>{
 main.innerHTML=title('Site survey','STRIX · Local only · Experimental')+'<section class="panel"><p>Kept observations also apply. Use New survey when you change sites. Never approach danger for a picture. STRIX keeps a scaled copy in memory until cleared or closed.</p><div class="two">'+btn('open','Camera preview','primary','sitephoto')+btn('clearPhoto','Discard photo')+'</div>'+btn('resetSite','New survey','tiny')+'<label>Or choose a local photo<input id="siteFile" type="file" accept="image/jpeg,image/png,image/webp"></label><canvas id="siteCanvas" style="width:100%;border-radius:12px" hidden></canvas><div class="row">'+select('Tap to mark','siteType',Object.entries(siteZones).map(([k,a])=>[k,a[0]]),'hazard')+btn('undoMark','Undo')+'</div></section><section class="panel">'+field('Emergency and environment','siteEvent','')+field('Equipment','siteGear','')+'<div class="two">'+field('People','siteGroup',state.confirmed?totals().heads:'','number')+field('Days','siteDays','','number')+'</div><h3>Observed on site</h3>'+hazardsSite.map(([k,label])=>'<label class="row nowrap"><input type="checkbox" id="site_'+k+'">'+label+'</label>').join('')+btn('siteCheck','Review site','primary')+'</section><div id="siteResults" aria-live="polite"></div>';
 if(siteDraft){
    $('#siteEvent').value=siteDraft.event;$('#siteGear').value=siteDraft.gear;
    $('#siteGroup').value=siteDraft.group;$('#siteDays').value=siteDraft.days;
    for(let [k] of hazardsSite)$('#site_'+k).checked=siteDraft.flags.includes(k)
 }
 $('#siteFile').onchange=e=>{let f=e.target.files[0];if(f)fetchImageData(f)};
 $('#siteCanvas').onclick=e=>{let b=e.currentTarget.getBoundingClientRect();if(marks.length<24)marks.push({x:(e.clientX-b.left)/b.width,y:(e.clientY-b.top)/b.height,k:get('siteType')});drawSite();actions.siteCheck()};
 main.onchange=()=>{if(page==='survey')try{actions.siteCheck()}catch(e){$('#siteResults').textContent=e.message}};
 main.oninput=()=>{if(page==='survey'){rememberSite();$('#siteResults').textContent='Inputs changed. Review the site again.'}};
 drawSite();try{actions.siteCheck()}catch(e){$('#siteResults').textContent=e.message}
};
function arrangement(plan,people,days,gear){
 if(plan.stop)return '<div class="callout">Layout withheld. Review hazards and the emergency plan first.</div>';
 const cover=/no (?:tarp|tent)/i.test(gear)?'Shelter check':/tarp/i.test(gear)?'Tarp candidate':/tent/i.test(gear)?'Tent candidate':'Shelter check';
 const group=people?num(people,0)+' people':'Group unknown';
 return '<section class="panel"><h3>Proposed layout to check</h3><svg class="surveyMap" role="img" aria-label="Shelter near clear exit. Gear off the exit path. Sanitation separate from water and camp." viewBox="0 0 352 217">'+
 '<path fill="#0f3644" stroke="#4198bc" d="M0 18Q56 5 97 15T220 15T352 20V42Q277 29 203 42T87 40T0 44Z"/><text x="12" y="32">Keep clear of water and drainage</text>'+
 '<path stroke="#73dec8" fill="#16413c" d="M26 129 74 71 117 129Z M74 71 122 63 160 114 117 129Z M74 71V129"/><text x="24" y="147">'+cover+'</text><text x="24" y="163">'+group+'</text>'+
 '<path stroke="#ceb7ff" fill="#2a2240" d="M172 86h48v28h-48Z"/><text x="180" y="104">Kit</text><path stroke="#93f3d1" fill="none" d="M38 188H217m-10-8 10 8-10 8"/><text x="42" y="206">Keep exit accessible</text>'+
 '<path stroke="#748e9b" stroke-dasharray="4 6" d="M239 62V208"/><path stroke="#f2c880" fill="#43311f" d="M275 133h33v28h-33Z"/><text x="257" y="179">Sanitation</text><text x="255" y="195">Verify locally</text></svg>'+
 '<small>Concept only · No scale, distance or direction implied. Check wind and ground on site. Use designated toilets. Keep waste and washing away from water. Store food per local wildlife rules.</small>'+btn('guide','Unstable slopes','','slide')+btn('guide','Tarp lines','','hitches')+'</section>'
}
