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
const probes=[
 ['I fell off a ledge and hurt my ankle.', 'head-neck-spinal-injury'],
 ['A toddler swallowed some detergent.', 'poison.org/first-aid-for-poisonings'],
 ['My father is unconscious. Breathing normally.', 'unresponsive-and-breathing-person'],
 ['My partner has chest pain.', 'medlineplus.gov'],
 ['My son is bleeding badly.', 'bleeding-life-threatening-external'],
 ['My 4 month old is formula fed. The tap water smells like fuel.', 'infant-feeding-emergencies-toolkit']
];
for(const [text,link] of probes){
 const html=ask(text);
 const block=html.match(/<aside class="careSources">([\s\S]*?)<\/aside>/)?.[1];
 assert(block&&block.includes(link)&&block.includes('cannot diagnose')&&block.includes('not been clinically reviewed'),text+' '+block);
 const urls=Array.from(block.matchAll(/href="([^"]+)"/g),x=>x[1]);
 assert(urls.length&&urls.every(x=>x.startsWith('https://'))&&new Set(urls).size===urls.length);
 assert(html.indexOf('careSources')>html.indexOf('data-rule='));
 assert(html.indexOf('careSources')<html.indexOf('Sources & assumptions'));
}
for(const q of ['What is a good campsite?','We have 10 gallons of water for the whole group using 2 gallons per day.','A bridge is closed.'])assert(!ask(q).includes('careSources'));
console.log('Visible medical citations, notice, source selection and controls verified');
