"use strict";
const $=s=>document.querySelector(s), main=$('#main'), esc=s=>String(s??'').replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c])),
num=(n,d=1)=>Number(n).toLocaleString('en-US',{maximumFractionDigits:d}), iso=d=>new Date(+d-d.getTimezoneOffset()*60000).toISOString().slice(0,10), today=()=>iso(new Date()),plus=(s,n)=>{let d=new Date(s+'T12:00:00');d.setDate(d.getDate()+n);return iso(d)},diff=(a,b)=>Math.round((Date.parse(a)-Date.parse(b))/86400000),date=s=>new Date(s+'T12:00:00').toLocaleDateString('en-US',{month:'short',day:'numeric',year:'numeric'}),uid=()=>Date.now().toString(36)+Math.random().toString(36).slice(2,8), native=location.hostname==='kit.watchtower.invalid',
sites=window.REGION||{counties:[],forests:[],services:[],roads:''},key='watchtower.reserves.v1';
const icons={
home:'M3 4h7v7H3zM14 4h7v5h-7zM3 15h7v6H3zM14 13h7v8h-7z',
routes:'M2 6l7-3 6 3 7-3v15l-7 3-6-3-7 3zM9 3v15m6-12v15',
stores:'M3 8l9-5 9 5v10l-9 4-9-4zM3 8l9 5 9-5M12 13v9M8 5l9 5',
garden:'M12 22V12M12 15Q2 16 2 6Q12 6 12 15M12 11Q12 2 22 2Q22 11 12 11M5 22h14',
ask:'M12 21Q9 17 2 19V4Q9 2 12 6Q15 2 22 4V19Q15 17 12 21V6',
more:'M4 6h16M4 12h16M4 18h16',
meals:'M3 12h18q-1 9-9 9t-9-9M7 9q-2-3 1-5M12 9q-2-3 1-6M17 9q-2-3 1-5',
log:'M5 3h14v18H5zM9 8h6M9 12h6M9 16h3M3 7h3M3 12h3M3 17h3',
comms:'M2 19v-13l8 3 12-5v15l-12-4zM10 9v6',
backup:'M3 3h15l3 3v15H3zM7 3v6h9V3M7 21v-8h10v8',
aid:'M9 3h6v6h6v6h-6v6H9v-6H3V9h6z',
break:'M3 5h8v8H3zM15 4h6v6h-6zM15 14h6v6h-6zM3 16h8v5H3z',
water:'M12 2C8 8 5 11 5 15a7 7 0 0 0 14 0C19 11 16 8 12 2M8 15q0 3 4 3',
power:'M14 2L4 14h7l-1 8 10-13h-7z'};
function icon(k,n=22){return '<svg width="'+n+'" height="'+n+'" viewBox="0 0 24 24" stroke="currentColor" stroke-width="1.65" stroke-linejoin="round" stroke-linecap="round" fill="none" aria-hidden="true"><path d="'+icons[k]+'"/></svg>'}
const pages={home:'Overview',routes:'Maps',stores:'Supplies',garden:'Garden',ask:'STRIX',more:'More',meals:'Pantry kitchen',log:'Journal',comms:'Check-ins',break:'Downtime',backup:'Backup',read:'Field guide',bed:'Garden bed',survey:'Site survey',resources:'Resources'};
const actions={},views={},trail=[];let page='home',arg='',timer,failed=false,closedialog=null;
let state={people:[{name:'Household',count:1,kcal:2000}],days:14,extra:0,stock:[],mix:{},beds:[],notes:[],tasks:[],spots:[],trips:[],history:[],messages:[],favorites:[],county:'41039'};
try{Object.assign(state,JSON.parse(localStorage.getItem(key)||'{}'))}catch(e){failed=true}
function save(){try{localStorage.setItem(key,JSON.stringify(state));failed=false}catch(e){failed=true;toast('Storage unavailable. Export a backup before closing.')}}
function record(s){state.history.unshift([Date.now(),s]);state.history=state.history.slice(0,100);save()}
function toast(s){$('#toast').textContent=s;clearTimeout(timer);timer=setTimeout(()=>$('#toast').textContent='',4000)}
function btn(k,text,cls='',v=''){return '<button type="button" class="'+cls+'" data-act="'+k+'" data-val="'+esc(v)+'">'+text+'</button>'}
function link(k,text,cls=''){return '<button class="'+cls+'" data-page="'+k+'">'+text+'</button>'}
function tile(k,detail){return link(k,icon(k,25)+'<span>'+pages[k]+'<small>'+esc(detail)+'</small></span>','tile')}
function row(k,label,sub,action,val=''){return btn(action,icon(k)+'<span class="grow">'+esc(label)+'<small>'+esc(sub)+'</small></span><span class="chev">›</span>','item',val)}
function stats(k,value,sub,pct,color='mint'){return '<section class="panel"><span class="row '+color+'">'+icon(k,18)+esc(sub)+'</span><div class="num">'+value+'</div><div class="bar"><i style="background:var(--'+color+');width:'+Math.min(100,Math.max(0,pct))+'%"></i></div></section>'}
function field(title,id,v='',type='text',extras=''){return '<label>'+esc(title)+'<input id="'+id+'" type="'+type+'" value="'+esc(v)+'" '+extras+'></label>'}
function select(title,id,opts,v){return '<label>'+title+'<select id="'+id+'">'+opts.map(([x,n])=>'<option value="'+esc(x)+'" '+(x==v?'selected':'')+'>'+esc(n)+'</option>').join('')+'</select></label>'}
function body(id,v='',hint='Notes'){return '<textarea id="'+id+'" aria-label="'+esc(hint)+'" placeholder="'+esc(hint)+'" maxlength="3500">'+esc(v)+'</textarea>'}
function get(id){return $('#'+id).value.trim()}
function amount(id,min=0,max=1e7,whole=false){let n=+get(id);if(!get(id)||!Number.isFinite(n)||n<min||n>max||(whole&&!Number.isInteger(n))){$('#'+id).focus();throw Error('Enter '+(whole?'a whole number ':'a value ')+min+' to '+max)}return n}
function title(h,sub=''){return '<div class="stack compact"><h1>'+esc(h)+'</h1>'+(sub?'<p>'+esc(sub)+'</p>':'')+'</div>'}
function modal(h,html){$('#dialog').innerHTML='<section class="panel" role="dialog" aria-modal="true" aria-label="'+esc(h)+'"><div class="row between"><h2>'+esc(h)+'</h2>'+btn('close','Close','tiny')+'</div>'+html+'</section>';$('#layout').inert=true;$('#dialog section').scrollTop=0}
function closeBox(){$('#dialog').innerHTML='';$('#layout').inert=false;if(closedialog){closedialog();closedialog=null}}
actions.close=closeBox;
function go(k,v='',replace=false){if(!views[k])return;closeBox();if(!replace&&page!==k){if(k==='home')trail.length=0;else trail.push([page,arg])}page=k;arg=v;draw();window.scrollTo(0,0)}
function back(){if($('#dialog').firstChild){closeBox();return true}if(trail.length){go(...trail.pop(),true);return true}if(page!=='home'){go('home');return true}return false}
function draw(){let top=window.scrollY;
 const chat=page==='ask';const restart=$('.restartChat'),ask=$('header [data-page="ask"]');
 if(restart)restart.hidden=!chat;if(ask)ask.hidden=chat;
 $('#head').textContent=page==='home'?'Field kit':pages[page];$('#back').style.display=page==='home'&&!native?'none':'';document.querySelectorAll('nav button').forEach(b=>b.classList.toggle('on',b.dataset.page===({read:'ask',bed:'garden'}[page]||page)));views[page](arg);if(failed)main.insertAdjacentHTML('afterbegin','<div class="callout">Storage unavailable. Export a backup before closing.</div>');window.scrollTo(0,top)}
function launch(k){if(native)prompt('kit:open',k)}
function startKit(){
 $('#nav').innerHTML=Object.keys(pages).slice(0,11).map((k,i)=>link(k,icon(k)+'<span>'+pages[k]+'</span>',i>5?'extra':'')).join('');
 $('#back').onclick=()=>{if(!back())launch('exit')};
 document.addEventListener('click',async e=>{let b=e.target.closest('button');if(!b)return;try{if(b.dataset.page)go(b.dataset.page);else if(b.dataset.act)await actions[b.dataset.act](b.dataset.val,b)}catch(e){toast(e.message||'Unable to finish')}});
 document.addEventListener('keydown',e=>{if(e.key==='Escape')back()});draw();
}
actions.open=launch;
function ridges(){
 let trees='',lines='';
 for(let i=0;i<65;i++){let x=i*9,h=12+(i*167%53),y=185-12*Math.cos(x/28)-x*.041;trees+='<path transform="translate('+x+' '+y+') scale('+(h/60)+')" d="M0 0V-53M-14-8L-6-22H-10L-3-36H-6L0-60 7-36H4L11-22H7L15-8Z"/>'}
 for(let j=0;j<17;j++)lines+='<path d="M0 '+(10+j*5)+'Q120 '+(90+j*3)+' 250 '+(22+j*4)+'T540 '+(19+j*7)+'"/>';
 return '<svg class="art" viewBox="0 0 540 190" preserveAspectRatio="xMidYMid slice"><defs><linearGradient y2="1" x2="0" id="sky"><stop stop-color="#102e43"/><stop offset="1" stop-color="#388c85"/></linearGradient><radialGradient id="sun"><stop stop-color="#ffdb92" stop-opacity=".55"/><stop offset="1" stop-color="#ffda93" stop-opacity="0"/></radialGradient></defs><rect fill="url(#sky)" width="540" height="190"/><g fill="none" stroke="#78d8c9" stroke-width=".7" opacity=".26">'+lines+'</g><circle cx="341" cy="80" r="92" fill="url(#sun)"/><circle cx="341" cy="80" r="31" fill="#ffe1a3"/><path d="M0 76L119 29 207 80 266 62 321 103 380 76 440 33 539 99V190H0" fill="#52888d"/><path fill="#b1d3ce" d="M380 76L440 33 506 77 466 64 449 55 454 64 430 50 426 62 417 58Z"/><path fill="#1b5560" d="M0 82L104 55 208 105 246 91 289 120 329 90 386 103 483 72 540 39V190H0"/><path fill="#113e48" d="M0 134L113 98 178 124 300 150 370 125 394 136 490 103 540 119V190H0"/><g fill="#092730" stroke="#092730" stroke-width="2">'+trees+'</g><path fill="#092730" d="M0 169Q140 189 315 165T540 152V190H0"/></svg>'
}
function shortcutGrid(){return '<div class="tiles">'+tile('ask','Water, safety & first aid')+tile('routes','Roads, notes & detours')+tile('meals','Cook from your shelves')+tile('garden','Bed & harvest tracker')+tile('log','Tasks, notes & drawings')+tile('comms','Messages & check-ins')+tile('break','Memory game')+tile('backup','Transfer data & maps')+'</div>'}
views.more=()=>main.innerHTML=title('All tools')+shortcutGrid()+nativeLinks();
function nativeLinks(){return native?'<div class="grid">'+btn('open','Wilderness maps','','field')+btn('open','Emergency radio','','radio')+btn('open','SOS & location','','sos')+btn('open','Field manual','','manual')+'</div>':''}
views.home=()=>{
 let s=totals(),next=state.beds.filter(b=>b.cells.includes(0)).sort((a,b)=>harvest(a).localeCompare(harvest(b)))[0],n=state.tasks.filter(t=>!t.done).length,short=Math.floor(Math.min(s.food,s.water));
 main.innerHTML=link('ask',icon('ask')+' Ask STRIX  ↗','item mint')+'<section class="hero">'+ridges()+'<div class="upper">'+esc(today())+'  /  LOCAL</div><h1>'+(s.qty?num(short)+' days covered':'Your field kit')+'</h1><p>'+(s.qty?'Based on the lower of food and water for your '+state.days+'-day plan.':'Set your household goal, then count what’s on hand.')+'</p><div class="row">'+link('stores',s.qty?'Review supplies':'Plan supplies','primary')+link('ask','Ask STRIX')+'</div></section><div class="two">'+stats('stores',num(s.food)+' <small>days of food</small>','Food',100*s.food/state.days)+stats('water',num(s.water)+' <small>days of water</small>','Water',100*s.water/state.days,'blue')+'</div><div class="twocol"><section class="panel"><div class="row between"><h2>Today</h2>'+link('log',n+' open tasks','tiny')+'</div>'+taskList(3)+row('garden',next?next.name:'Plan a garden bed',next?'Est. harvest '+date(harvest(next)):'Set dates and track plants','gotoBed',next?.id||'')+'</section><section class="panel"><h2>Recent activity</h2>'+historyList(3)+'</section></div><h2>Offline tools</h2>'+shortcutGrid()+nativeLinks()+'<p class="small">WATCHTOWER 0.8 • Stored locally. A coverage estimate counts energy and water only. Check diet, storage conditions, fuel and individual needs separately.</p>';
};
function historyList(n=100){return state.history.slice(0,n).map(([t,s])=>'<div class="rule">'+esc(s)+'<small>'+esc(new Date(t).toLocaleString())+'</small></div>').join('')||'<small>Saved changes will appear here.</small>'}

