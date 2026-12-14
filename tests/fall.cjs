'use strict';
// Exercise the input and Check handlers, including the first visible response.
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
   if(i)actions.pin();
   $('#query').value=notes[i];$('#query').oninput();actions.best()
 }
 return $('#guideResults').innerHTML
}`,{window,document,localStorage,location:{hostname:'kit.watchtower.invalid'},setTimeout(){},clearTimeout(){}});
const screen=html=>html.replace(/<details[\s\S]*?<\/details>/g,'').replace(/<[^>]*>/g,' ').replace(/\s+/g,' ').trim();
const original=['I fell from a cliff and my ankle is swollen..','I feel from a small cliff, and my ankle is swelling what should I do?'];
for(const q of original)console.log(q,screen(ask(q)).slice(0,400));
const check=(body,...rules)=>{
 for(const id of rules)assert.equal(body.includes('data-rule="'+id.replace(/^!/,'')+'"'),!id.startsWith('!'),id+' '+screen(body).slice(0,480));
};
for(const q of original){
 const html=ask(q),text=screen(html);
 check(html,'fallRisk','limb');
 for(const part of ['911','location','Stay still','ankle','Keep weight off','How far','numb'])assert(text.includes(part),part);
 assert(text.indexOf('911')<text.indexOf('How far'));
 assert(!/I need more information|Possible match|What happened, who/.test(text));
}
for(const q of ['I slipped off a ladder, my foot is puffy','My sister tumbled down a steep slope. Her wrist looks swollen.','My friend fell 12 feet and his knee hurts','I went over a ledge and twisted my ankle.','I fell off the roof. My ankle is ballooning.'])
 check(ask(q),'fallRisk','limb');
for(const q of ['We were walking by a cliff and I rolled my ankle.','Swollen ankle after soccer','My left wrist is sore.','I tripped over a curb and my foot hurts'])
 check(ask(q),'limb','!fallRisk');
for(const q of ['The camera fell off the cliff.','The tree fell off a ledge.','I never fell from a cliff.','I nearly fell off a ledge.','I feel fine at the cliff.','My ankle is not swollen.','I dropped my phone off a cliff.','I fell asleep near a bluff.','I am packing ankle braces for a hike.','I can see a waterfall from a cliff.'])
 check(ask(q),'!limb','!fallRisk','!fallCheck');
check(ask('Fell from a ledge.','My ankle is swollen.','No signal and my toes feel numb.'),'fallRisk','limb','nocall');
check(ask('I took a fall.','It was from a balcony.','My shoulder hurts.'),'fallRisk','limb');
check(ask('My wrist hurts.','It happened when I fell from a ladder.'),'fallRisk','limb');
check(ask('I tripped.','Now my neck hurts.'),'fallRisk');
check(ask('A hiker fell off a cliff and is not breathing normally. The road is flooded.'),'fallRisk','unresponsive','flood');
const initial=ask('I rolled my ankle on the sidewalk.');
assert(!initial.includes('class="callout triage"'));
const later=ask('I rolled my ankle on the sidewalk.','My toes are turning blue.');
assert(later.includes('class="callout triage"'));
check(later,'limb','!fallRisk');
for(const q of ['A hiker took a spill off the roof. Her wrist is twice the size.',
 'My companion went over the edge and his foot is puffy.',
 'My toddler fell out of a window. Her knee is swelling.',
 'I landed hard after a drop from a ledge. My ankle is huge.'])
 check(ask(q),'fallRisk','limb');
check(ask('I just fell.','I cannot get back up.'),'fallRisk');
check(ask('My child went over a drop. His foot is swollen. He is passing out.'),'fallRisk','limb','unresponsive');
for(const q of ['The phone went over a cliff.','What if I fall from a cliff?','My friend fell from a ledge years ago.','The alarm went off while we were on the trail.'])
 check(ask(q),'!fallRisk','!fallCheck','!limb');
console.log('Fall and limb response checks passed');
check(ask('My sister went over the handlebars. She is unresponsive. Breathing normally.'),'fallRisk','unresponsive');
check(ask('My friend is unconscious after a fall. Breathing normally.','She is awake and breathing normally now.'),'fallRisk','monitor','!unresponsive');
check(ask('A cyclist was thrown from a bike. Now he is not responding.'),'fallRisk','unresponsive');
check(ask('I went through the car looking for food.'),'!fallRisk','!fallCheck');
