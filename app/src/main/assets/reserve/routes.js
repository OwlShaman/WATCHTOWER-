// TIGER/Line county roads, WGS84-style display. This is a connectivity sketch only.
let roads=null,view={x:-123.095,y:44.052,z:58},mode='view',origin=null,finish=null,path=null,features={},openIndex=0,countyCode='',pending=0;
const homePoint=id=>{let c=sites.counties.find(x=>x[0]===id);return id==='41039'||!c?{x:-123.095,y:44.052,z:58}:{x:c[3],y:c[2],z:6}};
const factor=y=>Math.max(.05,Math.cos(y*Math.PI/180)), hypot=(x,y)=>Math.sqrt(x*x+y*y),metres=(a,b)=>111195*hypot((a[0]-b[0])*factor((a[1]+b[1])/2),a[1]-b[1]);
function countyDb(){return new Promise((yes,no)=>{let r=indexedDB.open('wt.counties',1);r.onupgradeneeded=()=>r.result.createObjectStore('zips');r.onsuccess=()=>yes(r.result);r.onerror=()=>no(Error('Map storage unavailable.'))})}
async function db(action,key,v){let base=await countyDb();try{return await new Promise((yes,no)=>{let t=base.transaction('zips',action==='get'||action==='getAllKeys'?'readonly':'readwrite'),store=t.objectStore('zips'),r=action==='put'?store.put(v,key):action==='getAllKeys'?store.getAllKeys():store[action](key);t.oncomplete=()=>yes(r.result);t.onabort=t.onerror=()=>no(Error('County could not be stored. Check free space.'))})}finally{base.close()}}
async function unzipParts(buf){
 if(!buf||buf.byteLength>45e6)throw Error('Choose a Census county ZIP up to 45 MB.');
 let v=new DataView(buf),i=v.byteLength-22,u=n=>v.getUint16(n,true),n=k=>v.getUint32(k,true),found={};
 while(i>=Math.max(0,v.byteLength-65557)&&n(i)!==0x06054b50)i--;
 if(i<0||n(i)!==0x06054b50||u(i+10)>32)throw Error('Invalid Census ZIP');
 let p=n(i+16),count=u(i+10);
 for(let j=0;j<count;j++){
   if(n(p)!==0x02014b50)throw Error('Invalid ZIP index');
   let name=new TextDecoder().decode(new Uint8Array(buf,p+46,u(p+28))),m=name.match(/^tl_2025_(\d{5})_roads\.(shp|dbf)$/i),size=n(p+20),full=n(p+24);
   if(m){
    if(found.code&&found.code!==m[1]||full>65e6)throw Error('Unsupported county size or mixed counties');
    found.code=m[1];let h=n(p+42),o=h+30+u(h+26)+u(h+28);
    let data=new Uint8Array(buf,o,size);
    if(u(p+10)===8){
      const stream=new Blob([data]).stream().pipeThrough(new DecompressionStream('deflate-raw')).getReader();
      let slices=[],total=0;
      while(true){let {done,value}=await stream.read();if(done)break;total+=value.length;if(total>full){stream.cancel();throw Error('Unexpected map size')}slices.push(value)}
      data=new Uint8Array(await new Blob(slices).arrayBuffer())
    }
    if(data.length!==full)throw Error('Could not decompress county data');
    found[m[2].toLowerCase()]=data;
   }
   p+=46+u(p+28)+u(p+30)+u(p+32);
 }
 if(!found.shp||!found.dbf)throw Error('Use a 2025 TIGER/Line ROADS county ZIP.');return found
}
function parseRoads({shp,dbf,code}){
 let sd=new DataView(shp.buffer,shp.byteOffset,shp.length),d=new DataView(dbf.buffer,dbf.byteOffset,dbf.length),u=i=>sd.getInt32(i,true),f=i=>sd.getFloat64(i,true),head=d.getUint16(8,true),step=d.getUint16(10,true),dec=new TextDecoder(),fields={},lines=[],off=1,points=0;
 if(sd.getInt32(0)!==9994||u(32)!==3||step<2||head<33)throw Error('Invalid street geometry');
 for(let t=32;t<head&&dbf[t]!==13;t+=32){let name=dec.decode(dbf.subarray(t,t+11)).split('\0')[0];fields[name]=[off,dbf[t+16]];off+=dbf[t+16]}
 function attr(j,key){let [a,l]=fields[key],k=head+j*step+a;return dec.decode(dbf.subarray(k,k+l)).trim()}
 for(let p=100,j=0;p+8<shp.length;j++){
    let a=p+8;p=a+sd.getInt32(p+4)*2;
    if(p<=a||p>shp.length)throw Error('Damaged street data');
    if(u(a)!==3)continue;
    let parts=u(a+36),n=u(a+40),base=a+44+4*parts;
    if(n<2||parts<1||parts>n||base+n*16>p||points+n>3000000)throw Error('County exceeds memory limit or has bad geometry');
    let k=attr(j,'MTFCC'),rank=k==='S1100'?3:k==='S1200'?2:k==='S1400'?1:0,name=attr(j,'FULLNAME');
    for(let t=0;t<parts;t++){
       let begin=u(a+44+t*4),end=t===parts-1?n:u(a+48+t*4);
       if(begin<0||end>n||end-begin<2)continue;
       let coords=new Float64Array((end-begin)*2);
       for(let h=begin;h<end;h++){
          let x=f(base+h*16),y=f(base+h*16+8);
          if(!(Math.abs(x)<=180&&Math.abs(y)<=90))throw Error('Invalid coordinates');
          coords[2*(h-begin)]=x;coords[2*(h-begin)+1]=y;
       }
       lines.push({coords,k,rank,name,x1:f(a+4),x2:f(a+20),y1:f(a+12),y2:f(a+28)});points+=end-begin;
    }
 }
 if(!lines.length)throw Error('No road lines in the selected file.');
 return {lines:lines.sort((a,b)=>a.rank-b.rank),code,points}
}
function blocked(a,b,avoid){
 for(let p of avoid){
    let c=factor(p.lat),u=(b[0]-a[0])*c,v=b[1]-a[1],x=(p.lon-a[0])*c,y=p.lat-a[1],s=Math.max(0,Math.min(1,(x*u+y*v)/(u*u+v*v||1)));
    if(hypot(x-s*u,y-s*v)*111195<=p.radius)return true
 }
 return false
}
function trace(lines,start,end,avoid){
 if(blocked(start,start,avoid)||blocked(end,end,avoid))throw Error('An endpoint is inside an avoid circle.');
 // Use only mapped public road classes. Split at identical source vertices. Bound graph size on mobile.
 let nodes=[],ids=new Map(),best=[Infinity,Infinity],targets=[],box=[Math.min(start[0],end[0]),Math.max(start[0],end[0]),Math.min(start[1],end[1]),Math.max(start[1],end[1])],m=Math.max(.085,Math.min(.5,metres(start,end)/180000)),w=m/factor(end[1]);
 function node(x,y){
    let key=x+','+y,prior=ids.get(key);if(prior!==undefined)return prior;
    if(nodes.length>=185000)throw Error('Route area too large. Choose closer points.');
    let index=nodes.length,pt=[x,y];ids.set(key,index);nodes.push({pt,edges:[],cost:Infinity});
    for(let i=0;i<2;i++){let target=i?end:start,dist=metres(pt,target);if(dist<best[i]&&!blocked(target,pt,avoid)){best[i]=dist;targets[i]=index}}
    return index
 }
 for(let line of lines){
   if(!(line.rank===1||line.rank===2)||line.x1>box[1]+w||line.x2<box[0]-w||line.y1>box[3]+m||line.y2<box[2]-m)continue;
   let c=line.coords,prev;
   for(let j=0;j<c.length;j+=2){
      let idx=node(c[j],c[j+1]);
      if(j&&idx!==prev&&!blocked(nodes[prev].pt,nodes[idx].pt,avoid)){
        let len=metres(nodes[prev].pt,nodes[idx].pt);
        nodes[prev].edges.push([idx,len,line.name]);nodes[idx].edges.push([prev,len,line.name])
      }prev=idx
   }
 }
 if(Math.max(...best)>450)throw Error('Choose points within 450 m of mapped local or secondary road vertices.');
 let heap=[],from=targets[0],to=targets[1];if(from===to)throw Error('Points snap to the same road vertex.');
 function push(id,cost){let p=heap.length,s=cost+metres(nodes[id].pt,nodes[to].pt);while(p>0){let parent=(p-1)>>1;if(heap[parent][0]<=s)break;heap[p]=heap[parent];p=parent}heap[p]=[s,id]}
 function pop(){let top=heap[0],last=heap.pop();if(heap.length){let i=0;while(i*2+1<heap.length){let j=2*i+1;if(j+1<heap.length&&heap[j+1][0]<heap[j][0])j++;if(last[0]<=heap[j][0])break;heap[i]=heap[j];i=j}heap[i]=last}return top[1]}
 nodes[from].cost=0;push(from,0);
 while(heap.length){
  let id=pop(),n=nodes[id];if(n.done)continue;n.done=true;if(id===to)break;
  for(let [next,dist,name] of n.edges){let r=nodes[next];if(!r.done&&n.cost+dist<r.cost){r.cost=n.cost+dist;r.prev=id;r.road=name||'Unnamed road';push(next,r.cost)}}
 }
 if(!nodes[to].done)throw Error('No connected route found in this area with these exclusions. No straight-line substitute.');
 let list=[],names=[];for(let id=to;id!==undefined;id=nodes[id].prev){let n=nodes[id];list.push(n.pt);if(n.road&&names.at(-1)!==n.road)names.push(n.road)}
 return {list:list.reverse(),names:names.reverse(),length:nodes[to].cost,snap:best}
}
const categories={medical:['Medical','#ff9c9a'],water:['Water','#70dfff'],food:['Food','#a0e79e'],fuel:['Fuel','#ffcb71'],help:['Community','#b8b2ff'],other:['Other','#ebe6cd'],avoid:['Avoid','#ff7468']};
function classify(k){return /hospital|pharmacy|clinic|doctors/.test(k)?'medical':k==='drinking_water'?'water':/supermarket|convenience/.test(k)?'food':k==='fuel'?'fuel':k==='hardware'?'other':'help'}
const listings=sites.services.map(([k,n,lat,lon,id])=>({k:classify(k),name:n||k.replaceAll('_',' '),lat,lon,id,status:'Unverified',note:k.replaceAll('_',' '),source:true}));
const avoidList=()=>state.spots.filter(s=>s.k==='avoid');
function pins(){return [...listings.filter(s=>!state.spots.some(x=>x.id===s.id)),...state.spots]}
// Cache envelopes so panning never repaints the whole country at street scale.
let outlines;
function forestBounds(){
 if(outlines)return outlines;
 outlines=sites.forests.map(([name,rings])=>{
   let x1=180,x2=-180,y1=90,y2=-90;
   for(let ring of rings)for(let [x,y] of ring){x1=Math.min(x1,x);x2=Math.max(x2,x);y1=Math.min(y1,y);y2=Math.max(y2,y)}
   return {name,rings,x1,x2,y1,y2}
 });
 return outlines;
}
function paintRoad(){
 let c=$('#road');if(!c||page!=='routes')return;
 let w=c.clientWidth,h=c.clientHeight,d=Math.min(2,devicePixelRatio||1);if(!w||!h)return;
 c.width=w*d;c.height=h*d;let ctx=c.getContext('2d',{alpha:false,willReadFrequently:true});ctx.scale(d,d);
 let m=view.z*.001,sy=m*111195,sx=sy*factor(view.y),C=x=>w/2+(x-view.x)*sx,R=y=>h/2+(view.y-y)*sy,labels=[],occupied=[];
 ctx.fillStyle='#071c28';ctx.fillRect(0,0,w,h);ctx.lineWidth=.7;ctx.strokeStyle='#12303f';
 for(let j=0;j<Math.max(w,h);j+=55){ctx.beginPath();ctx.moveTo(j,0);ctx.lineTo(j,h);ctx.moveTo(0,j);ctx.lineTo(w,j);ctx.stroke()}
 function label(str,x,y,col='#bfdae6',force=false){
   ctx.font='600 11px sans-serif';let a=ctx.measureText(str).width;
   if(!force&&(x<5||x+a>w-6||y<17||y>h-23||occupied.some(r=>x<r[1]+7&&x+a>r[0]-7&&Math.abs(r[2]-y)<20)))return;
   occupied.push([x,x+a,y]);ctx.lineWidth=3;ctx.strokeStyle='#05151f';ctx.strokeText(str,x,y);ctx.fillStyle=col;ctx.fillText(str,x,y)
 }
 if(features.forests!==false)for(let {name,rings,x1,x2,y1,y2} of forestBounds()){
    if(C(x2)<0||C(x1)>w||R(y1)<0||R(y2)>h)continue;
    let visible=false,x=0,y=0,n=0;ctx.beginPath();
    for(let ring of rings){if(!ring.length)continue;let t=C(ring[0][0]),r=R(ring[0][1]);ctx.moveTo(t,r);for(let p of ring){let a=C(p[0]),b=R(p[1]);if(a>=0&&a<w&&b>=0&&b<h)visible=true;ctx.lineTo(a,b);x+=a;y+=b;n++}ctx.closePath()}
    ctx.fillStyle='#21544492';ctx.strokeStyle='#60b991aa';ctx.lineWidth=1;ctx.fill('evenodd');ctx.stroke();if(visible&&n)labels.push([name,x/n,y/n,'#91deb0'])
 }
 if(roads){
 let seen=new Set();for(let line of roads.lines){
   if(C(line.x2)<0||C(line.x1)>w||R(line.y1)<0||R(line.y2)>h||(view.z<3&&line.rank<2)||(view.z<9&&!line.rank))continue;
   let a=line.coords,jump=view.z<4?8:view.z<14?4:2;ctx.beginPath();ctx.moveTo(C(a[0]),R(a[1]));
   for(let j=jump;j<a.length-2;j+=jump)ctx.lineTo(C(a[j]),R(a[j+1]));ctx.lineTo(C(a.at(-2)),R(a.at(-1)));
   ctx.strokeStyle=['#1c4152','#28596e','#478fab','#89bdd5'][line.rank];ctx.lineWidth=[.75,view.z>55?1.35:.8,2,2.6][line.rank];ctx.stroke();
   if(line.name&&line.rank&&(!seen.has(line.name))&&(view.z>38||line.rank>1)){let q=2*Math.floor(a.length/4),x=C(a[q]),y=R(a[q+1]);if(x>=5&&x<w-25&&y>=20&&y<h-20){seen.add(line.name);labels.push([line.name,x,y])}}
 }}
 if(path){ctx.strokeStyle='#8ff8d3';ctx.lineWidth=4;ctx.beginPath();path.list.forEach(([x,y],i)=>i?ctx.lineTo(C(x),R(y)):ctx.moveTo(C(x),R(y)));ctx.stroke()}
 let marks=pins().filter(p=>features[p.k]!==false||p.k==='avoid');c.marks=[];
 for(let p of marks){
   if(p.source&&view.z<6)continue;
   let x=C(p.lon),y=R(p.lat),avoid=p.k==='avoid',color=categories[p.k][1];if(avoid){ctx.beginPath();ctx.arc(x,y,p.radius*m,0,Math.PI*2);ctx.fillStyle='#ff715c33';ctx.fill();ctx.lineWidth=1.8;ctx.strokeStyle=color;ctx.stroke()}
   if(x<0||x>w||y<0||y>h)continue;
   ctx.beginPath();ctx.arc(x,y,p.source?4:6,0,Math.PI*2);ctx.fillStyle=color;ctx.fill();ctx.strokeStyle='#09202f';ctx.lineWidth=1.5;ctx.stroke();c.marks.push({p,x,y});
   if(!p.source||view.z>125)label(p.name,x+7,y-4,color)
 }
 for(let [pt,t] of [[origin,'A'],[finish,'B']])if(pt){let x=C(pt[0]),y=R(pt[1]);ctx.fillStyle='#85fbd1';ctx.beginPath();ctx.arc(x,y,11,0,Math.PI*2);ctx.fill();ctx.fillStyle='#081f1d';ctx.font='bold 14px sans-serif';ctx.fillText(t,x-5,y+5)}
 for(let a of labels.reverse())label(...a);
 let scale=[1000000,500000,200000,100000,50000,20000,10000,5000,2000,1000,500,200,100,50,20].find(a=>a*m<95)||20;
 ctx.fillStyle='#d4eeff';ctx.fillRect(10,h-9,scale*m,2);label(scale>=1000?scale/1000+' km':scale+' m',10,h-14,'#caeeff',true);label('N ↑',12,22,'#e4f4ff',true);
 c.geo=(x,y)=>[view.x+(x-w/2)/sx,view.y-(y-h/2)/sy];c.sx=sx;c.sy=sy;
 if($('#coords'))$('#coords').textContent=view.y.toFixed(4)+', '+view.x.toFixed(4)
}
function mapInput(){
 let c=$('#road'),start;paintRoad();c.onpointerdown=e=>{start=[e.clientX,e.clientY,view.x,view.y];c.setPointerCapture(e.pointerId)};
 c.onpointermove=e=>{if(!start)return;let dx=e.clientX-start[0],dy=e.clientY-start[1];if(hypot(dx,dy)>6){view.x=Math.max(-180,Math.min(180,start[2]-dx/c.sx));view.y=Math.max(-84,Math.min(84,start[3]+dy/c.sy));if(!pending)pending=requestAnimationFrame(()=>{pending=0;paintRoad()})}};
 c.onpointercancel=()=>start=null;c.onpointerup=e=>{if(!start)return;let s=start;start=null;if(hypot(e.clientX-s[0],e.clientY-s[1])>6)return;
 let rect=c.getBoundingClientRect(),x=e.clientX-rect.left,y=e.clientY-rect.top,pt=c.geo(x,y);
 if(mode==='view'){let hits=c.marks.map(a=>[hypot(a.x-x,a.y-y),a.p]).sort((a,b)=>a[0]-b[0]);if(hits[0]&&hits[0][0]<24)place(pt,hits[0][1]);else place(pt);return}
 if(mode==='pin'||mode==='avoid'){place(pt);return}
 path=null;if(mode==='start'){origin=pt;mode='finish'}else{finish=pt;mode='view'}draw()};
 c.onwheel=e=>{e.preventDefault();actions.zoom(e.deltaY>0?'out':'in')};
}
function clearRoute(){origin=finish=path=null;mode='view'}
function place(pt,existing){
 let i=existing||{lon:pt[0],lat:pt[1],k:mode==='avoid'?'avoid':'other',id:uid(),radius:250};
 modal(existing?'Place details':'New map mark','<small>'+i.lat.toFixed(5)+', '+i.lon.toFixed(5)+(i.source?' • OpenStreetMap listing. Confirm availability.':'')+'</small>'+field('Name','pname',i.name||'')+select('Layer','pk',Object.entries(categories).map(([k,v])=>[k,v[0]]),i.k)+select('Your status','ps',['Unverified','Available','Closed','Limited','Unknown','Hazard'].map(s=>[s,s]),i.status)+field('Avoid radius in meters','radius',i.radius||250,'number')+body('pnote',i.note)+btn('commitSpot','Save on map','primary')+'<div class="two">'+btn('useA','Set start')+btn('useB','Set end')+'</div>'+(existing&&!i.source?btn('deleteSpot','Remove local mark','danger'):''));
 function toggle(){$('#radius').parentNode.hidden=get('pk')!=='avoid'}$('#pk').onchange=toggle;toggle();
 actions.commitSpot=()=>{let k=get('pk'),p={id:i.id,lat:i.lat,lon:i.lon,name:get('pname').slice(0,90)||categories[k][0],k,note:get('pnote'),status:get('ps'),radius:k==='avoid'?amount('radius',25,50000):0,time:Date.now()};state.spots=state.spots.filter(s=>s.id!==p.id);state.spots.unshift(p);record('Marked '+p.name);path=null;mode='view';closeBox();draw()};
 actions.deleteSpot=()=>{if(confirm('Remove this local mark?')){state.spots=state.spots.filter(s=>s.id!==i.id);path=null;save();closeBox();draw()}};
 actions.useA=()=>{origin=[i.lon,i.lat];mode='finish';closeBox();path=null;draw()};actions.useB=()=>{finish=[i.lon,i.lat];mode='view';closeBox();path=null;draw()}
}
actions.forest=()=>{
 modal('National forests',field('Search by name','forestQ','','search','placeholder="Willamette"')+'<small>USFS administrative areas. Verify access and current restrictions separately.</small><div id="forestRows" class="list"></div>');
 let filter=()=>{$('#forestRows').innerHTML=forestBounds().map((f,i)=>[f,i]).filter(([f])=>f.name.toLowerCase().includes(get('forestQ').toLowerCase())).map(([f,i])=>btn('toForest',esc(f.name),'tiny',i)).join('')||'<p>No match in the stored data.</p>'};filter();$('#forestQ').oninput=filter
};
actions.toForest=i=>{let f=forestBounds()[i];if(!f)return;closeBox();let y=(f.y1+f.y2)/2;features.forests=true;view={x:(f.x1+f.x2)/2,y,z:Math.max(.008,Math.min(40,.82*Math.min($('#road').clientWidth/((f.x2-f.x1)*111.195*factor(y)),$('#road').clientHeight/((f.y2-f.y1)*111.195))))};paintRoad();$('#road').scrollIntoView({block:'center'})};
function countyName(k){return sites.counties.find(c=>c[0]===k)?.[1]||k}
async function loadRoads(code,custom=null){
 let token=++openIndex;try{
 let data=custom||await db('get',code).catch(()=>null);
 if(!data&&code==='41039'&&sites.roads)data=Uint8Array.from(atob(sites.roads),c=>c.charCodeAt(0)).buffer;
 if(!data)throw Error('Import a road pack to draw this county.');
 let pack=parseRoads(await unzipParts(data));if(token!==openIndex)return;if(code&&pack.code!==code)throw Error('County code mismatch');
 if(custom)await db('put',pack.code,custom);
 roads=pack;state.county=countyCode=pack.code;save();view=homePoint(countyCode);clearRoute();
 if(page==='routes'){closeBox();draw();toast('Loaded '+num(roads.lines.length)+' road lines')}
 }catch(e){if(page==='routes')toast(e.message);if($('#loading'))$('#loading').textContent='Roads unavailable • '+e.message}
}
const zipURL=code=>'https://www2.census.gov/geo/tiger/TIGER2025/ROADS/tl_2025_'+code+'_roads.zip';
async function packs(){
 let keys=await db('getAllKeys').catch(()=>[]);
 if(sites.roads&&!keys.includes('41039'))keys.unshift('41039');
 modal('Offline map manager','<div class="upper">Available on this device</div>'+keys.map(k=>btn('useCounty',esc(countyName(k))+' ↗','',k)).join('')+'<p class="small">Select a county, download its 2025 Census ZIP while online, then import the unopened file. Reimport to replace its saved copy. One county is active at a time.</p>'+field('Find state or county','countyFind','','search','placeholder="OR · Lane County"')+'<div id="matches" class="list"></div>'+btn('importMap','Import county ZIP','primary')+'<small>Up to 45 MB compressed. Very large counties may exceed phone memory.</small>');
 function results(){let q=get('countyFind').toLowerCase();$('#matches').innerHTML=sites.counties.filter(c=>c[1].toLowerCase().includes(q)||c[0]===q).slice(0,4).map(c=>source(c[1]+' • ZIP',zipURL(c[0]))).join('')}
 $('#countyFind').oninput=results;$('#countyFind').value=countyName(state.county);results()
}
actions.packs=packs;actions.useCounty=k=>loadRoads(k);
actions.importMap=()=>pickFile('.zip',45000000,buf=>loadRoads('',buf));
actions.zoom=k=>{view.z=Math.min(510,Math.max(.008,view.z*(k==='in'?1.75:1/1.75)));paintRoad()};
actions.mode=k=>{mode=k;draw()};actions.center=()=>{view=homePoint(state.county);paintRoad()};
actions.clearPath=()=>{clearRoute();draw()};
actions.compute=()=>{
 if(!roads||!origin||!finish)throw Error('Load a county and tap start and end points first.');
 path=null;$('#pathInfo').textContent='Checking connections…';setTimeout(()=>{if(page!=='routes'||!$('#pathInfo'))return;try{path=trace(roads.lines,origin,finish,avoidList());draw()}catch(e){$('#pathInfo').textContent=e.message;paintRoad()}},50)
};
actions.saveTrip=()=>{if(!path)return;let name=prompt('Name this trip');if(!name)return;state.trips.unshift({id:uid(),name:name.slice(0,75),a:origin,b:finish,code:state.county});record('Saved route endpoints • '+name.slice(0,75));draw()};
actions.trip=id=>{let t=state.trips.find(t=>t.id===id);if(t.code!==state.county)throw Error('Load '+countyName(t.code)+' first.');origin=t.a;finish=t.b;view={x:origin[0],y:origin[1],z:55};draw();actions.compute()};
actions.layer=k=>{features[k]=features[k]===false;draw()};
actions.focusMark=id=>{let p=pins().find(p=>p.id===id);view={x:p.lon,y:p.lat,z:110};paintRoad();$('#road').scrollIntoView({block:'center'});place(null,p)};
views.routes=()=>{
 main.innerHTML='<div class="row between"><div class="grow"><h2>'+esc(countyName(state.county))+'</h2><small id="loading">'+(roads?num(roads.lines.length)+' road lines • 2025':'Reading county data…')+'</small></div>'+btn('forest','Forests','tiny')+btn('packs','Maps ↓','tiny')+'</div><div class="chipbar">'+Object.entries({view:'Explore',pin:'+ Place',avoid:'Avoid',start:'A Start',finish:'B End'}).map(([k,t])=>btn('mode',t,mode===k?'on':'',k)).join('')+'</div><div class="mapBox"><canvas id="road" aria-label="Offline county road reference"></canvas><div class="overlay">'+btn('zoom','+','','in')+btn('zoom','−','','out')+btn('center','⌂')+'</div></div><small id="coords"></small><small>US Census TIGER/Line • USFS administrative boundaries • '+source('© OpenStreetMap contributors (ODbL)','https://www.openstreetmap.org/copyright')+' • '+esc(sites.date||'')+'</small><div class="row">'+btn('compute','Plan around marks','primary grow')+btn('clearPath','Clear route')+'</div><div id="pathInfo" class="stack compact">'+(path?'<b class="mint">'+num(path.length/1609.344,2)+' mi on mapped lines</b><small>Gaps to A and B • '+path.snap.map(n=>num(n,0)+' m').join(' / ')+'</small><details><summary>Road names</summary>'+esc(path.names.join(' → '))+'</details>'+btn('saveTrip','Save endpoints'):esc({start:'Tap a starting point.',finish:'Tap your destination.',avoid:'Tap the center of the area to avoid.',pin:'Tap to save a place.',view:'Drag to move. Tap places for status and notes.'}[mode]))+'</div><div class="callout">Planning sketch only. Local and secondary road lines can be disconnected or inaccessible. One-way rules, bridges, closures and live hazards are not verified. Only your avoid circles exclude roads. Confirm access before travel.</div><section class="panel"><h2>Layers</h2><div class="row">'+Object.entries(categories).filter(([k])=>k!=='avoid').map(([k,v])=>btn('layer','<span style="color:'+v[1]+'">●</span> '+v[0],'tiny '+(features[k]===false?'':'on'),k)).join('')+btn('layer','Forest outlines','tiny '+(features.forests===false?'':'on'),'forests')+'</div><small>'+num(sites.forests.length)+' USFS administrative areas • '+listings.length+' Eugene–Springfield service listings • '+esc(sites.servicesDate||sites.date)+'. Listings have no confirmed operating status. Forest outlines do not establish public access.</small>'+field('Search saved places & listings','placeQ','','search')+'<div class="list" id="marks"></div></section>'+state.trips.map(t=>row('routes',t.name,countyName(t.code)+' • recalculate using current marks','trip',t.id)).join('')+(native?btn('open','Forest Service trails & downloaded topo maps','','field'):'');
 let filter=()=>{$('#marks').innerHTML=pins().filter(p=>(p.name+' '+p.k+' '+p.note).toLowerCase().includes(get('placeQ').toLowerCase())).slice(0,18).map(p=>row('routes',p.name,p.status+(p.k==='avoid'?' • '+p.radius+' m':'')+(p.time?' • '+new Date(p.time).toLocaleDateString():''),'focusMark',p.id)).join('')};
 $('#placeQ').oninput=filter;filter();mapInput();if(!roads)loadRoads(state.county)
};
window.addEventListener('resize',()=>{if(page==='routes')paintRoad()});

