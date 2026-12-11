import {
  loadActivePromotions,
  syncBackendPromotions
} from './discount-utils.js';

import './logout.js';

const currentStudent = JSON.parse(
  localStorage.getItem('smartbiteStudentUser') || 'null'
);

if (
  localStorage.getItem('smartbiteStudentLoggedIn') !== 'true' ||
  !currentStudent ||
  !currentStudent.userId
) {
  alert('Please log in first.');
  window.location.replace('index.html');
}

const CART_KEY = `smartbiteCart_${currentStudent.userId}`;

const icons = {
  bowl: `<svg viewBox="0 0 36 36" aria-hidden="true"><path d="M8 17.5h20c-.5 6.3-4.2 10-10 10s-9.5-3.7-10-10Z"/><path d="M6.5 17.5h23M13 13c-1.6-1.5-.3-2.7.6-3.8.9-1.1 1.1-2 .2-3.2M20 13c-1.6-1.5-.3-2.7.6-3.8.9-1.1 1.1-2 .2-3.2M12.5 28.5h11"/></svg>`,
  search: `<svg viewBox="0 0 24 24" aria-hidden="true"><circle cx="11" cy="11" r="6.5"/><path d="m16 16 4 4"/></svg>`,
  cart: `<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M3 4h2l2.2 10.2a2 2 0 0 0 2 1.6h7.9a2 2 0 0 0 1.9-1.5L21 7H6"/><circle cx="10" cy="20" r="1"/><circle cx="18" cy="20" r="1"/></svg>`,
  user: `<svg viewBox="0 0 24 24" aria-hidden="true">
  <circle cx="12" cy="8" r="4"></circle>
  <path d="M4 21c0-4.4 3.6-7 8-7s8 2.6 8 7"></path>
</svg>`,
  menu: `<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M4 7h16M4 12h16M4 17h16"/></svg>`,
  close: `<svg viewBox="0 0 24 24" aria-hidden="true"><path d="m6 6 12 12M18 6 6 18"/></svg>`,
  plus: `<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M12 5v14M5 12h14"/></svg>`,
  arrow: `<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M5 12h14M13 6l6 6-6 6"/></svg>`,
  bag: `<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M5 8h14l-1 13H6L5 8Z"/><path d="M9 9V6a3 3 0 0 1 6 0v3"/></svg>`,
}

// Temporary sample data. Replace this array with a Fetch API result once endpoints are provided.


const sampleFoodItems = [
  {
    id: 1,
    name: 'Chicken Rice',
    description: 'Tender roasted chicken, fragrant rice and crisp cucumber.',
    price: 8.9,
    category: 'Rice',
    sheet: 'classic',
    position: '0% 0%',
  },
  {
    id: 2,
    name: 'Nasi Lemak',
    description: 'Coconut rice with sambal, egg, anchovies and crunchy peanuts.',
    price: 7.5,
    category: 'Rice',
    sheet: 'expanded',
    position: '0% 0%',
  },
  {
    id: 3,
    name: 'Nasi Ayam Penyet',
    description: 'Crispy smashed chicken with steamed rice and fiery sambal.',
    price: 10.9,
    category: 'Rice',
    sheet: 'expanded',
    position: '33.333% 0%',
  },
  {
    id: 4,
    name: 'Mee Goreng',
    description: 'Wok-fried yellow noodles with tofu, egg and vegetables.',
    price: 8.0,
    category: 'Noodles',
    sheet: 'expanded',
    position: '66.666% 0%',
  },
  {
    id: 5,
    name: 'Char Kuey Teow',
    description: 'Smoky flat rice noodles with prawns, egg and bean sprouts.',
    price: 9.5,
    category: 'Noodles',
    sheet: 'expanded',
    position: '100% 0%',
  },
  {
    id: 6,
    name: 'Curry Mee',
    description: 'Rich coconut curry broth with noodles, tofu and fresh herbs.',
    price: 9.9,
    category: 'Noodles',
    sheet: 'expanded',
    position: '100% 100%',
  },
  {
    id: 7,
    name: 'Chicken Noodle Soup',
    description: 'Clear comforting broth with chicken, noodles and spring onion.',
    price: 8.9,
    category: 'Noodles',
    sheet: 'expanded',
    position: '0% 50%',
  },
  {
    id: 8,
    name: 'Curry Puff',
    description: 'Flaky golden pastry filled with fragrant potato curry.',
    price: 2.5,
    category: 'Snacks',
    sheet: 'expanded',
    position: '33.333% 50%',
  },
  {
    id: 9,
    name: 'French Fries',
    description: 'Crispy golden fries seasoned lightly and served hot.',
    price: 4.5,
    category: 'Snacks',
    sheet: 'expanded',
    position: '66.666% 50%',
  },
  {
    id: 10,
    name: 'Chicken Nuggets',
    description: 'Crunchy bite-sized chicken pieces with chilli dipping sauce.',
    price: 6.5,
    category: 'Snacks',
    sheet: 'expanded',
    position: '100% 50%',
  },
  {
    id: 11,
    name: 'Spring Rolls',
    description: 'Golden vegetable rolls served with sweet chilli dip.',
    price: 5.5,
    category: 'Snacks',
    sheet: 'classic',
    position: '0% 100%',
  },
  {
    id: 12,
    name: 'Iced Milo',
    description: 'Chilled chocolate malt drink poured over plenty of ice.',
    price: 3.5,
    category: 'Drinks',
    sheet: 'expanded',
    position: '0% 100%',
  },
  {
    id: 13,
    name: 'Teh Tarik',
    description: 'Creamy pulled milk tea with a light frothy top.',
    price: 3.0,
    category: 'Drinks',
    sheet: 'classic',
    position: '50% 100%',
  },
  {
    id: 14,
    name: 'Lemon Tea',
    description: 'Refreshing black tea with bright lemon and plenty of ice.',
    price: 3.5,
    category: 'Drinks',
    sheet: 'classic',
    position: '100% 100%',
  },
  {
    id: 15,
    name: 'Orange Juice',
    description: 'Fresh and vibrant orange juice served perfectly chilled.',
    price: 4.5,
    category: 'Drinks',
    sheet: 'expanded',
    position: '33.333% 100%',
  },
];


/* =========================
   Shared Staff Menu
========================= */

const MENU_STORAGE_KEY = 'smartbiteVendorMenuItems';
const DELETED_MENU_ITEMS_KEY = 'smartbiteDeletedMenuItems';

let backendFoodItems = null;

async function loadBackendFoods() {
  try {
    const response = await fetch(`${import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api'}/foods`)

    if (!response.ok) {
      throw new Error('Failed to load foods from backend');
    }

    const foods = await response.json();

    backendFoodItems = foods.map(food => {
      const sample = sampleFoodItems.find(
        item => item.name.toLowerCase() === food.name.toLowerCase()
      );

      return {
        ...sample,
        ...food,
        id: Number(food.foodId.replace('F', '')),
        foodId: food.foodId
      };
    });

    renderCategoryFilters();
    renderMenu();

    console.log('Foods loaded from Java backend!');

    } catch (error) {
    console.error('Unable to connect to Java backend:', error);

    backendFoodItems = null;
    renderCategoryFilters();
    renderMenu();
  }
}


function getMenuItems() {
  try {
    const saved = JSON.parse(
      localStorage.getItem(MENU_STORAGE_KEY) || '[]'
    );

    const deleted = JSON.parse(
      localStorage.getItem(DELETED_MENU_ITEMS_KEY) || '[]'
    );

    const savedItems = Array.isArray(saved) ? saved : [];

    const deletedIds = new Set(
      Array.isArray(deleted) ? deleted.map(Number) : []
    );

    const sourceItems = Array.isArray(backendFoodItems)
      ? backendFoodItems
      : sampleFoodItems;

    const matchesFood = (a, b) => {
      if (a.foodId && b.foodId) {
        return a.foodId === b.foodId;
      }

      return a.name?.trim().toLowerCase() ===
        b.name?.trim().toLowerCase();
    };

    const defaultItems = sourceItems
      .filter(item => !deletedIds.has(Number(item.id)))
      .map(item => {
        const savedItem = savedItems.find(saved =>
          matchesFood(saved, item)
        );
          
        return {
  ...item,
  ...(savedItem || {}),

  // Always use the latest Java backend data
  id: item.id,
  foodId: item.foodId,
  name: item.name,
  price: Number(item.price),
  category: item.category,
  description: item.description,

  // Preserve image mapping
  sheet: item.sheet,
  position: item.position,
  image: item.image || null,

          // Always preserve backend identity
          id: item.id,
          foodId: item.foodId,
          name: item.name,

          // Backend is the source of truth for availability
          ...(typeof item.manualAvailable === 'boolean'
            ? {
                manualAvailable: item.manualAvailable,
                stockAvailable: item.stockAvailable,
                available: item.available
              }
            : {})
        };

      });

    const newItems = savedItems.filter(item =>
      !sourceItems.some(source => matchesFood(item, source)) &&
      !deletedIds.has(Number(item.id))
    );

    return [...defaultItems, ...newItems];

  } catch (error) {
    console.error('Unable to load staff menu:', error);
    return sampleFoodItems;
  }
}



/* =========================
   Shared Ingredient Availability
========================= */

const INVENTORY_KEY = 'smartbiteIngredients';

const defaultIngredientStock = {
  1: 20, // Rice
  2: 0,  // Chicken
  3: 5,  // Eggs
  4: 12, // Yellow Noodles
  5: 1,  // Potatoes
  6: 6,  // Milo Powder
  7: 4,  // Tea Leaves
  8: 0   // Oranges
};

const foodIngredientRequirements = {
  1: [1, 3],
  2: [1, 2],
  3: [1, 3],
  4: [1, 2],
  5: [3, 4],
  6: [4],
  7: [4],
  8: [2, 4],
  9: [5],
  10: [5],
  11: [2],
  12: [],
  13: [6],
  14: [7],
  15: [7],
  16: [8]
};

function getCurrentIngredientStock() {
  const stock = { ...defaultIngredientStock };

  try {
    const saved = JSON.parse(
      localStorage.getItem(INVENTORY_KEY) || '[]'
    );

    if (Array.isArray(saved)) {
      saved.forEach(item => {
        const id = Number(item.id);
        const quantity = Number(item.quantity);

        if (
          Number.isInteger(id) &&
          Number.isFinite(quantity) &&
          quantity >= 0
        ) {
          stock[id] = quantity;
        }
      });
    }
  } catch (error) {
    console.error('Unable to load inventory:', error);
  }

  return stock;
}



function isFoodAvailable(item) {

  // Use Java backend availability when available
  if (
    typeof item.manualAvailable === 'boolean' &&
    typeof item.stockAvailable === 'boolean'
  ) {
    return item.manualAvailable && item.stockAvailable;
  }

  // Fallback for sample or locally stored food items
  const stock = getCurrentIngredientStock();

  if (Array.isArray(item.ingredients)) {
    const requiredIngredients = item.ingredients.map(
      ingredient => Number(ingredient.id)
    );

    return requiredIngredients.every(
      ingredientId => (stock[ingredientId] ?? 0) > 0
    );
  }

  const requiredIngredients =
    foodIngredientRequirements[item.id] || [];

  return requiredIngredients.every(
    ingredientId => (stock[ingredientId] ?? 0) > 0
  );
}

/* =========================
   Item Promotion Pricing
========================= */


function getItemPromotion(itemId) {
  const foods = getMenuItems();

  // Find the food associated with this promotion
  const food = foods.find(item =>
    Number(item.id) === Number(itemId)
  );

  // Do not show promotions for unavailable food
  if (!food || !isFoodAvailable(food)) {
    return null;
  }

  const promotions = loadActivePromotions();

  const eligiblePromotions = promotions.filter(promo =>
    promo.type === 'item' &&
    (
      String(promo.itemId).toUpperCase() === 'ALL' ||
      Number(promo.itemId) === Number(itemId)
    ) &&
    Number(promo.percent) > 0
  );


  if (eligiblePromotions.length === 0) {
    return null;
  }

  return eligiblePromotions.sort(
    (a, b) => Number(b.percent) - Number(a.percent)
  )[0];
}


function getDiscountedPrice(price, percent) {
  return Math.round(
    (price * (1 - percent / 100) + Number.EPSILON) * 100
  ) / 100;
}

 const params = new URLSearchParams(window.location.search)

 const requestedCategory = params.get('category')

  const allowedCategories = [
    ...new Set(
      getMenuItems()
        .map(item => item.category)
        .filter(Boolean)
    )
  ];

 
// Load saved cart from localStorage
const savedCart = (() => {
  try {
    const storedCart = JSON.parse(
      localStorage.getItem(CART_KEY) || '[]'
    );

    return Array.isArray(storedCart) ? storedCart : [];
  } catch (error) {
    console.error('Unable to load saved cart:', error);
    return [];
  }
})();

const state = {
  category: allowedCategories.includes(requestedCategory)
    ? requestedCategory
    : 'All',
  search: '',
  cart: savedCart,
};

// Save cart whenever it changes
function saveCart() {
  localStorage.setItem(
    CART_KEY,
    JSON.stringify(state.cart)
  );
}


document.querySelector('#menu-app').innerHTML = `
  <header class="site-header">
  <div class="nav-shell">
    <a class="brand-logo" href="food-menu.html" aria-label="SmartBite food menu">
      <span class="logo-mark">${icons.bowl}</span>
      <span>Smart<span>Bite</span></span>
    </a>

    <nav class="main-nav" aria-label="Main navigation">
      <a href="home.html">Home</a>
      <a class="is-active" href="food-menu.html" aria-current="page">Food Menu</a>
      <a href="my-orders.html">My Orders</a>
    </nav>

    <div class="nav-actions">
      <button class="cart-nav-button" type="button" aria-label="Open shopping cart">
        ${icons.cart}
        <span>Cart</span>
        <strong class="cart-count" aria-live="polite">0</strong>
      </button>

           <div class="profile-menu">
        <a href="profile.html" class="profile-account-link" aria-label="My Profile">
          <span class="profile-avatar">
            ${icons.user}
          </span>
          <span class="profile-user-info">
            <strong>Profile</strong>
            <small>Campus User</small>
          </span>
        </a>

        <a href="index.html" class="profile-logout-link">Logout</a>
      </div>
    </div>
  </div>
</header>
<button class="floating-cart-button" type="button" aria-label="Open shopping cart">
  ${icons.cart}
  <strong class="cart-count" aria-live="polite">0</strong>
</button>
  
  <main>
    <section class="menu-hero">
      <div class="hero-decoration hero-decoration--one"></div>
      <div class="hero-decoration hero-decoration--two"></div>
      <div class="hero-content">
        <div>
          <p class="eyebrow">Fresh from your campus stalls</p>
          <h1>Explore Our Menu</h1>
          <p class="hero-subtitle">Discover your campus favourites.</p>
        </div>
        <div class="hero-stat" aria-label="Menu summary">
          <span>${icons.bag}</span>
          <p><strong>16 delicious picks</strong><small>Temporary sample menu & prices</small></p>
        </div>
      </div>
    </section>

    <section class="menu-content" aria-labelledby="menu-heading">
      <div class="menu-toolbar">
        <div class="search-wrap">
          <span>${icons.search}</span>
          <input id="food-search" type="search" placeholder="Search for food..." autocomplete="off" />
        </div>
        <div
  class="category-filters"
  id="category-filters"
  role="group"
  aria-label="Filter foods by category"
></div>
      </div>

      <div class="menu-summary">
        <div>
          <p class="section-kicker">Made today</p>
          <h2 id="menu-heading">Campus favourites</h2>
        </div>
        <p id="result-count">Showing 16 items</p>
      </div>

      <div id="food-grid" class="food-grid"></div>
      <div id="empty-state" class="empty-state" hidden>
        <span>${icons.search}</span>
        <h3>No food found</h3>
        <p>Try another search or choose a different category.</p>
        <button type="button">View all food</button>
      </div>
    </section>
  </main>

  <footer class="site-footer">
    <a class="brand-logo brand-logo--footer" href="food-menu.html">
      <span class="logo-mark">${icons.bowl}</span>
      <span>Smart<span>Bite</span></span>
    </a>
    <p>Good food, right on time.</p>
    <small>Fresh food, made easy for campus life.</small>
  </footer>

  <div class="cart-overlay" hidden></div>
  <aside class="cart-drawer" aria-label="Shopping cart" aria-hidden="true">
    <div class="cart-header">
      <div>
        <p class="section-kicker">Your order</p>
        <h2>Shopping Cart</h2>
      </div>
      <button class="cart-close-button" type="button" aria-label="Close shopping cart">${icons.close}</button>
    </div>
    <div id="cart-items" class="cart-items"></div>
    <div class="cart-footer">
      <div class="cart-total"><span>Subtotal</span><strong id="cart-total">RM 0.00</strong></div>
      <button class="checkout-button" type="button">
        Continue to cart ${icons.arrow}
      </button>
      <p>Review and customise your food before checkout.</p>
    </div>
  </aside>

  <div id="toast" class="toast" role="status" aria-live="polite"></div>
`

const foodGrid = document.querySelector('#food-grid')
const emptyState = document.querySelector('#empty-state')
const cartDrawer = document.querySelector('.cart-drawer')
const cartOverlay = document.querySelector('.cart-overlay')
const toast = document.querySelector('#toast')
let toastTimer

function getVisibleItems() {
  const query = state.search.trim().toLowerCase()
  return getMenuItems().filter((item) => {
    const matchesCategory = state.category === 'All' || item.category === state.category
    const matchesSearch = item.name.toLowerCase().includes(query)
    return matchesCategory && matchesSearch
  })
}
// Profile Dropdown
const profileToggle = document.getElementById('profile-menu-toggle');
const profileDropdown = document.getElementById('profile-dropdown');

if (profileToggle && profileDropdown) {
  profileToggle.addEventListener('click', (event) => {
    event.stopPropagation();

    const isOpen = profileDropdown.classList.toggle('is-open');
    profileToggle.setAttribute('aria-expanded', String(isOpen));
  });

  document.addEventListener('click', (event) => {
    if (!event.target.closest('.profile-menu')) {
      profileDropdown.classList.remove('is-open');
      profileToggle.setAttribute('aria-expanded', 'false');
    }
  });
}

function renderMenu() {
  const items = getVisibleItems();

  foodGrid.innerHTML = items
    .map((item) => {
      const available = isFoodAvailable(item);

      return `
        <article class="food-card ${available ? '' : 'is-unavailable'}">

          <div class="food-image">

  ${
    item.image
      ? `<img
          src="${item.image}"
          alt="${item.name}"
          class="food-uploaded-image"
        >`
      : `<div
          class="food-image--${item.sheet || 'classic'}"
          style="background-position: ${item.position || '0% 0%'}; width:100%; height:100%;"
          role="img"
          aria-label="${item.name}"
        ></div>`
  }

  <span class="category-badge">${item.category}</span>

  <span class="food-availability-badge ${available ? 'available' : 'unavailable'}">
    ${available ? 'Available' : 'Unavailable'}
  </span>

</div>

          <div class="food-card-body">

          
          <div class="food-card-heading">
            <h3>${item.name}</h3>

            ${
              (() => {
                const promotion = getItemPromotion(item.id);

                if (!promotion) {
                  return `
                    <strong>RM ${item.price.toFixed(2)}</strong>
                  `;
                }

                const discountedPrice = getDiscountedPrice(
                  item.price,
                  Number(promotion.percent)
                );

                return `
                  <div class="food-price-with-discount">
                    <span class="original-price">
                      RM ${item.price.toFixed(2)}
                    </span>

                    <strong class="discounted-price">
                      RM ${discountedPrice.toFixed(2)}
                    </strong>

                    <span class="food-discount-badge">
                      ${promotion.percent}% OFF
                    </span>
                  </div>
                `;
              })()
            }
          </div>


            <p>${item.description}</p>

            <button
              class="add-button"
              type="button"
              data-item-id="${item.id}"
              ${available ? '' : 'disabled'}
            >
              ${icons.plus}
              <span>${available ? 'Add to Cart' : 'Unavailable'}</span>
            </button>

          </div>
        </article>
      `;
    })
    .join('');

  document.querySelector('#result-count').textContent =
    `Showing ${items.length} ${items.length === 1 ? 'item' : 'items'}`;

  emptyState.hidden = items.length !== 0;
  foodGrid.hidden = items.length === 0;

  document.querySelectorAll('.add-button').forEach((button) => {
    button.addEventListener('click', () =>
      addToCart(Number(button.dataset.itemId), button)
    );
  });
}

function showToast(message) {
  window.clearTimeout(toastTimer)
  toast.textContent = message
  toast.classList.add('is-visible')
  toastTimer = window.setTimeout(() => toast.classList.remove('is-visible'), 2200)
}

function showLoginModal() {
  let modal = document.querySelector('#login-required-modal')

  if (!modal) {
    modal = document.createElement('div')
    modal.id = 'login-required-modal'
    modal.className = 'login-modal'
    modal.innerHTML = `
      <div class="login-modal-content">
        <button type="button" class="login-modal-close" aria-label="Close">&times;</button>
        <div class="login-modal-icon">🔒</div>
        <h2>Login Required</h2>
        <p>You need to login or register before adding items to your cart.</p>
        <button type="button" class="login-modal-button">
          Login / Register
        </button>
      </div>
    `
    document.body.appendChild(modal)

    modal.querySelector('.login-modal-close').addEventListener('click', () => {
      modal.classList.remove('is-open')
    })

    modal.querySelector('.login-modal-button').addEventListener('click', () => {
      window.location.href = 'index.html?mode=register'
    })

    modal.addEventListener('click', (event) => {
      if (event.target === modal) {
        modal.classList.remove('is-open')
      }
    })
  }

  modal.classList.add('is-open')
}

function addToCart(itemId, button) {

  // Check whether the user is logged in
  if (localStorage.getItem('smartbiteStudentLoggedIn') !== 'true') {
    showLoginModal()
    return
  }

   const item = getMenuItems().find(
  food => Number(food.id) === Number(itemId)
);

if (!item) return;

// Check ingredient availability
if (!isFoodAvailable(item)) {
  showToast(`${item.name} is currently unavailable.`);
  return;
}

const cartItem = state.cart.find((food) => food.id === itemId)

  if (cartItem) {
    cartItem.quantity += 1
  } else {
    state.cart.push({ ...item, quantity: 1 })
  }
  saveCart()
  button.classList.add('is-added')
  button.querySelector('span').textContent = 'Added'
  window.setTimeout(() => {
    button.classList.remove('is-added')
    button.querySelector('span').textContent = 'Add to Cart'
  }, 1000)

  renderCart();
openCart();
showToast(`${item.name} added to your cart`);
}

function removeFromCart(itemId) {
  state.cart = state.cart.filter((item) => item.id !== itemId)

  saveCart()
  renderCart()
}

function renderCart() {
  const cartItems = document.querySelector('#cart-items')
  const count = state.cart.reduce((total, item) => total + item.quantity, 0)
  const total = state.cart.reduce((sum, item) => sum + item.price * item.quantity, 0)

document.querySelectorAll('.cart-count').forEach((element) => {
  element.textContent = count;
});
  document.querySelector('#cart-total').textContent = `RM ${total.toFixed(2)}`

  if (state.cart.length === 0) {
    cartItems.innerHTML = `
      <div class="empty-cart">
        <span>${icons.cart}</span>
        <h3>Your cart is empty</h3>
        <p>Add something delicious from the menu.</p>
      </div>
    `
    return
  }

  cartItems.innerHTML = state.cart
    .map(
      (item) => `
        <div class="cart-item">
          <div class="cart-item-image" role="img" aria-label="${item.name}">
  ${
    item.image
      ? `<img src="${item.image}" alt="${item.name}">`
      : `<div class="food-image--${item.sheet}" style="background-position: ${item.position}"></div>`
  }
</div>
          <div>
            <h3>${item.name}</h3>
            <p>${item.quantity} × RM ${item.price.toFixed(2)}</p>
          </div>
          <button type="button" data-remove-id="${item.id}" aria-label="Remove ${item.name}">${icons.close}</button>
        </div>
      `,
    )
    .join('')

  document.querySelectorAll('[data-remove-id]').forEach((button) => {
    button.addEventListener('click', () => removeFromCart(Number(button.dataset.removeId)))
  })
}

function openCart() {
  cartOverlay.hidden = false
  requestAnimationFrame(() => {
    cartOverlay.classList.add('is-open')
    cartDrawer.classList.add('is-open')
  })
  cartDrawer.setAttribute('aria-hidden', 'false')
  document.body.classList.add('drawer-open')
}

function closeCart() {
  cartOverlay.classList.remove('is-open')
  cartDrawer.classList.remove('is-open')
  cartDrawer.setAttribute('aria-hidden', 'true')
  document.body.classList.remove('drawer-open')
  window.setTimeout(() => {
    cartOverlay.hidden = true
  }, 220)
}

document.querySelector('#food-search').addEventListener('input', (event) => {
  state.search = event.target.value
  renderMenu()
})


function renderCategoryFilters() {
  const container = document.getElementById('category-filters');
  if (!container) return;

  const categories = [
    'All',
    ...new Set(
      getMenuItems()
        .map(item => item.category)
        .filter(Boolean)
    )
  ];

  if (!categories.includes(state.category)) {
    state.category = 'All';
  }

  container.innerHTML = categories.map(category => `
    <button
      class="category-button${category === state.category ? ' is-active' : ''}"
      type="button"
      data-category="${category}"
    >
      ${category}
    </button>
  `).join('');

  container.querySelectorAll('.category-button').forEach(button => {
    button.addEventListener('click', () => {
      state.category = button.dataset.category;

      container.querySelectorAll('.category-button').forEach(item => {
        item.classList.toggle('is-active', item === button);
      });

      renderMenu();
    });
  });
}

renderCategoryFilters();


document.querySelector('#empty-state button').addEventListener('click', () => {
  state.category = 'All'
  state.search = ''
  document.querySelector('#food-search').value = ''
  document.querySelectorAll('.category-button').forEach((button) => {
    button.classList.toggle('is-active', button.dataset.category === 'All')
  })
  renderMenu()
})

document.querySelectorAll('.cart-nav-button, .floating-cart-button')
  .forEach(button => {
    button.addEventListener('click', openCart);
  });
document.querySelector('.cart-close-button').addEventListener('click', closeCart)
cartOverlay.addEventListener('click', closeCart)
document.addEventListener('keydown', (event) => {
  if (event.key === 'Escape') closeCart()
})

// Navigate to the independent Cart Page
const checkoutButton = document.querySelector('.checkout-button');

checkoutButton?.addEventListener('click', () => {
  if (state.cart.length === 0) {
    showToast('Your cart is empty.');
    return;
  }

  saveCart();

  window.location.href = 'cart.html';
});

syncBackendPromotions()
  .catch(error => {
    console.error(
      'Unable to sync promotions. Using cached promotions:',
      error
    );
  })
  .finally(() => {
    renderMenu();
    renderCart();
  });

// Refresh menu when Staff updates ingredient stock
window.addEventListener('storage', (event) => {
  if (event.key === INVENTORY_KEY) {
    window.location.reload();
  }
});
const promotionParams = new URLSearchParams(window.location.search);

const itemId = promotionParams.get('item');
const itemIds = promotionParams.get('items');

if (itemId || itemIds) {
  const targetIds = itemIds
    ? itemIds.split(',')
    : [itemId];

  setTimeout(() => {
    targetIds.forEach((id) => {
      const item = document.querySelector(
  `.food-card:has([data-item-id="${id}"])`
);

      item?.scrollIntoView({
        behavior: 'smooth',
        block: 'center'
      });
      if (item) {
  item.classList.add('promotion-highlight');

  setTimeout(() => {
  const targetItems = targetIds.map((id) =>
    document.querySelector(
      `.food-card:has([data-item-id="${id}"])`
    )
  ).filter(Boolean);

  targetItems.forEach((item) => {
    item.classList.add('promotion-highlight');

    
  });

  targetItems[0]?.scrollIntoView({
    behavior: 'smooth',
    block: 'center'
  });

}, 500);
}
    });
  }, 500);
}
window.addEventListener(
  'smartbite:promotions-updated',
  renderMenu
);

// Initial food loading from Java backend
loadBackendFoods();

// Refresh food availability when returning to the menu
document.addEventListener('visibilitychange', () => {
  if (!document.hidden) {
    loadBackendFoods();
  }
});

// Refresh when the browser window receives focus
window.addEventListener('focus', () => {
  loadBackendFoods();
});