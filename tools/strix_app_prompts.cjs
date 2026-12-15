'use strict';
// Hosted qualification only. Exercise the shipped STRIX rules, guide lookup,
// prompt construction and dialogue history. This DOM shim is not Android WebView.
const fs=require('node:fs'),vm=require('node:vm'),assert=require('node:assert/strict');
const dir='app/src/main/assets/reserve/';
const source=[...fs.readFileSync(dir+'index.html','utf8').matchAll(/src="([\w.-]+\.js)"/g)]
 .map(m=>m[1]).filter(name=>name!=='region.js').map(name=>fs.readFileSync(dir+name,'utf8')).join('\n');
const cases=fs.readFileSync(process.argv[2],'utf8').trim().split('\n').map(JSON.parse);
function compile(c){
 const out=[],history=[];
 for(const [i,q] of c.turns.entries()){
   const rows=history.slice();
   const turns=[...rows,{text:q}];
   const r=scenario(joined(q,rows),{...mergedConditions(rows,{}),turns});
   earlier=rows;currentQuery=q;context={};topic='';currentTime=i+1;
   guideList();
   const local=String(document.querySelector('#guideResults').innerHTML||'')
      .replace(/<[^>]*>/g,' ').replace(/&amp;/g,'&').replace(/&lt;/g,'<')
      .replace(/&gt;/g,'>').replace(/&quot;/g,'"').replace(/&#39;/g,"'")
      .replace(/\s+/g,' ').trim();
   const prompt=buildAdvancedPrompt(q,rows,r,local,Boolean(c.image)&&i===c.turns.length-1);
   assert(prompt.includes(q.slice(0,2000))&&prompt.length<=6200);
   out.push({question:q,prompt,mode:r.mode,local_output:local});
   history.push({text:q,time:i+1,conditions:{}});
 }
 return {id:c.id,turns:out};
}
for(const c of cases){
 const elements=new Map();
 const document={querySelector(s){if(!elements.has(s))elements.set(s,{innerHTML:'',style:{},querySelector(){return null}});return elements.get(s)},addEventListener(){}};
 const result=vm.runInNewContext(source+'\n('+compile.toString()+')(fixture)',
 {fixture:c,assert,console,document,window:{addEventListener(){}},location:{},localStorage:{getItem(){return null}}},{timeout:10000});
 process.stdout.write(JSON.stringify(result)+'\n');
}
