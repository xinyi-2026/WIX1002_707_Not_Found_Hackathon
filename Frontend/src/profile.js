

/* =========================
   SmartBite Profile
========================= */

const API_BASE_URL = 'http://localhost:8080/api';

// Load current user
function loadCurrentUser() {
  try {
    return JSON.parse(localStorage.getItem('smartbiteStudentUser') || 'null');
  } catch (error) {
    console.error('Unable to load user profile:', error);
    return null;
  }
}

const currentUser = loadCurrentUser();


// Check login status
const isLoggedIn =
  localStorage.getItem('smartbiteStudentLoggedIn') === 'true';

const hasValidSession =
  isLoggedIn &&
  currentUser &&
  currentUser.role === 'student';

if (!hasValidSession) {
  alert('Please log in with your student account first.');
  window.location.replace('index.html');
}


/* =========================
   Display Student Information
========================= */

function displayProfileInformation() {
  const fullName = currentUser.fullName || 'Student';
  const campusId = currentUser.campusId || 'Not available';
  const email = currentUser.email || 'Not available';

  document.getElementById('profile-name').textContent =
    fullName;

  document.getElementById('profile-email').textContent =
    email;

  document.getElementById('detail-name').textContent =
    fullName;

  document.getElementById('detail-campus-id').textContent =
    campusId;

  document.getElementById('detail-email').textContent =
    email;

  document.getElementById('detail-role').textContent =
    'Student';

  // Display first letter of student's name
  const avatar = document.getElementById('profile-avatar');

  if (avatar) {
    const firstLetter = fullName.trim().charAt(0).toUpperCase();
    avatar.textContent = firstLetter || 'S';
  }
}


/* =========================
   Student Cart Count
========================= */

function updateStudentCartCount() {
  const cartCount = document.querySelector('.cart-count');

  if (!cartCount) return;

  try {
    const cart = JSON.parse(
      localStorage.getItem(`smartbiteCart_${currentUser.userId}`) || '[]'
    );

    const totalQuantity = Array.isArray(cart)
      ? cart.reduce((total, item) => {
          return total + Math.max(0, Number(item.quantity) || 0);
        }, 0)
      : 0;

    cartCount.textContent = totalQuantity;

  } catch (error) {
    console.error('Unable to load cart count:', error);
    cartCount.textContent = '0';
  }
}

/* =========================
   Load Order History
========================= */

async function loadStudentOrders() {
  if (!currentUser?.userId) {
    console.error('Student backend user ID is missing.');
    return [];
  }

  try {
    const response = await fetch(
      `${API_BASE_URL}/orders?userId=${encodeURIComponent(currentUser.userId)}`,
      { cache: 'no-store' }
    );

    if (!response.ok) {
      throw new Error('Unable to load student orders.');
    }

    const orders = await response.json();

    if (!Array.isArray(orders)) {
      throw new Error('Invalid backend orders response.');
    }

    return orders;

  } catch (error) {
    console.error('Unable to load profile order history:', error);
    return [];
  }
}


/* =========================
   Format Order Information
========================= */

function formatRM(amount) {
  const value = Number(amount);

  return `RM ${(Number.isFinite(value) ? value : 0).toFixed(2)}`;
}

function formatOrderDate(dateValue) {
  if (!dateValue) return 'Date unavailable';

  const date = new Date(dateValue);

  if (Number.isNaN(date.getTime())) {
    return 'Date unavailable';
  }

  return date.toLocaleDateString('en-MY', {
    day: 'numeric',
    month: 'short',
    year: 'numeric'
  });
}


/* =========================
   Escape HTML
========================= */

function escapeHTML(value) {
  return String(value ?? '').replace(/[&<>"']/g, character => ({
    '&': '&amp;',
    '<': '&lt;',
    '>': '&gt;',
    '"': '&quot;',
    "'": '&#39;'
  })[character]);
}


/* =========================
   Display Order History
========================= */

async function renderOrderHistory() {
  const container = document.getElementById(
    'profile-order-history'
  );

  if (!container) return;

  container.innerHTML = '<p>Loading order history...</p>';

  const orders = await loadStudentOrders();

  if (orders.length === 0) {
    container.innerHTML = `
      <div class="empty-orders">
        <span>🍽️</span>
        <h3>No orders yet</h3>
        <p>Your orders will appear here once you place an order.</p>
        <a href="food-menu.html">Explore Food Menu →</a>
      </div>
    `;

    return;
  }

  container.innerHTML = orders.map((order, index) => {
    const orderItems = Array.isArray(order.items)
      ? order.items
      : [];

    const itemSummary = orderItems.map(item => {
      const quantity = Math.max(
        1,
        Number(item.quantity) || 1
      );

      const itemName = escapeHTML(
        item.name || 'Food item'
      );

      return `
        <span>${quantity} × ${itemName}</span>
      `;
    }).join('');

    const orderDate = formatOrderDate(
      order.confirmedAt || order.createdAt
    );

    const total = formatRM(order.total);

    const status = escapeHTML(
      order.status || 'Confirmed'
    );

    return `
      <div class="order-history-card">

        <div class="order-history-top">
          <div>
            <p class="order-number">
              ORDER ${orders.length - index}
            </p>

            <span class="order-date">
              ${orderDate}
            </span>
          </div>

          <span class="order-status">
            ${status}
          </span>
        </div>

        <div class="order-history-items">
          ${itemSummary || '<span>Order details unavailable</span>'}
        </div>

        <div class="order-history-bottom">
          <span>Total Paid</span>
          <strong>${total}</strong>
        </div>

      </div>
    `;
  }).join('');
}


/* =========================
   Refresh Order History
========================= */

// Update when another browser tab changes orders
window.addEventListener('storage', event => {
  if (
    event.key === `smartbiteCart_${currentUser.userId}`
  ) {
    updateStudentCartCount();
  }
});

// Update when returning to the Profile page
document.addEventListener('visibilitychange', () => {
  if (!document.hidden) {
    renderOrderHistory();
    renderRewards();
  }
});


/* =========================
   Initialize Profile
========================= */

if (hasValidSession) {
  displayProfileInformation();
  renderOrderHistory();
  renderRewards();
  updateStudentCartCount();
}

/* =========================
   Membership & Rewards
========================= */

async function renderRewards() {

  const pointsElement =
    document.getElementById('reward-points');

  const membershipElement =
    document.getElementById('membership-level');

  if (!pointsElement || !membershipElement || !currentUser) {
    return;
  }

  // Use the internal Java backend user ID (e.g. U001).
  const userId = currentUser.userId;

  if (!userId) {
    console.error('Student backend user ID is missing.');

    pointsElement.textContent = 'Unavailable';
    membershipElement.textContent = 'Unavailable';

    return;
  }

  pointsElement.textContent = 'Loading...';
  membershipElement.textContent = 'Loading...';

  try {

    const response = await fetch(
      `${API_BASE_URL}/rewards/${encodeURIComponent(userId)}`
    );

    const result = await response.json();

    if (!response.ok || !result.success) {
      throw new Error(
        result.message || 'Unable to retrieve reward points.'
      );
    }

    const totalPoints = Math.max(
      0,
      Number(result.points) || 0
    );

    pointsElement.textContent = totalPoints;
    membershipElement.textContent =
      result.membership || 'Bronze';

  } catch (error) {

    console.error(
      'Backend reward retrieval failed:',
      error
    );

    pointsElement.textContent = 'Unavailable';
    membershipElement.textContent = 'Unavailable';
  }
}
