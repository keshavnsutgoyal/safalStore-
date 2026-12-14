async function demoRequest(path,options={}){
 let settings={menu:null,phone:'919548844115'};
 try{settings=JSON.parse(localStorage.getItem('safal-menu-demo-settings'))||settings}catch{}
 if(!settings.menu)settings.menu=menu.map(m=>({...m,available:true}));
 const b=JSON.parse(options.body||'{}');
 const persist=()=>{try{localStorage.setItem('safal-menu-demo-settings',JSON.stringify(settings))}catch{}};
 if(path==='/api/menu')return {menu:settings.menu,phone:settings.phone,isAdmin:true};
 if(path==='/api/admin/menu'){if(!Number.isInteger(b.price)||b.price<100||b.price>1000000)throw Error('Enter a price from ₹1 to ₹10,000.');const m=settings.menu.find(m=>m.id===b.id);m.price=b.price/100;m.available=b.available;persist();return {ok:true}}
 if(path==='/api/admin/settings'){if(!/^[1-9]\d{7,14}$/.test(b.phone))throw Error('Enter an international WhatsApp number.');settings.phone=b.phone;persist();return {ok:true}}
 throw Error('This action is unavailable. Orders happen in WhatsApp.');
}
