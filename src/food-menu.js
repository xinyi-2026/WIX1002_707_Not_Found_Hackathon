const icons = {
  bowl: `<svg viewBox="0 0 36 36" aria-hidden="true"><path d="M8 17.5h20c-.5 6.3-4.2 10-10 10s-9.5-3.7-10-10Z"/><path d="M6.5 17.5h23M13 13c-1.6-1.5-.3-2.7.6-3.8.9-1.1 1.1-2 .2-3.2M20 13c-1.6-1.5-.3-2.7.6-3.8.9-1.1 1.1-2 .2-3.2M12.5 28.5h11"/></svg>`,
  search: `<svg viewBox="0 0 24 24" aria-hidden="true"><circle cx="11" cy="11" r="6.5"/><path d="m16 16 4 4"/></svg>`,
  cart: `<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M3 4h2l2.2 10.2a2 2 0 0 0 2 1.6h7.9a2 2 0 0 0 1.9-1.5L21 7H6"/><circle cx="10" cy="20" r="1"/><circle cx="18" cy="20" r="1"/></svg>`,
  user: `<svg viewBox="0 0 24 24" aria-hidden="true"><circle cx="12" cy="8" r="3.5"/><path d="M5 20c.7-4 3-6 7-6s6.3 2 7 6"/></svg>`,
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
    name: 'Nasi Lemak',
    description: 'Coconut rice with sambal, egg, anchovies and crunchy peanuts.',
    price: 7.5,
    category: 'Rice',
    sheet: 'expanded',
    position: '0% 0%',
  },
  {
    id: 2,
    name: 'Chicken Rice',
    description: 'Tender roasted chicken, fragrant rice and crisp cucumber.',
    price: 8.9,
    category: 'Rice',
    sheet: 'classic',
    position: '0% 0%',
  },
  {
    id: 3,
    name: 'Nasi Goreng',
    description: 'Smoky fried rice with egg, vegetables and a touch of sambal.',
    price: 8.5,
    category: 'Rice',
    sheet: 'classic',
    position: '50% 0%',
  },
  {
    id: 4,
    name: 'Nasi Ayam Penyet',
    description: 'Crispy smashed chicken with steamed rice and fiery sambal.',
    price: 10.9,
    category: 'Rice',
    sheet: 'expanded',
    position: '33.333% 0%',
  },
  {
    id: 5,
    name: 'Mee Goreng',
    description: 'Wok-fried yellow noodles with tofu, egg and vegetables.',
    price: 8.0,
    category: 'Noodles',
    sheet: 'expanded',
    position: '66.666% 0%',
  },
  {
    id: 6,
    name: 'Char Kuey Teow',
    description: 'Smoky flat rice noodles with prawns, egg and bean sprouts.',
    price: 9.5,
    category: 'Noodles',
    sheet: 'expanded',
    position: '100% 0%',
  },
  {
    id: 7,
    name: 'Curry Mee',
    description: 'Rich coconut curry broth with noodles, tofu and fresh herbs.',
    price: 9.9,
    category: 'Noodles',
    sheet: 'classic',
    position: '100% 0%',
  },
  {
    id: 8,
    name: 'Chicken Noodle Soup',
    description: 'Clear comforting broth with chicken, noodles and spring onion.',
    price: 8.9,
    category: 'Noodles',
    sheet: 'expanded',
    position: '0% 50%',
  },
  {
    id: 9,
    name: 'Curry Puff',
    description: 'Flaky golden pastry filled with fragrant potato curry.',
    price: 2.5,
    category: 'Snacks',
    sheet: 'expanded',
    position: '33.333% 50%',
  },
  {
    id: 10,
    name: 'French Fries',
    description: 'Crispy golden fries seasoned lightly and served hot.',
    price: 4.5,
    category: 'Snacks',
    sheet: 'expanded',
    position: '66.666% 50%',
  },
  {
    id: 11,
    name: 'Chicken Nuggets',
    description: 'Crunchy bite-sized chicken pieces with chilli dipping sauce.',
    price: 6.5,
    category: 'Snacks',
    sheet: 'expanded',
    position: '100% 50%',
  },
  {
    id: 12,
    name: 'Spring Rolls',
    description: 'Golden vegetable rolls served with sweet chilli dip.',
    price: 5.5,
    category: 'Snacks',
    sheet: 'classic',
    position: '0% 100%',
  },
  {
    id: 13,
    name: 'Iced Milo',
    description: 'Chilled chocolate malt drink poured over plenty of ice.',
    price: 3.5,
    category: 'Drinks',
    sheet: 'expanded',
    position: '0% 100%',
  },
  {
    id: 14,
    name: 'Teh Tarik',
    description: 'Creamy pulled milk tea with a light frothy top.',
    price: 3.0,
    category: 'Drinks',
    sheet: 'classic',
    position: '50% 100%',
  },
  {
    id: 15,
    name: 'Lemon Tea',
    description: 'Refreshing black tea with bright lemon and plenty of ice.',
    price: 3.5,
    category: 'Drinks',
    sheet: 'classic',
    position: '100% 100%',
  },
  {
    id: 16,
    name: 'Orange Juice',
    description: 'Fresh and vibrant orange juice served perfectly chilled.',
    price: 4.5,
    category: 'Drinks',
    sheet: 'expanded',
    position: '33.333% 100%',
  },
]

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
      saved.forEach((item) => {
        if (
          Number.isInteger(item.id) &&
          Number.isFinite(item.quantity) &&
          item.quantity >= 0 &&
          Object.hasOwn(stock, item.id)
        ) {
          stock[item.id] = item.quantity;
        }
      });
    }
  } catch (error) {
    console.error('Unable to load inventory:', error);
  }

  return stock;
}

function isFoodAvailable(item) {
  const stock = getCurrentIngredientStock();

  const requiredIngredients =
    foodIngredientRequirements[item.id] || [];

  return requiredIngredients.every(
    (ingredientId) => stock[ingredientId] > 0
  );
}

 const params = new URLSearchParams(window.location.search)
const requestedCategory = params.get('category')

const allowedCategories = ['Rice', 'Noodles', 'Snacks', 'Drinks']

 
// Load saved cart from localStorage
const savedCart = (() => {
  try {
    const storedCart = JSON.parse(
      localStorage.getItem('smartbiteCart') || '[]'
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
    'smartbiteCart',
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

      <button class="mobile-menu-button" type="button" aria-label="Open navigation" aria-expanded="false">
        ${icons.menu}
      </button>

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
          <span class="profile-avatar">${icons.user}</span>
          <span><small>Welcome</small><strong>Student</strong></span>
          <a href="index.html">Logout</a>
        </div>
      </div>
    </div>
  </header>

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
        <div class="category-filters" role="group" aria-label="Filter foods by category">
          ${['All', 'Rice', 'Noodles', 'Snacks', 'Drinks']
            .map(
              (category) => `
                <button class="category-button${category === 'All' ? ' is-active' : ''}" type="button" data-category="${category}">
                  ${category}
                </button>
              `,
            )
            .join('')}
        </div>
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
    <small>Temporary sample menu — Java backend not connected.</small>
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
  return sampleFoodItems.filter((item) => {
    const matchesCategory = state.category === 'All' || item.category === state.category
    const matchesSearch = item.name.toLowerCase().includes(query)
    return matchesCategory && matchesSearch
  })
}


function renderMenu() {
  const items = getVisibleItems();

  foodGrid.innerHTML = items
    .map((item) => {
      const available = isFoodAvailable(item);

      return `
        <article class="food-card ${available ? '' : 'is-unavailable'}">

          <div
            class="food-image food-image--${item.sheet}"
            style="background-position: ${item.position}"
            role="img"
            aria-label="${item.name}"
          >
            <span class="category-badge">${item.category}</span>

            <span class="food-availability-badge ${available ? 'available' : 'unavailable'}">
              ${available ? 'Available' : 'Unavailable'}
            </span>
          </div>

          <div class="food-card-body">

            <div class="food-card-heading">
              <h3>${item.name}</h3>
              <strong>RM ${item.price.toFixed(2)}</strong>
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
  if (localStorage.getItem('smartbiteLoggedIn') !== 'true') {
    showLoginModal()
    return
  }

   const item = sampleFoodItems.find((food) => food.id === itemId)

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

  renderCart()
  showToast(`${item.name} added to your cart`)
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

  document.querySelector('.cart-count').textContent = count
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
          <div class="cart-item-image food-image--${item.sheet}" style="background-position: ${item.position}" role="img" aria-label="${item.name}"></div>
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


document.querySelectorAll('.category-button').forEach((button) => {
  // Set the correct active category when the page first loads
  button.classList.toggle(
    'is-active',
    button.dataset.category === state.category
  )

  button.addEventListener('click', () => {
    state.category = button.dataset.category

    document.querySelectorAll('.category-button').forEach((item) => {
      item.classList.remove('is-active')
    })

    button.classList.add('is-active')
    renderMenu()
  })
})


document.querySelector('#empty-state button').addEventListener('click', () => {
  state.category = 'All'
  state.search = ''
  document.querySelector('#food-search').value = ''
  document.querySelectorAll('.category-button').forEach((button) => {
    button.classList.toggle('is-active', button.dataset.category === 'All')
  })
  renderMenu()
})

document.querySelector('.cart-nav-button').addEventListener('click', openCart)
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



document.querySelector('.mobile-menu-button').addEventListener('click', (event) => {
  const isOpen = document.querySelector('.main-nav').classList.toggle('is-open')
  event.currentTarget.setAttribute('aria-expanded', String(isOpen))
  event.currentTarget.setAttribute('aria-label', isOpen ? 'Close navigation' : 'Open navigation')
  event.currentTarget.innerHTML = isOpen ? icons.close : icons.menu
})

renderMenu()
renderCart()

// Refresh menu when Staff updates ingredient stock
window.addEventListener('storage', (event) => {
  if (event.key === INVENTORY_KEY) {
    window.location.reload();
  }
});
