(function(root){
function createSession(){
 let events=[],peak=0,seen=new Set();
 const rank=r=>r.verdict==='scam'?3:r.verdict==='unsure'?2:1;
 return {
  observe(r){if(!r)return;peak=Math.max(peak,rank(r));for(const s of r.signals){if(seen.has(s.code))continue;seen.add(s.code);events.push({signal:s.code,label:s.label});}},
  reset(){events=[];seen.clear();peak=0;},
  snapshot(){return {level:['Waiting','No matching warning','Check the context','Warning detected'][peak],signals:events.map(e=>({...e})),notice:'Rule matches only. This summary cannot verify a caller. No transcript or number is included.'};}
 };
}
if(typeof module!=='undefined')module.exports=createSession;else root.createSahayakSession=createSession;
})(typeof window==='undefined'?globalThis:window);

