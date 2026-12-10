import { calculateCartDiscounts, syncBackendPromotions } from './discount-utils.js';
const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api';

/* =========================
   SmartBite Checkout
========================= */

// Check Student login status
const isLoggedIn =
  localStorage.getItem('smartbiteStudentLoggedIn') === 'true';

let currentUser = null;

const currentStudent = JSON.parse(
  localStorage.getItem('smartbiteStudentUser') || 'null'
);

const CART_KEY = currentStudent
  ? `smartbiteCart_${currentStudent.userId}`
  : null;

try {
  currentUser = JSON.parse(
    localStorage.getItem('smartbiteStudentUser') || 'null'
  );
} catch (error) {
  console.error('Unable to read student profile:', error);
}

// Require a logged-in customer
if (
  !isLoggedIn ||
  !currentUser ||
  currentUser.role !== 'customer'
) {
  alert('Please log in with your campus account first.');
  window.location.replace('index.html');
}
// Load saved cart
function loadCheckoutCart() {
  try {
    const savedCart = JSON.parse(
      localStorage.getItem(CART_KEY) || '[]'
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
   SmartBite Points Redemption
========================= */

const POINTS_PER_RM = 50;

// Always retrieve the latest reward balance from Java backend.
let availableRewardPoints = 0;

async function loadAvailableRewardPoints() {
  if (!currentUser?.userId) {
    availableRewardPoints = 0;
    return;
  }

  try {
    const response = await fetch(
      `${API_BASE_URL}/rewards/${encodeURIComponent(currentUser.userId)}`,
      { cache: 'no-store' }
    );

    const result = await response.json();

    if (!response.ok || !result.success) {
      throw new Error(
        result.message || 'Unable to retrieve reward points.'
      );
    }

    availableRewardPoints = Math.max(
      0,
      Number(result.points) || 0
    );

  } catch (error) {
    console.error('Unable to load backend reward points:', error);
    availableRewardPoints = 0;
  }
}

function getAvailableRewardPoints() {
  return availableRewardPoints;
}

// Calculate automatic points redemption
function calculatePointsRedemption(totals) {
  const toggle = document.getElementById('use-reward-points');

  const availablePoints = getAvailableRewardPoints();

  if (!toggle?.checked || availablePoints <= 0) {
    return {
      availablePoints,
      redeemedPoints: 0,
      discount: 0
    };
  }

  // Do not allow points discount to exceed the order total
  const maxRedeemablePoints = Math.floor(
    Math.max(0, totals.total) * POINTS_PER_RM + 0.000001
  );

  const redeemedPoints = Math.min(
    availablePoints,
    maxRedeemablePoints
  );

  return {
    availablePoints,
    redeemedPoints,
    discount: redeemedPoints / POINTS_PER_RM
  };
}

// Display available points
function displayAvailableRewardPoints() {
  const balanceElement = document.getElementById(
    'checkout-points-balance'
  );

  const toggle = document.getElementById('use-reward-points');

  if (!balanceElement || !toggle) return;

  const availablePoints = getAvailableRewardPoints();

  balanceElement.textContent =
    `${availablePoints} points available`;

  toggle.disabled = availablePoints <= 0;

  if (availablePoints <= 0) {
    toggle.checked = false;
  }
}

// Update points discount when the switch changes
document
  .getElementById('use-reward-points')
  ?.addEventListener('change', updateCheckoutSummary);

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
  const points = calculatePointsRedemption(totals);

  document.getElementById('checkout-subtotal').textContent =
    formatRM(totals.subtotal);

  document.getElementById('checkout-addons').textContent =
    formatRM(totals.addOns);

  document.getElementById('checkout-discounts').textContent =
    `-${formatRM(totals.discountTotal)}`;

  document.getElementById('checkout-points-discount').textContent =
    `-${formatRM(points.discount)}`;

  document.getElementById('checkout-total').textContent =
    formatRM(Math.max(0, totals.total - points.discount));

  const button = document.getElementById(
    'continue-to-pickup'
  );

  if (button) {
    button.disabled = cart.length === 0;
  }

  const promotionContainer = document.getElementById(
    'checkout-active-promotions'
  );

  if (promotionContainer) {
    promotionContainer.innerHTML =
      totals.appliedPromotions.map(promotion => `
        <div class="cart-promotion-message">✓ ${escapeHTML(promotion)}</div>
      `).join('');
  }
}
/* =========================
   Promotion Congratulations Popup
========================= */

function showPromotionCongratulations(totals) {
  // Only show when a discount has actually been applied
  if (
    totals.discountTotal <= 0 ||
    !totals.appliedPromotions ||
    totals.appliedPromotions.length === 0
  ) {
    return;
  }

  // Create a unique signature for this cart and its promotions
  const signatureData = JSON.stringify({
    items: cart.map(item => ({
      id: item.id,
      quantity: item.quantity,
      customizations: item.customizations || {}
    })),
    promotions: totals.appliedPromotions,
    discountTotal: totals.discountTotal
  });

  // Generate a simple hash for the signature
  let hash = 0;

  for (let i = 0; i < signatureData.length; i++) {
    hash = (hash * 31 + signatureData.charCodeAt(i)) | 0;
  }

  const popupSeenKey = `smartbitePromoPopupSeen_${Math.abs(hash)}`;

  // Do not show the same popup again after refreshing
  if (localStorage.getItem(popupSeenKey) === 'true') {
    return;
  }

  // Save that this promotion popup has been shown
  localStorage.setItem(popupSeenKey, 'true');

  // Remove an existing popup if there is one
  document.getElementById('promotion-congratulations-modal')?.remove();

  const promotionMessages = totals.appliedPromotions
    .map(promotion => `
      <div class="congratulations-promotion-item">
        <span class="congratulations-check">✓</span>
        <span>${escapeHTML(promotion)}</span>
      </div>
    `)
    .join('');

  const modal = document.createElement('div');

  modal.id = 'promotion-congratulations-modal';
  modal.className = 'promotion-congratulations-overlay';

  modal.innerHTML = `
    <div
      class="promotion-congratulations-card"
      role="dialog"
      aria-modal="true"
      aria-labelledby="promotion-congratulations-title"
    >
      <div class="congratulations-icon">🎉</div>

      <p class="congratulations-kicker">
        SPECIAL OFFER UNLOCKED
      </p>

      <h2 id="promotion-congratulations-title">
        Congratulations!
      </h2>

      <p class="congratulations-description">
        Great news! You've unlocked the following promotions.
      </p>

      <div class="congratulations-promotion-list">
        ${promotionMessages}
      </div>

      <div class="congratulations-savings">
        <span>Total Savings</span>
        <strong>${formatRM(totals.discountTotal)}</strong>
      </div>

      <button
        type="button"
        id="close-promotion-congratulations"
      >
        Awesome!
      </button>
    </div>
  `;

  document.body.appendChild(modal);

  function closePopup() {
    modal.remove();
  }

  document
    .getElementById('close-promotion-congratulations')
    ?.addEventListener('click', closePopup);

  // Close when clicking outside the popup
  modal.addEventListener('click', event => {
    if (event.target === modal) {
      closePopup();
    }
  });

  // Close with Escape key
  function handleEscape(event) {
    if (event.key === 'Escape') {
      closePopup();
      document.removeEventListener('keydown', handleEscape);
    }
  }

  document.addEventListener('keydown', handleEscape);
}
/* =========================
   Continue to Pickup
========================= */

/* =========================
   Continue to Pickup
========================= */

document
  .getElementById('continue-to-pickup')
  ?.addEventListener('click', async () => {

    if (cart.length === 0) {
      alert('Your cart is empty.');
      return;
    }

    const button = document.getElementById(
      'continue-to-pickup'
    );

    button.disabled = true;
    button.textContent = 'Checking food availability...';

    try {
      const response = await fetch(
        `${API_BASE_URL}/foods`,
        { cache: 'no-store' }
      );

      if (!response.ok) {
        throw new Error('Unable to check food availability.');
      }

      const backendFoods = await response.json();

      if (!Array.isArray(backendFoods)) {
        throw new Error('Invalid food data from backend.');
      }

      const unavailableItems = [];

      cart.forEach(item => {
        const food = backendFoods.find(food => {
          return String(food.foodId) === String(item.foodId);
        });

        if (
          !food ||
          food.available !== true ||
          food.manualAvailable !== true ||
          food.stockAvailable !== true
        ) {
          unavailableItems.push(item.name);
        } else {
          // Refresh cart information using backend data
          item.name = food.name;
          item.price = Number(food.price);
          item.category = food.category;
        }
      });

      if (unavailableItems.length > 0) {
        localStorage.setItem(
          CART_KEY,
          JSON.stringify(cart)
        );

        alert(
          'These food items are no longer available:\n\n' +
          unavailableItems.join('\n') +
          '\n\nPlease remove them from your cart before continuing.'
        );

        window.location.reload();
        return;
      }

      // Save refreshed cart information
      localStorage.setItem(
        CART_KEY,
        JSON.stringify(cart)
      );

      const paymentMethod = 'counter';

      await syncBackendPromotions();
      const totals = calculateCheckoutTotals();
      const points = calculatePointsRedemption(totals);

      const finalTotal = Math.max(
        0,
        totals.total - points.discount
      );

      const orderDraft = {
        customer: currentUser,
        items: cart,
        paymentMethod,
        subtotal: totals.subtotal,
        addOns: totals.addOns,
        discountTotal: totals.discountTotal,
        appliedPromotions: totals.appliedPromotions,
        pointsEnabled: points.redeemedPoints > 0,
        redeemedPoints: points.redeemedPoints,
        pointsDiscount: points.discount,
        total: finalTotal,
        createdAt: new Date().toISOString()
      };

      localStorage.setItem(
        'smartbiteOrderDraft',
        JSON.stringify(orderDraft)
      );

      window.location.href = 'pickup-time.html';

    } catch (error) {
      console.error('Checkout validation failed:', error);

      alert(
        'Unable to check food availability. Please try again.'
      );

    } finally {
      button.disabled = false;
      button.textContent = 'Continue to Pickup';
    }
  });

/* Initial Display */

async function initializeCheckout() {
  try {
    await syncBackendPromotions();
  } catch (error) {
    console.error('Using cached promotions:', error);
  }


  // Get the same points balance used by Profile.
  await loadAvailableRewardPoints();

  displayCustomerInformation();
  renderCheckoutItems();
  displayAvailableRewardPoints();
  updateCheckoutSummary();

  const initialTotals = calculateCheckoutTotals();
  showPromotionCongratulations(initialTotals);
}

initializeCheckout();