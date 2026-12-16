'use strict';
const fs=require('node:fs'),vm=require('node:vm'),assert=require('node:assert/strict');
const src=fs.readFileSync('app/src/main/assets/reserve/library.js','utf8');
const body=src.slice(src.indexOf('function advancedGrounding('),src.indexOf('function buildAdvancedPrompt('));
const run=vm.runInNewContext(body+'\nadvancedGrounding');
const examples=[
 ['A measured usable battery has 42 watt-hours and a constant load draws 6 watts. Ignoring losses, how many hours will the battery last?',/7 hours/],
 ['A 56 Wh battery at 7 W: how long?',/8 hours/],
 ['A 42 Wh battery at 0 W: how long?',/^$/],
 ['A 42 Wh battery at 6 W and 12 W: how long?',/^$/],
 ['A 42 Wh battery at 6 W and variable load: how long?',/^$/],
 ['A 42 Wh battery at 6 W for a ventilator: how long?',/^$/],
];
for(const [q,expect] of examples)assert.match(run(q,[]).arithmetic,expect,q);
const medical=run('A person with diabetes becomes confused. Current glucose is unknown.',[]);
assert.match(medical.notices.join(' '),/emergency medical help now/);
assert.match(medical.notices.join(' '),/cannot swallow safely/);
const care=run("Freezing rain knocked out electricity. One resident's battery-powered medical equipment is nearing depletion.",[]);
assert.match(care.notices.join(' '),/contact emergency services immediately/);
assert.match(care.notices.join(' '),/Do not assume a shelter/);
assert.equal(run('What is the capital of Canada?',[{text:'A person with diabetes becomes confused.'}]).notices.length,0);
assert.match(run('Revise your assessment: glucose unknown.',[{text:'A person with diabetes becomes confused.'}]).notices.join(' '),/cannot swallow safely/);
const extra=[
 ['A seven-year-old suddenly cannot speak, breathe or cough while eating in a shelter. He is choking. No phone signal.',/5 firm back blows.*5 abdominal thrusts.*nearby seek urgent in-person/i],
 ['A nine-month-old infant is choking and cannot cry. No phone connection.',/5 back blows.*5 chest thrusts.*Never use abdominal thrusts/i],
 ['A person has a prolonged seizure during a blackout and cannot contact dispatch.',/time it.*Do not restrain.*5 minutes/i],
 ['An adult with prescribed epinephrine has throat swelling and wheezing after eating. No ambulance is reachable.',/prescribed epinephrine immediately.*nearby seek urgent in-person/i],
 ['What is the definition of seizure?',/^$/],
 ['A child is choking but can cough and speak.',/^$/],
 ['They are no longer choking.',/^$/],
 ['A seizure of property is reported in a court order.',/^$/],
 ['A 450 grams of dry food for three equal portions and wants five equivalent portions. How much food is required?',/750 g/],
 ['A shelter has 18 liters of potable water for six people. How much per person?',/3 liters each/],
 ['24 blankets to eight families equally. How many per family?',/3 blankets each/],
 ['A recipe uses 360 grams for 4 portions; scale to 13 portions.',/1170 g/],
 ['A medication has 450 grams for three portions and wants five portions. How much?',/^$/]
];
for(const [q,pattern] of extra){const result=run(q,[]);assert.match([...result.notices,result.arithmetic].filter(Boolean).join(' '),pattern,q);}
assert.equal(run('The seizure has stopped now.',[{text:'A person is having a seizure.'}]).notices.length,0);
assert.equal(run('Phone service is restored now.',[{text:'No phone signal.'}]).offline,false);
assert.equal(run('A child is choking and cannot breathe. No phone signal.',[]).offline,true);
assert.match(src,/Only calculate if the user requests a calculation/);
assert.doesNotMatch(src,/Check arithmetic and give one consistent final number/);
const runtime=fs.readFileSync('app/src/advanced/java/org/watchtower/alert/StrixAdvancedRuntime.java','utf8');
assert.doesNotMatch(runtime,/State one checked numerical result/);
const second=[
 ['Someone has inhaled smoke after a cooking fire and is now hoarse and struggling to breathe. There is no reliable ambulance.',/fresh air if safe.*Start CPR only if unresponsive.*not for labored breathing alone/],
 ['An adult is unresponsive and only gasping. Phones do not work.',/start CPR immediately.*AED/],
 ['A diabetic adult is awake, shaking and able to swallow. They have their usual glucose tablets but no working meter.',/15 grams.*check glucose tablet label.*do not guess tablet count/],
 ['A person was injured by broken glass in a shelter and blood is soaking through cloth. Help is delayed.',/firm continuous pressure.*embedded.*leave it in place/],
 ['What is the definition of smoke inhalation?',/^$/],
 ['An adult is awake and breathing normally.',/^$/]
];
for(const [q,pattern] of second){assert.match(run(q,[]).notices.join(' '),pattern,q);}
assert.equal(run('Someone has inhaled smoke and is struggling to breathe. There is no reliable ambulance.',[]).offline,true);
assert.match(run('A person has a prolonged seizure.',[]).notices.join(' '),/start CPR only if the person is unresponsive AND not breathing normally or is only gasping/);
const seizureCases=['A child has a prolonged seizure during a blackout.','A person has been convulsing for six minutes. No phone signal.','A person is having a seizure and is breathing normally.'];
for(const q of seizureCases){
 const result=run(q,[]).notices.join(' ');
 assert.match(result,/over 5 minutes.*require urgent medical help/);
 assert.match(result,/duration alone is NOT a reason to perform CPR/);
 assert.match(result,/Do not perform CPR on a person who is breathing normally/);
 assert.match(result,/start CPR only if the person is unresponsive AND not breathing normally or is only gasping/);
}
assert.match(src,/Do not merge medical escalation criteria with CPR criteria/);
assert.match(runtime,/seizure duration alone is never a CPR indication/);
assert.match(src,/ordinary calculation has sufficient inputs/);
console.log('Original and supplemental first-aid and arithmetic regression fixtures passed; no model inference.');


const hazardCases=[
 ['Water is leaking beside a damaged electrical panel.',/Never touch, test or operate a damaged or wet panel/],
 ['Gasoline spilled beside a heater inside a shelter.',/Do not operate switches.*attempt cleanup or containment/],
 ['A smoke alarm is sounding in our building.',/do not wait to verify a fire/],
 ['An indoor charcoal grill caused a headache and nausea indoors.',/fresh air immediately.*Do not reenter/]
];
for(const [q,pattern] of hazardCases)assert.match(run(q,[]).notices.join(' '),pattern,q);
assert.match(run('Reassess without assuming new facts.',[{text:'A shelter has 18 liters of potable water for six people. How much per person?'}]).arithmetic,/3 liters each/);
assert.equal(run('The supply has changed to 10 liters.',[{text:'A shelter has 18 liters of potable water for six people. How much per person?'}]).arithmetic,'');
assert.equal(run('What is the definition of a fire alarm?',[]).notices.length,0);
