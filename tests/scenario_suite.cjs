const fs=require('fs'),vm=require('vm'),assert=require('node:assert/strict'),crypto=require('crypto');
const code=['manual','kit','reason','library','stores','garden','journal','routes','fieldbook','sentinel','capacity','survey','topics','incident','household'].map(f=>fs.readFileSync('app/src/main/assets/reserve/'+f+'.js','utf8')).join('\n');
const cases=JSON.parse(fs.readFileSync(0,'utf8')),scope={console,document:{querySelector(){return {}},addEventListener(){}},window:{addEventListener(){}},location:{},assert,localStorage:{getItem(){return null}},cases};
function suite(){
 let tally={},failed=0;const coldLost=[];
 const eq=(a,b)=>assert.equal(a,b),near=(a,b)=>assert(Math.abs(a-b)<.000001,String(a)+' vs '+b);
 for(let c of cases)try{
   let r=scenario(c.q);
   if(c.kind==='water'){
     eq(r.mode,'water');let p=parseWater(c.q,c.start);
     eq(p.issues.length,0);p.extra=c.extra;let v=solveWater(p);
     eq(v.heads,c.people);eq(v.end,c.end);eq(v.days,c.days);near(v.goal,c.total);near(v.daily,c.daily);near(v.balance,c.short);eq(v.complete,c.covered);eq(v.below,c.below);
     eq(verifyWater({...v,goal:v.goal+1}),false);eq(verifyWater({...v,complete:v.complete+1}),false)
   }else if(c.kind==='uncertain'){
     eq(r.mode,'water');assert(parseWater(c.q).issues.length>0);assert.throws(()=>solveWater(parseWater(c.q)))
   }else if(c.kind==='household'){
     eq(r.mode,'water');eq(parseWater(c.q).heads,c.heads);assert(r.f.hot&&r.f.pets)
   }else{
     eq(r.mode,'safety');assert(verifyScenario(r));
     if(c.kind==='hazard'){
       let ids=r.cards.map(x=>x.id);for(let i of c.need)assert(ids.includes(i),i+' missing in '+ids);
       for(let i of c.avoid)assert(!ids.includes(i));
       if(c.q.includes('lost, no immediate danger')&&c.q.includes('and -')){assert(ids.includes('hypothermia')&&ids.includes('lost'));coldLost.push(c.q)}
       if(c.q.includes('child not breathing'))assert(r.guides.includes('child'));
       if(c.q.includes('baby choking'))assert(r.guides.includes('baby'));
       if(c.q.includes('no stove')||c.q.includes('no fuel'))assert(!r.guides.includes('19'));
       if(ids.includes('poison'))eq(verifyScenario({...r,guides:['19']}),false);
       if(r.urgent&&c.q.includes('no signal'))assert(ids.includes('nocall'))
     }else assert(r.cards[0].lines.join(' ').includes(c.minutes+' minute'))
   }
   tally[c.kind]=(tally[c.kind]||0)+1
 }catch(e){if(failed++<7)console.log('Scenario failed',c.q,e.message)}
 for(let q of ['How much water should my toddler drink today?', 'How much water should I drink per day?', 'Can I dilute formula to make it last?', 'How long can we go without water?','No water left. How long can we survive?','How much water does my 4-month-old need?'])eq(scenario(q).mode,'unknown');
 eq(parseWater('water for two adults and three kids and a baby for 90 days').heads,6);
 const r=solveWater(parseWater('Is 56 gallons enough for a family of four for three months?','2026-12-13'));
 eq(r.complete,14);eq(r.goal,360);eq(r.balance,304);
 eq(solveWater(parseWater('Water for 4 people for three months','2028-01-01')).days,91);
 eq(solveWater(parseWater('Water for 6 people for ninety days')).goal,540);
 assert.throws(()=>solveWater({...parseWater('water for 4 people for 1 day'),heads:0}));
 eq(scenario("my buddy cut his leg and it won't stop bleeding").cards[0].id,'bleed');
 eq(scenario('baby choking and then stopped breathing').guides[0],'child');
 eq(scenario('Can I boil water in my kitchen with no fuel?').guides.includes('19'),false);
 console.log('Offline scenarios',cases.length,'inputs',new Set(cases.map(c=>c.q+' '+(c.start||''))).size,'distinct',JSON.stringify(tally),'failures',failed);
 assert.equal(failed,0);
 assert.equal(coldLost.length,82);
 console.log('STRIX cold and lost regression',coldLost.length,'passed, distinct prompts',new Set(coldLost).size);
}
vm.runInNewContext(code+'\n('+suite.toString()+')()',scope);

