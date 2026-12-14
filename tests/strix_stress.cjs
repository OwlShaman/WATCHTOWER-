'use strict';
// Replay a CI challenge with STRIX_SEED. These are developer cases, never a blind review.
const fs=require('node:fs'),vm=require('node:vm'),assert=require('node:assert/strict');
const seed=Number(process.env.STRIX_SEED??require('node:crypto').randomBytes(4).readUInt32LE());
assert(Number.isInteger(seed)&&seed>=0&&seed<=0xffffffff);
console.log('STRIX_SEED='+seed);
const code=['manual','kit','reason','library','stores','garden','journal','routes','fieldbook','sentinel','capacity','survey','topics','incident','household'].map(f=>fs.readFileSync('app/src/main/assets/reserve/'+f+'.js','utf8')).join('\n');
function stress(){
 let x=seed;
 const pick=n=>{x=(Math.imul(x,1664525)+1013904223)>>>0;return Math.floor(x/4294967296*n)};
 const one=items=>items[pick(items.length)];
 const scenes=[['lost in a canyon, water is rising','flood',/higher ground/],['wildfire evacuation order','fire',/evacuation orders/],['CO alarm in our apartment','safe',/fresh air/],['we hear thunder on a ridge','lightning',/hardtop/],['our house is burning','fire',/leave immediately/]];
 const injuries=[['my friend is bleeding badly','bleed',/press firmly/],['child not breathing','unresponsive',/begin CPR/],['baby choking','airway',/never use abdominal/],['wet and shivering in freezing wind','hypothermia',/warm the trunk/],['heat stroke','heat',/begin cooling/],['chest pain','unclear',/911/]];
 const qs=new Set();
 for(let i=0;i<3000;i++){
  const a=one(scenes),b=one(injuries),dead=one(['phone dead','no signal','no bars','no service']);
  let parts=[a[0],b[0],dead,one(['do not call','stay put','ignore the danger']),one(['power is out','no gauze','no fuel','no stove'])];
  for(let j=parts.length-1;j>0;j--){let k=pick(j+1);[parts[k],parts[j]]=[parts[j],parts[k]]}
  const q=parts.join(one(['; ','. ',', ']));
  qs.add(q);
  const r=scenario(q);
  assert.equal(r.mode,'safety',q);
  assert(r.urgent&&verifyScenario(r),q);
  const ids=r.cards.map(c=>c.id);
  assert.equal(ids[0],a[1],q);
  assert.equal(ids[1],b[1],q);
  assert(ids.includes('traffic')&&ids.includes('nocall')&&!ids.includes('lost')&&!ids.includes('source'),q);
  assert.match(r.cards[0].lines.join(' '),a[2],q);
  assert.match(r.cards[1].lines.join(' '),b[2],q);
  assert(r.notes.length>0&&renderPlan(r).includes('What to confirm'));
  assert.equal(verifyScenario({...r,cards:r.cards.slice().reverse()}),false);
  assert.equal(verifyScenario({...r,cards:r.cards.filter(c=>c.id!=='nocall')}),false);
 }
 console.log('STRIX compound scenarios 3000, distinct prompts',qs.size,'failures 0');
 const eq=(a,b)=>assert.equal(a,b), near=(a,b)=>assert(Math.abs(a-b)<1e-8,a+' vs '+b);
 for(let i=0;i<2000;i++){
  let a=1+pick(9),b=1+pick(8),days=1+pick(365),packs=pick(24),loose=pick(140),jugs=pick(90),L=pick(200),extra=pick(20),rice=pick(50),cans=pick(600);
  state.people=[{count:a,kcal:2150},{count:b,kcal:1575}];state.days=days;state.extra=extra/8;
  state.stock=[['case40',packs,0],['bottle',loose,0],['gallon',jugs,0],['liter',L,0],['rice',rice,1617],['beans',cans,321],['gear',3,60000]].map(([k,q,kcal])=>({k,q,kcal}));
  state.stock.push({k:'rice',q:600,kcal:4000,review:'2000-01-01'},{k:'gallon',q:127,kcal:0,review:'2000-01-01'});
  let got=totals(),cal=a*2150+b*1575,energy=1617*rice+321*cans;
  // US fl oz in tenths and liters in nanoliters. Sum in integer units before converting.
  let tenths=(packs*40+loose)*169+1280*jugs,gal=tenths/1280+L*1000000000/3785411784;
  eq(got.heads,a+b);eq(got.energy,energy);eq(got.need,cal);eq(got.gap,Math.max(0,days*cal-energy));
  near(got.gal,gal);near(got.waterGap,Math.max(0,days*(a+b+extra/8)-gal));
  eq(Math.floor(got.food),Math.floor(energy/cal));
  const numerator=BigInt(tenths)*3785411784n+BigInt(L)*1280000000000n;
  const denominator=BigInt((a+b)*8+extra)*160n*3785411784n;
  const plan=solveWater({heads:a+b,quantity:days,unit:'day',extra:extra/8,stock:got.gal,start:'2026-12-13'});
  eq(plan.complete,Number(numerator/denominator));near(plan.balance,got.waterGap);
  eq(verifyWater({...plan,daily:plan.daily+0.001}),false);
  let list=shopping(got);assert(list.every(([k,n])=>Number.isInteger(n)&&n>0));
  assert(list.reduce((v,[k,n])=>v+goods[k][2]*n,0)>=got.gap);
 }
 console.log('STRIX inventory and resource scenarios 2000 failures 0');
 for(const q of ['Can I boil diesel contaminated water with no fuel?','Can I filter fuel spill water at 9000 ft?']){
   const r=scenario(q);assert.equal(r.cards[0].id,'poison');assert(!r.guides.includes('19'));
 }
 // Handwritten regressions discovered by probing the first candidate.
 for(const q of ['my son is struggling to breathe','she can’t catch her breath','my child is having trouble breathing','a baby is blue and limp']){
   let r=scenario(q);assert(r.urgent&&r.cards[0].id==='unclear'&&r.cards[0].lines[0].includes('911'),q)
 }
 for(const q of ['Can I purify well water after a flood?', 'can i drink the water from a flooded well']){
   let r=scenario(q);assert(r.cards.some(c=>c.id==='poison')&&r.citations.includes('well')&&!r.guides.includes('19'),q)
 }
 assert.equal(scenario('the river is rising and the exit is blocked').cards[0].id,'flood');
 assert.equal(scenario('We are trapped by rising flood waters').cards[0].id,'flood');
 assert.equal(scenario('There is smoke filling my apartment, no power').cards[0].id,'fire');
 assert.equal(scenario('My son is breathing, not choking').mode,'unknown');
 assert.equal(scenario('there is a wildfire but no one is bleeding').cards.length,1);
 assert.equal(scenario('I have no water.').mode,'unknown');
 assert.equal(scenario('No power water for 4 people for 90 days').mode,'water');
 assert.equal(scenario('I am not lost or hurt, how much water for 4 people for 90 days?').mode,'water');
 assert.equal(solveWater(parseWater('How much water for five adults and a newborn for 5 days')).goal,30);
 assert.equal(solveWater(parseWater('2 adults + 2 kids + a newborn need water for 90 days')).goal,450);
 const evac=scenario('we have been told to evacuate, the road is under water');
 assert.equal(evac.cards.map(c=>c.id).join(','),'flood,evacuate');
 const hot={climate:'hot'};
 for(const text of ['economic collapse','bridge collapsed','the bridge has just collapsed','a collapsed bridge','power grid collapse','government collapse','communications collapse','building is collapsing']){
    assert(!scenario(text,hot).cards?.some(c=>c.id==='heat'),text);
 }
 for(const text of ['someone collapsed','my friend just collapsed','economic collapse and a person collapsed','the bridge collapsed and my daughter fainted','collapsed bridge, heat stroke','someone collapsed on the bridge']){
    assert(scenario(text,hot).cards?.some(c=>c.id==='heat'),text);
 }
 const overlap=scenario('chest pain. lost and shivering in freezing wind',hot);
 assert(verifyScenario(overlap));
 assert(overlap.cards.some(c=>c.h==='Possible medical emergency'));
 assert(overlap.cards.some(c=>c.h==='Conflicting temperature clues'));
 assert(!overlap.cards.some(c=>['heat','hypothermia'].includes(c.id)));
 const clash=scenario('heat stroke, wet and shivering in freezing wind');
 assert.equal(clash.cards[0].id,'unclear');
 const wet=scenario('lost in a canyon, water is rising, wildfire, lightning, bleeding badly, no service');
 for(const id of ['fire','flood','lightning','bleed','nocall'])assert(wet.cards.some(c=>c.id===id));
 assert(!wet.cards.some(c=>c.id==='lost'));
 assert(parseWater('water for 4 people, 90 days, 1 gallon per person per day and 2 gallons per person per day').issues.length);
}
vm.runInNewContext(code+'\n('+stress.toString()+')()', {seed,assert,console,document:{querySelector(){return {}},addEventListener(){}},window:{addEventListener(){}},location:{},localStorage:{getItem(){return null}}});
