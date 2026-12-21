import {readdirSync,readFileSync,writeFileSync,mkdirSync} from 'node:fs';
const assets=Object.fromEntries(['index.html','style.css','app.js'].map(p=>['/'+(p==='index.html'?'':p),readFileSync('web/'+p,'utf8')]));
const images=Object.fromEntries(readdirSync('web/images').filter(f=>f.endsWith('.jpg')).map(f=>['/images/'+f,readFileSync('web/images/'+f).toString('base64')]));
const menu=JSON.parse(readFileSync('data/menu.json','utf8'));
mkdirSync('dist/server',{recursive:true});writeFileSync('dist/server/index.js','const ASSETS='+JSON.stringify(assets)+';\nconst IMAGES='+JSON.stringify(images)+';\nconst BASE_MENU='+JSON.stringify(menu)+';\n'+readFileSync('worker/index.js','utf8'));
const hosting=JSON.parse(readFileSync('.openai/hosting.json'));delete hosting.static;hosting.d1='DB';hosting.r2=null;writeFileSync('.openai/hosting.json',JSON.stringify(hosting,null,2));
