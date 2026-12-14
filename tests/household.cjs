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
const situation="Armed protesters just took over our street and the police department is under attack, I have a family of 6, with four children, there ages range from 2 months to 8 years old. What should we do?";
const answer=(...notes)=>screen(ask(...notes));
function match(t,expected,forbidden=[]){
 for(const word of expected)assert(t.toLowerCase().includes(word.toLowerCase()),word+' absent from '+t);
 for(const word of forbidden)assert(!t.toLowerCase().includes(word.toLowerCase()),word+' should not appear in '+t)
}
const noFlood=['higher ground','floodwater','flooded','war zone','armed conflict'];
const first=answer(situation);
match(first,['6 of you','4 children','2 months to 8 years','2-month-old','police department','dispatch','911','text','street','inside','outside','Are you inside'],noFlood);
match(answer(situation,'Yes'),['still safe','inside','all 4 children accounted'],['Are you inside',...noFlood]);
match(answer(situation,'Yes','No'),['unaccounted','last known location'],noFlood);
match(answer(situation,'Yes','Yes','Yes'),['unsafe','exit'],['keep all 6 of you inside']);
match(answer(situation,'No'),['nearby safe building'],['stay inside',...noFlood]);
const reply='We are all together and safe inside. No one is hurt. I am the only adult here. No signal. We have a battery radio. The baby uses powdered formula and we have no clean water.';
match(answer(situation,reply),['only available adult','call may fail','radio','unsafe water','ready-to-feed'],['another adult','how many adults','anyone hurt',...noFlood]);
match(answer(situation,reply,'Smoke is filling our hallway and the only exit is blocked. Signal is back. 911 answered.'),['blocked','smoke','dispatch','room','4 children'],['stay inside','keep all 6 of you inside','call may fail','another adult',...noFlood]);
match(answer(situation,'My youngest child is missing.'),['unaccounted','last known location']);
match(answer(situation,'My youngest child is missing.','We found my child. Everyone is together.'),['together'],['unaccounted','last known location']);
match(answer('Armed people on our block. Our family of 3 has 2 kids ages 5 and 10. No vehicle.'),['3 of you','2 children','5 years','10 years','driving'],['infant','formula','baby','police department',...noFlood]);
match(answer('Our street has gunfire. 3 adults, no children. A hospital is closed.'),['hospital','street'],['children','infant','baby','police department',...noFlood]);
match(answer('There is a tornado warning. Family of 4 with 2 kids. Our infant is breastfed. We have no car.'),['tornado','breastfeeding','driving','2 children'],['police department','formula','affected street']);
match(answer('There is a wildfire. Family of 4, 2 children. Our son needs a wheelchair. The bridge is blocked.'),['accessib','blocked','4 of you','2 children']);
match(answer(situation,'Actually there are 7 of us now, with 3 adults. We have a working car.'),['7 of you','one adult','vehicle'],['6 of you']);
match(answer(situation,'There are 5 of us.'),['counts conflict'],['all 6','all 5']);
match(answer(situation,'We have 21 gallons of drinking water. Combined use is 3 gallons per day.'),['7 full days'],noFlood);
match(answer(situation,'The street is flooded and a power line is down.'),['water','wire','children']);
match(answer(situation,'The baby is unresponsive and not breathing.'),['CPR','911'],['usual feeds','breastfeeding']);
match(answer('Our street is blocked by armed men. Our household of 3 includes a 5 month old infant. Our phone has no service but texts work.'),['5-month-old','text','3 of you'],noFlood);
match(answer('The creek rose. Water is flowing over the highway.'),['higher ground']);
assert(!answer('Power is out at our home.').includes('2-month-old'));
const trapped='Smoke is filling our hallway and the only exit is blocked. Signal is back. 911 answered.';
match(answer(situation,trapped,'We all got outside safely. All six of us are together.'),['stay outside','count everyone'],['exact room','door against smoke','inside a building']);
match(answer(situation,trapped,'I got outside but the children are still inside.'),['firefighters','do not reenter','last known location'],['carry the baby','usual feeds','door against smoke']);
match(answer(situation,'911 answered.','The call dropped. No signal.'),['call may fail','confirm receipt'],['you reached dispatch','update dispatch']);
const feeds='We are all together and safe inside. I am the only adult. No one is hurt. The baby uses formula. No clean water. We can call.';
match(answer(situation,feeds),['do you have sealed ready-to-feed'],noFlood);
match(answer(situation,feeds,'No'),['request safe feeding supplies'],['do you have sealed']);
match(answer(situation,feeds,'Yes'),['do not add water'],['do you have sealed']);
match(answer('We are at the mall. There’s a shooting. My 3 year old has trouble walking.'),['shooting','3 years','accessib'],noFlood);
match(answer('A man just shot two people at the bus stop and we are stuck with our twins.'),['shooting','2 children'],['2 of you','both of you']);
match(answer('I heard popping and someone says a gunman is at the entrance.'),['shooting reported','911']);
match(answer('Shooters in the building. Three of us are in our apartment.'),['shooting','3 of you']);
match(answer('No gunshots here. Just a power outage. We have a newborn.'),['power'],['shooting','embedded','chest wounds']);
match(answer('Gunshots on the block. We have a newborn.'),['shooting','911'],['chest wounds','embedded']);
match(answer('Someone opened fire in our building. We have two kids.','Smoke is coming through the door. The only exit is blocked.'),['shooting','smoke','blocked','room'],['stay in a safe room']);
match(answer('Gunfire outside. We are safe inside with our toddler.','It is not safe inside anymore. They entered the house.'),['shooting','unsafe','exit'],['stay in a safe room']);
match(answer('There is an active shooter in the building. People are hurt. I am with two young children. We cannot get out and cannot make calls.'),['shooting','blocked','call may fail','2 children','injury'],noFlood);
console.log('STRIX conversation and household checks passed');
