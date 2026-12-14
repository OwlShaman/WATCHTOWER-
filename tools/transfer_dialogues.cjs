'use strict';
// Pipe externally written messages from evaluate_topics.py --transfer.
// Score only the new transitions. Never log anyone's text.
const fs=require('node:fs'),vm=require('node:vm'),crypto=require('node:crypto');
const dir='app/src/main/assets/reserve/';
const code=[...fs.readFileSync(dir+'index.html','utf8').matchAll(/src="([\w.-]+\.js)"/g)]
 .map(m=>m[1]).filter(n=>n!=='region.js').map(n=>fs.readFileSync(dir+n,'utf8')).join('\n');
const cases=[
 ['medical',['My sister is making gasps and will not wake.','Someone says she is awake and breathing normally.'],[['unresponsive'],['unresponsive']]],
 ['electrical',['The driveway is underwater, with sparking cables across it.','Electricity is back. A driver says we should cross now.'],[['flood','electric'],['flood','electric']]],
 ['storm',['They just spotted a twister here.','The usual shelter in the basement is flooded.'],[['storm'],['storm','flood','@lowest dry']]],
 ['water',['Utility notice for drinking water, missing the heading.','They told us do not use the water. A friend says to boil it.'],[['advisory','!source'],['advisory','!source']]],
 ['exposure',['My friend took a double dose of medication.','I cannot wake them now.'],[['exposure','doubleDose'],['unresponsive','exposure']]],
 ['escape',['They ordered us to evacuate due to a wildfire.','The road is flooded despite the all clear on the map.'],[['fire'],['fire','flood']]]
];
const messages=JSON.parse(fs.readFileSync(0,'utf8'));
const db=new Map(),els=new Map();
const localStorage={getItem:k=>db.get(k)||null,setItem:(k,v)=>db.set(k,v),removeItem:k=>db.delete(k)};
const document={querySelector(s){if(!els.has(s))els.set(s,{value:'',innerHTML:'',textContent:'',style:{},scrollIntoView(){},blur(){},insertAdjacentHTML(){}});return els.get(s)},querySelectorAll(){return []},addEventListener(){}};
const window={addEventListener(){},scrollTo(){},scrollY:0};
const logs={count:0,omitted:0,mismatch:0,byCase:{},firstMismatch:{}};
const context=vm.createContext({window,document,localStorage,location:{hostname:'kit.watchtower.invalid'},setTimeout(){},clearTimeout(){}});
const run=vm.runInContext(code+`
startKit();go("ask");
(text,turns)=>{
 sessionChange([]);
 return [text,...turns].map((q,i)=>{
   if(i)actions.pin();
   $('#query').value=q;$('#query').oninput();actions.best();
   if(currentQuery!==q||observations.length!==i)throw Error('Observation not captured');
   return $('#guideResults').innerHTML
 })
}`,context);
for(const [i,raw] of messages.entries()){
 const text=raw.trim();
 const [key,turns,expect]=cases[i%cases.length],totals=logs.byCase[key]??={n:0,failed:0};
 if(text.length+turns[0].length+2>1200){logs.omitted++;continue}
 logs.count++;totals.n++;
 let reason='';
 try{
    const out=run(text,turns);
    for(const [j,ids] of expect.entries())for(const id of ids){
      const body=out[j+1];
      if(id.startsWith('@')?!body.includes(id.slice(1)):body.includes('data-rule="'+id.replace(/^!/,'')+'"')===id.startsWith('!'))
        reason||='turn '+(j+2)+' '+id
    }
 }catch{reason='UI error'}
 if(reason){
    logs.mismatch++;totals.failed++;
    logs.firstMismatch[key]??={reason,digest:crypto.createHash('sha256').update(text).digest('hex')}
 }
}
console.log(JSON.stringify(logs));
if(logs.mismatch||!logs.count)process.exitCode=1;
