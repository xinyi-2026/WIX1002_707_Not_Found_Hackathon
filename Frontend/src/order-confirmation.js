
/* =========================
   SmartBite Order Confirmation
========================= */

function readJSON(key, fallback) {
  try {
    return JSON.parse(localStorage.getItem(key)) ?? fallback;
  } catch (error) {
    console.error(`Unable to read ${key}:`, error);
    return fallback;
  }
}

const isLoggedIn =
  localStorage.getItem('smartbiteStudentLoggedIn') === 'true';

const user = readJSON('smartbiteStudentUser', null);
const draft = readJSON('smartbiteOrderDraft', null);
const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api';

function showConfirmationFailure(message) {
  document.querySelector('.confirmation-main').dataset.state = 'error';
  document.getElementById('confirmation-icon').textContent = '!';
  document.getElementById('confirmation-kicker').textContent = 'ORDER NOT PLACED';
  document.getElementById('confirmation-title').textContent = 'Unable to Place Your Order';
  const messageElement = document.getElementById('confirmation-message');
  messageElement.setAttribute('role', 'alert');
  messageElement.textContent = message;
  document.getElementById('review-checkout').hidden = false;
  document.title = 'SmartBite | Order Not Placed';
}

if (!isLoggedIn || !user || user.role !== 'customer') {
  alert('Please log in with your campus account first.');
  window.location.replace('index.html');
} else if (!draft || !draft.pickupConfirmed || !draft.pickup || !draft.items?.length) {
  alert('Please complete your pickup time selection first.');
  window.location.replace('pickup-time.html');
} else {
  initializeConfirmation();
}

 async function initializeConfirmation() {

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
    return `RM ${Number(amount).toFixed(2)}`;
  }

  function formatPickupDate(dateString) {
    return new Date(`${dateString}T00:00:00`).toLocaleDateString(
      'en-MY',
      {
        weekday: 'long',
        day: 'numeric',
        month: 'long',
        year: 'numeric'
      }
    );
  }

  // Calculate add-on prices using the Cart rules
  function getAddOnPrice(item) {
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

    return Object.entries(options).reduce((total, [key, value]) => {
      return total + (rules[key]?.[value] || 0);
    }, 0);
  }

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

  // Calculate totals from the saved order items
  const calculatedSubtotal = draft.items.reduce(
  (sum, item) => sum + Number(item.price) * item.quantity,
  0
);

const calculatedAddOns = draft.items.reduce(
  (sum, item) => sum + getAddOnPrice(item) * item.quantity,
  0
);

const subtotal = Number.isFinite(Number(draft.subtotal))
  ? Number(draft.subtotal)
  : calculatedSubtotal;

const addOns = Number.isFinite(Number(draft.addOns))
  ? Number(draft.addOns)
  : calculatedAddOns;

let discountTotal = Number(draft.discountTotal || 0);

let total = draft.total !== undefined
  ? Number(draft.total)
  : Math.max(0, subtotal + addOns - discountTotal);

  const redeemedPoints = Math.max(
  0,
  Math.floor(Number(draft.redeemedPoints) || 0)
);

let pointsDiscount = Math.max(
  0,
  Number(draft.pointsDiscount) || 0
);

  // Generate a stable order number
  if (!draft.orderId) {
    draft.orderId = `SB${Date.now().toString().slice(-8)}`;
  }

  draft.subtotal = subtotal;
    draft.addOns = addOns;
    draft.discountTotal = discountTotal;
    draft.total = total;
  draft.status = draft.status || 'Pending';
  // Retain the same order ID if the request fails or the page is reloaded.
  localStorage.setItem('smartbiteOrderDraft', JSON.stringify(draft));


  const orderPayload = {
  orderId: draft.orderId,
  userId: String(user.campusId || '').trim(),
  pickupSlotId: draft.pickup.slotId,
  items: draft.items.map(item => ({
    foodId: item.foodId,
    quantity: item.quantity,
    customizations: item.customizations || {}
  })),
  redeemedPoints
};


  // Check whether this order has already been confirmed

// Check whether the order already exists in Java backend.
// Do not rely on browser Local Storage for backend verification.

let backendOrderResult = null;

try {
  const existingOrdersResponse = await fetch(
    `${API_BASE_URL}/orders`,
    { cache: 'no-store' }
  );

  if (!existingOrdersResponse.ok) {
    throw new Error('Unable to check backend orders.');
  }

  const existingBackendOrders = await existingOrdersResponse.json();

  if (!Array.isArray(existingBackendOrders)) {
    throw new Error('Invalid backend order response.');
  }

  const alreadySavedOnBackend = existingBackendOrders.some(
    order =>
      String(order.orderId) === String(draft.orderId)
  );

  // Only skip POST if Java backend already has this order.
  if (!alreadySavedOnBackend) {
    const response = await fetch(`${API_BASE_URL}/orders`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json'
      },
      body: JSON.stringify(orderPayload)
    });

    const result = await response.json();

    if (!response.ok || !result.success) {
      showConfirmationFailure(
        result.message || 'Unable to confirm your order.'
      );
      return;
    }

    backendOrderResult = result;

    // Notify the Staff Dashboard to refresh ingredient inventory
    localStorage.setItem(
      'smartbiteInventoryRefresh',
      Date.now().toString()
    );

    total = Number(result.total);
    discountTotal = Number(result.promotionDiscount) || 0;
    pointsDiscount = Number(result.pointsDiscount) || 0;

    draft.total = total;
    draft.discountTotal = discountTotal;
    draft.pointsDiscount = pointsDiscount;
    draft.earnedPoints = Number(result.earnedPoints) || 0;
  }

} catch (error) {
  console.error('Backend order submission failed:', error);

  showConfirmationFailure(
    'Cannot connect to the SmartBite server. Please try again.'
  );

  return;
}

  // Store the confirmed order only once
const savedOrders = readJSON('smartbiteOrders', []);

const existingOrder = savedOrders.find(
  order => order.orderId === draft.orderId
);

// Generate a queue number for each pickup date
if (existingOrder) {
  // Reuse existing order information to prevent duplicate redemption
  draft.queueNumber =
    existingOrder.queueNumber || draft.queueNumber;

  draft.earnedPoints =
    Number(existingOrder.earnedPoints) || 0;

  draft.redeemedPoints =
    Number(existingOrder.redeemedPoints) || 0;

  draft.pointsDiscount =
    Number(existingOrder.pointsDiscount) || 0;

} else {
  const sameDayOrders = savedOrders.filter(
    order => order.pickup?.date === draft.pickup.date
  );

  const highestQueueNumber = sameDayOrders.reduce(
    (highest, order) => {
      const match = String(order.queueNumber || '').match(/^Q(\d+)$/);

      return match
        ? Math.max(highest, Number(match[1]))
        : highest;
    },
    0
  );

  draft.queueNumber =
    `Q${String(highestQueueNumber + 1).padStart(3, '0')}`;

  draft.confirmedAt = new Date().toISOString();

  // Save redeemed points only after backend confirmation succeeds
  draft.redeemedPoints = Math.max(
    0,
    Math.floor(Number(draft.redeemedPoints) || 0)
  );

  draft.pointsDiscount = Math.max(
    0,
    Number(draft.pointsDiscount) || 0
  );

  // Reward points: RM1 spent = 1 point
  draft.earnedPoints = Math.floor(Math.max(0, total));

  savedOrders.unshift(draft);

  localStorage.setItem(
    'smartbiteOrders',
    JSON.stringify(savedOrders)
  );
}

  // Keep the order draft for this confirmation page
  localStorage.setItem(
    'smartbiteOrderDraft',
    JSON.stringify(draft)
  );

  // Clear the active shopping cart after successful order confirmation
  localStorage.removeItem(`smartbiteCart_${user.userId}`);

  document.querySelector('.confirmation-main').dataset.state = 'confirmed';
  document.getElementById('confirmation-icon').textContent = '✓';
  document.getElementById('confirmation-kicker').textContent = 'ORDER CONFIRMED';
  document.getElementById('confirmation-title').textContent = 'Thank You for Your Order!';
  document.getElementById('confirmation-message').textContent = 'Your pickup time has been reserved successfully.';
  document.querySelector('.order-status-demo').textContent = draft.status;
  document.title = 'SmartBite | Order Confirmed';

  // Customer information
  document.getElementById('customer-name').textContent =
    user.fullName || '—';

  document.getElementById('customer-email').textContent =
    user.email || '—';

  document.getElementById('customer-campus-id').textContent =
    user.campusId || '—';

  // Order and pickup information
  document.getElementById('order-number').textContent =
    draft.orderId;
    document.getElementById('queue-number').textContent =
    draft.queueNumber || '—';
    // Calculate how many orders are ahead

function getPeopleAhead() {
  const latestOrders = readJSON('smartbiteOrders', []);

  const currentOrder = latestOrders.find(
    order => String(order.orderId || order.id) ===
      String(draft.orderId)
  );

  if (!currentOrder) return '—';

  if (['Completed', 'Cancelled'].includes(currentOrder.status)) {
    return '—';
  }

  const currentNumber = Number(
    String(currentOrder.queueNumber || '').replace('Q', '')
  );

  if (!currentNumber || !currentOrder.pickup?.date) {
    return '—';
  }

  return latestOrders.filter(order => {
    if (order.pickup?.date !== currentOrder.pickup.date) {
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

function getQueueStatusMessage(status, peopleAhead) {
  const messages = {
    Pending: 'WAITING FOR CONFIRMATION',
    Confirmed: 'ORDER CONFIRMED',
    Preparing: 'YOUR ORDER IS BEING PREPARED',
    'Ready for Pickup': 'READY FOR PICKUP',
    Completed: 'ORDER COMPLETED',
    Cancelled: 'ORDER CANCELLED'
  };

  if (
    !['Completed', 'Cancelled'].includes(status) &&
    peopleAhead === 0
  ) {
    return "YOU'RE NEXT!";
  }

  return messages[status] || 'ORDER STATUS UNAVAILABLE';
}

function updateQueueDisplay() {
  const latestOrders = readJSON('smartbiteOrders', []);

  const currentOrder = latestOrders.find(
    order => String(order.orderId || order.id) ===
      String(draft.orderId)
  );

  if (!currentOrder) return;

  const peopleAhead = getPeopleAhead();

  const queueElement = document.getElementById('people-ahead');
  const statusElement = document.getElementById('queue-status-message');

  if (queueElement) {
    queueElement.textContent = peopleAhead;
  }

  if (statusElement) {
    statusElement.textContent = getQueueStatusMessage(
      currentOrder.status,
      peopleAhead
    );
  }
}

updateQueueDisplay();

window.addEventListener('storage', event => {
  if (event.key === 'smartbiteOrders') {
    updateQueueDisplay();
  }
});


updateQueueDisplay();

  // Listen for live queue updates
window.addEventListener('storage', (event) => {
  if (event.key === 'smartbiteOrders') {
    updateQueueDisplay();
  }
});

  document.getElementById('pickup-date').textContent =
    formatPickupDate(draft.pickup.date);

  document.getElementById('pickup-window').textContent =
    draft.pickup.window;

  // Payment information
 const paymentLabels = {
  counter: 'Pay at Counter'
}; 

  document.getElementById('payment-method').textContent =
    paymentLabels[draft.paymentMethod] || 'Not specified';

  document.getElementById('payment-note').textContent =
  'Payment is due when collecting your order.';

  // Food breakdown
  const itemsContainer = document.getElementById(
    'confirmation-items'
  );

  itemsContainer.innerHTML = draft.items.map((item) => {

    const itemAddOns = getAddOnPrice(item);
    const lineTotal =
      (Number(item.price) + itemAddOns) * item.quantity;

    const labels = getCustomizationLabels(item);

    return `
      <div class="confirmation-item">

        <div class="confirmation-item-info">
          <strong>
            ${escapeHTML(item.name)} × ${item.quantity}
          </strong>

          ${labels.length
            ? `<small>${labels.map(escapeHTML).join(', ')}</small>`
            : ''
          }

          <span>Base price: ${formatRM(item.price)}</span>
        </div>

        <strong class="confirmation-item-price">
          ${formatRM(lineTotal)}
        </strong>

      </div>
    `;
  }).join('');

  document.getElementById('confirmation-subtotal').textContent =
    formatRM(subtotal);

  document.getElementById('confirmation-addons').textContent =
    formatRM(addOns);
document.getElementById('confirmation-discounts').textContent =
  `-${formatRM(discountTotal)}`;

document.getElementById('confirmation-points-discount').textContent =
  `-${formatRM(pointsDiscount)}`;

document.getElementById('confirmation-total').textContent =
  formatRM(total);
}
