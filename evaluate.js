// Reproducible development evaluation. This corpus was used while building the rules.
const fs = require('node:fs');
const { analyze } = require('./public/analyzer');
const assess = require('./public/flow');
const rows = fs.readFileSync('android/app/src/test/resources/phrases.tsv','utf8').trim().split(/\r?\n/).map(line=>line.split('\t'));
const report = { corpus:'Development fixtures, not an independent accuracy estimate', examples:rows.length, engines:{} };
for(const [name,engine] of [['browser',analyze],['meeting',text=>assess(text).result]]){
 const confusion={}, failures=[];
 for(const [expected,text] of rows){
  const actual=engine(text).verdict;
  confusion[expected] ??= {};
  confusion[expected][actual]=(confusion[expected][actual]||0)+1;
  if(actual!==expected) failures.push({text,expected,actual});
 }
 report.engines[name]={confusion,failures};
}
console.log(JSON.stringify(report,null,2));
process.exitCode=Object.values(report.engines).some(r=>r.failures.length)?1:0;

