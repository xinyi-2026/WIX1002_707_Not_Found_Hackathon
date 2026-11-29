

/* =========================
   SmartBite Profile
========================= */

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
      localStorage.getItem('smartbiteCart') || '[]'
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

function loadStudentOrders() {
  try {
    const orders = JSON.parse(
      localStorage.getItem('smartbiteOrders') || '[]'
    );

    if (!Array.isArray(orders)) return [];

    const studentEmail = currentUser.email?.toLowerCase();

    if (!studentEmail) return [];

    return orders
      .filter(order =>
        order.customer?.email?.toLowerCase() === studentEmail
      )
      .sort((a, b) => {
        const dateA = new Date(
          a.confirmedAt || a.createdAt || 0
        );

        const dateB = new Date(
          b.confirmedAt || b.createdAt || 0
        );

        return dateB - dateA;
      });

  } catch (error) {
    console.error('Unable to load order history:', error);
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

function renderOrderHistory() {
  const container = document.getElementById(
    'profile-order-history'
  );

  if (!container) return;

  const orders = loadStudentOrders();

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
  if (event.key === 'smartbiteOrders') {
    renderOrderHistory();
    renderRewards();
  }

  if (event.key === 'smartbiteCart') {
    updateStudentCartCount();
  }
});

// Update when returning to the Profile page
document.addEventListener('visibilitychange', () => {
  if (!document.hidden) {
    renderOrderHistory();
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

function renderRewards() {
  const pointsElement = document.getElementById('reward-points');
  const membershipElement = document.getElementById('membership-level');

  if (!pointsElement || !membershipElement || !currentUser) {
    return;
  }

  let orders = [];

  try {
    orders = JSON.parse(
      localStorage.getItem('smartbiteOrders') || '[]'
    );
  } catch (error) {
    console.error('Unable to load reward orders:', error);
  }

  const userOrders = orders.filter(order =>
    order.customer?.email?.toLowerCase() ===
    currentUser.email?.toLowerCase()
  );

  const earnedPoints = userOrders.reduce(
  (sum, order) => sum + Math.max(
    0,
    Number(order.earnedPoints) || 0
  ),
  0
);

const redeemedPoints = userOrders.reduce(
  (sum, order) => sum + Math.max(
    0,
    Number(order.redeemedPoints) || 0
  ),
  0
);

const totalPoints = Math.max(
  0,
  earnedPoints - redeemedPoints
);

  let membership = 'Bronze';

  if (totalPoints >= 600) {
    membership = 'Platinum';
  } else if (totalPoints >= 300) {
    membership = 'Gold';
  } else if (totalPoints >= 100) {
    membership = 'Silver';
  }

  pointsElement.textContent = totalPoints;
  membershipElement.textContent = membership;
}