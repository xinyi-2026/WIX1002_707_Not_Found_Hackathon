import { calculateCartDiscounts } from './discount-utils.js';
/* =========================
   SmartBite Checkout
========================= */

// Check login status
const isLoggedIn =
  localStorage.getItem('smartbiteLoggedIn') === 'true';

let currentUser = null;

try {
  currentUser = JSON.parse(
    localStorage.getItem('smartbiteUser') || 'null'
  );
} catch (error) {
  console.error('Unable to read user profile:', error);
}

// Require a logged-in student
if (
  !isLoggedIn ||
  !currentUser ||
  currentUser.role !== 'student'
) {
  alert('Please log in with your student account first.');
  window.location.replace('index.html');
}

// Load saved cart
function loadCheckoutCart() {
  try {
    const savedCart = JSON.parse(
      localStorage.getItem('smartbiteCart') || '[]'
    );

    return Array.isArray(savedCart) ? savedCart : [];
  } catch (error) {
    console.error('Unable to load cart:', error);
    return [];
  }
}

const cart = loadCheckoutCart();

// Format RM
function formatRM(amount) {
  return `RM ${amount.toFixed(2)}`;
}

// Escape text
function escapeHTML(value) {
  return String(value ?? '').replace(/[&<>"']/g, (character) => ({
    '&': '&amp;',
    '<': '&lt;',
    '>': '&gt;',
    '"': '&quot;',
    "'": '&#39;'
  })[character]);
}

/* =========================
   Auto-fill Customer Details
========================= */

function displayCustomerInformation() {
  if (!currentUser) return;

  const fields = {
    'customer-name': currentUser.fullName,
    'customer-campus-id': currentUser.campusId,
    'customer-email': currentUser.email
  };

  Object.entries(fields).forEach(([id, value]) => {
    const input = document.getElementById(id);

    if (input) {
      input.value = value || '';
      input.readOnly = true;
    }
  });
}

/* =========================
   Add-on Pricing
========================= */

function getCheckoutAddOnPrice(item) {
  const options = item.customizations || {};

  const priceRules = {
    Rice: {
      ricePortion: { extra: 1.5 },
      addEgg: { yes: 1.0 }
    },

    Noodles: {
      noodlePortion: { extra: 1.5 },
      addEgg: { yes: 1.0 }
    },

    Snacks: {
      sauce: { extra: 0.5 },
      portion: { extra: 2.0 }
    },

    Drinks: {}
  };

  const rules = priceRules[item.category] || {};

  return Object.entries(options).reduce(
    (total, [key, value]) => {
      return total + (rules[key]?.[value] || 0);
    },
    0
  );
}

/* =========================
   Customization Labels
========================= */

function getCustomizationLabels(item) {
  const options = item.customizations || {};
  const labels = [];

  const labelMap = {
    ricePortion: {
      regular: 'Regular Rice',
      extra: 'Extra Rice'
    },
    noodlePortion: {
      regular: 'Regular Noodles',
      extra: 'Extra Noodles'
    },
    spiceLevel: {
      mild: 'Mild',
      medium: 'Medium',
      'extra-spicy': 'Extra Spicy'
    },
    addEgg: {
      no: 'No Extra Egg',
      yes: 'Add Egg'
    },
    sauce: {
      regular: 'Regular Sauce',
      extra: 'Extra Sauce'
    },
    portion: {
      regular: 'Regular Portion',
      extra: 'Extra Portion'
    },
    iceLevel: {
      normal: 'Normal Ice',
      less: 'Less Ice',
      none: 'No Ice'
    },
    sugarLevel: {
      normal: 'Normal Sugar',
      less: 'Less Sugar',
      none: 'No Sugar'
    }
  };

  Object.entries(options).forEach(([key, value]) => {
    const label = labelMap[key]?.[value];

    if (label) labels.push(label);
  });

  return labels;
}

/* =========================
   Calculate Order Total
========================= */

function calculateCheckoutTotals() {
  const addOns = cart.reduce(
    (total, item) =>
      total + getCheckoutAddOnPrice(item) * item.quantity,
    0
  );

  return calculateCartDiscounts(cart, addOns);
}

/* =========================
   Display Order Items
========================= */

function renderCheckoutItems() {
  const container = document.getElementById(
    'checkout-order-items'
  );

  if (!container) return;

  if (cart.length === 0) {
    container.innerHTML = `
      <p>Your cart is empty.</p>
    `;

    return;
  }

  container.innerHTML = cart.map((item) => {
    const addOnPrice = getCheckoutAddOnPrice(item);

    const lineTotal =
      (Number(item.price) + addOnPrice) * item.quantity;

    const customizations = getCustomizationLabels(item);

    return `
      <div class="checkout-order-item">

        <div>
          <strong>${escapeHTML(item.name)} × ${item.quantity}</strong>

          ${customizations.length > 0
            ? `<small>${customizations.map(escapeHTML).join(', ')}</small>`
            : ''
          }
        </div>

        <strong>${formatRM(lineTotal)}</strong>

      </div>
    `;
  }).join('');
}

/* =========================
   Update Summary
========================= */

function updateCheckoutSummary() {
  const totals = calculateCheckoutTotals();

  document.getElementById('checkout-subtotal').textContent =
    formatRM(totals.subtotal);

  document.getElementById('checkout-addons').textContent =
    formatRM(totals.addOns);

  document.getElementById('checkout-total').textContent =
    formatRM(totals.total);

  const button = document.getElementById(
    'continue-to-pickup'
  );

  if (button) {
    button.disabled = cart.length === 0;
  }
  document.getElementById('checkout-subtotal').textContent =
  formatRM(totals.subtotal);

document.getElementById('checkout-addons').textContent =
  formatRM(totals.addOns);

document.getElementById('checkout-discounts').textContent =
  `-${formatRM(totals.discountTotal)}`;

document.getElementById('checkout-total').textContent =
  formatRM(totals.total);

const promotionContainer = document.getElementById(
  'checkout-active-promotions'
);

if (promotionContainer) {
  promotionContainer.innerHTML =
    totals.appliedPromotions.map((promotion) => `
      <div class="cart-promotion-message">✓ ${promotion}</div>
    `).join('');
}
}

/* =========================
   Continue to Pickup
========================= */

document
  .getElementById('continue-to-pickup')
  ?.addEventListener('click', () => {

    if (cart.length === 0) {
      alert('Your cart is empty.');
      return;
    }

    const paymentMethod = document.querySelector(
      'input[name="payment-method"]:checked'
    )?.value;

    const totals = calculateCheckoutTotals();

    const orderDraft = {
  customer: currentUser,
  items: cart,
  paymentMethod,
  subtotal: totals.subtotal,
  addOns: totals.addOns,
  discountTotal: totals.discountTotal,
  appliedPromotions: totals.appliedPromotions,
  total: totals.total,
  createdAt: new Date().toISOString()
};

    localStorage.setItem(
      'smartbiteOrderDraft',
      JSON.stringify(orderDraft)
    );

    window.location.href = 'pickup-time.html';
  });

/* Initial Display */

displayCustomerInformation();
renderCheckoutItems();
updateCheckoutSummary();
