const crops=['Cucumber','Tomato','Snap bean','Sweet corn','Summer squash','Lettuce','Carrot','Spinach','Radish','Peas','Kale','Pepper','Potato','Other'];
const harvest=b=>plus(b.planted,b.days),live=b=>b.cells.filter(c=>c===0).length;
function plant(name,stage,status){
 if(status===1||status===2)return '<span class="'+(status===1?'mint':'amber')+'">'+(status===1?'✓':'×')+'</span>';
 if(stage<=0)return '<svg viewBox="0 0 60 60"><ellipse fill="#c4a16e" rx="6" ry="3" cx="30" cy="30" transform="rotate(-36,30,30)"/></svg>';
 let size=Math.min(1,.26+stage*.9),leaf='',spots='',cool=/Spinach|Lettuce|Kale/.test(name);
 for(let i=0;i<(stage<.2?2:stage<.55?5:10);i++){
 let t=i*137.5,s=i<5?1:.72;
 leaf+='<g transform="rotate('+t+') scale('+s+')"><path fill="'+(i%2?(cool?'#44935a':'#509643'):(cool?'#67bd7b':'#83bc53'))+'" d="M0 0Q-16-8-3-24L0-28L5-22Q15-8 0 0"/><path fill="none" stroke="#b1db72" stroke-width="1.1" d="M0-1V-24M0-9L-5-15M0-14L4-19"/></g>';
 }
 if(stage>.68&&!cool)for(let [x,y] of [[6,-6],[-9,5],[10,10]])spots+='<ellipse rx="4" ry="'+(/Cucumber|bean/.test(name)?8:4)+'" fill="'+(/Tomato|Pepper|Radish/.test(name)?'#ed7056':/Cucumber|bean/.test(name)?'#2b753b':'#ffcd54')+'" stroke="#cddd7b" stroke-width=".7" cx="'+x+'" cy="'+y+'"/>';
 return '<svg viewBox="0 0 60 60"><g transform="translate(30,30) scale('+size+')">'+leaf+spots+'</g></svg>'
}
views.garden=()=>{
 let beds=[...state.beds].sort((a,b)=>harvest(a).localeCompare(harvest(b)));
 main.innerHTML='<div class="row between"><h1>Garden</h1>'+btn('newBed','+ Plant bed','primary')+'</div><section class="hero">'+ridges()+'<div class="upper">ACTIVE PLANTS</div><h1>'+beds.reduce((a,b)=>a+live(b),0)+' in '+beds.length+' beds</h1><p>Plan from your seed packet. Mark a plant as harvested or lost to keep the count current.</p></section><div class="grid">'+beds.map(b=>btn('gotoBed','<div class="row nowrap"><div style="width:56px">'+plant(b.crop,diff(today(),b.planted)/b.days,0)+'</div><div class="grow">'+esc(b.name)+'<small>'+live(b)+' growing • '+esc(b.crop)+'</small><small>Estimate • '+date(harvest(b))+'</small></div><span class="chev">›</span></div>','panel',b.id)).join('')+'</div><section class="panel"><h2>Planting calendar</h2><p class="small">Choose an expected harvest date and the days to maturity for your variety. Check local frost dates, soil warmth and whether the packet counts from seeding or transplant.</p><div class="two">'+field('Harvest goal','goal',plus(today(),60),'date')+field('Days to maturity','span',60,'number')+'</div><p id="suggest" class="mint"></p>'+btn('schedule','Plan this bed')+'</section>'+btn('guide','Growing conditions • OSU Extension','','planting');
 let calc=()=>{let d=get('goal'),n=+get('span');$('#suggest').textContent=d&&n>=1&&n<=1500?'Estimated start • '+date(plus(d,-n)):''};
 $('#goal').onchange=$('#span').oninput=calc;calc();
 actions.schedule=()=>{let n=amount('span',1,1500,true);if(!get('goal'))throw Error('Select a harvest date.');editBed(null,plus(get('goal'),-n),n)}
};
actions.newBed=()=>editBed(null,today(),60);
actions.gotoBed=id=>id?go('bed',id):go('garden');
function editBed(old,when,n){
 let b=old||{crop:crops[0],planted:when,days:n,rows:4,cols:6,interval:1};
 modal(old?'Edit bed':'New planting',field('Bed name','bedName',b.name)+select('Crop','crop',crops.map(c=>[c,c]),b.crop)+
 '<div class="two">'+field('Starting date','planted',b.planted,'date')+field('Days to harvest','days',b.days,'number')+(old?'':field('Rows • 1–20','rows',b.rows,'number')+field('Plants / row • 1–10','cols',b.cols,'number'))+'</div>'+field('Check moisture every (days)','interval',b.interval,'number')+body('note',b.note,'Variety, seed source, soil and care notes')+btn('saveBed','Save planting','primary')+(old?btn('eraseBed','Delete bed','danger'):''));
 actions.saveBed=()=>{let data={name:get('bedName').slice(0,64)||get('crop')+' bed',crop:get('crop'),planted:get('planted'),days:amount('days',1,1500,true),interval:amount('interval',1,365,true),note:get('note')};
 if(!data.planted||!Number.isFinite(diff(data.planted,today())))throw Error('Choose a valid date.');
 if(old)Object.assign(old,data);else{data.id=uid();data.cols=amount('cols',1,10,true);data.rows=amount('rows',1,20,true);data.cells=Array(data.cols*data.rows).fill(0);state.beds.push(data)}
 record((old?'Edited ':'Planned ')+data.name);go('bed',old?old.id:data.id)};
 actions.eraseBed=()=>{if(confirm('Delete this bed and its plant log?')){state.beds=state.beds.filter(b=>b.id!==old.id);record('Deleted '+old.name);back();go('garden','',true)}}
}
views.bed=id=>{
 let b=state.beds.find(b=>b.id===id);if(!b){go('garden','',true);return}
 let age=diff(today(),b.planted),last=b.water||b.planted,due=plus(last,b.water?b.interval:0),chosen=new Set();
 main.innerHTML='<div class="row between"><div class="grow"><div class="upper">'+esc(b.crop)+'</div><h1>'+esc(b.name)+'</h1></div>'+btn('editBed','Edit')+'</div><section class="panel"><div class="row between"><h2>'+live(b)+' growing</h2><span class="mint">'+date(harvest(b))+' est.</span></div><small>'+b.cells.filter(x=>x===1).length+' harvested • '+b.cells.filter(x=>x===2).length+' lost • '+(age<0?'Planned '+date(b.planted):'Day '+age+' of '+b.days)+'</small><div id="bedGrid" class="bed" style="grid-template-columns:repeat('+b.cols+',minmax(0,1fr))"></div><div class="row between"><small id="preview"></small>'+btn('present','Today','tiny')+'</div><input aria-label="Growth preview" type="range" id="future" min="0" max="'+Math.max(age,b.days)+'" value="'+Math.max(0,age)+'"><small>Growth illustration from your dates. Tap plants to select. Check actual growth before harvesting.</small><div class="row">'+btn('all','All active','tiny')+btn('picked','Harvest','primary tiny')+btn('lost','Lost','tiny')+btn('undoPlant','Restore','tiny')+'</div></section><section class="panel"><h2>'+(diff(today(),due)>=0&&live(b)?'Check moisture today':'Next check • '+date(due))+'</h2><p>Last watered • '+(b.water?date(b.water):'No record')+'</p>'+btn('water','Log watering today')+'<p class="note">'+esc(b.note)+'</p></section>'+link('garden','All beds');
 function paint(){let d=+get('future');$('#preview').textContent='Preview • '+date(plus(b.planted,d))+' / '+chosen.size+' selected';$('#bedGrid').innerHTML=b.cells.map((c,j)=>'<button aria-label="Plant '+(j+1)+', '+['active','harvested','lost'][c]+'" aria-pressed="'+chosen.has(j)+'" data-act="plant" data-val="'+j+'" class="'+(chosen.has(j)?'selected':'')+'">'+plant(b.crop,d/b.days,c)+'</button>').join('')}
 $('#future').oninput=paint;paint();actions.present=()=>{$('#future').value=Math.max(0,age);paint()};actions.plant=j=>{if(chosen.has(+j))chosen.delete(+j);else chosen.add(+j);paint()};
 actions.all=()=>{chosen.clear();b.cells.forEach((c,j)=>{if(!c)chosen.add(j)});paint()};
 function change(c){if(!chosen.size)throw Error('Select plants first.');for(let j of chosen)b.cells[j]=c;record(b.name+' • '+chosen.size+' '+['restored','harvested','lost'][c]);draw()}
 actions.picked=()=>change(1);actions.lost=()=>change(2);actions.undoPlant=()=>change(0);actions.water=()=>{b.water=today();record('Watered '+b.name);draw()};actions.editBed=()=>editBed(b)
};

