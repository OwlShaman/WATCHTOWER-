// Exact rational arithmetic from decimal strings. Upper bounds for needs, lower bounds for capacity.
const metrics={
 water:['Water and sanitation',['People • all ages','Days','Storage gal/person/day','Extra sanitation gal/day','Other extra gal/day','Safe US gal on hand'],'Storage × people plus extra uses, multiplied by days. Count only additional sanitation beyond the baseline. Never a drinking dose.'],
 food:['Food and individual energy',['People in group','Days','kcal/person/day','Accessible kcal'],'Use a label or a personally appropriate energy target. For separate age groups use Supplies.'],
 treatment:['Treatment throughput',['Rated liters/hour','Hours available/day','Remaining rated liters','Source liters/day','Days'],'Limited by source volume, flow and remaining capacity. Does not establish potability or suitability for a contaminant.'],
 fuel:['Fuel and runtime',['Fuel liters','Protected reserve liters','Liters/hour','Hours/day'],'Use measured consumption at the intended load. Keep generators outside.'],
 battery:['Battery and loads',['Rated Wh','Usable charge %','System efficiency %','Constant load W','Other load W','Other load h/day'],'Daily demand includes 24 hours of constant load. Check start-up surge, cutoff and actual battery health.'],
 solar:['Solar generation',['Panel W','Peak sun hours/day','System yield %','Load Wh/day'],'Peak sun hours reflect irradiance, not daylight duration. Actual output depends on weather and shading.'],
 medical:['Medical inventory',['Usable units','Reserve units','Recorded units/day','Days'],'Counts stock only. Use the care plan from a professional. Never change treatment to fit stock.'],
 transport:['Travel range',['Fuel liters','Reserve liters','Liters per 100 km','Route km'],'Assumes measured economy. Detours, idling and road conditions can reduce range. Verify the route separately.'],
 carry:['Carrying capacity',['Pack kg','Item kg each','Number of items','Personal limit kg'],'Use a limit established for your condition. Recheck balance, terrain and ability to walk.'],
 storage:['Container space',['Amount to store L','Usable L/container','External L/container','Space available L'],'Volume alone cannot verify fit, stack limits or allowable floor load.'],
 stock:['Depletion and resupply',['Usable units','Protected reserve','Units used/day','Confirmed units in/day','Days'],'Continuous rates are assumed. A delayed delivery may cause a shortage earlier. Do not count unconfirmed deliveries.'],
 reserve:['Emergency reserve',['Daily use','Days','Reserve %','Usable stock'],'Adds the percentage to the full period, then subtracts usable inventory.'],
 cooking:['Cooking water and fuel',['Meals/day','Days','Safe L/meal','Fuel L/meal','Available safe L','Available fuel L'],'Use measured cooking needs. Add water here only if not counted elsewhere. Never burn fuel in a closed space.']
};
function ratio(n,d=1n){
 if(d<=0n)throw Error('Positive denominator required.');
 return {n,d,plus(b){return ratio(n*b.d+b.n*d,d*b.d)},times(b){return ratio(n*b.n,d*b.d)},over(b){return ratio(n*b.d,d*b.n)},less(b){return ratio(n*b.d-b.n*d,d*b.d)},number(){return Number(n)/Number(d)},floor(){return n/d},ceil(){return (n+d-1n)/d}}
}
function decimal(s){
 if(!/^(?:0|[1-9]\d{0,6})(?:\.\d{1,6})?$/.test(String(s)))throw Error('Enter each value from 0 to 9,999,999 with up to six decimal places.');
 const [a,b='']=String(s).split('.');return ratio(BigInt(a+b),10n**BigInt(b.length))
}
function calculate(k,values){
 if(!Object.hasOwn(metrics,k)||values.length!==metrics[k][1].length)throw Error('Missing inputs.');
 let [a,b,c,d,e,f]=values.map(decimal),[A,B,C,D,E,F]=values.map(Number);
 const out=[],one=ratio(1n),hundred=ratio(100n),day=ratio(24n),zero=ratio(0n);
 const check=(test)=>{if(!test)throw Error('Check rates, counts, limits, hours and reserves.')};
 const whole=n=>Number.isInteger(n)&&n>0;
 const diff=(x,y)=>x.less(y).n<0n?zero:x.less(y);
 const min=(x,y)=>x.less(y).n<=0n?x:y;
 function row(label,r,reference,direction='up'){
   if(!Number.isFinite(reference)||r.n<0n||Math.abs(r.number()-reference)>1e-7+Math.abs(reference)*1e-12)throw Error('Cross-check failed. Recheck inputs.');
   const q=direction==='whole'?r.floor():direction==='containers'?r.ceil():null;
   let s;
   if(q!==null)s=q.toString();
   else {const scaled=r.times(ratio(1000n)),m=direction==='up'?scaled.ceil():scaled.floor();s=(m/1000n).toString()+'.'+(m%1000n).toString().padStart(3,'0');s=s.replace(/\.?0+$/,'')}
   out.push([label,s,r.number()])
 }
 switch(k){
 case 'water':{
   check(whole(A)&&whole(B)&&C>=1);
   const total=a.times(c).plus(d).plus(e).times(b),ref=A*B*C+B*D+B*E;
   row('US gal required',total,ref);row('US gal short',diff(total,f),Math.max(0,ref-F));row('Complete days',f.times(b).over(total),F/(A*C+D+E),'whole');break}
 case 'food':{
   check(whole(A)&&whole(B)&&C>0);let total=a.times(b).times(c);
   row('kcal required',total,A*B*C);row('kcal short',diff(total,d),Math.max(0,C*B*A-D));row('Complete days',d.over(c).over(a),D/(C*A),'whole');break}
 case 'treatment':check(whole(E)&&B<=24);row('Maximum processed L',min(min(a.times(b),d).times(e),c),Math.min(A*B*E,C,D*E),'down');break;
 case 'fuel':case 'transport':case 'medical':{
   check(B<=A&&C>0);const usable=a.less(b);
   if(k==='fuel'){check(D>0&&D<=24);row('Runtime h',usable.over(c),(A-B)/C,'down');row('Complete days',usable.over(c.times(d)),(A-B)/(C*D),'whole')}
   if(k==='transport'){row('Range km',usable.times(hundred).over(c),(A-B)/(C/100),'down');row('Fuel short L',diff(c.times(d).over(hundred),usable),Math.max(0,C*D/100-(A-B)))}
   if(k==='medical'){check(whole(D)&&Number.isInteger(A)&&Number.isInteger(B));row('Complete days',usable.over(c),(A-B)/C,'whole');row('Additional units',diff(c.times(d),usable),Math.max(0,C*D-(A-B)),'containers')}
   break}
 case 'battery':{
   check(B<=100&&C<=100&&F<=24&&D+E*F>0);let usable=a.times(b).times(c).over(hundred).over(hundred),load=d.times(day).plus(e.times(f));
   row('Usable Wh',usable,A*(B/100)*(C/100),'down');row('Daily Wh',load,24*D+E*F);row('Complete days',usable.over(load),A*B*C/10000/(D*24+E*F),'whole');break}
 case 'solar':{
   check(B<=24&&C<=100);let wh=a.times(b).times(c).over(hundred);
   row('Estimated Wh/day',wh,A*B*(C/100),'down');row('Daily deficit Wh',diff(d,wh),Math.max(0,D-A*B*C/100));break}
 case 'carry':{
   check(whole(C)&&D>0);let mass=a.plus(b.times(c));row('Loaded kg',mass,B*C+A);row('Over limit kg',diff(mass,d),Math.max(0,A+B*C-D));break}
 case 'storage':{
   check(B>0&&C>=B);let count=ratio(a.over(b).ceil()),volume=count.times(c);
   let n=Math.ceil(A/B);if(Math.abs(A/B-Math.round(A/B))<1e-9)n=Number(count.n);
   row('Containers',count,n,'containers');row('External volume L',volume,n*C);row('Extra space L',diff(volume,d),Math.max(0,C*n-D));break}
 case 'stock':{
   check(B<=A&&whole(E));let net=diff(c,d);if(net.n)row('Full days before reserve',a.less(b).over(net),(A-B)/(C-D),'whole');
   row('Extra units needed',diff(c.times(e).plus(b),a.plus(d.times(e))),Math.max(0,(C-D)*E+B-A));break}
 case 'reserve':{
   check(whole(B));const goal=a.times(b).times(c.plus(hundred)).over(hundred);
   row('Target units',goal,A*B*(1+C/100));row('Additional units',diff(goal,d),Math.max(0,A*B*(1+C/100)-D));break}
 case 'cooking':{
   check(whole(A)&&whole(B));row('Water short L',diff(a.times(b).times(c),e),Math.max(0,A*B*C-E));row('Fuel short L',diff(a.times(b).times(d),f),Math.max(0,A*B*D-F));break}
 }
 return out
}
views.resources=()=>{
 main.innerHTML=title('Resource planner','Exact decimal inputs · Enter measured rates or documented estimates.')+select('Calculate','metric',Object.entries(metrics).map(([k,c])=>[k,c[0]]),'water')+'<div id="capacity"></div>'+link('stores','Household and shelf');
 $('#metric').onchange=actions.metric;actions.metric()
};
actions.metric=()=>{
 const k=get('metric'),[,labels,why]=metrics[k],values=k==='water'&&state.confirmed?[totals().heads,state.days,1,state.extra,'','']:[];
 $('#capacity').innerHTML='<section class="panel"><div class="two">'+labels.map((l,i)=>field(l,'m'+i,values[i]??'','number','step="any" min="0"')).join('')+'</div><p>'+why+'</p>'+btn('compute','Calculate','primary')+'<div id="result" class="stack" role="status"></div><small>Needs round up and capacity rounds down to 0.001. Days count whole days. No changes to inventory.</small></section>'+(k==='water'?citations(['water','fema','oregon']):'');
 $('#capacity').oninput=()=>$('#result').innerHTML=''
};
actions.compute=()=>{
 let k=get('metric');try{const rows=calculate(k,metrics[k][1].map((_,i)=>get('m'+i)));
 $('#result').innerHTML=rows.map(([label,value])=>'<div class="rule"><small>'+label+'</small><h2>'+esc(value)+'</h2></div>').join('')}
 catch(e){$('#result').innerHTML='<div class="callout">'+esc(e.message)+'</div>'}
};
