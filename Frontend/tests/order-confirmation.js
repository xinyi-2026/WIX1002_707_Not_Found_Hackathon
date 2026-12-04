const [html, source] = await Promise.all([
  fetch('../order-confirmation.html').then(response => response.text()),
  fetch('../src/order-confirmation.js').then(response => response.text())
]);
const template = new DOMParser().parseFromString(html, 'text/html');
const draft = {
  pickupConfirmed: true,
  pickup: { slotId: 'TEST-SLOT', date: '2026-12-05', window: '12:00-12:15' },
  items: [
    { id: 2, foodId: 'F002', name: 'Nasi Lemak', category: 'Rice', price: 7.5, quantity: 1 },
    { id: 12, foodId: 'F012', name: 'Iced Milo', category: 'Drinks', price: 3.5, quantity: 1 }
  ],
  subtotal: 11, addOns: 0, discountTotal: 1.5, total: 9.5, paymentMethod: 'counter'
};
const settle = () => new Promise(resolve => setTimeout(resolve, 0));
const check = (condition, message) => { if (!condition) throw new Error(message); };
let fixture;
function setup(fetchResult, existingOrder = false) {
  fixture?.frame.remove();
  const frame = document.createElement('iframe');
  frame.hidden = true;
  document.body.appendChild(frame);
  const win = frame.contentWindow;
  const doc = win.document;
  const order = { ...draft, ...(existingOrder ? { orderId: 'SAVED', queueNumber: 'Q001' } : {}) };
  const storage = new Map([
    ['smartbiteStudentLoggedIn', 'true'],
    ['smartbiteStudentUser', JSON.stringify({ userId: 'U001', campusId: 'TEST', fullName: 'Test Customer', role: 'customer' })],
    ['smartbiteOrderDraft', JSON.stringify(order)],
    ['smartbiteCart_U001', JSON.stringify(order.items)],
    ['smartbiteOrders', JSON.stringify(existingOrder ? [order] : [])]
  ]);
  Object.defineProperty(win, 'localStorage', { value: {
    getItem: key => storage.get(key) ?? null,
    setItem: (key, value) => storage.set(key, String(value)),
    removeItem: key => storage.delete(key)
  } });
  const state = { frame, win, doc, storage, requests: 0 };
  win.fetch = async (url, options) => {
    state.requests++;
    state.payload = JSON.parse(options.body);
    return fetchResult();
  };
  doc.body.appendChild(doc.importNode(template.querySelector('main'), true));
  const style = doc.createElement('link');
  style.rel = 'stylesheet';
  style.href = '/src/order-confirmation.css';
  doc.head.appendChild(style);
  const script = doc.createElement('script');
  script.textContent = source;
  doc.body.appendChild(script);
  fixture = state;
  return state;
}
async function test(name, run) {
  const result = document.createElement('li');
  try {
    await run();
    result.textContent = 'PASS: ' + name;
  } catch (error) {
    result.textContent = 'FAIL: ' + name + ' — ' + error.message;
    result.dataset.failed = 'true';
    console.error(error);
  }
  document.getElementById('results').appendChild(result);
}

await test('Confirmation waits for backend success and displays the saved bundle total', async () => {
  let finish;
  const state = setup(() => new Promise(resolve => { finish = resolve; }));
  check(state.doc.querySelector('main').dataset.state === 'processing', 'Success was shown before order creation');
  check(JSON.parse(state.storage.get('smartbiteOrderDraft')).orderId === state.payload.orderId, 'Order ID was not saved before submission');
  finish({ ok: true, json: async () => ({ success: true, total: 9.5, promotionDiscount: 1.5, pointsDiscount: 0, earnedPoints: 9 }) });
  await settle();
  check(state.doc.querySelector('main').dataset.state === 'confirmed', 'Confirmed state not shown');
  check(state.doc.getElementById('confirmation-total').textContent === 'RM 9.50', 'Wrong discounted total');
  check(state.doc.getElementById('confirmation-discounts').textContent === '-RM 1.50', 'Bundle saving missing');
  check(!state.storage.has('smartbiteCart_U001'), 'Successful order did not clear the cart');
});

await test('Network failure preserves the cart and does not claim an order was confirmed', async () => {
  const state = setup(() => { throw new Error('Network unavailable'); });
  await settle();
  check(state.doc.querySelector('main').dataset.state === 'error', 'Error state missing');
  check(state.doc.getElementById('confirmation-message').textContent.includes('Check My Orders'), 'Missing recovery guidance');
  check(state.storage.has('smartbiteCart_U001'), 'Failed request cleared the cart');
});

await test('An already saved order is displayed without creating another order', async () => {
  const state = setup(() => { throw new Error('Should not submit twice'); }, true);
  await settle();
  check(state.requests === 0, 'Existing order was submitted again');
  check(state.doc.querySelector('main').dataset.state === 'confirmed', 'Saved order not displayed');
});

await test('Stock rejection shows the food-specific message and keeps checkout recoverable', async () => {
  const message = 'Not enough stock for Nasi Lemak. Please reduce the quantity or choose another food.';
  const state = setup(() => ({ ok: false, json: async () => ({ success: false, message }) }));
  await settle();
  check(state.doc.querySelector('main').dataset.state === 'error', 'Rejected order still appears confirmed');
  check(state.doc.getElementById('confirmation-message').textContent === message, 'Backend stock message was lost');
  check(state.doc.getElementById('confirmation-title').textContent === 'Unable to Place Your Order', 'False success heading');
  check(!state.doc.getElementById('review-checkout').hidden, 'Checkout recovery link missing');
  check(state.storage.has('smartbiteCart_U001'), 'Rejected order cleared the cart');
  check(JSON.parse(state.storage.get('smartbiteOrders')).length === 0, 'Rejected order saved locally');
});

const failures = document.querySelectorAll('[data-failed]').length;
document.getElementById('status').textContent = `${4 - failures}/4 passed`;
document.title = `${failures ? 'FAIL' : 'PASS'}: Order confirmation tests`;
// Show the actual failed-order layout below the test results for visual inspection.
fixture.frame.hidden = false;
fixture.frame.title = 'Out-of-stock order preview';
fixture.frame.style.cssText = 'width:100%;height:650px;border:1px solid #ddd';
