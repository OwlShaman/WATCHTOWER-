'use strict';
// Exercise the input and Check handlers, without manually saving observations.
const fs=require('node:fs'),vm=require('node:vm'),assert=require('node:assert/strict');
const dir='app/src/main/assets/reserve/';
const code=[...fs.readFileSync(dir+'index.html','utf8').matchAll(/src="([\w.-]+\.js)"/g)]
 .map(m=>m[1]).filter(n=>n!=='region.js').map(n=>fs.readFileSync(dir+n,'utf8')).join('\n');
const db=new Map(),els=new Map();
const localStorage={getItem:k=>db.get(k)||null,setItem:(k,v)=>db.set(k,v),removeItem:k=>db.delete(k)};
const document={querySelector(s){if(!els.has(s))els.set(s,{value:'',innerHTML:'',textContent:'',style:{},scrollIntoView(){},blur(){},insertAdjacentHTML(){}});return els.get(s)},querySelectorAll(){return []},addEventListener(){}};
const window={addEventListener(){},scrollTo(){},scrollY:0};
const ask=vm.runInNewContext(code+`
startKit(); go('ask');
(...notes)=>{
 sessionChange([]);
 for(let i=0;i<notes.length;i++){

   $('#query').value=notes[i];$('#query').oninput();actions.best()
 }
 return $('#guideResults').innerHTML
}`,{window,document,localStorage,location:{hostname:'kit.watchtower.invalid'},setTimeout(){},clearTimeout(){}});
const screen=html=>html.replace(/<details[\s\S]*?<\/details>/g,'').replace(/<[^>]*>/g,' ').replace(/\s+/g,' ').trim();
// Freeze 12 incident accounts x 6 group descriptions x 4 changes.
const report = [
 'We just ducked into a shop because there are gunshots right outside.',
 'All I know right now is that a few people at the concert are being shot.',
 'A crowd ran past the front desk yelling that someone opened fire.',
 'My cousin says there is an active shooter nearby, everyone is in a panic.',
 'Folks getting shot down here and the kids are terrified!',
 'Not sure if the news has it yet but I can hear gunfire next door.',
 'People are being shot near the ticket booth. Please answer quickly.',
 'I am trying to keep calm. They are shooting into houses along our block.',
 'Help. People are being shot. Can we get out?',
 'I can hear gunfire. My sister says to leave but I do not know which way.',
 'I have a bad feeling about this. They are shooting at the neighbors.',
 'There are people bleeding across the square where a man is firing at the crowd.'
];
const unit=[
 ["Family of five. Three kids with me, the youngest is 7 months old.",["5 of you","3 children","7-month-old"]],
 ["Four of us including two children aged 6 and 10.",["4 of you","2 children","6 years","10 years"]],
 ["Just me with my infant. I need to get out.",["only available adult","baby"]],
 ["Household of 8. Four adults and four kids are here.",["8 of you","4 children","one adult"]],
 ["Group of 3. My daughter needs a wheelchair.",["3 of you","accessible"]],
 ["There are 4 of us and the baby is breastfed.",["4 of you","breastfeeding"]]
];
const later=[
 ['The signal is gone. No bars. We found a battery radio.',['radio','call may fail'],['you reached dispatch']],
 ['We are inside. I can see smoke filling the hallway and the only exit is blocked.',['smoke','room'],['stay in a safe room']],
 ['911 just answered.',['reached dispatch'],['call may fail']],
 ['We have no car.',['driving'],[]]
];
const failures=[];let passes=0;
for(const line of report)for(const [people,facts] of unit)for(let [update,necessary,forbidden] of later){
 const notes=[line+' '+people,update],t=screen(ask(...notes)).toLowerCase();
 if(update==='911 just answered.')forbidden=[...forbidden,'ask them to call','while you call','call may fail'];
 if(line.startsWith('We just ducked'))forbidden=[...forbidden,'are you inside'];
 const missing=['911','shooting',...facts,...necessary].filter(x=>!t.includes(x)),bad=['higher ground','what happened',...forbidden].filter(x=>t.includes(x));
 if(missing.length||bad.length)failures.push({notes,missing,bad,t});else passes++
}
console.log(JSON.stringify({passes,failed:failures.length,reasons:[...new Set(failures.map(z=>[z.missing,z.bad].join('/')))]}));
if(failures.length)console.error(failures.slice(0,2));
assert.equal(failures.length,0);
