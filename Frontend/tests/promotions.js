// Open /tests/promotions.html on the Vite dev server to run these regressions.
// Exercise the real form, event handlers, save payloads and cart calculations.
const [pageHTML, dashboardJS, discountsJS] = await Promise.all([
  fetch('../staff-dashboard.html').then(response => response.text()),
  fetch('../src/staff-dashboard.js').then(response => response.text()),
  fetch('../src/discount-utils.js').then(response => response.text())
]);
const sourceDocument = new DOMParser().parseFromString(pageHTML, 'text/html');
const managerJS = dashboardJS.slice(
  dashboardJS.indexOf('(() => {', dashboardJS.indexOf('SmartBite Discount Manager')),
  dashboardJS.indexOf('// Staff Sidebar Toggle')
);
const menu = [
  { id: 2, foodId: 'F002', name: 'Nasi Lemak', price: 7.5 },
  { id: 5, foodId: 'F005', name: 'Char Kuey Teow', price: 9.5 },
  { id: 12, foodId: 'F012', name: 'Iced Milo', price: 3.5 }
];
const suggestions = [
  { discountType: 'item', targetFood: 'Char Kuey Teow', discountValue: 15, title: 'Slow-Moving Food Promotion', tag: 'Food Discount', badge: '15% OFF' },
  { discountType: 'bundle', targetFood: 'Nasi Lemak+Iced Milo', discountValue: 1.5, title: 'Smart Bundle Recommendation', tag: 'Bundle Deal', badge: 'RM 1.50 OFF' },
  { discountType: 'percentage', targetFood: 'ALL', discountValue: 10, minSpend: 20, title: 'Order Value Promotion', tag: 'Order Discount', badge: '10% OFF' }
];
const key = 'smartbiteActivePromotions';
const clone = value => JSON.parse(JSON.stringify(value));
function assert(condition, message) {
  if (!condition) throw new Error(message);
}
function equal(actual, expected, message) {
  assert(JSON.stringify(actual) === JSON.stringify(expected), `${message}: ${JSON.stringify(actual)} != ${JSON.stringify(expected)}`);
}
async function settle() {
  await new Promise(resolve => setTimeout(resolve, 0));
}
let fixture;
async function setup(initial = []) {
  fixture?.frame.remove();
  const frame = document.createElement('iframe');
  frame.hidden = true;
  document.body.appendChild(frame);
  const win = frame.contentWindow;
  const doc = win.document;
  const storage = new Map();
  Object.defineProperty(win, 'localStorage', { value: {
    getItem: name => storage.get(name) ?? null,
    setItem: (name, value) => storage.set(name, String(value))
  } });
  const state = { frame, win, doc, server: clone(initial), puts: [], alerts: [], fail: false, suggestions: clone(suggestions) };
  win.alert = message => state.alerts.push(message);
  win.confirm = () => true;
  win.fetch = async (url, options = {}) => {
    if (options.method === 'PUT') {
      const body = JSON.parse(options.body);
      state.puts.push(body.promotions);
      if (state.fail) return { ok: false, text: async () => 'Simulated save rejection' };
      state.server = clone(body.promotions);
      return { ok: true };
    }
    const result = url.endsWith('/ai/promotions')
      ? { success: true, promotions: clone(state.suggestions) }
      : clone(state.server);
    return { ok: true, json: async () => result };
  };
  for (const selector of ['#discount-recommendation-grid', '#active-promotions-list', '#run-smart-promo-btn', '.custom-promotion-section']) {
    doc.body.appendChild(doc.importNode(sourceDocument.querySelector(selector), true));
  }
  const script = doc.createElement('script');
  script.textContent = `let vendorMenuItems = ${JSON.stringify(menu)};
    function escapeFoodHTML(value) {
      const node = document.createElement('span');
      node.textContent = String(value ?? '');
      return node.innerHTML;
    }
    ${discountsJS.replace(/^export /gm, '')}
    ${managerJS}`;
  doc.body.appendChild(script);
  await settle();
  state.el = id => doc.getElementById(id);
  state.change = (id, value) => {
    state.el(id).value = value;
    state.el(id).dispatchEvent(new win.Event('change', { bubbles: true }));
  };
  state.promotions = () => JSON.parse(win.localStorage.getItem(key) || '[]');
  state.submit = async () => {
    state.el('custom-promotion-form').dispatchEvent(new win.Event('submit', { bubbles: true, cancelable: true }));
    await settle();
  };
  fixture = state;
  return state;
}
function fillBundle(state, second = 'F012', price = '9.90') {
  state.change('custom-promo-category', 'Bundle Deal');
  state.el('custom-promo-name').value = 'Lunch combo';
  state.change('custom-promo-food', 'F002');
  state.change('custom-promo-second-food', second);
  state.el('custom-promo-value').value = price;
}
async function test(name, run) {
  const row = document.createElement('li');
  try {
    await run();
    row.textContent = `PASS: ${name}`;
  } catch (error) {
    row.textContent = `FAIL: ${name} — ${error.message}`;
    row.dataset.failed = 'true';
    console.error(name, error);
  }
  document.getElementById('results').appendChild(row);
}

await test('Category and rule changes show the right fields and labels', async () => {
  const state = await setup();
  assert(state.el('custom-promo-food-group').hidden, 'Food selector should start hidden');
  state.change('custom-promo-category', 'Bundle Deal');
  equal(state.el('custom-promo-type').value, 'bundle', 'Bundle category selects bundle rule');
  assert(!state.el('custom-promo-second-food-group').hidden, 'Second selector is shown');
  assert(state.el('custom-promo-second-food').required, 'Second food is required');
  equal(state.doc.querySelector('label[for="custom-promo-value"]').textContent, 'Bundle Price (RM)', 'Bundle value is a price');
  state.change('custom-promo-type', 'item');
  assert(state.el('custom-promo-second-food-group').hidden, 'Second selector hides for item discounts');
  assert(!state.el('custom-promo-second-food').required, 'Hidden selector is not required');
  equal(state.doc.querySelector('label[for="custom-promo-value"]').textContent, 'Food Discount Percentage (%)', 'Item label updates');
  state.change('custom-promo-type', 'percentage');
  equal(state.el('custom-promo-food').value, 'ALL', 'Order applies to all foods');
  assert(state.el('custom-promo-food').disabled, 'Order food selector is disabled');
  equal(state.el('custom-promo-category').value, 'Order Discount', 'Rule synchronizes standard category');
});

await test('Food selections survive focus and duplicate bundle choices are blocked', async () => {
  const state = await setup();
  fillBundle(state);
  state.el('custom-promo-food').dispatchEvent(new state.win.Event('focus'));
  state.el('custom-promo-second-food').dispatchEvent(new state.win.Event('focus'));
  equal([state.el('custom-promo-food').value, state.el('custom-promo-second-food').value], ['F002', 'F012'], 'Selected foods remain unchanged');
  assert(Array.from(state.el('custom-promo-second-food').options).find(option => option.value === 'F002').disabled, 'Duplicate choice disabled');
  state.change('custom-promo-food', 'F012');
  equal(state.el('custom-promo-second-food').value, '', 'Conflicting second food clears');
  await state.submit();
  equal(state.puts.length, 0, 'Incomplete bundle cannot save');
});

await test('Creating a bundle saves both food IDs and applies the price at checkout', async () => {
  const state = await setup();
  fillBundle(state);
  await state.submit();
  const saved = state.server[0];
  equal([saved.type, saved.itemIds, saved.bundlePrice, saved.percent], ['bundle', 'F002,F012', 9.9, 0], 'Backend bundle payload');
  equal(state.promotions()[0].itemIds, [2, 12], 'Frontend uses numeric menu IDs');
  assert(state.el('active-promotions-list').textContent.includes('Nasi Lemak + Iced Milo'), 'Card lists both foods');
  const cart = state.win.calculateCartDiscounts([
    { id: 2, price: 7.5, quantity: 1 }, { id: 12, price: 3.5, quantity: 1 }
  ]);
  equal([cart.bundleDiscount, cart.total], [1.1, 9.9], 'Bundle saving applies immediately');
  equal(state.win.calculateCartDiscounts([{ id: 2, price: 7.5, quantity: 1 }]).bundleDiscount, 0, 'Bundle needs both foods in the cart');
});

await test('Editing a saved bundle restores both foods, price and dates', async () => {
  const state = await setup([{ id: 'custom-existing', name: 'Existing combo', type: 'bundle', itemIds: 'F002,F012', bundlePrice: 9.9, percent: 0, active: false, startDate: '2026-12-01', endDate: '2026-12-08' }]);
  state.doc.querySelector('[data-edit-promo]').click();
  equal([state.el('custom-promo-type').value, state.el('custom-promo-food').value, state.el('custom-promo-second-food').value], ['bundle', 'F002', 'F012'], 'Edit restores rule and both foods');
  equal(Number(state.el('custom-promo-value').value), 9.9, 'Edit restores bundle price');
  equal(state.el('custom-promo-start').value, '2026-12-01', 'Edit restores dates');
  state.change('custom-promo-second-food', 'F005');
  state.el('custom-promo-value').value = '15';
  await state.submit();
  equal(state.server.length, 1, 'Edit updates existing promotion');
  equal([state.server[0].itemIds, state.server[0].bundlePrice, state.server[0].active], ['F002,F005', 15, false], 'Edit preserves active state and saves both foods');
});

await test('Invalid bundle prices and duplicate foods cannot save', async () => {
  const state = await setup();
  fillBundle(state, 'F012', '11');
  await state.submit();
  equal(state.puts.length, 0, 'Full regular price is rejected');
  state.el('custom-promo-value').value = '9';
  state.el('custom-promo-second-food').value = 'F002';
  await state.submit();
  equal(state.puts.length, 0, 'Duplicate foods are rejected on submit');
});

await test('Changing a bundle to another rule removes stale bundle data', async () => {
  const state = await setup([{ id: 'custom-existing', name: 'Combo', type: 'bundle', itemIds: 'F002,F012', bundlePrice: 9.9, active: true }]);
  state.doc.querySelector('[data-edit-promo]').click();
  state.change('custom-promo-type', 'item');
  state.el('custom-promo-value').value = '12';
  await state.submit();
  equal([state.server[0].type, state.server[0].itemId, state.server[0].itemIds, state.server[0].bundlePrice], ['item', 'F002', '', 0], 'Stale bundle rules removed');
});

await test('Custom category names can be created and edited', async () => {
  const state = await setup();
  fillBundle(state);
  state.change('custom-promo-category', 'custom');
  state.el('custom-promo-category-name').value = 'Exam Week';
  await state.submit();
  equal(state.server[0].category, 'Exam Week', 'Custom category saved');
  state.doc.querySelector('[data-edit-promo]').click();
  equal([state.el('custom-promo-category').value, state.el('custom-promo-category-name').value], ['custom', 'Exam Week'], 'Custom category restored');
});

await test('All Foods remains available for food percentage discounts', async () => {
  const state = await setup();
  state.change('custom-promo-category', 'Food Discount');
  state.el('custom-promo-name').value = 'Menu-wide special';
  state.change('custom-promo-food', 'ALL');
  state.el('custom-promo-value').value = '10';
  await state.submit();
  equal([state.server[0].type, state.server[0].itemId], ['item', 'ALL'], 'All Foods item rule is preserved');
  state.doc.querySelector('[data-edit-promo]').click();
  equal(state.el('custom-promo-food').value, 'ALL', 'All Foods restored for editing');
});

await test('Failed save retains form values and does not announce success', async () => {
  const state = await setup();
  fillBundle(state);
  state.fail = true;
  await state.submit();
  equal(state.promotions().length, 0, 'Rejected save does not change active promotions');
  equal(state.el('custom-promo-name').value, 'Lunch combo', 'Failed save keeps form');
  assert(!state.el('custom-promo-submit').disabled, 'Can retry a failed save');
  assert(!state.alerts.some(message => /successfully/.test(message)), 'No false success alert');
});

for (const [index, expectedDiscount] of [[0, 1.43], [1, 1.5], [2, 2.85]]) {
  await test(`Recommendation ${index + 1} activates, persists, discounts checkout and deactivates after refresh`, async () => {
    const state = await setup();
    state.el('run-smart-promo-btn').click();
    await settle();
    let button = state.doc.querySelectorAll('[data-toggle-promo]')[index];
    button.click();
    await settle();
    equal(state.server.length, 1, 'Activation saves a real backend rule');
    assert(state.server[0].active, 'Backend rule active');
    const items = index === 0 ? [{ id: 5, price: 9.5, quantity: 1 }]
      : index === 1 ? [{ id: 2, price: 7.5, quantity: 1 }, { id: 12, price: 3.5, quantity: 1 }]
      : [{ id: 5, price: 9.5, quantity: 3 }];
    equal(state.win.calculateCartDiscounts(items).discountTotal, expectedDiscount, 'Activated rule discounts checkout');
    if (index === 2) equal(state.win.calculateCartDiscounts([{ id: 5, price: 9.5, quantity: 1 }]).discountTotal, 0, 'Order minimum spend enforced');
    state.el('run-smart-promo-btn').click();
    await settle();
    button = state.doc.querySelectorAll('[data-toggle-promo]')[index];
    assert(button.textContent.includes('Deactivate'), 'Refresh preserves active state');
    button.click();
    await settle();
    assert(!state.server[0].active, 'Deactivation persisted');
    equal(state.win.calculateCartDiscounts(items).discountTotal, 0, 'Deactivation removes discount');
  });
}

await test('Refreshed recommendations with new rules do not appear already active', async () => {
  const state = await setup();
  state.doc.querySelector('[data-toggle-promo]').click();
  await settle();
  const originalId = state.server[0].id;
  state.suggestions[0].targetFood = 'Nasi Lemak';
  state.el('run-smart-promo-btn').click();
  await settle();
  const refreshed = state.doc.querySelector('[data-toggle-promo]');
  assert(refreshed.dataset.togglePromo !== originalId, 'Different food has a different identity');
  assert(refreshed.textContent.includes('Activate Discount'), 'New rules are inactive');
});

await test('Recommendation save failures do not switch the card to active', async () => {
  const state = await setup();
  state.fail = true;
  state.doc.querySelector('[data-toggle-promo]').click();
  await settle();
  equal(state.promotions().length, 0, 'Failed activation does not change storage');
  assert(state.doc.querySelector('[data-toggle-promo]').textContent.includes('Activate Discount'), 'Card remains inactive');
});

fixture?.frame.remove();
const failed = document.querySelectorAll('[data-failed]').length;
const total = document.querySelectorAll('#results li').length;
document.getElementById('status').textContent = `${total - failed}/${total} passed`;
document.title = `${failed ? 'FAIL' : 'PASS'}: Promotion regression tests`;
