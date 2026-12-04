const [html, homeJS, discountsJS] = await Promise.all([
  fetch('../home.html').then(response => response.text()),
  fetch('../src/home.js').then(response => response.text()),
  fetch('../src/discount-utils.js').then(response => response.text())
]);
const template = new DOMParser().parseFromString(html, 'text/html');
const homeSource = homeJS
  .replace(/^import\s*\{[\s\S]*?\}\s*from\s*['"][^'"]+['"];?/m, '')
  .replace(/^import\s+['"][^'"]+['"];?/gm, '');
const clone = value => JSON.parse(JSON.stringify(value));
const foods = [
  { foodId: 'F002', name: 'Nasi Lemak', available: false, manualAvailable: true, stockAvailable: false },
  { foodId: 'F009', name: 'French Fries', available: true, manualAvailable: true, stockAvailable: true },
  { foodId: 'F012', name: 'Iced Milo', available: true, manualAvailable: true, stockAvailable: true }
];
// Matches the reported case: seven activated vouchers, with two bundles
// temporarily unavailable because both contain Nasi Lemak.
const promotions = [
  { id: 'order-10', name: '10% OFF Orders Above RM 20', type: 'order', percent: 10, minSpend: 20, active: true },
  { id: 'special', name: 'Special Promotion', type: 'order', percent: 5, minSpend: 30, active: true },
  { id: 'merdeka', name: 'Merdeka Discount', type: 'order', percent: 10, active: true },
  { id: 'fries', name: 'French Fries 15% OFF', type: 'item', itemId: 'F009', percent: 15, active: true },
  { id: 'bundle', name: 'Nasi Lemak + Iced Milo Bundle', type: 'bundle', itemIds: 'F002,F012', bundlePrice: 9.9, active: true },
  { id: 'ai-bundle', name: 'Smart Bundle Recommendation', type: 'bundle', itemIds: 'F002,F012', bundlePrice: 9.9, active: true },
  { id: 'order-value', name: 'Order Value Promotion', type: 'order', percent: 10, minSpend: 20, active: true },
  { id: 'inactive', name: 'Inactive promotion', type: 'order', percent: 15, active: false }
];
const settle = () => new Promise(resolve => setTimeout(resolve, 0));
const check = (condition, message) => { if (!condition) throw new Error(message); };
let fixture;
async function setup(initialPromotions = promotions, initialFoods = foods) {
  fixture?.frame.remove();
  const frame = document.createElement('iframe');
  frame.hidden = true;
  document.body.appendChild(frame);
  const win = frame.contentWindow;
  const doc = win.document;
  const storage = new Map();
  Object.defineProperty(win, 'localStorage', { value: {
    getItem: key => storage.get(key) ?? null,
    setItem: (key, value) => storage.set(key, String(value))
  } });
  const state = { frame, win, doc, foods: clone(initialFoods), promotions: clone(initialPromotions), fail: false };
  win.fetch = async url => ({
    ok: !state.fail,
    json: async () => clone(url.endsWith('/foods') ? state.foods : state.promotions)
  });
  doc.body.appendChild(doc.importNode(template.getElementById('promotions'), true));
  const script = doc.createElement('script');
  script.textContent = discountsJS.replace(/^export /gm, '') + '\n(() => {\n' + homeSource + '\n})();';
  doc.body.appendChild(script);
  state.cards = () => [...doc.querySelectorAll('.promotion-card')];
  state.summary = () => doc.getElementById('homepage-promotion-summary').textContent;
  state.refresh = async () => { win.dispatchEvent(new win.Event('focus')); await settle(); };
  await settle();
  fixture = state;
  return state;
}
async function test(name, run) {
  const row = document.createElement('li');
  try {
    await run();
    row.textContent = 'PASS: ' + name;
  } catch (error) {
    row.textContent = 'FAIL: ' + name + ' — ' + error.message;
    row.dataset.failed = 'true';
    console.error(error);
  }
  document.getElementById('results').appendChild(row);
}

await test('All seven active vouchers are shown, including both unavailable bundles', async () => {
  const state = await setup();
  check(state.cards().length === 7, 'Student should see seven activated vouchers');
  check(state.doc.querySelectorAll('[data-promotion-available="false"]').length === 2, 'Both unavailable bundles should be identified');
  check(state.summary() === '7 active vouchers · 5 available now · 2 temporarily unavailable', state.summary());
  for (const card of state.doc.querySelectorAll('[data-promotion-available="false"]')) {
    check(card.textContent.includes('Nasi Lemak currently unavailable'), 'Missing reason for unavailable bundle');
    check(card.querySelector('a').textContent.includes('View Foods'), 'Unavailable voucher should not claim Order Now');
  }
  check(!state.doc.querySelector('[data-promotion-id="inactive"]'), 'Inactive voucher should stay hidden');
});

await test('Restocking makes both bundles orderable without changing voucher activation', async () => {
  const state = await setup();
  Object.assign(state.foods[0], { available: true, stockAvailable: true });
  await state.refresh();
  check(state.cards().length === 7, 'Restock changed the number of vouchers');
  check(state.doc.querySelectorAll('[data-promotion-available="true"]').length === 7, 'Both bundles should be available');
  check(state.summary() === '7 active vouchers · 7 available now', state.summary());
  const bundle = state.doc.querySelector('[data-promotion-id="ai-bundle"]');
  check(bundle.querySelector('a').textContent.includes('Order Now'), 'Restocked bundle should be orderable');
  const destination = new URL(bundle.querySelector('a').getAttribute('href'), 'http://localhost/');
  check(destination.searchParams.get('items') === '2,12', 'Bundle link must target both foods');
});

await test('Staff deactivation refreshes the student voucher list', async () => {
  const state = await setup();
  state.promotions.find(promo => promo.id === 'ai-bundle').active = false;
  state.win.dispatchEvent(new state.win.StorageEvent('storage', { key: 'smartbiteActivePromotions' }));
  await settle();
  check(state.cards().length === 6, 'Deactivated voucher remains visible');
  check(!state.doc.querySelector('[data-promotion-id="ai-bundle"]'), 'Wrong voucher removed');
  check(state.summary().startsWith('6 active vouchers'), state.summary());
});

await test('All Foods discounts remain visible and use current menu availability', async () => {
  const state = await setup([{ id: 'all', name: 'All Foods Special', type: 'item', itemId: 'ALL', percent: 5, active: true }]);
  check(state.cards().length === 1, 'All Foods voucher was hidden');
  check(state.cards()[0].dataset.promotionAvailable === 'true', 'An available menu item should make All Foods usable');
  state.foods.forEach(food => { food.available = false; food.stockAvailable = false; });
  await state.refresh();
  check(state.cards().length === 1, 'Voucher disappeared when menu became unavailable');
  check(state.cards()[0].textContent.includes('No foods are currently available'), 'Missing menu availability explanation');
});

await test('Expired and future vouchers still respect their dates', async () => {
  const state = await setup([
    { ...promotions[0], id: 'expired', startDate: '2000-01-01', endDate: '2000-01-02' },
    { ...promotions[0], id: 'future', startDate: '2999-01-01', endDate: '2999-01-02' },
    promotions[1]
  ]);
  check(state.cards().length === 1, 'Scheduled dates should still be enforced');
  check(state.cards()[0].dataset.promotionId === 'special', 'Wrong date-eligible voucher shown');
});

await test('Removed menu items do not make an activated voucher disappear', async () => {
  const state = await setup([promotions[4]], [foods[2]]);
  check(state.cards().length === 1, 'Voucher for a removed food was hidden');
  check(state.cards()[0].dataset.promotionAvailable === 'false', 'Removed food cannot be ordered');
  check(state.cards()[0].textContent.includes('no longer on the menu'), 'Missing explanation for removed food');
});

await test('Empty and failed requests clear stale voucher counts', async () => {
  const state = await setup();
  state.promotions = [];
  await state.refresh();
  check(state.summary() === '', 'Empty list retained the previous active count');
  check(state.cards().length === 0, 'Empty list retained old vouchers');
  check(state.doc.body.textContent.includes('No active promotions'), 'Missing empty state');
  state.fail = true;
  await state.refresh();
  check(state.summary() === '', 'API failure retained a stale count');
  check(state.doc.body.textContent.includes('Unable to load promotions'), 'Missing API failure state');
});

fixture?.frame.remove();
const failures = document.querySelectorAll('[data-failed]').length;
document.getElementById('status').textContent = `${7 - failures}/7 passed`;
document.title = `${failures ? 'FAIL' : 'PASS'}: Student voucher tests`;
