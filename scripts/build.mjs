import {readFileSync,writeFileSync,mkdirSync} from 'node:fs';
const assets=Object.fromEntries(['index.html','style.css','app.js'].map(p=>['/'+(p==='index.html'?'':p),readFileSync('web/'+p,'utf8')]));
const js=readFileSync('web/app.js','utf8');const menu=Function(js.slice(0,js.indexOf('const $='))+'return menu')();
mkdirSync('dist/server',{recursive:true});writeFileSync('dist/server/index.js','const ASSETS='+JSON.stringify(assets)+';\nconst BASE_MENU='+JSON.stringify(menu)+';\n'+readFileSync('worker/index.js','utf8'));
const hosting=JSON.parse(readFileSync('.openai/hosting.json'));delete hosting.static;hosting.d1='DB';hosting.r2=null;writeFileSync('.openai/hosting.json',JSON.stringify(hosting,null,2));
