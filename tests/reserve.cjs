'use strict';
const fs=require('fs'),vm=require('vm'),assert=require('node:assert/strict');
const dir='app/src/main/assets/reserve/';
const context={console,document:{querySelector(){return {}},addEventListener(){}},window:{addEventListener(){}},location:{},Blob,DataView,Uint8Array,DecompressionStream,atob,TextDecoder,assert,localStorage:{getItem(){return null}}};
let scripts=(process.argv[2]?[process.argv[2]]:[]).concat(['manual','kit','reason','library','stores','garden','journal','routes','fieldbook','sentinel','capacity','survey','topics','incident','household'].map(f=>dir+f+'.js')).map(f=>fs.readFileSync(f,'utf8')).join('\n');
async function verify(){
 state.days=90;state.people[0].count=4;
 assert.equal(totals().waterGap,360);assert.equal(totals().gap,720000);
 state.stock.push({k:'case40',q:12,kcal:0},{k:'rice',q:16,kcal:1650});
 assert(Math.abs(totals().gal-12*40*16.9/128)<1e-6);assert.equal(totals().energy,26400);
 state.stock[1].review='2020-02-01';assert.equal(totals().energy,0);
 assert(shopping(totals()).reduce((s,[k,n])=>s+goods[k][2]*n,0)>=720000);
 assert.equal(new Set(recipes.map(r=>r.name)).size,recipes.length);
 for(let r of recipes)assert(r.keys.every(k=>goods[k])&&r.steps.length===3);
 assert.equal(searchGuides("my buddy cut his leg and it won't stop bleeding")[0].label,'Severe bleeding');
 assert.equal(searchGuides("baby choking")[0].id,'baby');assert.equal(searchGuides('gunshot wound')[0].id,'trauma');
 assert.equal(searchGuides('infant not breathing')[0].id,'child');assert.equal(searchGuides('xyzabcdefgh').length,0);
 assert.equal(plus('2028-02-28',2),'2028-03-01');
 assert(blocked([0,0],[1,0],[{lat:0,lon:.5,radius:1}]));
 console.log('Reserve checks passed • recipes',recipes.length,'guides',books.length);
 if(sites.roads){
  roads=parseRoads(await unzipParts(Uint8Array.from(atob(sites.roads),c=>c.charCodeAt(0)).buffer));
  console.log('County geometry',roads.code,roads.lines.length,roads.points,'forests',sites.forests.length,'places',listings.length);
  origin=[-123.101,44.051];finish=[-123.087,44.055];path=trace(roads.lines,origin,finish,[]);
  let mid=path.list[Math.floor(path.list.length/2)],avoid={lon:mid[0],lat:mid[1],radius:130},other=trace(roads.lines,origin,finish,[avoid]);
  console.log('Eugene • before and after',path.length,other.length);
  assert(other.length>path.length);assert(other.list.every((p,i)=>!i||!blocked(other.list[i-1],p,[avoid])));
  assert.throws(()=>trace(roads.lines,origin,finish,[{lon:origin[0],lat:origin[1],radius:100}]));
 }
}
vm.runInNewContext(scripts+'\n('+verify.toString()+')()',context).catch(e=>{console.error(e);process.exitCode=1});
