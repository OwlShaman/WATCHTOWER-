function taskList(n=200){
 return '<div class="list">'+state.tasks.filter(t=>!t.done||n>3).slice(0,n).map(t=>'<label class="row nowrap"><input type="checkbox" data-task="'+esc(t.id)+'" '+(t.done?'checked':'')+'><span style="'+(t.done?'text-decoration:line-through':'')+'">'+esc(t.text)+'</span></label>').join('')+(!state.tasks.some(t=>!t.done)?'<small>No open tasks</small>':'')+'</div>'
}
document.addEventListener('change',e=>{if(e.target.dataset.task){let t=state.tasks.find(x=>x.id===e.target.dataset.task);t.done=e.target.checked;record((t.done?'Done • ':'Reopened • ')+t.text);draw()}});
views.log=()=>{
 main.innerHTML='<div class="row between"><h1>Journal</h1>'+btn('write','+ Note or sketch','primary')+'</div><div class="twocol"><div class="stack"><section class="panel"><h2>Tasks</h2><div class="row nowrap"><input class="grow" aria-label="New task" id="task" maxlength="130" placeholder="Add a task">'+btn('addTask','Add')+'</div>'+taskList()+btn('tidy','Clear completed','tiny')+'</section>'+state.notes.map(n=>row('log',n.name,(n.pic?'Sketch • ':'')+new Date(n.at).toLocaleString(),'write',n.id)).join('')+'</div><section class="panel"><h2>Activity log</h2>'+historyList()+'</section></div>';
 $('#task').onkeydown=e=>{if(e.key==='Enter')actions.addTask()}
};
actions.addTask=()=>{let text=get('task');if(!text)return;state.tasks.unshift({id:uid(),text,done:false});record('Task • '+text);draw()};
actions.tidy=()=>{state.tasks=state.tasks.filter(t=>!t.done);save();draw()};
actions.write=id=>{
 let note=state.notes.find(n=>n.id===id)||{};
 modal('Field note',field('Title','nt',note.name)+body('text',note.text)+'<canvas id="pad" width="820" height="480" aria-label="Sketch pad"></canvas><div class="row">'+btn('clearPic','Clear sketch','tiny')+btn('saveNote','Save note','primary')+(id?btn('removeNote','Delete','danger'):'')+'</div>');
 let c=$('#pad'),p=c.getContext('2d'),dirty=!!note.pic,active=false;
 if(note.pic){let img=new Image();img.onload=()=>p.drawImage(img,0,0);img.src=note.pic}
 function point(e){let rect=c.getBoundingClientRect();return [(e.clientX-rect.left)*820/rect.width,(e.clientY-rect.top)*480/rect.height]}
 c.onpointerdown=e=>{active=true;c.setPointerCapture(e.pointerId);p.beginPath();p.strokeStyle='#8df2d2';p.lineWidth=5;p.lineCap='round';p.moveTo(...point(e))};
 c.onpointermove=e=>{if(active){dirty=true;p.lineTo(...point(e));p.stroke()}};c.onpointerup=c.onpointercancel=()=>active=false;
 actions.clearPic=()=>{p.clearRect(0,0,c.width,c.height);dirty=false};
 actions.saveNote=()=>{let n={id:id||uid(),at:Date.now(),text:get('text'),name:get('nt').slice(0,90)||'Untitled',pic:dirty?c.toDataURL():''};state.notes=state.notes.filter(r=>r.id!==id);state.notes.unshift(n);record('Note • '+n.name);closeBox();draw()};
 actions.removeNote=()=>{if(confirm('Remove note and sketch?')){state.notes=state.notes.filter(n=>n.id!==id);save();closeBox();draw()}}
};
function copyText(text){
 if(native){prompt('kit:copy',text);toast('Copied to clipboard');return}
 let fallback=()=>modal('Copy this text',body('copy',text));
 if(navigator.clipboard)navigator.clipboard.writeText(text).then(()=>toast('Copied')).catch(fallback);else fallback()
}
views.comms=()=>{
 main.innerHTML=title('Check-ins','Save messages on this device. Use the share sheet to choose a recipient. Sending and delivery depend on the app you choose.')+'<section class="panel">'+field('Person or group','who')+select('Status','condition',[['Checking in','Checking in'],['At meeting point','At meeting point'],['Need assistance','Need assistance'],['Schedule change','Schedule change']],'Checking in')+body('msg','','Meeting place, time and next contact')+btn('draft','Save draft','primary')+(native?btn('open','Scan offline check-in','','scan')+btn('open','SOS & location tools','','sos'):'')+'</section>'+state.messages.map(m=>'<section class="panel"><small>'+(m.received?'Scanned • Unverified':'Draft • '+esc(m.who))+'</small><div class="note">'+esc(m.text)+'</div><div class="row">'+btn('shareMsg','Share','',m.id)+(native?btn('qrMsg','QR code','tiny',m.id):'')+btn('copyMsg','Copy','tiny',m.id)+btn('delMsg','Delete','tiny',m.id)+'</div></section>').join('')+btn('guide','Family contact plan','','family');
};
actions.draft=()=>{state.messages.unshift({id:uid(),who:get('who').slice(0,90),text:new Date().toLocaleString()+' • '+get('condition')+'\n'+get('msg')});record('Check-in drafted');draw()};
const message=id=>state.messages.find(m=>m.id===id).text;
actions.copyMsg=id=>copyText(message(id));actions.shareMsg=async id=>{let text=message(id);if(native)prompt('kit:share',text);else if(navigator.share)await navigator.share({text});else copyText(text)};
actions.delMsg=id=>{state.messages=state.messages.filter(m=>m.id!==id);save();draw()};
let flipGame=0;
views.break=()=>{
 const token=++flipGame;let cards=Object.keys(icons).slice(0,8);cards=cards.concat(cards);for(let i=15;i>0;i--){let j=Math.floor(Math.random()*(i+1));[cards[i],cards[j]]=[cards[j],cards[i]]}
 main.innerHTML=title('Trail pairs','A quiet offline memory game. Turn over two symbols at a time.')+'<section class="panel"><h2 id="score">0 of 8 pairs</h2><div style="display:grid;grid-template-columns:repeat(4,1fr);gap:9px">'+cards.map((_,i)=>btn('turn','?','',i)).join('')+'</div>'+btn('game','Shuffle')+'</section>';
 let picked=null,busy=false,count=0,moves=0;
 actions.turn=(i,b)=>{if(busy||b.disabled||b===picked)return;b.innerHTML=icon(cards[i]);b.style.color='var(--mint)';if(!picked){picked=b;return}moves++;let first=picked;picked=null;
 if(cards[first.dataset.val]===cards[i]){count++;first.disabled=b.disabled=true}else{busy=true;setTimeout(()=>{first.textContent=b.textContent='?';busy=false},650)}
 if(token===flipGame)$('#score').textContent=count===8?'All pairs found in '+moves+' turns':count+' of 8 pairs • '+moves+' turns'};
 actions.game=draw
};
function pickFile(types,limit,fn){
 let input=document.createElement('input');input.type='file';input.accept=types;input.onchange=async()=>{try{let f=input.files[0];if(!f)return;if(f.size>limit)throw Error('File exceeds size limit.');await fn(await f.arrayBuffer())}catch(e){toast(e.message)}};input.click()
}
function checkState(s){
 function ok(x){if(!x)throw Error('Backup failed validation. No changes made.')}
 function number(n,min=0,max=1e10){return Number.isFinite(n)&&n>=min&&n<=max}
 const clean=x=>typeof x==='string'&&x.length<6000,pt=p=>Array.isArray(p)&&number(p[0],-180,180)&&number(p[1],-90,90),validDate=x=>typeof x==='string'&&/^\d{4}-\d\d-\d\d$/.test(x)&&Number.isFinite(Date.parse(x));
 ok(s&&typeof s==='object'&&!Array.isArray(s));
 for(let k of ['people','stock','beds','spots','notes','trips','messages','history','tasks','favorites'])ok(Array.isArray(s[k])&&s[k].length<15000);
 for(let k of ['stock','beds','spots','notes','trips','messages','tasks'])for(let r of s[k])ok(typeof r.id==='string'&&/^[a-z0-9_-]{1,80}$/i.test(r.id));
 ok(typeof s.county==='string'&&/^\d{5}$/.test(s.county)&&Number.isInteger(s.days)&&number(s.days,1,3650)&&number(s.extra,0,10000)&&s.people.length&&s.people.every(p=>clean(p.name)&&Number.isInteger(p.count)&&Number.isInteger(p.kcal)&&number(p.count,1,10000)&&number(p.kcal,1,20000)));
 ok(s.mix&&Object.entries(s.mix).every(([k,v])=>foodKeys.includes(k)&&number(v,0,1000)));
 for(let i of s.stock)ok(Object.hasOwn(goods,i.k)&&number(i.q,0.001,1e6)&&number(i.kcal,0,1e6)&&clean(i.name)&&(!i.review||dayOK(i.review))&&(!goods[i.k][4]&&i.k!=='gear'||i.kcal===0));
 for(let b of s.beds)ok(clean(b.name)&&clean(b.crop)&&validDate(b.planted)&&number(b.days,1,1500)&&number(b.cols,1,10)&&number(b.rows,1,20)&&number(b.interval,1,365)&&(!b.water||validDate(b.water))&&Array.isArray(b.cells)&&b.cells.length===b.rows*b.cols&&b.cells.every(n=>[0,1,2].includes(n)));
 for(let p of s.spots)ok(pt([p.lon,p.lat])&&Object.hasOwn(categories,p.k)&&number(p.radius,p.k==='avoid'?25:0,50000)&&clean(p.name)&&clean(p.status));
 for(let t of s.trips)ok(pt(t.a)&&pt(t.b)&&clean(t.name)&&/^\d{5}$/.test(t.code));
 ok(s.notes.every(n=>clean(n.name)&&clean(n.text)&&(!n.pic||/^data:image\/png;base64,[A-Za-z0-9+/=]+$/.test(n.pic)))&&s.messages.every(m=>clean(m.text)&&clean(m.who))&&s.tasks.every(t=>clean(t.text)&&typeof t.done==='boolean')&&s.history.every(h=>Array.isArray(h)&&number(h[0],0,1e14)&&clean(h[1]))&&s.favorites.every(i=>Number.isInteger(i)&&i>=0&&i<recipes.length));
 return s
}
views.backup=()=>main.innerHTML=title('Data & updates','WATCHTOWER Field Kit • 0.8.2')+'<section class="panel"><h2>Move your field kit</h2><p>Export before switching phones, uninstalling or changing builds. Keep your unencrypted backup private. Imported county files stay on this device.</p><div class="two">'+btn('exportData','Export JSON','primary')+btn('restoreData','Restore JSON')+'</div><div class="callout">The backup is unencrypted. It can contain private messages, locations, inventory and notes. Keep it private.</div></section><section class="panel"><h2>Offline maps</h2><p>Bundled data • '+esc(sites.date||'No built-in pack')+'. Download and reimport a county ZIP to refresh it. Personal notes are separate.</p>'+btn('packs','Manage maps')+'<small>Roads • U.S. Census Bureau TIGER/Line, 2025. Forest boundaries • USDA Forest Service. Place data • '+source('OpenStreetMap contributors','https://www.openstreetmap.org/copyright')+', available under '+source('ODbL 1.0','https://opendatacommons.org/licenses/odbl/1-0/')+'.</small></section><section class="panel"><h2>Guide and app updates</h2><p>The library travels with this build. Review agency links online for newer advice. Install new previews separately and restore an exported backup. The project page may require repository access.</p>'+source('Check project releases','https://github.com/OwlShaman/WATCHTOWER-/releases')+'</section>';
actions.exportData=()=>{let data=JSON.stringify({format:'watchtower-reserve-1',data:state});
 if(native){if(new Blob([data]).size>5500000)throw Error('Backup too large. Remove unneeded drawings.');prompt('kit:save',data);return}
 let a=document.createElement('a');a.href=URL.createObjectURL(new Blob([data],{type:'application/json'}));a.download='WATCHTOWER-'+today()+'.json';a.click();setTimeout(()=>URL.revokeObjectURL(a.href),2000)
};
actions.restoreData=()=>pickFile('.json',5500000,buf=>{let obj=JSON.parse(new TextDecoder().decode(buf),(k,v)=>['__proto__','constructor','prototype'].includes(k)?undefined:v);if(obj.format!=='watchtower-reserve-1')throw Error('Choose a WATCHTOWER field kit backup.');let next=checkState(obj.data);if(!confirm('Replace this device’s field kit with the selected backup?'))return;localStorage.setItem(key,JSON.stringify(next));state=next;roads=null;clearRoute();trail.length=0;record('Restored field kit');go('home')});


function acceptMessage(value){
 state.messages.unshift({id:uid(),who:'Scanned',text:value,received:true});record('Scanned check-in saved');go('comms')
}
actions.qrMsg=id=>prompt('kit:qr',message(id));
