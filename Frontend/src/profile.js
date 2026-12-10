import './logout.js';

/* =========================
   SmartBite Profile
========================= */

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api';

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
// Retrieve the latest campus user profile from Java backend.
async function loadBackendProfile() {

  if (!currentUser?.userId) return;

  try {
    const response = await fetch(
      `${API_BASE_URL}/users/${encodeURIComponent(currentUser.userId)}`,
      { cache: 'no-store' }
    );

    const result = await response.json();

    if (!response.ok || !result.success) {
      throw new Error(result.error || 'Unable to retrieve profile.');
    }

    // Update the current profile using backend data.
    currentUser.fullName = result.fullName;
    currentUser.email = result.email;
    currentUser.campusId = result.campusId;
    currentUser.role = result.role;

    // Keep localStorage synchronized with Java backend.
    localStorage.setItem(
      'smartbiteStudentUser',
      JSON.stringify(currentUser)
    );

    displayProfileInformation();

  } catch (error) {
    console.error('Unable to retrieve backend profile:', error);
  }
}


// Check login status
const isLoggedIn =
  localStorage.getItem('smartbiteStudentLoggedIn') === 'true';

const hasValidSession =
  isLoggedIn &&
  currentUser &&
  (currentUser.role === 'customer' ||
   currentUser.role === 'student');

if (!hasValidSession) {
  alert('Please log in with your campus account first.');
  window.location.replace('index.html');
}


/* =========================
   Display Campus User Information
========================= */

function displayProfileInformation() {

  const fullName = currentUser.fullName || 'Campus User';
  const campusId = currentUser.campusId || 'Not available';
  const email = currentUser.email || 'Not available';

  document.getElementById('profile-name').textContent = fullName;
  document.getElementById('profile-email').textContent = email;

  document.getElementById('detail-name').textContent = fullName;
  document.getElementById('detail-campus-id').textContent = campusId;
  document.getElementById('detail-email').textContent = email;
  document.getElementById('detail-role').textContent = 'Campus User';

  const avatar = document.getElementById('profile-avatar');

  if (avatar) {
    avatar.textContent =
      fullName.trim().charAt(0).toUpperCase() || 'C';
  }
}


/* =========================
   Campus User Cart Count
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
    console.error('Campus user backend user ID is missing.');
    return [];
  }

  try {
    const response = await fetch(
      `${API_BASE_URL}/orders?userId=${encodeURIComponent(currentUser.userId)}`,
      { cache: 'no-store' }
    );

    if (!response.ok) {
      throw new Error('Unable to load campus user orders.');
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
          <span>Total Amount</span>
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

  // Display cached information first.
  displayProfileInformation();

  // Retrieve the latest information from Java backend.
  loadBackendProfile();

  renderOrderHistory();
  renderRewards();
  updateStudentCartCount();
}


/* =========================
    Membership & Rewards
  ========================= */

  async function renderRewards() {
    const pointsElement = document.getElementById('reward-points');
    const membershipElement = document.getElementById('membership-level');

    if (!pointsElement || !membershipElement || !currentUser?.userId) {
      return;
    }

    pointsElement.textContent = 'Loading...';
    membershipElement.textContent = 'Loading...';

    try {
      const response = await fetch(
        `${API_BASE_URL}/rewards/${encodeURIComponent(currentUser.userId)}`
      );

      const result = await response.json();

      if (!response.ok || !result.success) {
        throw new Error(result.message || 'Unable to retrieve reward points.');
      }

      pointsElement.textContent = Math.max(0, Number(result.points) || 0);
      membershipElement.textContent = result.membership || 'Bronze';

    } catch (error) {
      console.error('Backend reward retrieval failed:', error);
      pointsElement.textContent = 'Unavailable';
      membershipElement.textContent = 'Unavailable';
    }
  }

  /* =========================
    Campus User Profile Editing
  ========================= */

  const editProfileButton = document.getElementById('edit-profile-button');
  const profileMessage = document.getElementById('student-profile-message');

  let studentProfileEditing = false;

  function setStudentProfileEditMode(editing) {
    studentProfileEditing = editing;

    const fields = [
      {
        id: 'detail-name',
        key: 'fullName',
        value: currentUser.fullName || '',
        type: 'text'
      },
      {
        id: 'detail-campus-id',
        key: 'campusId',
        value: currentUser.campusId || '',
        type: 'text'
      },
      {
        id: 'detail-email',
        key: 'email',
        value: currentUser.email || '',
        type: 'email'
      }
    ];

    fields.forEach(field => {
      const element = document.getElementById(field.id);
      element.replaceChildren();

      if (editing) {
        const input = document.createElement('input');
        input.type = field.type;
        input.value = field.value;
        input.className = 'profile-card-input';
        input.dataset.profileField = field.key;
        input.required = true;
        element.appendChild(input);
      } else {
        element.textContent = field.value || 'Not available';
      }
    });

    // Account Type remains read-only.
    editProfileButton.textContent = editing ? 'Save Changes' : 'Edit Profile';

    if (editing) {
      document.querySelector('.profile-section')
        ?.scrollIntoView({ behavior: 'smooth', block: 'center' });
    }
  }

  async function saveStudentProfileChanges() {
    const fullName = document.querySelector(
      '[data-profile-field="fullName"]'
    )?.value.trim();

    const campusId = document.querySelector(
      '[data-profile-field="campusId"]'
    )?.value.trim();

    const email = document.querySelector(
      '[data-profile-field="email"]'
    )?.value.trim();

    if (!fullName || !campusId || !email) {
      profileMessage.textContent = 'Please complete all fields.';
      return;
    }

    if (!email.includes('@')) {
      profileMessage.textContent = 'Please enter a valid email address.';
      return;
    }

    editProfileButton.disabled = true;
    editProfileButton.textContent = 'Saving...';
    profileMessage.textContent = '';

    try {
      const response = await fetch(
        `${API_BASE_URL}/users/${encodeURIComponent(currentUser.userId)}`,
        {
          method: 'PUT',
          headers: {
            'Content-Type': 'application/json'
          },
          body: JSON.stringify({ fullName, campusId, email })
        }
      );

      const result = await response.json();

      if (!response.ok || !result.success) {
        throw new Error(result.error || 'Unable to update profile.');
      }

      currentUser.fullName = result.fullName;
      currentUser.campusId = result.campusId;
      currentUser.email = result.email;

      localStorage.setItem(
        'smartbiteStudentUser',
        JSON.stringify(currentUser)
      );

      displayProfileInformation();
      setStudentProfileEditMode(false);

      profileMessage.textContent = 'Profile updated successfully!';

    } catch (error) {
      console.error('Campus user profile update failed:', error);
      profileMessage.textContent = error.message;
      editProfileButton.textContent = 'Save Changes';

    } finally {
      editProfileButton.disabled = false;
    }
  }

  editProfileButton?.addEventListener('click', async () => {
    profileMessage.textContent = '';

    if (!studentProfileEditing) {
      setStudentProfileEditMode(true);
      return;
    }

    await saveStudentProfileChanges();
  });
