'use strict';
const fs=require('node:fs'),vm=require('node:vm'),assert=require('node:assert/strict');
const code=['manual','kit','reason','library','stores','garden','journal','routes','fieldbook','sentinel','capacity','survey','topics','incident','household'].map(f=>fs.readFileSync('app/src/main/assets/reserve/'+f+'.js','utf8')).join('\n');
const inputs=JSON.parse(fs.readFileSync(0,'utf8'));
// Run STRIX_MATRIX=1 python3 tests/resources.py to include all 40 profiles.
const fullMatrix=process.env.STRIX_MATRIX==='1';
function verify(){
 let n=0;
 for(let [k,v,expected] of inputs){
   const rows=calculate(k,v).map(r=>r[1]);
   assert.equal(rows.join('|'),expected.join('|'),JSON.stringify([k,v,rows,expected]));n++;
 }
 assert.equal(n,13000);
 assert.throws(()=>calculate('fuel',[1,2,3,4]));
 assert.throws(()=>calculate('battery',[300,80,90,0,0,0]));
 assert.throws(()=>calculate('water',[4,90,0.9,0,0,56]));
 assert.throws(()=>calculate('solar',[100,80,80,20]));
 console.log('STRIX capacity',n,'distinct exact displayed outputs compared to Python, 0 failed');
 const a=[
 ['invasion and shelling','violence'],['wildfire evacuation order','fire'],['flash flood in the canyon','flood'],['during an earthquake','quake'],['toxic plume','chemical'],['nuclear fallout','nuclear'],['CO alarm','safe'],['civil unrest','violence'],['lightning nearby','lightning'],['tornado warning','storm']
 ];
 const b=[['leg bleeding badly','bleed'],['my child is not breathing','unresponsive'],['possible head injury','brain'],['broken leg','bone'],['someone is in shock','shock'],['badly injured','injury'],['dehydrated','dry'],['pinned under debris','crush'],['my baby is choking','airway'],['chest pain','unclear']];
 const c=[['no signal','nocall'],['wheelchair user','care'],['family separated','split'],['communications blackout','nocall'],['outdated map','nav'],['power outage and ventilator','device'],['displaced with children','displaced'],['cell service lost and no bars','nocall'],['bridge collapsed','route'],['food shortage','supply']];
 const d=[['coup','political'],['economic collapse','supply'],['disease outbreak','illness'],['lost and shivering in freezing wind','hypothermia'],['inaccurate GPS','nav']];
 const e=['no fuel for our vehicle','should we stay put?','signal restored but no signal','no gauze available','evacuate or shelter in place?'];
 const settings=[{},{climate:'hot'},{climate:'cold'},{land:'high'},{land:'low'}];
 let checked=0,conflicts=0;
 for(let i=0;i<(fullMatrix?40:1);i++){
   const profile={...settings[i>>3],noCall:!!(i&1),powerless:!!(i&2),infant:!!(i&4)};
   const opt=fullMatrix?mergedConditions([{conditions:profile}],{}):{};
   const seen=new Set();
   for(const [s,scene] of a)for(const [u,aid] of b)for(const [v,barrier] of c)for(const [w,risk] of d)for(const x of e){
      const q=joined(x,[{text:s},{text:u},{text:v},{text:w}]);seen.add(q);
      const r=scenario(q,opt);assert.equal(r.mode,'safety',q);assert(r.urgent&&verifyScenario(r),q);
      const ids=r.cards.map(z=>z.id);
      const conflict=profile.climate==='hot' && risk==='hypothermia';
      // No prompt in this matrix describes a person collapsing or heat illness.
      assert(!ids.includes('heat'),q);
      if(conflict){
         conflicts++;
         assert(ids.includes('unclear')&&!ids.includes('hypothermia'),q);
         assert(r.cards.some(z=>z.id==='conflict'&&z.lines.join(' ').includes('Both hot and cold')),q);
         assert(r.cards.some(z=>z.h==='Conflicting temperature clues'),q);
         if(aid==='unclear')assert(r.cards.some(z=>z.h==='Possible medical emergency'),q);
      }
      if(profile.noCall)assert(ids.includes('nocall'),q);
      if(profile.powerless)assert(r.f.powerless,q);
      assert.equal(r.f.infantInGroup,profile.infant,q);
      if(profile.climate)assert(r.f[profile.climate],q);
      if(profile.land)assert(r.f[profile.land==='high'?'exposed':'canyon'],q);
      for(let id of [scene,aid,barrier,conflict?'conflict':risk])assert(ids.includes(id),id+' missing '+q+' '+ids);
      assert(ids.indexOf(scene)<ids.indexOf(aid),q);
      assert(!ids.includes('lost')&&!ids.includes('source'),q);
      if(x.includes('no signal')||x.includes('shelter in place'))assert(ids.includes('conflict'),q);
      if(scene==='violence')assert(!r.cards.some(z=>z.lines.join(' ').includes('whistle')),q);
      if(aid==='airway')assert(r.guides.includes('baby'));
      if(aid==='unresponsive')assert(r.guides.includes('child'));
   }
   assert.equal(seen.size,25000);
   checked+=seen.size;
   if(fullMatrix)console.log('STRIX profile',i,JSON.stringify(profile),seen.size,'passed');
 }
 assert.equal(checked,fullMatrix?1000000:25000);
 assert.equal(conflicts,fullMatrix?40000:0);
 console.log('STRIX prioritization and session context',checked,'scripted combinations, 0 failed, temperature conflicts',conflicts);
 let m=0;
 const cases=[['bleeding badly','bleed','cloth'],['my baby is choking','airway','abdominal'],['unresponsive','unresponsive','CPR'],['crush injury','crush','rescue'],['concussion','brain','headache'],['blast injury','blast','internal'],['suspected broken arm','bone','straighten'],['in shock','shock','breathing'],['dehydrated','dry','fluids'],['heat stroke','heat','cooling']];
 for(const [q,id,word] of cases)for(const [s] of a)for(const [obs] of c){
    const r=scenario(q+', '+s+', '+obs);
    assert.equal(r.mode,'safety',q);assert(r.cards.find(z=>z.id===id)?.lines.join(' ').includes(word),q+' '+word);m++;
 }
 console.log('STRIX medical routing and required wording',m,'0 failed. Clinical validity not assessed.');
 for(const [text,must,exclude] of [
 ['my father needs oxygen during a communications blackout',['network'],['grid','power']],
 ['we are without power, medical devices are failing',['device'],[]],
 ['a wildfire is approaching, no gas in the car and no way to call',['fire','nocall','route'],[]],
 ['no one is breathing after an explosion',['blast','unresponsive'],[]],
 ['my baby is not breathing and my partner is giving birth',['birthbreath','delivery'],[]],
 ['river bank eroding, lost in the mountains',['incident'],['lost']],
 ['chlorine cloud outside my house',['chemical'],['lost']],
 ['lost power and my oxygen concentrator is failing',['device'],['lost']]
 ]){
    let response=scenario(text);assert.equal(response.mode,'safety',text);
    const got=response.cards.map(c=>c.id);for(const id of must)assert(got.includes(id),text+' '+id);
    for(const id of exclude)assert(!got.includes(id),text+' '+id);
 }
 let kept=mergedConditions([{conditions:{climate:'cold',noCall:true,land:'low',elev:7200}}],{});
 let cold=scenario('lost in the woods',kept);
 for(const id of ['hypothermia','lost','nocall'])assert(cold.cards.some(c=>c.id===id));
 let contradictory=scenario('boil river water at 2000 ft?',mergedConditions([{conditions:{elev:7200}}],{}));
 assert(contradictory.cards.some(c=>c.id==='conflict'));assert(!contradictory.cards.some(c=>c.id==='source'));
 assert.equal(terrainQuestions([{name:'a forest with tall trees',score:.12}],[]).length,0);
 assert.equal(terrainQuestions([{name:'a forest with tall trees',score:.4}],[]).length,1);
 assert.equal(terrainQuestions([{name:'a forest with tall trees',score:.4}],['tree']).length,0);
 assert(scenario('lost, site hazard marked').cards.every(c=>c.id!=='lost'));
 let plans=0;
 for(let mask=0;mask<128;mask++)for(const notes of ['ordinary overnight stay','a wildfire','military invasion','chemical release','flood warning','thunder and lightning','rocky campsite','camping']){
   const flags=hazardsSite.filter((_,i)=>mask&(1<<i)).map(h=>h[0]);
   let plan=sitePlan({notes,people:3,days:2,flags,gear:'tarp',labels:[{name:'lakeside',score:0.75}],pins:[]});
   assert(plan.lines.some(l=>l.includes('potable')));assert.equal(plan.stop,!!(mask&79)||/wildfire|invasion|chemical|flood|lightning/.test(notes),notes+mask);plans++;
 }
 console.log('STRIX site rules',plans,'0 failed. Synthetic flags, not photos.');
 for(const id of ['camp','repairs','polaris','hitches','slide','waste','mealsafe','outage'])assert(fieldFigure(id).includes('<svg'));
 assert(books.length>=56);assert.equal(books.length,new Set(books.map(b=>b.id)).size);
 for(const b of books){assert(refs['guide'+b.id]);assert(b.steps.length>=2&&/^https:/.test(b.url),b.label)}
 const hazard=sitePlan({notes:'calm',people:2,days:2,flags:[],pins:[{k:'hazard'}],gear:'tarp'});
 assert(!arrangement(hazard,2,2,'tarp').includes('<svg'));
 assert(arrangement({stop:false},2,2,'tarp').includes('Tarp candidate'));
 const r=scenario('lost, injured, dehydrated and shivering in freezing temperatures');
 for(let id of ['lost','injury','dry','hypothermia'])assert(r.cards.some(c=>c.id===id));
}
vm.runInNewContext(code+'\n('+verify.toString()+')()', {inputs,fullMatrix,assert,console,document:{querySelector(){return {}},addEventListener(){}},window:{addEventListener(){}},location:{},localStorage:{getItem(){return null}}});
