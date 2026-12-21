let demoAuthenticated=false;
async function demoRequest(path,options={}){
 let settings={menu:null,phone:'919548844115'};try{settings=JSON.parse(localStorage.getItem('safal-three-category-demo'))||settings}catch{}
 if(!settings.menu)settings.menu=DEMO_MENU.map(m=>({...m}));const b=JSON.parse(options.body||'{}');const persist=()=>{try{localStorage.setItem('safal-three-category-demo',JSON.stringify(settings))}catch{}};
 if(path==='/api/menu')return {menu:settings.menu,phone:settings.phone,isAdmin:demoAuthenticated};
 if(path==='/api/auth/status')return {configured:true,authenticated:demoAuthenticated,canSetup:false};
 if(path==='/api/auth/login'){if(b.email!=='demo@safal.local'||b.password!=='campus-demo-2026')throw Error('Use the demo login shown above.');demoAuthenticated=true;return {ok:true}}
 if(path==='/api/auth/logout'){demoAuthenticated=false;return {ok:true}}
 if(!demoAuthenticated)throw Error('Log in to the demo admin first.');
 if(path==='/api/admin/menu'){if(!b.name||!b.variants.length||b.variants.some(v=>v.price<100))throw Error('Check the dish name and prices.');const existing=settings.menu.find(m=>m.id===b.id),id=existing?.id||Math.max(...settings.menu.map(m=>m.id))+1;const item={id,name:b.name,category:b.category,group:existing?.group||'More '+b.category.toLowerCase(),portion:b.portion,available:b.available,variants:b.variants.map(v=>({label:v.label,price:v.price/100}))};settings.menu=existing?settings.menu.map(m=>m.id===id?item:m):[...settings.menu,item];persist();return {ok:true,id}}
 if(path==='/api/admin/settings'){if(!/^[1-9]\d{7,14}$/.test(b.phone))throw Error('Enter an international WhatsApp number.');settings.phone=b.phone;persist();return {ok:true}}
 throw Error('Action unavailable in the demo.');
}
