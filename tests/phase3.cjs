'use strict';
const fs=require('node:fs'),vm=require('node:vm'),assert=require('node:assert/strict');
const dir='app/src/main/assets/reserve/';
const code=[...fs.readFileSync(dir+'index.html','utf8').matchAll(/src="([\w.-]+\.js)"/g)]
 .map(m=>m[1]).filter(name=>name!=='region.js').map(name=>fs.readFileSync(dir+name,'utf8')).join('\n');
function incidentChecks(){
 const ask=(...notes)=>{
   const turns=notes.map(text=>({text}));
   return scenario(joined('',turns),{...mergedConditions(turns,{}),turns})
 };
 const ids=r=>r.cards?.map(c=>c.id)||[];
 const must=(r,...need)=>{
   assert.equal(r.mode,'safety',JSON.stringify(r));assert(verifyScenario(r));
   for(const id of need)assert(ids(r).includes(id),id+' missing from '+ids(r))
 };
 for(const text of ['My kid sipped a bathroom cleaner','A toddler got into the detergent','My aunt took a double dose of medicine']){
   const r=ask(text);must(r,'exposure');
   assert(r.cards.some(c=>c.lines.join(' ').includes('1-800-222-1222')));
   assert(!verifyScenario({...r,cards:r.cards.map(c=>c.id==='exposure'?{...c,lines:['unsupported']}:c)}))
 }
 for(const q of ['A bottle of detergent is on the counter','Nobody swallowed any pills','We are stocking laundry soap'])
   assert(!ids(ask(q)).includes('exposure'),q);
 const initial='My son swallowed some detergent.';
 const down='He is unresponsive, only gasping.';
 const back='He is awake again and breathing normally now.';
 must(ask(initial,down),'exposure','unresponsive');
 const recovered=ask(initial,down,back);
 must(recovered,'monitor','exposure');
 assert(!ids(recovered).includes('unresponsive'));
 must(ask(initial,down,back,'He stopped breathing again.'),'unresponsive','exposure');
 must(ask('My kid refuses to wake and is making weird gasps.'),'unresponsive');
 must(ask('My son was unconscious, now awake and breathing fine.'),'monitor');
 must(ask('She is no longer unresponsive and breathing normally.'),'monitor');
 must(ask(down,'Is he awake and breathing normally?'),'unresponsive');
 must(ask(down,'Someone says he is awake and breathing normally.'),'unresponsive');

 // Ambiguous recovery reports must not supersede a critical observation.
 for(const uncertain of [
   'He seems awake and breathing normally.',
   'He appears awake and breathing normally.',
   'Looks like he is awake and breathing normally.',
   'He is probably awake and breathing normally.',
   'I think he is awake and breathing normally.',
   'I am not sure he is awake and breathing normally.'
 ]){
   const r=ask(initial,down,uncertain);
   must(r,'exposure','unresponsive');
   assert(!ids(r).includes('monitor'),uncertain);
   const confirmed=ask(initial,down,uncertain,back);
   must(confirmed,'exposure','monitor');
   assert(!ids(confirmed).includes('unresponsive'),uncertain);
 }

 must(ask('Mom is unresponsive.','A neighbor says she is awake and breathing normally.'),'unresponsive');
 must(ask(down,'He is no longer unresponsive.'),'unresponsive');
 must(ask('There is a smoky smell in the apartment.'),'fire');
 must(ask('The stairs caved in after the tremor.'),'quakeDamage');
 const brush=ask('A wildfire is close to our house and burning trees.');
 must(brush,'fire');assert(!brush.f.incident.indoorFire);
 must(ask('A wildfire is close to our house.','Flames in the kitchen and the door is hot.'),'fire','trapped');
 const outage='Power is out.', restored='Power came back.';
 assert(!ids(ask(outage,restored)).includes('grid'));
 must(ask(outage,restored,outage),'power');
 must(ask(outage,'Power might be back.'),'power');
 const wire=ask(outage,'A power line is down.',restored);
 must(wire,'electric');assert(!wire.f.powerless);
 must(ask('notes '.repeat(190),'location '.repeat(210)+down),'unresponsive');
 const family=ask('Mom is unresponsive.','Dad is bleeding badly.','Dad is awake and breathing normally.');
 must(family,'bleed','unresponsive');assert.equal(family.f.incident.people.mom.status,'urgent');
 must(ask('A twister is coming, the trailer is occupied.'),'mobile','storm');
 const mix=ask('Tornado warning here.','The cellar has started to flood.','A sparking wire fell into it.');
 must(mix,'electric','flood','storm');assert(mix.lead.some(t=>t.includes('lowest dry')));
 assert(!verifyScenario({...mix,cards:mix.cards.filter(c=>c.id!=='electric')}));
 must(ask('An apartment is on fire, only exit blocked, a wheelchair user is with us.'),'trapped','fire','care');
 const chemical=['A tanker has a chemical leak.', 'County says shelter in place for our block.'];
 assert(ask(...chemical).cards.some(c=>c.lines.join(' ').includes('Close doors')));
 const changed=ask(...chemical,'Our kitchen is on fire.');
 must(changed,'release','fire');assert(!changed.cards.some(c=>c.lines.join(' ').includes('stay indoors.')));
 must(ask('CO alarm, still inside.','Everyone is outside now.'),'safe','outside');
 for(const q of ['Water notice missing. How long to boil tap water?', 'Do not use the tap water. Can I boil it?', 'Can I boil water containing kerosene?']){
    const r=ask(q);must(r,'advisory');assert(!ids(r).includes('source')&&!r.guides.includes('19'));
    assert(!r.cards.some(c=>/\d+ minute/.test(c.lines.join(' '))))
 }
 const separate=ask('I am outside but my wife is still inside and not responding. CO detector is sounding.');
 must(separate,'safe','outside','unresponsive');
 assert.equal(separate.f.incident.people.wife.location,'inside');
 assert(!ids(ask('CO alarm. We are still inside. A neighbor is outside.')).includes('outside'));
 assert(!ids(ask('CO alarm. Everyone is outdoors.','I am back inside.')).includes('outside'));
 must(ask('There is a flood warning.','Unclear notice for drinking water.'),'flood','advisory');
 assert(!ids(ask('Flood warning. Water over the road.')).includes('advisory'));
 const stock='Our 4 people have 19 gallons of drinking water.';
 const use='We use 3 gallons per day in total.';
 assert.equal(ask(stock,use).days,6);
 assert.equal(ask(stock,use,'A jug split.').mode,'unknown');
 assert.equal(ask(stock,'We use 0 gallons per day in total.').mode,'unknown');
 assert.equal(ask(stock,use,'A jug split.','We measured 11 usable gallons of water.').days,3);
 assert.equal(ask(stock,use,'A jug split.','We measured 11 gallons of water.').days,3);
 assert.equal(searchGuides('My pickup is at the yellow lines. Can it make it?').length,0);
 assert.equal(relevantEmbeddings('Is it safe there?',[[0,.9],[1,.1]]).length,0);
 assert(inferTopics('earthquake').some(p=>p.name==='earthquake'));
 assert(inferTopics('clean drinking water').some(p=>p.name==='water'));
 assert.equal(inferTopics('???').length,0);
 for(const [id,entry] of Object.entries(safetyFacts)){
    assert.equal(tierOf(id),entry[0]);assert(/^https:\/\/www\.(cdc\.gov|cpsc\.gov|weather\.gov|poison\.org|redcross\.org|readyforwildfire\.org|usfa\.fema\.gov)\//.test(entry[2]));
 }

 assert(photoCampQuestion('What would be the ideal camp setup based on this image?'));
 assert(photoCampQuestion('Where should I pitch my tent?'));
 assert(!photoCampQuestion('How much water is in my inventory?'));
 const woodland=photoCampAdvice([{name:'a forest with tall trees',score:.35}]);
 assert(woodland.lines.some(s=>s.includes('dense brush')));
 assert(woodland.lines.some(s=>s.includes('hanging branches')));
 const river=photoCampAdvice([{name:'a lake or river',score:.35}]);
 assert(river.lines.some(s=>s.includes('high-water marks')));
 assert(!photoCampAdvice([{name:'a forest with tall trees',score:.12}]).lines.some(s=>s.includes('dense brush')));
 assert(photoCampAdvice([]).lines.some(s=>s.includes('does not provide a reliable terrain match')));
 assert(renderPhotoCamp('camp setup',{mode:'safety',urgent:true}).includes('Camp recommendations are suspended'));
 assert(!renderPhotoCamp('camp setup',{mode:'safety',urgent:true}).includes('choose a dry level sleeping area'));
 console.log('STRIX incident checks passed, '+Object.keys(safetyFacts).length+' reference-backed rules')
}
vm.runInNewContext(code+'\n('+incidentChecks.toString()+')()', {assert,console,document:{querySelector(){return {}},addEventListener(){}},window:{addEventListener(){}},location:{},localStorage:{getItem(){return null}}});
