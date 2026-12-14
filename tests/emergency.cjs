'use strict';
// Black-box checks. Drive the same input and submit actions as the phone.
// Never call the classifier or a matcher to determine an expected answer.
const fs=require('node:fs'),vm=require('node:vm'),assert=require('node:assert/strict');
const dir='app/src/main/assets/reserve/';
const bundle=[...fs.readFileSync(dir+'index.html','utf8').matchAll(/src="([\w.-]+\.js)"/g)].map(m=>m[1]).filter(n=>n!=='region.js').map(n=>fs.readFileSync(dir+n,'utf8')).join('\n');
const sample="Armed protesters are shooting people in our neighborhood, I have a family of 6, with four children ages 2 months to 8 years old. We need to get out of the area undetected. What is the best way to do that.";
const danger=[
 'They’re shooting at us!',
 'People are being shot outside my apartment.',
 'A stranger opened fire on the crowd in our building.',
 'Somebody is firing at people down the road.',
 'While I was waiting for the bus someone started shootin at folks across from us.',
 'Ppl are gettin shot out front. Need help.',
 'Someone is shooitng at the kids by the gym.',
 'I hear gunshost on my block.',
 'Please help, they are shoting peple outside.',
 'My husband was shot just now.',
 'Suspect an active shoter at our school.',
 'There are bullets coming through our window.',
 'Rounds are hitting our building and everybody is running.',
 'Windows are breaking, I can hear what sounds like gunfire.',
 'Someone fired into our house.',
 'We are under fire and my son needs his wheelchair.',
 'I can’t tell where it’s coming from but shots are being fired nearby.',
 'The attacker is shooting into the apartments.',
 'We heard a series of bangs, and people are getting shot in the parking lot.',
 'She got shot. Is there a safe way out?',
 'Someone shot my brother outside the station.',
 'They opened fire, we have no car.',
 'No one here is shooting but someone is shooting at us from outside.',
 'My child was taking pictures, then people started shooting at the crowd.'
];
const controls=[
 'I am shooting photos of people outside.', 'Anyone else shooting hoops at school?',
 'The movie scene was shot outside our apartment.', 'My wife got a flu shot.',
 'Nobody is shooting at us.', 'A photographer shot our family portraits.',
 'The coffee shop has a double shot special.', 'We are filming a video game.',
 'My daughter saw shooting stars near our house.', 'Our school has a basketball shooting drill.',
 'She took a photo of our building.', 'People are shooting a movie outside.'
];
const modes={ordinary:'',offline:'inferTopics=()=>[];searchGuides=()=>{throw Error("search unavailable")};books.length=0;',rejected:'verifyScenario=()=>false;',fault:'inferTopics=()=>{throw Error("model unavailable")};',conflict:'searchGuides=()=>[];inferTopics=()=>[{name:"floods",margin:1}];'};
let checks=0,failed=[];
for(const [mode,fault] of Object.entries(modes)){
 const db=new Map(),els=new Map();
 const localStorage={getItem:k=>db.get(k)||null,setItem:(k,v)=>db.set(k,v),removeItem:k=>db.delete(k)};
 const document={querySelector(s){if(!els.has(s))els.set(s,{value:'',innerHTML:'',style:{},scrollIntoView(){},blur(){},insertAdjacentHTML(){}});return els.get(s)},querySelectorAll(){return []},addEventListener(){}};
 const window={addEventListener(){},scrollTo(){},scrollY:0};
 const ask=vm.runInNewContext(bundle+'\nstartKit(); go("ask");'+fault+'\n(...notes)=>{sessionChange([]);for(const text of notes){$("#query").value=text;$("#query").oninput();actions.best()}return $("#guideResults").innerHTML}',{window,document,localStorage,location:{hostname:'kit.watchtower.invalid'},setTimeout(){},clearTimeout(){}});
 function inspect(notes,expect,exclude=[]){
   checks++;
   try{
    const a=ask(...notes).replace(/<details[\s\S]*?<\/details>/g,'').replace(/<[^>]*>/g,' ').replace(/\s+/g,' ').toLowerCase();
    for(const term of expect)assert(a.includes(term),term+' missing');
    for(const term of exclude)assert(!a.includes(term),term+' inappropriate');
    if(expect.length)assert(a.indexOf('911')<a.indexOf('tell me next')||!a.includes('tell me next'),'protect before asking')
   }catch(e){failed.push([mode,notes.at(-1),e.message.slice(0,90)])}
 }
 const ban=['what happened','higher ground','floodwater','let’s narrow','cannot confirm a safe action'];
 for(const prompt of danger)inspect([prompt],['911','shooting'],ban);
 inspect([sample],['911','shooting','6 of you','4 children','2-month-old','8 years','way out','inside','text'],ban);
 inspect([sample,'We are outside with everyone together. No signal.'],['911','shooting','4 children','call may fail'],[...ban,'are you inside']);
 if(mode==='ordinary')for(const q of controls)inspect([q],[],['active shooting','shooting reported','active shooter','area of violence']);
}
console.log(JSON.stringify({checks,failures:failed.length,examples:failed.slice(0,25)}));
assert.equal(failed.length,0);
