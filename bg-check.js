function kv(k){try{const r=CapacitorKV.get(k);return r&&r.value!=null?r.value:''}catch(e){return ''}}
function note(id,title,body){CapacitorNotifications.schedule([{id:id,title:title,body:body,scheduleAt:new Date(Date.now()+1000)}])}
function once(key,ms){const last=+kv('a_'+key)||0;if(Date.now()-last<ms)return false;CapacitorKV.set('a_'+key,String(Date.now()));return true}
addEventListener('fzConfig',(resolve,reject,args)=>{try{CapacitorKV.set('url',args.url||'');CapacitorKV.set('h',args.h||'');CapacitorKV.set('wt',String(args.wt||20));resolve()}catch(e){reject(e)}});
addEventListener('fzCheck',async(resolve,reject,args)=>{try{
 const url=kv('url'),h=kv('h');if(!url||!h){resolve();return}
 const r=await fetch(url+'/api/v1/entries/sgv.json?count=8&secret='+h);const a=(await r.json()).filter(e=>e.sgv>0).sort((x,y)=>x.date-y.date);
 if(!a.length){resolve();return}
 const last=a[a.length-1],age=(Date.now()-last.date)/6e4,v=last.sgv,g=Math.round(.3*(+kv('wt')||20));
 if(age>45){if(once('stale',3*36e5))note(7101,'مفيش قرايات من الحساس','آخر قراية من '+Math.round(age)+' دقيقة. اتأكد إن موبايل فيروز معاه نت وجنبها.');resolve();return}
 const W=a.filter(e=>last.date-e.date<=20*6e4);let rate=null;
 if(W.length>=3){const n=W.length,mx=W.reduce((s,e)=>s+e.date,0)/n,my=W.reduce((s,e)=>s+e.sgv,0)/n;let nu=0,de=0;W.forEach(e=>{nu+=(e.date-mx)*(e.sgv-my);de+=(e.date-mx)*(e.date-mx)});rate=de?nu/de*6e4:0}
 const p20=rate==null?null:v+rate*(20+age);
 if(v<70){if(once('low',20*6e4))note(7102,'هبوط: '+v,'اديها '+g+' جم سكر دلوقتي وقيس بعد ١٥ دقيقة.')}
 else if(p20!=null&&p20<70){if(once('pred',30*6e4))note(7103,'هبوط متوقع: '+v+' ونازل','بعد ٢٠ دقيقة حوالي '+Math.max(40,Math.round(p20))+'. قيس صباع دلوقتي.')}
 else if(v>=300){if(once('high',3*36e5))note(7104,'عالي: '+v,'افتح التطبيق: كيتون بول، وشوف التصحيح.')}
 resolve()}catch(e){resolve()}});
