// nesih.html -> n-XX.png (2444x4192). Satırları kendisi sayfalar; harf uçları sayfa sınırında kesilmez.
const {chromium}=require('playwright');(async()=>{
 const G=1222,Y=2096,UST=95,ALT=95,b=await chromium.launch();
 const p=await b.newPage({viewport:{width:G,height:Y},deviceScaleFactor:2});
 await p.goto('file://'+process.cwd()+'/nesih.html');await p.evaluate(()=>document.fonts.ready);
 const n=await p.evaluate(([Y,UST,ALT])=>{
  const satir=[];
  for(const e of document.querySelectorAll('p'))for(const w of e.children){
   const r=w.getBoundingClientRect(),t=r.top+scrollY,s=satir[satir.length-1];
   const lh=parseFloat(getComputedStyle(e).lineHeight),m=t+r.height/2;
   if(s&&s.e===e&&Math.abs(s.m-m)<lh/2)s.w.push(w);else satir.push({e,m,ust:m-lh/2,alt:m+lh/2,w:[w],ara:e.classList.contains('ara')});
  }
  const S=[];let i=0;
  while(i<satir.length){let j=i;while(j<satir.length&&satir[j].alt-satir[i].ust<=Y-UST-ALT)j++;
   while(j<satir.length&&satir[j-1].ara)j--;S.push(satir.slice(i,j));i=j;}
  window.S=S;const st=document.createElement('style');
  st.textContent='i{visibility:hidden}i.g{visibility:visible}.hasiye{border-top-color:transparent!important}.hasiye.g{border-top-color:#000!important}';document.head.append(st);
  document.body.style.position='relative';document.documentElement.style.overflow='hidden';return S.length},[Y,UST,ALT]);
 for(let k=0;k<n;k++){
  await p.evaluate(([k,UST])=>{document.querySelectorAll('.g').forEach(x=>x.classList.remove('g'));
   for(const s of S[k]){s.w.forEach(w=>w.classList.add('g'));if(s.w[0]===s.e.children[0])s.e.classList.add('g')}
   document.body.style.top=(UST-S[k][0].ust)+'px'},[k,UST]);
  await p.screenshot({path:`n-${String(k+1).padStart(2,'0')}.png`});
 }
 console.log(n);await b.close()})()
