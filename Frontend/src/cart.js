import { calculateCartDiscounts, syncBackendPromotions } from './discount-utils.js';
/* =========================
   SmartBite Cart Page
========================= */

// Check Student login status
const isStudentLoggedIn =
  localStorage.getItem('smartbiteStudentLoggedIn') === 'true';

const currentStudent = JSON.parse(
  localStorage.getItem('smartbiteStudentUser') || 'null'
);

if (
  !isStudentLoggedIn ||
  !currentStudent ||
  currentStudent.role !== 'student'
) {
  alert('Please log in with your student account before accessing your cart.');
  window.location.replace('index.html');
}

const CART_KEY = `smartbiteCart_${currentStudent.userId}`;

// Load saved cart
function loadCart() {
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

let cart = loadCart();

// Save cart
function saveCart() {
  localStorage.setItem(CART_KEY, JSON.stringify(cart));
  updateCartNavCount();
}
/* =========================
   Update Navbar Cart Count
========================= */

function updateCartNavCount() {
  const countElement = document.querySelector('.cart-count');

  if (!countElement) return;

  const totalQuantity = cart.reduce((total, item) => {
    return total + Math.max(0, Number(item.quantity) || 0);
  }, 0);

  countElement.textContent = totalQuantity;
}

// Money format
function formatRM(amount) {
  return `RM ${amount.toFixed(2)}`;
}

// Escape dynamic text before inserting HTML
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
   Food Customization Options
========================= */

const customizationOptions = {

  Rice: [
    {
      key: 'ricePortion',
      label: 'Rice Portion',
      options: [
        { value: 'regular', label: 'Regular', price: 0 },
        { value: 'extra', label: 'Extra Rice (+ RM 1.50)', price: 1.5 }
      ]
    },
    {
      key: 'spiceLevel',
      label: 'Spice Level',
      options: [
        { value: 'mild', label: 'Mild', price: 0 },
        { value: 'medium', label: 'Medium', price: 0 },
        { value: 'extra-spicy', label: 'Extra Spicy', price: 0 }
      ]
    },
    {
      key: 'addEgg',
      label: 'Add Egg',
      options: [
        { value: 'no', label: 'No Extra Egg', price: 0 },
        { value: 'yes', label: 'Add Egg (+ RM 1.00)', price: 1 }
      ]
    }
  ],

  Noodles: [
    {
      key: 'noodlePortion',
      label: 'Noodle Portion',
      options: [
        { value: 'regular', label: 'Regular', price: 0 },
        { value: 'extra', label: 'Extra Noodles (+ RM 1.50)', price: 1.5 }
      ]
    },
    {
      key: 'spiceLevel',
      label: 'Spice Level',
      options: [
        { value: 'mild', label: 'Mild', price: 0 },
        { value: 'medium', label: 'Medium', price: 0 },
        { value: 'extra-spicy', label: 'Extra Spicy', price: 0 }
      ]
    },
    {
      key: 'addEgg',
      label: 'Add Egg',
      options: [
        { value: 'no', label: 'No Extra Egg', price: 0 },
        { value: 'yes', label: 'Add Egg (+ RM 1.00)', price: 1 }
      ]
    }
  ],

  Snacks: [
    {
      key: 'sauce',
      label: 'Sauce',
      options: [
        { value: 'regular', label: 'Regular Sauce', price: 0 },
        { value: 'extra', label: 'Extra Sauce (+ RM 0.50)', price: 0.5 }
      ]
    },
    {
      key: 'portion',
      label: 'Portion',
      options: [
        { value: 'regular', label: 'Regular', price: 0 },
        { value: 'extra', label: 'Extra Portion (+ RM 2.00)', price: 2 }
      ]
    }
  ],

  Drinks: [
    {
      key: 'iceLevel',
      label: 'Ice Level',
      options: [
        { value: 'normal', label: 'Normal Ice', price: 0 },
        { value: 'less', label: 'Less Ice', price: 0 },
        { value: 'none', label: 'No Ice', price: 0 }
      ]
    },
    {
      key: 'sugarLevel',
      label: 'Sugar Level',
      options: [
        { value: 'normal', label: 'Normal Sugar', price: 0 },
        { value: 'less', label: 'Less Sugar', price: 0 },
        { value: 'none', label: 'No Sugar', price: 0 }
      ]
    }
  ]

};

// Initialize default customizations
function initializeCustomizations(item) {
  const groups = customizationOptions[item.category] || [];

  if (!item.customizations || typeof item.customizations !== 'object') {
    item.customizations = {};
  }

  groups.forEach((group) => {
    if (!group.options.some(
      (option) => option.value === item.customizations[group.key]
    )) {
      item.customizations[group.key] = group.options[0].value;
    }
  });
}

cart.forEach(initializeCustomizations);
saveCart();

/* =========================
   Calculate Item Prices
========================= */

function getAddOnPrice(item) {
  const groups = customizationOptions[item.category] || [];

  return groups.reduce((total, group) => {
    const selectedValue = item.customizations[group.key];

    const selectedOption = group.options.find(
      (option) => option.value === selectedValue
    );

    return total + (selectedOption?.price || 0);
  }, 0);
}

function calculateFoodSubtotal() {
  return cart.reduce(
    (total, item) => total + Number(item.price) * item.quantity,
    0
  );
}

function calculateAddOnTotal() {
  return cart.reduce(
    (total, item) => total + getAddOnPrice(item) * item.quantity,
    0
  );
}

/* =========================
   Render Cart Items
========================= */

const cartPageItems = document.getElementById('cart-page-items');

function renderCartPage() {

  if (!cartPageItems) return;

  if (cart.length === 0) {
    cartPageItems.innerHTML = `
      <div class="empty-cart-page">
        <h2>Your cart is empty</h2>
        <p>Add something delicious from our food menu.</p>
        <a href="food-menu.html">Explore Food Menu</a>
      </div>
    `;
  } else {

    cartPageItems.innerHTML = cart.map((item) => {

      const groups = customizationOptions[item.category] || [];
      const addOnPrice = getAddOnPrice(item);
      const lineTotal = (Number(item.price) + addOnPrice) * item.quantity;

      const imageSheet =
  item.sheet === 'classic' ? 'classic' : 'expanded';
const foodImage = item.image
  ? `
      <img
        src="${escapeHTML(item.image)}"
        alt="${escapeHTML(item.name)}"
        style="width:100%; height:100%; object-fit:cover;"
      >
    `
  : `
      <div
        class="food-image--${imageSheet}"
        style="background-position: ${escapeHTML(item.position || '0% 0%')};"
      ></div>
    `;
      return `
  <article class="cart-page-item" data-item-id="${item.id}">

    <div
      class="cart-item-image"
      role="img"
      aria-label="${escapeHTML(item.name)}"
    >
      ${foodImage}
    </div>

    <div class="cart-item-details">

            <div class="cart-item-top">
              <div>
                <h3 class="cart-item-name">
                  ${escapeHTML(item.name)}
                </h3>

                <p class="cart-item-price">
                  Base Price: ${formatRM(Number(item.price))}
                </p>
              </div>

              <button
              class="remove-item-button"
              type="button"
              data-cart-action="remove"
              data-item-id="${item.id}"
              aria-label="Remove ${escapeHTML(item.name)}"
            >×</button>
            </div>

            <div class="cart-item-options">

              ${groups.map((group) => `
                <div class="customization-group">

                  <label>${escapeHTML(group.label)}</label>

                  <select
                    class="customization-select"
                    data-item-id="${item.id}"
                    data-option-key="${group.key}"
                  >

                    ${group.options.map((option) => `
                      <option
                        value="${option.value}"
                        ${item.customizations[group.key] === option.value ? 'selected' : ''}
                      >
                        ${escapeHTML(option.label)}
                      </option>
                    `).join('')}

                  </select>

                </div>
              `).join('')}

            </div>

            <div class="cart-item-bottom">

              <div class="quantity-controls">

                <button
                  type="button"
                  data-cart-action="decrease"
                  data-item-id="${item.id}"
                >−</button>

                <span>${item.quantity}</span>

                <button
                  type="button"
                  data-cart-action="increase"
                  data-item-id="${item.id}"
                >+</button>

              </div>

              <strong class="cart-item-line-total">
                ${formatRM(lineTotal)}
              </strong>

            </div>

          </div>

        </article>
      `;

    }).join('');

  }

  updateCartSummary();
}

/* =========================
   Update Order Summary
========================= */


function updateCartSummary() {

  const addOns = calculateAddOnTotal();

  const discountResult = calculateCartDiscounts(
    cart,
    addOns
  );

  document.getElementById('cart-page-subtotal').textContent =
    formatRM(discountResult.subtotal);

  document.getElementById('cart-page-addons').textContent =
    formatRM(discountResult.addOns);

  document.getElementById('cart-page-discounts').textContent =
    `-${formatRM(discountResult.discountTotal)}`;

  document.getElementById('cart-page-total').textContent =
    formatRM(discountResult.total);

  const promotionContainer = document.getElementById(
    'cart-active-promotions'
  );

  if (promotionContainer) {
    promotionContainer.innerHTML =
      discountResult.appliedPromotions.map((promotion) => `
        <div class="cart-promotion-message">
          ✓ ${promotion}
        </div>
      `).join('');
  }

  const checkoutButton = document.getElementById(
    'proceed-to-checkout'
  );

  if (checkoutButton) {
    checkoutButton.disabled = cart.length === 0;
  }
}


/* =========================
   Handle Customization
========================= */

cartPageItems?.addEventListener('change', (event) => {

  const select = event.target.closest('.customization-select');

  if (!select) return;

  const itemId = Number(select.dataset.itemId);
  const optionKey = select.dataset.optionKey;

  const item = cart.find((food) => food.id === itemId);

  if (!item) return;

  item.customizations[optionKey] = select.value;

  saveCart();
  renderCartPage();
});

/* =========================
   Handle Quantity and Removal
========================= */

cartPageItems?.addEventListener('click', (event) => {

  const button = event.target.closest('[data-cart-action]');

  if (!button) return;

  const itemId = Number(button.dataset.itemId);
  const action = button.dataset.cartAction;

  const item = cart.find((food) => food.id === itemId);

  if (!item) return;

  if (action === 'increase') {
    item.quantity += 1;
  }

  if (action === 'decrease') {
  item.quantity--;

  if (item.quantity <= 0) {
    cart = cart.filter((food) => food.id !== itemId);
  }
}

  if (action === 'remove') {
    cart = cart.filter((food) => food.id !== itemId);
  }

  saveCart();
  renderCartPage();
});

/* =========================
   Proceed to Checkout
========================= */

const proceedButton = document.getElementById('proceed-to-checkout');

proceedButton?.addEventListener('click', () => {

  if (cart.length === 0) {
    alert('Your cart is empty.');
    return;
  }

  // Save the latest cart data
  saveCart();

  // Navigate to Checkout Page
  window.location.href = 'checkout.html';

});

/* Initial Render */
syncBackendPromotions()
  .catch(error => console.error('Using cached promotions:', error))
  .finally(renderCartPage);
// Refresh discounts when Staff activates or deactivates promotions
window.addEventListener('storage', (event) => {
  if (event.key === 'smartbiteActivePromotions') {
    renderCartPage();
  }

  if (event.key === CART_KEY) {
    cart = loadCart();
    cart.forEach(initializeCustomizations);
    renderCartPage();
    updateCartNavCount();
  }
});