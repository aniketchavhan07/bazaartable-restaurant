const KEYS = {
  MENU: 'bt_menu',
  TRAY: 'bt_tray',
  ORDERS: 'bt_orders',
  REVIEWS: 'bt_reviews',
  MESSAGES: 'bt_messages'
};

const DEFAULT_MENU = [
  { id: 1, name: 'Smoky Paneer Tikka Bowl', category: 'Mains', diet: 'VEG', price: 329, available: true, rating: 4.8, desc: 'Char-grilled cottage cheese, herb rice, mint chutney.', image: 'https://images.unsplash.com/photo-1546069901-ba9599a7e63c?w=600&q=80' },
  { id: 2, name: 'Truﬄe Peri-Peri Fries', category: 'Starters', diet: 'VEG', price: 199, available: true, rating: 4.6, desc: 'Crispy shoestring fries tossed with chili & garlic.', image: 'https://images.unsplash.com/photo-1573080496219-bb080dd4f877?w=600&q=80' },
  { id: 3, name: 'Butter Chicken Brioche Slider', category: 'Mains', diet: 'NONVEG', price: 379, available: true, rating: 4.9, desc: 'Slow-simmered tomato gravy in toasted brioche.', image: 'https://images.unsplash.com/photo-1568901346375-23c9450c58cd?w=600&q=80' },
  { id: 4, name: 'Crispy Basil Dumplings', category: 'Starters', diet: 'VEG', price: 259, available: true, rating: 4.7, desc: 'Steamed & pan-seared dim sum with soy chili oil.', image: 'https://images.unsplash.com/photo-1496116218417-1a781b1c416c?w=600&q=80' },
  { id: 5, name: 'Cold Brew Citrus Tonic', category: 'Drinks', diet: 'VEG', price: 179, available: true, rating: 4.5, desc: 'Slow-steeped Arabica over orange tonic ice.', image: 'https://images.unsplash.com/photo-1517701550927-30cf4ba1dba5?w=600&q=80' },
  { id: 6, name: 'Dark Chocolate Lava Tart', category: 'Desserts', diet: 'VEG', price: 229, available: true, rating: 4.9, desc: 'Warm 70% cocoa center with vanilla bean cream.', image: 'https://images.unsplash.com/photo-1563805042-7684c019e1cb?w=600&q=80' }
];

const DEFAULT_REVIEWS = [
  { id: 1, name: 'Siddhi D.', dish: 'Butter Chicken Brioche Slider', rating: 5, comment: 'Super juicy and fast table service!', date: 'Today' },
  { id: 2, name: 'Omkar J.', dish: 'Smoky Paneer Tikka Bowl', rating: 5, comment: 'Balanced spice and generous portion.', date: 'Today' }
];

const read = (k, fb) => JSON.parse(localStorage.getItem(k) || JSON.stringify(fb));
const write = (k, v) => localStorage.setItem(k, JSON.stringify(v));
const formatINR = (n) => '₹' + Number(n).toLocaleString('en-IN');

if (!localStorage.getItem(KEYS.MENU)) write(KEYS.MENU, DEFAULT_MENU);
if (!localStorage.getItem(KEYS.REVIEWS)) write(KEYS.REVIEWS, DEFAULT_REVIEWS);

let activeCat = 'All';
let promoApplied = false;

function showToast(msg) {
  const t = document.getElementById('toast');
  t.textContent = msg;
  t.classList.add('show');
  setTimeout(() => t.classList.remove('show'), 2400);
}

function renderCategories() {
  const menu = read(KEYS.MENU, DEFAULT_MENU);
  const cats = ['All', ...new Set(menu.map(m => m.category))];
  document.getElementById('categoryPills').innerHTML = cats.map(c =>
    `<button class="pill ${c === activeCat ? 'active' : ''}" onclick="setCat('${c}')">${c}</button>`
  ).join('');
}

window.setCat = (c) => { activeCat = c; renderCategories(); renderMenu(); };

function renderMenu() {
  const q = document.getElementById('searchInput').value.toLowerCase();
  const diet = document.getElementById('dietFilter').value;
  const sort = document.getElementById('sortSelect').value;
  const menu = read(KEYS.MENU, DEFAULT_MENU);

  document.getElementById('revDish').innerHTML = menu.map(m => `<option value="${m.name}">${m.name}</option>`).join('');

  let list = menu.filter(m =>
    (activeCat === 'All' || m.category === activeCat) &&
    (diet === 'ALL' || m.diet === diet) &&
    (m.name.toLowerCase().includes(q) || m.desc.toLowerCase().includes(q))
  );
  if (sort === 'low') list.sort((a, b) => a.price - b.price);
  if (sort === 'high') list.sort((a, b) => b.price - a.price);
  if (sort === 'rating') list.sort((a, b) => b.rating - a.rating);

  document.getElementById('menuGrid').innerHTML = list.map(m => `
    <article class="card">
      <img class="card-img" src="${m.image}" alt="${m.name}" />
      <div class="card-body">
        <div class="card-top">
          <span class="card-cat">${m.category}</span>
          <span class="badge-diet ${m.diet === 'VEG' ? 'veg' : 'nonveg'}">${m.diet === 'VEG' ? 'VEG' : 'NON-VEG'}</span>
        </div>
        <div class="card-title">${m.name}</div>
        <div class="card-desc">${m.desc}</div>
        <div class="card-meta">
          <span class="card-price">${formatINR(m.price)}</span>
          <span class="card-rating">★ ${m.rating}</span>
        </div>
        <div class="card-actions">
          <button class="btn btn-accent" style="flex:1;" ${m.available === false ? 'disabled' : ''} onclick="addDish(${m.id})">
            ${m.available === false ? 'Sold Out' : '+ Add to Tray'}
          </button>
        </div>
      </div>
    </article>
  `).join('') || '<p style="color:var(--muted);">No dishes match this filter.</p>';
}

window.addDish = (id) => {
  const tray = read(KEYS.TRAY, []);
  const item = tray.find(x => x.id === id);
  if (item) item.qty += 1;
  else tray.push({ id, qty: 1 });
  write(KEYS.TRAY, tray);
  renderTray();
  showToast('Added to Order Tray');
};

window.changeQty = (id, d) => {
  let tray = read(KEYS.TRAY, []);
  const item = tray.find(x => x.id === id);
  if (!item) return;
  item.qty += d;
  if (item.qty <= 0) tray = tray.filter(x => x.id !== id);
  write(KEYS.TRAY, tray);
  renderTray();
};

function renderTray() {
  const menu = read(KEYS.MENU, DEFAULT_MENU);
  const tray = read(KEYS.TRAY, []);
  document.getElementById('cartCount').textContent = tray.reduce((s, x) => s + x.qty, 0);

  let subtotal = 0;
  document.getElementById('trayItems').innerHTML = tray.map(ti => {
    const item = menu.find(m => m.id === ti.id);
    if (!item) return '';
    subtotal += item.price * ti.qty;
    return `
      <div style="display:flex; justify-content:space-between; align-items:center; background:var(--surface-2); padding:10px; border-radius:12px;">
        <div>
          <div style="font-weight:700; font-size:0.9rem;">${item.name}</div>
          <div style="color:var(--muted); font-size:0.8rem;">${formatINR(item.price)} × ${ti.qty}</div>
        </div>
        <div style="display:flex; gap:6px;">
          <button class="btn btn-sm" onclick="changeQty(${item.id}, -1)">-</button>
          <button class="btn btn-sm" onclick="changeQty(${item.id}, 1)">+</button>
        </div>
      </div>
    `;
  }).join('') || '<p style="color:var(--muted);">Your order tray is empty.</p>';

  const discount = promoApplied ? Math.round(subtotal * 0.1) : 0;
  const gst = Math.round((subtotal - discount) * 0.05);
  const total = subtotal - discount + gst;

  document.getElementById('traySummary').innerHTML =
    `Subtotal: ${formatINR(subtotal)} | Discount: -${formatINR(discount)}<br>` +
    `GST (5%): ${formatINR(gst)} | <strong style="color:var(--text);">Total: ${formatINR(total)}</strong>`;
}

function renderReviews() {
  const reviews = read(KEYS.REVIEWS, DEFAULT_REVIEWS);
  const avg = reviews.length ? (reviews.reduce((s, r) => s + Number(r.rating), 0) / reviews.length).toFixed(1) : '0.0';
  document.getElementById('avgRating').textContent = `${avg} ★`;
  document.getElementById('reviewTotal').textContent = reviews.length;
  document.getElementById('reviewList').innerHTML = reviews.map(r => `
    <div class="review-card">
      <div style="display:flex; justify-content:space-between;">
        <strong>${r.name}</strong>
        <span class="stars">${'★'.repeat(r.rating)}${'☆'.repeat(5 - r.rating)}</span>
      </div>
      <div style="color:var(--accent); font-size:0.78rem; margin:3px 0;">${r.dish} • ${r.date}</div>
      <p style="color:var(--muted); font-size:0.88rem;">${r.comment}</p>
    </div>
  `).join('');
}

// Sync table selectors
const heroTable = document.getElementById('heroTableSelect');
const trayTable = document.getElementById('trayTableSelect');
heroTable.onchange = () => { trayTable.value = heroTable.value; };
trayTable.onchange = () => { heroTable.value = trayTable.value; };

// Drawers & Modals
document.getElementById('openCartBtn').onclick = () => document.getElementById('cartDrawer').classList.add('open');
document.getElementById('closeCartBtn').onclick = () => document.getElementById('cartDrawer').classList.remove('open');
document.getElementById('openContactBtn').onclick = () => document.getElementById('contactModal').classList.add('open');
document.getElementById('closeContactBtn').onclick = () => document.getElementById('contactModal').classList.remove('open');
const openRev = () => document.getElementById('reviewModal').classList.add('open');
document.getElementById('openReviewModalBtn').onclick = openRev;
document.getElementById('openReviewModalBtn2').onclick = openRev;
document.getElementById('closeReviewModal').onclick = () => document.getElementById('reviewModal').classList.remove('open');

document.getElementById('searchInput').oninput = renderMenu;
document.getElementById('dietFilter').onchange = renderMenu;
document.getElementById('sortSelect').onchange = renderMenu;

document.getElementById('applyPromoBtn').onclick = () => {
  const code = document.getElementById('promoInput').value.trim().toUpperCase();
  promoApplied = code === 'TASTE10';
  showToast(promoApplied ? 'TASTE10 applied (10% off)' : 'Use code TASTE10');
  renderTray();
};

document.getElementById('placeOrderBtn').onclick = () => {
  const tray = read(KEYS.TRAY, []);
  if (!tray.length) return showToast('Add dishes to tray first');
  const menu = read(KEYS.MENU, DEFAULT_MENU);
  const items = tray.map(ti => {
    const m = menu.find(x => x.id === ti.id);
    return { name: m?.name || 'Item', qty: ti.qty, price: m?.price || 0 };
  });
  const subtotal = items.reduce((s, i) => s + i.price * i.qty, 0);
  const discount = promoApplied ? Math.round(subtotal * 0.1) : 0;
  const total = subtotal - discount + Math.round((subtotal - discount) * 0.05);

  const orders = read(KEYS.ORDERS, []);
  const orderId = 'ORD-' + Math.floor(1000 + Math.random() * 9000);
  const now = new Date();
  orders.unshift({
    id: orderId,
    table: trayTable.value,
    items,
    demand: document.getElementById('kitchenNote').value.trim() || 'Standard prep',
    total,
    status: 'Pending',
    dateKey: now.toISOString().slice(0, 10),
    time: now.toLocaleTimeString('en-IN', { hour: '2-digit', minute: '2-digit' })
  });
  write(KEYS.ORDERS, orders);
  write(KEYS.TRAY, []);
  document.getElementById('kitchenNote').value = '';
  promoApplied = false;
  renderTray();
  document.getElementById('cartDrawer').classList.remove('open');
  showToast(`Sent ${orderId} (${trayTable.value}) to kitchen!`);
};

document.getElementById('reviewForm').onsubmit = (e) => {
  e.preventDefault();
  const reviews = read(KEYS.REVIEWS, DEFAULT_REVIEWS);
  reviews.unshift({
    id: Date.now(),
    name: document.getElementById('revName').value.trim(),
    dish: document.getElementById('revDish').value,
    rating: Number(document.getElementById('revRating').value),
    comment: document.getElementById('revComment').value.trim(),
    date: new Date().toLocaleDateString('en-IN')
  });
  write(KEYS.REVIEWS, reviews);
  document.getElementById('reviewModal').classList.remove('open');
  e.target.reset();
  renderReviews();
  showToast('Thank you for your review!');
};

document.getElementById('contactForm').onsubmit = (e) => {
  e.preventDefault();
  const msgs = read(KEYS.MESSAGES, []);
  msgs.unshift({
    name: document.getElementById('cName').value.trim(),
    email: document.getElementById('cEmail').value.trim(),
    message: document.getElementById('cMsg').value.trim(),
    date: new Date().toLocaleDateString('en-IN')
  });
  write(KEYS.MESSAGES, msgs);
  document.getElementById('contactModal').classList.remove('open');
  e.target.reset();
  showToast('Message sent to owner');
};

renderCategories();
renderMenu();
renderTray();
renderReviews();
