// [display, one unit, example calories, planning weight, US gallons per unit]
const goods={
 gallon:['Water','gal',0,0,1],bottle:['Bottled water','16.9 fl oz bottle',0,0,16.9/128],case40:['Water • 40-pack','40 × 16.9 fl oz',0,0,40*16.9/128],liter:['Water','liter',0,0,1/3.785411784],
 rice:['Rice','lb dry',1650,22],oats:['Rolled oats','lb dry',1700,12],pasta:['Short pasta','lb dry',1650,10],couscous:['Couscous','lb dry',1700,7],corn:['Cornmeal','lb dry',1650,7],potato:['Instant potatoes','lb flakes',1600,4],
 beans:['Cooked beans','15 oz can',350,9],lentils:['Cooked lentils','15 oz can',330,6],peas:['Chickpeas','15 oz can',350,6],tomato:['Tomatoes','14 oz can',90,2],veg:['Mixed vegetables','15 oz can',160,3],sweet:['Sweet corn','15 oz can',240,2],
 peanut:['Peanut butter','16 oz jar',2650,5],fruit:['Fruit in juice','15 oz can',210,2],raisin:['Raisins','lb',1350,2],oil:['Cooking oil','16 fl oz bottle',3800,1],
 flour:['Flour','lb',1650,0],dry:['Dry beans','lb',1500,0],fish:['Ready-to-eat tuna','5 oz can',150,0],chicken:['Cooked chicken','10 oz can',300,0],other:['Other food','package',0,0],gear:['Other supplies','item',0,0]};
const active=i=>!i.review||i.review>=today(),foodKeys=Object.keys(goods).filter(k=>goods[k][2]>0);
function totals(){
 let heads=0,need=0,energy=0,gal=0,qty=0,have={},units={};
 for(let p of state.people){heads+=p.count;need+=p.kcal*p.count}
 for(let i of state.stock){
   if(!active(i)||i.k==='gear')continue;
   qty+=i.q;energy+=i.q*i.kcal;gal+=i.q*(goods[i.k][4]||0);have[i.k]=(have[i.k]||0)+i.q*i.kcal;units[i.k]=(units[i.k]||0)+i.q;
 }
 return {heads,need,energy,gal,qty,have,units,food:energy/need,water:gal/(heads+state.extra),waterGap:Math.max(0,(heads+state.extra)*state.days-gal),gap:Math.max(0,need*state.days-energy)}
}
function weight(k){return state.mix[k]??goods[k][3]}
function shopping(s){
 let misses=foodKeys.map(k=>[k,weight(k)]).filter(x=>x[1]>0),sum=misses.reduce((a,b)=>a+b[1],0);
 if(!sum)return [];
 let deficits=misses.map(([k,w])=>[k,Math.max(0,s.need*state.days*w/sum-(s.have[k]||0))]),total=deficits.reduce((n,r)=>n+r[1],0);
 return total?deficits.map(([k,v])=>[k,Math.ceil(v*s.gap/total/goods[k][2]-1e-10)]).filter(r=>r[1]>0):[];
}
views.stores=()=>{
 let s=totals(),buy=shopping(s),excluded=state.stock.filter(i=>!active(i)).length;
 main.innerHTML='<div class="row between"><h1>Supplies</h1>'+btn('newItem','+ Add stock','primary')+'</div><section class="panel"><div class="row between"><h2>'+s.heads+' '+(s.heads===1?'person':'people')+' • '+state.days+' days</h2>'+btn('people','Edit plan','tiny')+'</div><div class="two"><div class="stack compact"><div class="num mint">'+num(s.food)+' d</div><small>'+num(s.energy,0)+' / '+num(s.need*state.days)+' kcal</small></div><div class="stack compact"><div class="num blue">'+num(s.water)+' d</div><small>'+num(s.gal,2)+' / '+num((s.heads+state.extra)*state.days,2)+' US gal</small></div></div><small>Daily plan • '+num(s.need)+' kcal and '+num(s.heads+state.extra,2)+' US gal. Assumes usable stock. Check nutrition, special diets, fuel and safe storage.</small></section>'+
 (excluded?'<div class="callout">'+excluded+' past the review date. Excluded until you inspect and update the entries.</div>':'')+
 '<div class="split"><section class="panel"><div class="row between"><h2>On the shelf</h2>'+link('meals','Cook with this','tiny')+'</div><div class="list">'+[...state.stock].sort((a,b)=>(a.review||'9999').localeCompare(b.review||'9999')).map(i=>row(goods[i.k][4]?'water':'stores',i.name+' × '+num(i.q,3),goods[i.k][1]+(i.kcal?' • '+num(i.kcal*i.q,0)+' kcal':'')+(i.review?' • '+(active(i)?'Review ':'Check now ')+date(i.review):'')+(i.where?' • '+i.where:''),'newItem',i.id)).join('')+(state.stock.length?'':'<p>Add quantities by bottle, case, can, weight or package.</p>')+'</div></section><section class="panel"><div class="row between"><h2>Shopping list</h2>'+btn('mix','Food mix','tiny')+'</div><p class="small">Remaining • '+num(s.gap,0)+' kcal & '+num(s.waterGap,2)+' gal</p>'+(s.waterGap?'<div class="rule blue">Water • '+Math.ceil(s.waterGap)+' × 1 gal</div>':'')+buy.map(([k,n])=>'<div class="rule row between"><strong>'+goods[k][0]+'</strong><span>'+num(n)+' × '+goods[k][1]+'</span></div>').join('')+(s.gap&&buy.length===0?'<p>Set at least one food weight.</p>':'')+(!s.gap&&!s.waterGap?'<p>Both planning targets reached.</p>':'')+'<small>Illustrative mix by energy. Credited stock reduces gaps first. Quantities round up to whole units. Verify package labels, allergens and diet. This does not establish nutritional adequacy.</small>'+btn('shopCopy','Copy list')+'</section></div><small>CDC water planning minimum • 1 US gal per person daily. Allow more for heat, pets, illness and other needs. The 2,000 kcal starter value is an editable label reference. Enter individual needs, especially for children. Plan infant feeding separately.</small>'+btn('guide','Water storage guide','tiny','waterstore')
}
actions.people=()=>{
 let groups=state.people.map(p=>({...p}));
 function form(){modal('Household plan','<div class="two">'+field('Days','nd',state.days,'number')+field('Extra gal / day','extra',state.extra,'number')+'</div><p class="small">Use separate rows for different needs. Enter kcal per person per day. Include all people in the water count.</p><div id="groups" class="stack">'+groups.map(person).join('')+'</div>'+btn('addGroup','+ Group or person')+btn('savePlan','Save plan','primary'))}
 function person(p){return '<div class="house panel compact">'+field('Name or group','name',p.name)+'<div class="two">'+field('People','count',p.count,'number')+field('kcal each / day','kcal',p.kcal,'number')+'</div>'+btn('removeGroup','Remove','ghost')+'</div>'.trim()}
 actions.addGroup=()=>$('#groups').insertAdjacentHTML('beforeend',person({name:'',count:1,kcal:2000}));
 actions.removeGroup=(_,b)=>{if(document.querySelectorAll('.house').length>1)b.closest('.house').remove()};
 actions.savePlan=()=>{
  const days=amount('nd',1,3650,true),extra=amount('extra',0,10000),people=[...document.querySelectorAll('.house')].map(g=>{let [name,c,k]=g.querySelectorAll('input');if(!Number.isInteger(+c.value)||+c.value<1||+c.value>10000||!Number.isInteger(+k.value)||+k.value<=0||+k.value>20000)throw Error('Check the number of people and calories.');return {name:name.value.slice(0,60),count:+c.value,kcal:+k.value}});
  Object.assign(state,{days,extra,people,confirmed:true});record('Household goal • '+days+' days');closeBox();draw()
 };form()
};
actions.mix=()=>{
 modal('Shopping weights','<p class="small">Larger weights allocate more calories. Set a food to zero to leave it off the list. Stored foods still count.</p><div class="two">'+foodKeys.map(k=>field(goods[k][0]+' • '+goods[k][2]+' kcal / '+goods[k][1],'w'+k,weight(k),'number')).join('')+'</div>'+btn('saveMix','Apply mix','primary')+btn('resetMix','Reset weights'));
 actions.saveMix=()=>{let m={};for(let k of foodKeys)m[k]=amount('w'+k,0,1000);if(!Object.values(m).some(Boolean))throw Error('Choose at least one food.');state.mix=m;save();closeBox();draw()};
 actions.resetMix=()=>{state.mix={};save();closeBox();draw()}
};
actions.newItem=id=>{
 let old=state.stock.find(r=>r.id===id),i=old||{k:'rice',q:1,kcal:goods.rice[2],name:'Rice'};
 modal(old?'Update stock':'Add to shelf',select('Food, water or equipment','kind',Object.entries(goods).map(([k,g])=>[k,g[0]+' • '+g[1]]),i.k)+field('Label','label',i.name)+
 '<div class="two">'+field('Quantity','qty',i.q,'number','step="any"')+field('kcal per unit','cal',i.kcal,'number')+'</div><small id="unit"></small><div class="two">'+field('Review by','review',i.review,'date')+field('Stored in','where',i.where)+'</div>'+btn('storeItem','Save stock','primary')+(old?btn('eraseItem','Delete entry','danger'):''));
 function unit(change){let g=goods[get('kind')];if(change){$('#cal').value=g[2];$('#label').value=g[0]}$('#cal').disabled=!!g[4]||get('kind')==='gear';$('#unit').textContent='Unit • '+g[1]+(g[4]?' = '+num(g[4],3)+' gal':get('kind')==='gear'?' • excluded from food totals':' • Example energy only. Check the label, including servings per package.')}
 unit(false);$('#kind').onchange=()=>unit(true);
 actions.storeItem=()=>{let k=get('kind'),item={id:old?.id||uid(),name:get('label').slice(0,90)||goods[k][0],k,q:amount('qty',.001,1e6),kcal:$('#cal').disabled?0:amount('cal',1,1e6),review:get('review'),where:get('where').slice(0,80)};
 if(old)Object.assign(old,item);else state.stock.push(item);record(item.name+' • '+num(item.q,3)+' × '+goods[k][1]);closeBox();draw()};
 actions.eraseItem=()=>{if(confirm('Delete this entry?')){state.stock=state.stock.filter(r=>r.id!==id);record('Removed '+old.name);closeBox();draw()}}
};
actions.shopCopy=()=>{let s=totals();copyText(['Supplies • '+state.days+' days','Water • '+Math.ceil(s.waterGap)+' US gal',...shopping(s).map(([k,n])=>goods[k][0]+' • '+n+' × '+goods[k][1])].join('\n'))};
const bases=[
 ['rice','rice bowl','½ cup dry rice','Cook in safe water according to the rice package. Fluff with a fork.'],
 ['pasta','pasta','4 oz short pasta','Boil in safe water as directed on the packet. Drain, saving a splash of the cooking water.'],
 ['potato','potato mash','1 cup instant potato flakes','Prepare the flakes with hot safe water per the label. Fork into a soft mash.'],
 ['couscous','couscous','½ cup quick couscous','Hydrate in boiling safe water following package directions. Cover, then fluff.'],
 ['corn','polenta','½ cup cornmeal','Whisk into 2 cups of simmering safe water. Stir often until fully cooked per package. Add water if needed.'],
 ['oats','savory oats','1 cup rolled oats','Cook with safe water per package, stirring until creamy.'],
 ['lentils','lentil stew','1 can cooked lentils','Drain and add ½ cup safe water. Simmer until piping hot and mash a spoonful to thicken.'],
 ['beans','bean skillet','1 can cooked beans','Drain and rinse. Heat with a splash of safe water. Crush a few against the pan.'],
 ['peas','chickpea spread','1 can cooked chickpeas','Drain and mash with 2 tbsp safe water, adding a little more until spreadable.'],
 ['veg','vegetable soup','1 can mixed vegetables','Drain and add 1 cup safe water. Bring to a boil and simmer until very hot.']
];
const flavors=[
 ['tomato','Tomato & basil','½ can tomatoes + ½ tsp dried basil','Simmer until the tomato juices thicken.'],
 ['sweet','Smoky corn','½ can drained corn + ¼ tsp smoked paprika','Warm with a spoon of water and the paprika.'],
 ['peanut','Ginger peanut','2 tbsp peanut butter + ¼ tsp ground ginger','Whisk with 3 tbsp hot water until smooth.'],
 ['beans','Cumin bean','½ can cooked beans + ½ tsp cumin','Drain, crush half the beans and heat with a splash of water.'],
 ['peas','Lemon chickpea','½ can chickpeas + 1 tbsp bottled lemon juice','Rinse, warm, and toss with the lemon juice.'],
 ['lentils','Curried lentil','½ can cooked lentils + ½ tsp curry powder','Simmer with ¼ cup water until thick.'],
 ['veg','Garden herb','½ can mixed vegetables + ½ tsp Italian herbs','Drain and warm with the herbs and a splash of water.'],
 ['fish','Dill tuna','1 can ready-to-eat tuna + ¼ tsp dried dill','Drain, flake with a fork and add dill just before serving.'],
 ['chicken','Garlic chicken','½ can cooked chicken + ¼ tsp garlic powder','Drain and break into small pieces. Heat through with garlic and 2 tbsp water.'],
 ['oil','Rosemary oil','1 tbsp oil + ¼ tsp rosemary','Crush the dried rosemary fine and stir into the oil.'],
 ['tomato sweet','Salsa corn','½ can tomatoes + ½ can corn + ¼ tsp chili powder','Simmer the tomatoes and chili until thick. Fold in drained corn.'],
 ['tomato beans','Red bean chili','½ can tomatoes + ½ can cooked beans + ¼ tsp cumin','Add the rinsed beans to simmering tomatoes. Mash to thicken.'],
 ['sweet peas','Golden chickpea','½ can corn + ½ can chickpeas + ¼ tsp turmeric','Warm the drained ingredients with turmeric and 2 tbsp water.'],
 ['peanut tomato','Groundnut sauce','2 tbsp peanut butter + ½ can tomatoes','Warm the tomatoes, then whisk in the peanut butter off heat.'],
 ['veg lentils','Thyme & lentil','½ can vegetables + ½ can cooked lentils + ¼ tsp thyme','Rinse and heat both with thyme in ¼ cup water.'],
 ['fish tomato','Coastal tomato','1 can ready-to-eat tuna + ½ can tomatoes + dried oregano','Simmer tomatoes with oregano. Fold in drained tuna.'],
 ['chicken sweet','Chicken & corn','½ can cooked chicken + ½ can corn + ¼ tsp sage','Drain both and simmer with sage in ¼ cup water.'],
 ['peas tomato','Spiced chickpea','½ can chickpeas + ½ can tomatoes + ¼ tsp coriander','Simmer drained chickpeas with coriander and tomatoes.'],
 ['veg oil','Garlic greens','½ can vegetables + 1 tbsp oil + garlic powder','Drain well. Sauté with the oil and a pinch of garlic powder.'],
 ['beans sweet','Southwest','½ can cooked beans + ½ can corn + dried chiles','Rinse and simmer in a little water. Season with a pinch of chile.'],
 ['peanut raisin','Peanut raisin','2 tbsp peanut butter + 2 tbsp raisins','Soften the raisins in hot water and mix with the peanut butter.'],
 ['fruit','Cinnamon fruit','½ can fruit in juice + ¼ tsp cinnamon','Dice fruit and simmer with a little juice and cinnamon.']
];
let recipes=[];
for(let b of bases)for(let f of flavors){
 let keys=f[0].split(' ');if(keys.includes(b[0])||(keys.includes('fruit')||keys.includes('raisin'))&&!['oats','couscous','rice','corn'].includes(b[0]))continue;
 recipes.push({name:f[1]+' '+(b[0]==='oats'&&/fruit|raisin/.test(f[0])?'oats':b[1]),keys:[b[0],...keys],ingredients:[b[2],f[2]],steps:[b[3],f[3],b[0]==='peas'?'Spoon over the spread. Serve with crackers if available.':b[0]==='veg'||b[0]==='lentils'?'Stir into the pot. Heat through, then serve.':'Divide the base between two bowls. Spoon the topping over each.']})
}
views.meals=()=>{
 main.innerHTML=title('Pantry kitchen',recipes.length+' combinations for two • measured ingredients and directions.')+'<section class="panel">'+field('Search meals or ingredients','mealQ')+'<div class="two">'+select('Show','mealMode',[['all','All dishes'],['have','On my shelf'],['fav','Saved']],'all')+select('Diet','diet',[['all','Any'],['veg','Plant based'],['nut','No peanut ingredient']],'all')+'</div><small>Shelf matching checks ingredients, not amounts, spices or allergens. Verify labels. Use safe water and ready-to-eat canned goods. Follow package directions and refrigerate leftovers promptly.</small></section><div id="results" class="grid"></div>';
 function filter(){let s=totals(),list=recipes.map((r,i)=>({...r,i,missing:r.keys.filter(k=>!s.units[k])})).filter(r=>(r.name+' '+r.ingredients.join(' ')).toLowerCase().includes(get('mealQ').toLowerCase())&&(get('mealMode')==='all'||(get('mealMode')==='fav'?state.favorites.includes(r.i):!r.missing.length))&&(get('diet')==='all'||(get('diet')==='veg'?!r.keys.some(k=>['fish','chicken'].includes(k)):!r.keys.includes('peanut')))).sort((a,b)=>a.missing.length-b.missing.length);$('#results').innerHTML=list.map(r=>row('meals',r.name,r.missing.length?'Need • '+r.missing.map(k=>goods[k][0]).join(', '):'Main ingredients on hand','recipe',r.i)).join('')||'<p>No matches. Change filters or update your shelf.</p>'}
 for(let id of ['mealQ','diet','mealMode'])$('#'+id).oninput=filter;filter()
};
actions.recipe=i=>{let r=recipes[i],fav=state.favorites.includes(+i);modal(r.name,'<div class="upper">2 servings • pantry recipe</div><p>'+esc(r.ingredients.join(' + '))+'</p><ol>'+r.steps.map(s=>'<li>'+esc(s)+'</li>').join('')+'</ol><small>Scale the batch by repeating these quantities for each pair of servings. Use only ready-to-eat canned ingredients as specified. Check for allergens.</small>'+btn('fav',fav?'Remove from saved':'Save recipe','primary'));actions.fav=()=>{if(fav)state.favorites=state.favorites.filter(k=>k!==+i);else state.favorites.push(+i);save();closeBox();draw()}};

