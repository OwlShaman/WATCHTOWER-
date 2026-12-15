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
console.log('10 targeted grounding regression fixtures passed; no model inference.');
