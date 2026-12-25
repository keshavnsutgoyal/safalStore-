const $ = id => document.getElementById(id);
const money = n => '₹' + Number(n).toLocaleString('en-IN', { maximumFractionDigits: 2 });
const esc = s => String(s).replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
const PHOTO_OPTIONS = [['/images/maggi.jpg', 'Maggi & Yippee'], ['/images/puri.jpg', 'Aloo / Chole Puri'], ['/images/raita.jpg', 'Boondi Raita'], ['/images/pasta.jpg', 'Masala / Red Pasta'], ['/images/white-pasta.jpg', 'White Sauce / Cheese Pasta'], ['/images/sandwich.jpg', 'Sandwich'], ['/images/chilli-potato.jpg', 'Chilli Potato'], ['/images/momos.jpg', 'Momos'], ['/images/burger.jpg', 'Burger'], ['/images/noodles.jpg', 'Noodles'], ['/images/spring-roll.jpg', 'Spring Roll'], ['/images/fries.jpg', 'French Fries'], ['/images/samosa-chaat.jpg', 'Chole Samosa'], ['/images/tikki-chole.jpg', 'Tikki Chole'], ['/images/poha.jpg', 'Poha'], ['/images/corn-chaat.jpg', 'Corn / Peanut Chaat'], ['/images/paratha.jpg', 'Paratha'], ['/images/snacks.jpg', 'Veg Kabab & Snacks'], ['/images/chai.jpg', 'Tea / Masala Chai'], ['/images/hot-coffee.jpg', 'Hot Coffee'], ['/images/coffee.jpg', 'Cold Coffee'], ['/images/juice.jpg', 'Orange / Mix Juice'], ['/images/watermelon-juice.jpg', 'Watermelon Juice / Mojito'], ['/images/red-juice.jpg', 'Anaar / Pomegranate'], ['/images/green-juice.jpg', 'Ganna / Kiwi Mint'], ['/images/shake.jpg', 'Chocolate / Oreo Shake'], ['/images/fruit-shake.jpg', 'Fruit Shake'], ['/images/mojito.jpg', 'Mint Mojito']];
let cart = {}, menu = [], activeCategory = 'Food', selectedSizes = {}, serviceReady = false, businessPhone = '', auth = { configured: false, authenticated: false }, adminCategory = 'Food', editingId = null;
function toast(s) { $('toast').textContent = s; $('toast').classList.add('visible'); clearTimeout(window.toastTimer); window.toastTimer = setTimeout(() => $('toast').classList.remove('visible'), 4500) }
async function request(path, options = {}) { const r = await fetch(path, { ...options, headers: { 'Content-Type': 'application/json', ...options.headers } }); const data = await r.json(); if (!r.ok) throw new Error(data.error || 'Please try again.'); return data }
function lines() { return Object.entries(cart).map(([key, quantity]) => { const [id, index] = key.split(':').map(Number), item = menu.find(m => m.id === id), variant = item?.variants[index]; return item && variant ? { key, item, variant, quantity } : null }).filter(Boolean) }
function totals() { return lines().reduce((n, l) => n + Math.round(l.variant.price * 100) * l.quantity, 0) / 100 }
function count() { return Object.values(cart).reduce((n, v) => n + v, 0) }
function stepper(key) { return `<div class="stepper"><button onclick="change('${key}',-1)" aria-label="Remove one">−</button><span>${cart[key]}</span><button onclick="change('${key}',1)" aria-label="Add one">+</button></div>` }
function renderMenu() { const categories = ['Food', 'Drinks', 'Mojitos']; $('categories').innerHTML = categories.map(c => `<button aria-pressed="${activeCategory === c}" onclick="setCategory('${c}')">${c}</button>`).join(''); const items = menu.filter(m => m.category === activeCategory && m.available); const groups = []; for (const m of items) { const label = m.group || ''; if (!groups.length || groups[groups.length - 1].label !== label) groups.push({ label, items: [] }); groups[groups.length - 1].items.push(m) } $('food-grid').innerHTML = groups.map(g => `${g.label ? `<h3 class="menu-group">${esc(g.label)}</h3>` : ''}<div class="group-grid">${g.items.map(m => { const index = Math.min(selectedSizes[m.id] || 0, m.variants.length - 1), variant = m.variants[index], key = m.id + ':' + index; return `<article class="food-card"><img src="${esc((m.image || '/images/fries.jpg').startsWith('/images/') ? (m.image || '/images/fries.jpg') + '?v=hd' : m.image)}" alt="${esc(m.name)}" loading="lazy" decoding="async"><div class="food-body"><div class="food-head"><h4>${esc(m.name)}</h4>${m.portion ? `<span class="portion">${esc(m.portion)}</span>` : ''}</div><div class="food-bottom">${m.variants.length > 1 ? `<select aria-label="Size for ${esc(m.name)}" onchange="chooseSize(${m.id},this.value)">${m.variants.map((v, i) => `<option value="${i}" ${i === index ? 'selected' : ''}>${esc(v.label)} · ${money(v.price)}</option>`).join('')}</select>` : `<strong>${money(variant.price)}</strong>`}${cart[key] ? stepper(key) : `<button class="add" onclick="change('${key}',1)">Add +</button>`}</div></div></article>` }).join('')}</div>`).join('') || '<p class="empty-cart">No items available in this category right now.</p>' }
function setCategory(category) { activeCategory = category; renderMenu() }
function chooseSize(id, index) { selectedSizes[id] = Number(index); renderMenu() }
function change(key, delta) { cart[key] = Math.max(0, Math.min(20, (cart[key] || 0) + delta)); if (!cart[key]) delete cart[key]; renderMenu(); renderCart() }
function customerName() { return ($('customer-name')?.value || '').trim() }
function phoneDigits() { return ($('customer-phone')?.value || '').replace(/[^0-9]/g, '') }
function renderWhatsApp() { const btn = $('whatsapp-order'), ready = serviceReady && count() > 0 && customerName().length > 0 && /^[1-9]\d{9,14}$/.test(phoneDigits()); btn.disabled = !ready }
let lastReceipt = null;
function buildReceiptPng(order) {
  const w = 720, pad = 40, lineH = 34, noteLines = order.note ? Math.ceil(order.note.length / 48) : 0;
  const h = 340 + order.items.length * lineH + (noteLines ? 42 + noteLines * 24 : 0);
  const c = document.createElement('canvas'); c.width = w; c.height = h;
  const g = c.getContext('2d');
  g.fillStyle = '#ffffff'; g.fillRect(0, 0, w, h);
  g.fillStyle = '#18543d'; g.fillRect(0, 0, w, 108);
  g.fillStyle = '#ffffff'; g.font = '700 28px DM Sans,sans-serif'; g.fillText('SAFAL · NSUT CAMPUS CAFÉ', pad, 48);
  g.font = '500 18px DM Sans,sans-serif'; g.fillStyle = '#d1fae5'; g.fillText('ORDER RECEIPT  ·  ' + order.orderId, pad, 82);
  let y = 148;
  g.fillStyle = '#253a58'; g.font = '600 18px DM Sans,sans-serif';
  g.fillText('Customer: ' + order.customerName, pad, y); y += 28;
  g.font = '400 16px DM Sans,sans-serif'; g.fillStyle = '#687485';
  g.fillText('Phone: ' + order.customerPhone + '   ·   ' + new Date().toLocaleString('en-IN'), pad, y); y += 24;
  g.strokeStyle = '#e1e6ed'; g.lineWidth = 1.5; g.beginPath(); g.moveTo(pad, y); g.lineTo(w - pad, y); g.stroke(); y += 32;
  g.font = '500 17px DM Sans,sans-serif';
  for (const l of order.items) {
    const label = `${l.quantity} × ${l.name}${l.variant === 'Regular' ? '' : ' (' + l.variant + ')'}`;
    const trimmed = label.length > 42 ? label.slice(0, 41) + '…' : label;
    g.fillStyle = '#27364b'; g.textAlign = 'left'; g.fillText(trimmed, pad, y);
    g.font = '600 17px DM Sans,sans-serif'; g.textAlign = 'right'; g.fillText(money(l.lineTotal), w - pad, y);
    g.font = '500 17px DM Sans,sans-serif'; y += lineH;
  }
  if (order.note) {
    g.textAlign = 'left'; g.fillStyle = '#687485'; g.font = '500 15px DM Sans,sans-serif';
    g.fillText('Note: ' + order.note.slice(0, 90), pad, y + 6); y += 36;
  }
  g.textAlign = 'left'; g.beginPath(); g.moveTo(pad, y); g.lineTo(w - pad, y); g.stroke(); y += 38;
  g.fillStyle = '#253a58'; g.font = '700 22px DM Sans,sans-serif'; g.fillText('Total Amount', pad, y);
  g.fillStyle = '#18543d'; g.textAlign = 'right'; g.fillText(money(order.total), w - pad, y);
  g.textAlign = 'left'; g.fillStyle = '#687485'; g.font = '400 14px DM Sans,sans-serif';
  g.fillText('Verified server total · Confirm availability & payment with SAFAL Café', pad, h - 26);
  return new Promise(resolve => c.toBlob(blob => resolve(blob), 'image/png'));
}
function formatCafePhone() {
  const d = String(businessPhone || '').replace(/\D/g, '');
  return d.length === 12 && d.startsWith('91') ? `+91 ${d.slice(2, 7)} ${d.slice(7)}` : (d ? `+${d}` : '');
}
async function copyCafeNumber() {
  const num = formatCafePhone();
  if (!num) return;
  try { await navigator.clipboard.writeText(num); toast(`Copied ${num}`); } catch { toast(`Café number: ${num}`); }
}
async function shareReceiptImage() {
  if (!lastReceipt) return;
  const file = new File([lastReceipt.blob], `${lastReceipt.orderId}.png`, { type: 'image/png' });
  if (navigator.canShare && navigator.canShare({ files: [file] })) {
    try { await navigator.share({ files: [file], title: `SAFAL Order ${lastReceipt.orderId}`, text: `SAFAL Order ${lastReceipt.orderId}` }); return } catch (e) { if (e.name === 'AbortError') return }
  }
  const chatUrl = `https://wa.me/${businessPhone}`;
  if (navigator.clipboard && window.ClipboardItem) {
    try {
      await navigator.clipboard.write([new ClipboardItem({ 'image/png': lastReceipt.blob })]);
      window.open(chatUrl, '_blank', 'noopener,noreferrer');
      toast('Receipt copied! Paste (Cmd+V / Ctrl+V) in WhatsApp and tap Send.');
      return;
    } catch { }
  }
  const a = document.createElement('a'); a.href = lastReceipt.url; a.download = `${lastReceipt.orderId}.png`; a.click();
  window.open(chatUrl, '_blank', 'noopener,noreferrer');
  toast('Receipt downloaded — attach it in WhatsApp and tap Send.');
}
async function placeOrder() { if (!count()) return toast('Add something first.'); const name = customerName(); if (!name) return toast('Enter your name.'); const customerPhone = phoneDigits(); if (!/^[1-9]\d{9,14}$/.test(customerPhone)) return toast('Enter a valid 10-digit mobile number.'); const btn = $('whatsapp-order'); btn.disabled = true; btn.textContent = 'Saving order…'; try { const snapshot = lines().map(l => ({ id: l.item.id, name: l.item.name, variant: l.variant.label, variantIndex: l.item.variants.indexOf(l.variant), quantity: l.quantity, lineTotal: l.variant.price * l.quantity })); const note = $('note').value.trim(); const res = await request('/api/orders', { method: 'POST', body: JSON.stringify({ customerName: name, customerPhone, note, items: snapshot.map(({ id, variantIndex, quantity }) => ({ id, variantIndex, quantity })) }) }); const blob = await buildReceiptPng({ orderId: res.orderId, customerName: name, customerPhone, note, items: snapshot, total: res.total }); if (lastReceipt?.url) URL.revokeObjectURL(lastReceipt.url); const url = URL.createObjectURL(blob); lastReceipt = { orderId: res.orderId, blob, url, whatsappUrl: res.whatsappUrl, receiptUrl: res.receiptUrl }; cart = {}; $('note').value = ''; renderMenu(); renderCart(); modal(`<h2>${esc(res.orderId)}</h2><p>Tap below to send your order straight to <strong>${esc(formatCafePhone())}</strong> with your verified receipt link — no need to save the number.</p><a class="primary" href="${esc(res.whatsappUrl)}" target="_blank" rel="noopener noreferrer">Send Order on WhatsApp</a><a class="secondary" style="margin-top:10px" href="${esc(res.receiptUrl)}" target="_blank" rel="noopener noreferrer">View Verified Receipt</a><img class="receipt-preview" src="${url}" alt="Order receipt ${esc(res.orderId)}"><button type="button" class="secondary" onclick="shareReceiptImage()">Save / Share PNG Copy</button>`) } catch (e) { toast(e.message) } finally { btn.textContent = 'Order on WhatsApp'; renderWhatsApp() } }
function renderCart() { $('cart-count').textContent = `${count()} item${count() === 1 ? '' : 's'}`; $('cart-items').innerHTML = lines().map(l => `<div class="cart-item"><div><div class="cart-item-name">${esc(l.item.name)}</div><small>${l.variant.label === 'Regular' ? '' : esc(l.variant.label) + ' · '}${money(l.variant.price)} each</small></div><div style="text-align:right">${money(l.variant.price * l.quantity)}${stepper(l.key)}</div></div>`).join('') || '<p class="empty-cart">Add something from the menu.</p>'; $('total').textContent = money(totals()); $('mobile-cart').hidden = !count(); $('mobile-cart-total').textContent = money(totals()); renderWhatsApp() }
async function refreshMenu() { try { const data = await request('/api/menu'); menu = data.menu; businessPhone = data.phone; serviceReady = true; for (const key of Object.keys(cart)) { const [id, index] = key.split(':').map(Number); if (!menu.some(m => m.id === id && m.available && m.variants[index])) delete cart[key] } renderMenu(); renderCart() } catch (e) { serviceReady = false; renderWhatsApp(); toast('Menu unavailable. Please reload and try again.') } }
function modal(html) { $('modal-content').innerHTML = html; if (!$('modal').open) $('modal').showModal() }
async function openAdmin() { modal('<h2>Admin</h2><p>Checking access…</p>'); try { auth = await request('/api/auth/status'); if (auth.authenticated) adminHome(); else loginForm() } catch (e) { modal(`<h2>Admin unavailable</h2><p>${esc(e.message)}</p>`) } }
function loginForm() { modal(`<h2>Admin login</h2><p>Enter your admin email and password.</p><form class="admin-form" onsubmit="submitAuth(event)"><label for="admin-email">Email</label><input id="admin-email" name="email" type="email" autocomplete="username" required maxlength="254"><label for="admin-password">Password</label><input id="admin-password" name="password" type="password" autocomplete="current-password" required maxlength="128"><p id="auth-error" class="form-error" role="alert"></p><button class="primary" id="auth-submit" type="submit">Log in</button></form>`) }
async function submitAuth(event) { event.preventDefault(); const button = $('auth-submit'); button.disabled = true; $('auth-error').textContent = ''; try { await request('/api/auth/login', { method: 'POST', body: JSON.stringify({ email: $('admin-email').value.trim(), password: $('admin-password').value }) }); $('admin-password').value = ''; auth = await request('/api/auth/status'); await refreshMenu(); adminHome() } catch (e) { $('auth-error').textContent = e.message; button.disabled = false } }
function adminHome() { if (!auth.authenticated) return loginForm(); modal(`<div class="admin-heading"><h2>Manage menu</h2><button class="text-button" onclick="logout()">Log out</button></div><p>Add new items to a category or select an item to change its price.</p><button class="primary" onclick="editDish()">Add dish</button><div class="category-tabs admin-tabs">${['Food', 'Drinks', 'Mojitos'].map(c => `<button aria-pressed="${adminCategory === c}" onclick="adminCategory='${c}';adminHome()">${c}</button>`).join('')}</div><div class="admin-list">${menu.filter(m => m.category === adminCategory).map(m => `<button class="admin-item" onclick="editDish(${m.id})"><span><strong>${esc(m.name)}</strong><small>${m.variants.map(v => `${esc(v.label)} ${money(v.price)}`).join(' · ')}</small></span><span>${m.available ? 'Edit price' : 'Unavailable'}</span></button>`).join('')}</div>`) }
function variantFields(variants) { return variants.map(v => `<div class="variant-row"><label>Size / option<input class="variant-label" maxlength="30" required value="${esc(v.label)}"></label><label>Price (₹)<input class="variant-price" type="number" min="1" max="10000" step="0.01" required value="${v.price}"></label></div>`).join('') }
function editDish(id) { const item = menu.find(m => m.id === id); editingId = item?.id ?? null; const img = item?.image || '', isPreset = PHOTO_OPTIONS.some(([p]) => p === img), isCustom = !!img && !isPreset; modal(`<h2>${item ? 'Edit dish' : 'Add dish'}</h2><form class="admin-form" onsubmit="saveDish(event)"><label for="dish-name">Dish name</label><input id="dish-name" maxlength="100" required value="${esc(item?.name || '')}"><label for="dish-category">Category</label><select id="dish-category">${['Food', 'Drinks', 'Mojitos'].map(c => `<option ${c === (item?.category || adminCategory) ? 'selected' : ''}>${c}</option>`).join('')}</select><label for="dish-portion">Portion note (optional)</label><input id="dish-portion" maxlength="60" placeholder="For example, 8 pieces" value="${esc(item?.portion || '')}"><label for="dish-image">Dish photo</label><select id="dish-image" onchange="toggleImageInput()"><option value="" ${!img ? 'selected' : ''}>Auto (by dish name)</option>${PHOTO_OPTIONS.map(([p, label]) => `<option value="${p}" ${img === p ? 'selected' : ''}>${label}</option>`).join('')}<option value="custom" ${isCustom ? 'selected' : ''}>Custom image URL</option></select><div id="custom-image-wrap" ${isCustom ? '' : 'hidden'}><label for="dish-image-url">Image URL (https://...)</label><input id="dish-image-url" type="url" placeholder="https://example.com/photo.jpg" value="${isCustom ? esc(img) : ''}" oninput="updatePreview()"></div><img id="dish-preview" class="dish-preview" src="${esc(img || '/images/fries.jpg')}" alt="Dish preview" ${img ? '' : 'hidden'}><label for="dish-pricing">Pricing</label><select id="dish-pricing" onchange="pricingFields(this.value)"><option value="regular" ${item?.variants.length > 1 ? '' : 'selected'}>One price</option><option value="sizes" ${item?.variants.length > 1 ? 'selected' : ''}>Multiple sizes</option></select><div id="variant-fields">${variantFields(item?.variants || [{ label: 'Regular', price: 50 }])}</div><button type="button" class="text-button" id="add-size" ${item?.variants.length > 1 ? '' : 'hidden'} onclick="addSize()">Add another size</button><label class="available"><input type="checkbox" id="dish-available" ${item?.available === false ? '' : 'checked'}> Available to order</label><p id="dish-error" class="form-error" role="alert"></p><button class="primary" id="save-dish" type="submit">Save dish</button><button type="button" class="secondary" onclick="adminHome()">Cancel</button></form>`) }
function toggleImageInput() { const val = $('dish-image').value; $('custom-image-wrap').hidden = val !== 'custom'; updatePreview() }
function updatePreview() { const val = $('dish-image').value, src = val === 'custom' ? $('dish-image-url').value.trim() : val, img = $('dish-preview'); if (src) { img.src = src; img.hidden = false } else img.hidden = true }
function pricingFields(mode) { $('variant-fields').innerHTML = variantFields(mode === 'regular' ? [{ label: 'Regular', price: 50 }] : [{ label: 'Small', price: 40 }, { label: 'Medium', price: 50 }, { label: 'Large', price: 60 }]); $('add-size').hidden = mode === 'regular' }
function addSize() { const n = $('variant-fields').children.length; if (n >= 4) return toast('Up to four sizes per dish.'); $('variant-fields').insertAdjacentHTML('beforeend', variantFields([{ label: n === 3 ? 'Extra large' : 'Option ' + (n + 1), price: 70 }])) }
async function saveDish(event) { event.preventDefault(); const button = $('save-dish'); button.disabled = true; const labels = [...document.querySelectorAll('.variant-label')], prices = [...document.querySelectorAll('.variant-price')]; const imgPick = $('dish-image').value, image = imgPick === 'custom' ? $('dish-image-url').value.trim() : imgPick; const b = { name: $('dish-name').value.trim(), category: $('dish-category').value, portion: $('dish-portion').value.trim(), available: $('dish-available').checked, image, variants: labels.map((input, i) => ({ label: input.value.trim(), price: Number(prices[i].value) })) }; const url = editingId !== null ? '/api/admin/menu/' + editingId : '/api/admin/menu', method = editingId !== null ? 'PUT' : 'POST'; try { await request(url, { method, body: JSON.stringify(b) }); adminCategory = b.category; await refreshMenu(); adminHome(); toast('Dish saved. The menu is updated.') } catch (e) { $('dish-error').textContent = e.message; button.disabled = false } }
async function logout() { try { await request('/api/auth/logout', { method: 'POST', body: '{}' }); auth.authenticated = false; loginForm() } catch (e) { toast(e.message) } }
$('note').addEventListener('input', renderWhatsApp); $('customer-name').addEventListener('input', renderWhatsApp); $('customer-phone').addEventListener('input', renderWhatsApp);
try { for (const key of ['safal-cart', 'safal-orders', 'safal-server-orders', 'safal-table', 'safal-settings', 'safal-artifact-cart', 'safal-artifact-orders', 'safal-artifact-settings', 'safal-demo-db']) localStorage.removeItem(key) } catch { }
renderCart(); refreshMenu();
