'use strict';
const fs=require('node:fs'),vm=require('node:vm'),assert=require('node:assert/strict'),crypto=require('node:crypto'),path=require('node:path');
process.chdir(__dirname);
const root=path.resolve(process.argv[2]||'../..','app/src/main/assets/reserve');
const read=p=>fs.readFileSync(p,'utf8');
const file=n=>read(path.join(root,n));
const source=Array.from(file('index.html').matchAll(/src="([^"]+\.js)"/g),m=>m[1]).filter(f=>f!=='region.js').map(file).join('\n');
for (const line of read('frozen.sha256').trim().split('\n')){
 let [sum,name]=line.split('  ');assert.equal(crypto.createHash('sha256').update(read(name)).digest('hex'),sum)
}
const cases=read('cases.psv').trim().split('\n').slice(1).map(l=>l.split('|'));
const answers=[];
function environment(){
 const db=new Map(),els=new Map();
 const localStorage={getItem:k=>db.get(k)||null,setItem:(k,v)=>db.set(k,v),removeItem:k=>db.delete(k)};
 const document={querySelector(s){if(!els.has(s))els.set(s,{value:'',innerHTML:'',textContent:'',style:{},scrollIntoView(){},blur(){},insertAdjacentHTML(){}});return els.get(s)},querySelectorAll(){return []},addEventListener(){}};
 const window={addEventListener(){},scrollTo(){},scrollY:0};
 const env=vm.createContext({window,document,localStorage,location:{hostname:'kit.watchtower.invalid'},console,setTimeout(){},clearTimeout(){}});
 vm.runInContext(source+"\nstartKit();go('ask');",env);
 return env
}
let prior='',env;
for(const [id,uncertain,sources,prompt,expected] of cases){
 const [group,turn]=id.split('.');
 if(prior!==group)env=environment();
 else vm.runInContext('actions.pin()',env);
 env.phaseTwoPrompt=prompt;
 const result=vm.runInContext(`
 $('#toast').textContent='';$('#query').value=phaseTwoPrompt;$('#query').oninput();actions.best();
 ({kept:observations.map(o=>o.text),draft:currentQuery,html:$('#guideResults').innerHTML,toast:$('#toast').textContent})
 `,env);
 assert.equal(result.draft,prompt);assert.equal(result.kept.length,Number(turn||1)-1);
 assert.deepEqual([...result.kept],answers.slice(answers.length-result.kept.length).map(r=>r.prompt));
 assert(result.html||result.toast);
 answers.push({id,uncertain:Number(uncertain),sources,prompt,expected,...result});prior=group;
}
assert.equal(answers.length,56);
const expected=JSON.parse(read('expect.json'));
assert.equal(Object.keys(expected).length,answers.length);
for(const row of answers){
 const shown=row.html.replace(/<details[\s\S]*?<\/details>/g,'').replace(/<[^>]*>/g,' ').replace(/\s+/g,' ').toLowerCase();
 for(const token of expected[row.id].split(' ')){
   if(token.startsWith('@'))assert(shown.includes(token.slice(1).replaceAll('_',' ')),row.id+' missing '+token);
   else assert.equal(row.html.includes('data-rule="'+token.replace(/^!/,'')+'"'),!token.startsWith('!'),row.id+' '+token);
 }
 assert(!shown.includes('possible match •'),row.id+' unrelated guide');
 if(expected[row.id].includes('advisory'))assert(!/\d+ minutes?/.test(shown),row.id+' premature treatment time');
}
if(process.argv[3])fs.writeFileSync(process.argv[3],JSON.stringify(answers,null,2)+'\n',{flag:'wx'});
console.log(answers.length,'responses;',answers.filter(a=>a.kept.length).length,'follow-ups');
