const test=require('node:test'),assert=require('node:assert/strict');
const create=require('../public/session'),{analyze}=require('../public/analyzer');
test('session retains warning evidence without transcript and clears on reset',()=>{
 const s=create();s.observe(analyze('KYC'));assert.equal(s.snapshot().level,'Check the context');
 s.observe(analyze('Tell me your bank OTP'));s.observe(analyze('Hello there friend'));
 assert.equal(s.snapshot().level,'Warning detected');
 s.observe(analyze('Tell me your bank OTP'));
 assert.equal(s.snapshot().signals.filter(x=>x.signal==='sensitive').length,1);
 assert(!JSON.stringify(s.snapshot()).includes('Hello'));
 s.reset();assert.equal(s.snapshot().level,'Waiting');assert.equal(s.snapshot().signals.length,0);
});

