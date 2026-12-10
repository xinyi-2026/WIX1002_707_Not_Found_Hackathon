import './logout.js';

/* =========================
   SmartBite My Orders
========================= */

// Load saved data
function readJSON(key, fallback) {
  try {
    const data = JSON.parse(localStorage.getItem(key) || 'null');
    return data ?? fallback;
  } catch (error) {
    console.error(`Unable to read ${key}:`, error);
    return fallback;
  }
}

const currentUser = readJSON('smartbiteStudentUser', null);
const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api';
const savedOrders = readJSON('smartbiteOrders', []);

const ordersList = document.querySelector('#orders-list');
const tabs = document.querySelectorAll('.order-tab');

let currentTab = 'current';
let viewingOrderId = null;

// Check customer login
if (
  localStorage.getItem('smartbiteStudentLoggedIn') !== 'true' ||
  !currentUser ||
  currentUser.role !== 'customer'
) {
  window.location.replace('index.html');
}
// Add-on pricing
function getAddOnPrice(item) {
  const rules = {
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

  const itemRules = rules[item.category] || {};

  return Object.entries(item.customizations || {}).reduce(
    (total, [key, value]) =>
      total + (itemRules[key]?.[value] || 0),
    0
  );
}

// Customization labels
function getCustomizationLabels(item) {
  const labels = {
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

  return Object.entries(item.customizations || {})
    .map(([key, value]) => labels[key]?.[value])
    .filter(Boolean);
}

function escapeHTML(value) {
  return String(value ?? '').replace(/[&<>"']/g, (character) => ({
    '&': '&amp;',
    '<': '&lt;',
    '>': '&gt;',
    '"': '&quot;',
    "'": '&#39;'
  })[character]);
}

function formatRM(amount) {
  return `RM ${Number(amount || 0).toFixed(2)}`;
}

// Format order date
function formatOrderDate(order) {
  const date = new Date(order.confirmedAt || order.createdAt);

  if (Number.isNaN(date.getTime())) {
    return 'Date unavailable';
  }

  const isToday =
    date.toDateString() === new Date().toDateString();

  const dateLabel = isToday
    ? 'Today'
    : date.toLocaleDateString('en-MY', {
        day: 'numeric',
        month: 'short',
        year: 'numeric'
      });

  const timeLabel = date.toLocaleTimeString('en-MY', {
    hour: 'numeric',
    minute: '2-digit'
  });

  return `${dateLabel} · ${timeLabel}`;
}

function formatPickupDate(dateString) {
  if (!dateString) return 'Not selected';

  return new Date(`${dateString}T00:00:00`).toLocaleDateString(
    'en-MY',
    {
      weekday: 'short',
      day: 'numeric',
      month: 'short',
      year: 'numeric'
    }
  );
}

// Normalize saved orders into display format
function normalizeOrder(order) {
  const status = order.status || 'Pending';

  const items = (order.items || []).map((item) => {
    const addOnPrice = getAddOnPrice(item);

    return {
      ...item,
      addOnPrice,
      lineTotal:
        (Number(item.price) + addOnPrice) * item.quantity
    };
  });

  return {
    ...order,
    id: String(order.orderId || order.id),
    date: formatOrderDate(order),
    status,
    type: ['Completed', 'Cancelled'].includes(status)
      ? 'history'
      : 'current',
    items,
    total: Number(order.total || 0),
    pickupDate: order.pickup?.date || '',
    pickupWindow: order.pickup?.window || 'Not selected'
  };
}

// Only show the current campus user's orders
const orders = (Array.isArray(savedOrders) ? savedOrders : [])
  .filter((order) =>
    order.customer?.email?.toLowerCase() ===
    currentUser?.email?.toLowerCase()
  )
  .map(normalizeOrder)
  .sort((a, b) =>
    new Date(b.confirmedAt || b.createdAt) -
    new Date(a.confirmedAt || a.createdAt)
  );

/* =========================
   Order Progress
========================= */

const progressSteps = [
  'Order Placed',
  'Order Confirmed',
  'Preparing',
  'Ready for Pickup',
  'Completed'
];

function getProgressIndex(status) {
  const progressMap = {
    Pending: 0,
    'Order Placed': 0,
    Confirmed: 1,
    'Order Confirmed': 1,
    Preparing: 2,
    Ready: 3,
    'Ready for Pickup': 3,
    Completed: 4
  };

  return progressMap[status] ?? 0;
}

/* =========================
   Food Image
========================= */



function renderFoodImage(item) {
  const foodImages = {
    F001: { sheet: 'classic', position: '0% 0%', name: 'chicken rice' },
    F002: { sheet: 'expanded', position: '0% 0%', name: 'nasi lemak' },
    F003: { sheet: 'expanded', position: '33.333% 0%', name: 'nasi ayam penyet' },
    F004: { sheet: 'expanded', position: '66.666% 0%', name: 'mee goreng' },
    F005: { sheet: 'expanded', position: '100% 0%', name: 'char kuey teow' },
    F006: { sheet: 'expanded', position: '100% 100%', name: 'curry mee' },
    F007: { sheet: 'expanded', position: '0% 50%', name: 'chicken noodle soup' },
    F008: { sheet: 'expanded', position: '33.333% 50%', name: 'curry puff' },
    F009: { sheet: 'expanded', position: '66.666% 50%', name: 'french fries' },
    F010: { sheet: 'expanded', position: '100% 50%', name: 'chicken nuggets' },
    F011: { sheet: 'classic', position: '0% 100%', name: 'spring rolls' },
    F012: { sheet: 'expanded', position: '0% 100%', name: 'iced milo' },
    F013: { sheet: 'classic', position: '50% 100%', name: 'teh tarik' },
    F014: { sheet: 'classic', position: '100% 100%', name: 'lemon tea' },
    F015: { sheet: 'expanded', position: '33.333% 100%', name: 'orange juice' }
  };

  // Normalize Food ID, e.g. 3 -> F003
  function normalizeFoodId(value) {
    if (value === undefined || value === null || value === '') {
      return '';
    }

    const raw = String(value).trim().toUpperCase();

    if (/^F\d+$/.test(raw)) {
      return `F${raw.slice(1).padStart(3, '0')}`;
    }

    if (/^\d+$/.test(raw)) {
      return `F${raw.padStart(3, '0')}`;
    }

    return '';
  }

  const possibleIds = [
    item.foodId,
    item.id
  ];

  let imageInfo = null;

  // First try matching Food ID
  for (const value of possibleIds) {
    const id = normalizeFoodId(value);

    if (id && foodImages[id]) {
      imageInfo = foodImages[id];
      break;
    }
  }

  // If Food ID is unavailable, match by food name
  if (!imageInfo) {
    const normalizedName = String(item.name || '')
      .trim()
      .toLowerCase()
      .replace(/[^a-z0-9]/g, '');

    imageInfo = Object.values(foodImages).find(food =>
      food.name.replace(/[^a-z0-9]/g, '') === normalizedName
    );
  }

  // Use a direct image URL if available
  if (item.image) {
    return `
      <img
        class="order-item-food-image"
        src="${escapeHTML(item.image)}"
        alt="${escapeHTML(item.name)}"
      >
    `;
  }

  // Do not display an incorrect food picture
  if (!imageInfo) {
    return `<div class="order-item-placeholder">🍽️</div>`;
  }

  const sheet = imageInfo.sheet;
  const position = imageInfo.position;

  const imageFile = sheet === 'classic'
    ? '/menu-foods.png'
    : '/menu-foods-expanded.png';

  const backgroundSize = sheet === 'classic'
    ? '300% 200%'
    : '400% 300%';

  return `
    <div
      class="order-item-food-image"
      role="img"
      aria-label="${escapeHTML(item.name)}"
      style="
        width: 65px;
        height: 65px;
        flex-shrink: 0;
        border-radius: 10px;
        background-image: url('${imageFile}');
        background-size: ${backgroundSize};
        background-position: ${position};
        background-repeat: no-repeat;
      "
    ></div>
  `;
}


/* =========================
   Render Orders
========================= */

function renderOrders() {
  if (!ordersList) return;

  const filteredOrders = orders.filter(
    (order) => order.type === currentTab
  );

  if (filteredOrders.length === 0) {
    ordersList.innerHTML = `
      <div class="empty-orders">
        <h3>No ${currentTab === 'current' ? 'current' : 'previous'} orders found.</h3>
        <p>
          ${currentTab === 'current'
            ? 'Your current orders will appear here after checkout.'
            : 'Your completed orders will appear here.'
          }
        </p>
        <a href="food-menu.html">Explore Food Menu →</a>
      </div>
    `;

    return;
  }

  ordersList.innerHTML = filteredOrders.map((order) => `
    <article class="order-card">

      <div class="order-card-top">
        <div>
          <h3>Order #${escapeHTML(order.id)}</h3>
          <p>${escapeHTML(order.date)}</p>
        </div>

        <span class="order-status">
          ${escapeHTML(order.status)}
        </span>
      </div>

      <div class="order-card-items">

        ${order.items.map((item) => `
          <div class="order-item">

            ${renderFoodImage(item)}

            <div>
              <h4>${escapeHTML(item.name)}</h4>
              <p>Quantity: ${item.quantity}</p>

              ${getCustomizationLabels(item).length
                ? `<p>${getCustomizationLabels(item).map(escapeHTML).join(', ')}</p>`
                : ''
              }
            </div>

          </div>
        `).join('')}

      </div>

      <div class="order-pickup-info">
        <span>Pickup: ${escapeHTML(formatPickupDate(order.pickupDate))}</span>
        <span>${escapeHTML(order.pickupWindow)}</span>
      </div>

      <div class="order-card-bottom">
        <strong>Total: ${formatRM(order.total)}</strong>

        <div class="order-action-buttons">

          <button class="view-details" data-id="${escapeHTML(order.id)}">
            View Details →
          </button>

          ${
            order.status === 'Pending'
              ? `<button
                  class="cancel-order-button"
                  data-cancel-order="${escapeHTML(order.id)}"
                  type="button"
                >
                  Cancel Order
                </button>`
              : ''
          }

        </div>
      </div>

      </article>
    `).join('');
  }

/* =========================
   View Order Details
========================= */
function getMyOrderPeopleAhead(currentOrder) {
  const allOrders = readJSON('smartbiteOrders', []);

  const currentNumber = Number(
    String(currentOrder.queueNumber || '').replace('Q', '')
  );

  if (!currentNumber || !currentOrder.pickupDate) {
    return '—';
  }

  return allOrders.filter(order => {
    if (order.pickup?.date !== currentOrder.pickupDate) {
      return false;
    }

    if (['Completed', 'Cancelled'].includes(order.status)) {
      return false;
    }

    const otherNumber = Number(
      String(order.queueNumber || '').replace('Q', '')
    );

    return otherNumber > 0 && otherNumber < currentNumber;
  }).length;
}

function getMyOrderStatusMessage(status, peopleAhead) {
  const messages = {
    Pending: 'Waiting for Confirmation',
    Confirmed: 'Your order has been confirmed.',
    Preparing: 'Your order is being prepared.',
    'Ready for Pickup': 'Your order is ready for pickup.',
    Completed: 'This order has been completed.',
    Cancelled: 'This order has been cancelled.'
  };

  if (
    !['Completed', 'Cancelled'].includes(status) &&
    peopleAhead === 0
  ) {
    return "You're next in the queue!";
  }

  return messages[status] || 'Order status unavailable.';
}

function showOrderDetails(orderId) {
  viewingOrderId = orderId;
  const order = orders.find(
    (item) => item.id === orderId
  );

  if (!order || !ordersList) return;

  const currentStep = getProgressIndex(order.status);
  const peopleAhead = getMyOrderPeopleAhead(order);

const queueMessage = getMyOrderStatusMessage(
  order.status,
  peopleAhead
);
  ordersList.innerHTML = `
    <button class="back-button" id="back-button" type="button">
      ← Back to My Orders
    </button>

    <div class="order-detail-card">

      <div class="order-card-top">
        <div>
          <h2>Order #${escapeHTML(order.id)}</h2>
          <p>${escapeHTML(order.date)}</p>
        </div>

        <span class="order-status">
          ${escapeHTML(order.status)}
        </span>
      </div>

      <h3>Pickup Information</h3>

      <p>
        ${escapeHTML(formatPickupDate(order.pickupDate))}
        · ${escapeHTML(order.pickupWindow)}
      </p>
      <div class="order-queue-information">
  <h3>Queue Information</h3>

  <p>
    Queue Number:
    <strong>${escapeHTML(order.queueNumber || '—')}</strong>
  </p>

  <p>
    People Ahead:
    <strong>${escapeHTML(peopleAhead)}</strong>
  </p>

  <p class="queue-status-message">
    ${escapeHTML(queueMessage)}
  </p>
</div>
      <h3>Order Items</h3>

      ${order.items.map((item) => `
        <div class="detail-item">

          ${renderFoodImage(item)}

          <div>
            <h4>${escapeHTML(item.name)}</h4>
            <p>Quantity: ${item.quantity}</p>
            <p>Base Price: ${formatRM(item.price)}</p>
            <p>Add-ons: ${formatRM(item.addOnPrice)}</p>

            ${getCustomizationLabels(item).length
              ? `<p>${getCustomizationLabels(item).map(escapeHTML).join(', ')}</p>`
              : ''
            }

            <strong>${formatRM(item.lineTotal)}</strong>
          </div>

        </div>
      `).join('')}

      <h3>Payment Method</h3>
<p>Pay at Counter</p>

      <h3>Total: ${formatRM(order.total)}</h3>

      <h3>Order Progress</h3>

      ${order.status === 'Cancelled'
  ? `
    <div class="cancelled-order-message">
      <strong>Order Cancelled</strong>
      <p>This order has been cancelled and will not proceed further.</p>
    </div>
  `
  : `
    <div class="order-progress">
      ${progressSteps.map((step, index) => `
        <div class="progress-step ${index <= currentStep ? 'completed' : ''}">
          <span class="progress-dot"></span>
          <span>${step}</span>
        </div>
      `).join('')}
    </div>
  `
}

    </div>
  `;
}

/* =========================
   Event Listeners
========================= */

// Switch Current Orders / History
tabs.forEach((tab) => {
  tab.addEventListener('click', () => {
    viewingOrderId = null;
    currentTab = tab.dataset.tab;

    tabs.forEach((item) => item.classList.remove('active'));
    tab.classList.add('active');

    renderOrders();
  });
});

// Delegate View Details and Back buttons
ordersList?.addEventListener('click', async (event) => {

  const cancelButton = event.target.closest('[data-cancel-order]');

  if (cancelButton) {
    const orderId = cancelButton.dataset.cancelOrder;

    const confirmed = confirm(
      `Are you sure you want to cancel Order #${orderId}?`
    );

    if (!confirmed) return;

    cancelButton.disabled = true;
    cancelButton.textContent = 'Cancelling...';

    try {
      const response = await fetch(
        `${API_BASE_URL}/orders/cancel`,
        {
          method: 'POST',
          headers: {
            'Content-Type': 'application/json'
          },
          body: JSON.stringify({
          orderId,
          requesterId: currentUser.userId
        })
        }
      );

      const result = await response.json();

      if (!response.ok || !result.success) {
        throw new Error(result.message || 'Unable to cancel order.');
      }

      alert('Your order has been cancelled.');

      await refreshOrders();

    } catch (error) {
      console.error('Order cancellation failed:', error);
      alert(error.message || 'Unable to cancel order.');
      cancelButton.disabled = false;
      cancelButton.textContent = 'Cancel Order';
    }

    return;
  }

  const viewButton = event.target.closest('.view-details');

  if (viewButton) {
    showOrderDetails(viewButton.dataset.id);
    return;
  }

  if (event.target.closest('#back-button')) {
    viewingOrderId = null;
    renderOrders();
  }
});

// Initial display
renderOrders();
// Automatically refresh orders when Staff updates their status

async function refreshOrders() {
  if (!currentUser?.userId) {
    console.error('Campus user ID is missing.');
    return;
  }

  try {
    const response = await fetch(
      `${API_BASE_URL}/orders?userId=${encodeURIComponent(currentUser.userId)}`,
      { cache: 'no-store' }
    );

    if (!response.ok) {
      throw new Error('Unable to load orders from backend.');
    }

    const backendOrders = await response.json();

    if (!Array.isArray(backendOrders)) {
      throw new Error('Invalid orders response from backend.');
    }

    // Keep existing locally saved orders if backend is empty.
    if (backendOrders.length === 0) {
      console.warn(
        'Backend returned no student orders. Keeping saved orders.'
      );

      if (viewingOrderId) {
        const currentOrder = orders.find(
          order => order.id === viewingOrderId
        );

        if (currentOrder) {
          showOrderDetails(viewingOrderId);
        } else {
          renderOrders();
        }
      } else {
        renderOrders();
      }

      return;
    }

    const localOrders = readJSON('smartbiteOrders', []);

    const localOrderMap = new Map(
      localOrders.map(order => [
        String(order.orderId || order.id),
        order
      ])
    );

    const refreshedOrders = backendOrders.map(backendOrder => {

      const localOrder = localOrderMap.get(
        String(backendOrder.orderId)
      ) || {};

      const localItems = localOrder.items || [];

      return normalizeOrder({
        ...localOrder,
        ...backendOrder,

        items: (backendOrder.items || []).map((item, index) => {
  const localItem = localItems.find(local =>
    String(local.foodId || local.id) ===
    String(item.foodId || item.id)
  ) || localItems[index] || {};

          return {
            ...item,
            ...localItem,
            ...item,

            // Preserve image information from the saved order.
            image: localItem.image || item.image || null,
            sheet: localItem.sheet || item.sheet || null,
            position: localItem.position || item.position || '0% 0%'
          };
        })
      });
    });

    refreshedOrders.sort((a, b) => {
      const dateA = new Date(
        a.confirmedAt || a.createdAt || 0
      ).getTime();

      const dateB = new Date(
        b.confirmedAt || b.createdAt || 0
      ).getTime();

      return dateB - dateA;
    });

    orders.splice(0, orders.length, ...refreshedOrders);

    if (viewingOrderId) {
      const updatedOrder = orders.find(
        order => order.id === viewingOrderId
      );

      if (updatedOrder) {
        showOrderDetails(viewingOrderId);
      } else {
        viewingOrderId = null;
        renderOrders();
      }
    } else {
      renderOrders();
    }

  } catch (error) {
    console.error(
      'Unable to refresh campus user orders:',
      error
    );
  }
}


window.addEventListener('storage', (event) => {
  if (event.key === 'smartbiteOrders') {
    refreshOrders();
  }
});

// Refresh when returning to the My Orders tab
window.addEventListener('focus', refreshOrders);

document.addEventListener('visibilitychange', () => {
  if (!document.hidden) {
    refreshOrders();
  }
});

// Load the campus user's latest orders from the backend.
refreshOrders();