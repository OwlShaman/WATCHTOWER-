'use strict';
// Property tests of dialogue transitions. Generate from a fresh seed only
// after freezing the candidate. New combinations are not independent review.
const fs=require('node:fs'),vm=require('node:vm'),assert=require('node:assert/strict'),crypto=require('node:crypto');
const root='app/src/main/assets/reserve/';
const code=[...fs.readFileSync(root+'index.html','utf8').matchAll(/src="([\w.-]+\.js)"/g)]
 .map(m=>m[1]).filter(name=>name!=='region.js').map(name=>fs.readFileSync(root+name,'utf8')).join('\n');
const seed=Number(process.env.STRIX_DIALOGUE_SEED??crypto.randomBytes(4).readUInt32LE());
assert(Number.isInteger(seed)&&seed>=0&&seed<=0xffffffff);
function evolve(){
 let x=seed;const pick=n=>{x=(Math.imul(1664525,x)+1013904223)>>>0;return Math.floor(n*x/4294967296)};
 const one=a=>a[pick(a.length)];
 const routes=['Our driveway is flooded.','Water is rushing over the road.','The street is under water.','The river has spilled across the highway.','The lane is underwater.','Floodwaters are covering the street.'];
 const shock=['A power line is down.','A cable is sparking in that water.','We can see fallen electrical wires.','A live wire is hanging there.','An electric cable just fell.'];
 const storm=['There is a tornado warning.','A twister is coming.','They spotted a funnel cloud.'];
 const caller=['mom','dad','daughter','son','sister','brother','uncle','friend','partner','neighbor'];
 const exposure=['sipped laundry detergent','swallowed a cleaner','got into some bleach','ingested some pills','drank an unknown liquid','took a double dose of medication'];
 const critical=['Only gasping now.','Not waking up at all.','Cannot wake them.','No response and not breathing.','Unresponsive now.'];
 const recovery=['Awake and breathing normally.','Talking with normal breathing.','Conscious now and breathing is normal.'];
 const seen=new Set(),failures={},examples={};let checked=0;
 const flags=r=>new Set(r.cards?.map(c=>c.id));
 function check(ok,name,notes){
   checked++;
   if(!ok){failures[name]=(failures[name]||0)+1;examples[name]??=notes}
 }
 function run(turns,expect){
   const history=[];
   for(const [i,text] of turns.entries()){
     history.push({text});
     const r=scenario(joined('',history),{...mergedConditions(history,{}),turns:history});
     const got=flags(r);
     for(const id of expect[i])check(id[0]==='!'?!got.has(id.slice(1)):got.has(id),id,history.map(h=>h.text));
     if(r.mode==='safety')check(verifyScenario(r),'invariants',history.map(h=>h.text))
   }
 }
 function unique(turns){let k=JSON.stringify(turns);if(seen.has(k))return false;seen.add(k);return true}
 for(let i=0;i<1250;i++){
    let a,x;
    do{
      a=['My '+one(caller)+' '+one(exposure)+'.',one(critical),one(recovery),one(critical)];
    }while(!unique(a));
    run(a,[['exposure'],['exposure','unresponsive'],['exposure','monitor','!unresponsive'],['unresponsive','!monitor']]);
    do{
      const road=one(routes),cable=one(shock),weather=one(storm);
      x=pick(2)?[[weather,'storm'],[road,'flood'],[cable,'electric']]:[[road,'flood'],[cable,'electric'],[weather,'storm']];
      x[0][0]=one(['At the farm. ','Downtown. ','We are by the store. ','At home. ','In town. ','School pickup. ','At work. ','At the bus stop. ','At the park. ','Near the depot. '])+x[0][0];
    }while(!unique(x));
    run(x.map(q=>q[0]),x.map((q,i)=>x.slice(0,i+1).map(pair=>pair[1])));
    do{
      a=[one(['We have ','The tank has ','We measured '])+(10+pick(400))+' gallons of drinking water.',one(['Our combined use is ','Our household total is ','We use in total '])+(1+pick(9))+' gallons per day.',one(['One jug split.','The tank leaked.','A container burst.','Some spilled.'])];
    }while(!unique(a));
    const turns=a.map(text=>({text})),r=scenario(joined('',turns.slice(0,2)),{turns:turns.slice(0,2)});
    check(r.days===Math.floor(Number(a[0].match(/\d+/)[0])/Number(a[1].match(/\d+/)[0])),'duration',a);
    check(scenario(joined('',turns),{turns}).mode==='unknown','invalidate',a);
    do{
      a=[one(['Chlorine leak','Ammonia spill','Chemical release','Chemical spill','A tanker is leaking ammonia'])+' near '+one(['the station','school','town','the shops','my house','the highway','the hotel'])+'.',
        one(['The county','Emergency management','Officials','Police'])+' say shelter in place for our '+one(['street','neighborhood','block','area'])+'.',
        one(['Fire in the kitchen','The hall is full of smoke','The bedroom is on fire','Smoke in the house','Garage is burning'])+'.'];
    }while(!unique(a));
    const history=a.map(text=>({text}));
    const before=scenario(joined('',history.slice(0,2)),{turns:history.slice(0,2)});
    check(before.cards?.some(c=>c.lines.join(' ').includes('Close doors')),'shelter',a);
    const after=scenario(joined('',history),{turns:history});
    check(flags(after).has('fire')&&flags(after).has('release')&&after.lead.length&&!after.cards.some(c=>c.lines.join(' ').includes('Close doors')),'revise shelter',a);
 }
 console.log(JSON.stringify({seed,dialogues:seen.size,turns:16250,scoredTurns:13750,assertions:checked,failures,examples}));
 assert.equal(seen.size,5000);assert.deepEqual(Object.keys(failures),[])
}
vm.runInNewContext(code+'\n('+evolve.toString()+')()', {assert,console,seed,document:{querySelector(){return {}},addEventListener(){}},window:{addEventListener(){}},location:{},localStorage:{getItem(){return null}}},{timeout:120000});
