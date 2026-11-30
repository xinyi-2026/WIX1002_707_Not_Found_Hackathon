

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

  document.getElementById('profile-name').textContent = fullName;
  document.getElementById('profile-email').textContent = email;

  document.getElementById('detail-name').textContent = fullName;
  document.getElementById('detail-campus-id').textContent = campusId;
  document.getElementById('detail-email').textContent = email;
  document.getElementById('detail-role').textContent = 'Student';

  const avatar = document.getElementById('profile-avatar');

  if (avatar) {
    avatar.textContent =
      fullName.trim().charAt(0).toUpperCase() || 'S';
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

  /* =========================
    Update Student Profile
  ========================= */

  document
    .getElementById('student-profile-form')
    ?.addEventListener('submit', async event => {

      event.preventDefault();

      const button = document.getElementById(
        'student-save-profile'
      );

      const message = document.getElementById(
        'student-profile-message'
      );

      const updatedProfile = {
        fullName: document.getElementById('student-edit-name').value.trim(),
        email: document.getElementById('student-edit-email').value.trim(),
        campusId: document.getElementById('student-edit-campus').value.trim()
      };

      if (
        !updatedProfile.fullName ||
        !updatedProfile.email ||
        !updatedProfile.campusId
      ) {
        message.textContent = 'Please complete all fields.';
        return;
      }

      button.disabled = true;
      button.textContent = 'Saving...';
      message.textContent = '';

      try {
        const response = await fetch(
          `${API_BASE_URL}/users/${encodeURIComponent(currentUser.userId)}`,
          {
            method: 'PUT',
            headers: {
              'Content-Type': 'application/json'
            },
            body: JSON.stringify(updatedProfile)
          }
        );

        const result = await response.json();

        if (!response.ok || !result.success) {
          throw new Error(result.error || 'Unable to update profile.');
        }

        // Update the local student session
        currentUser.fullName = result.fullName;
        currentUser.email = result.email;
        currentUser.campusId = result.campusId;

        localStorage.setItem(
          'smartbiteStudentUser',
          JSON.stringify(currentUser)
        );

        displayProfileInformation();

        message.textContent = 'Profile updated successfully!';

      } catch (error) {
        console.error('Student profile update failed:', error);
        message.textContent = error.message;

      } finally {
        button.disabled = false;
        button.textContent = 'Save Changes';
      }
    });

    /* =========================
      Edit Student Profile
    ========================= */

    const editProfileButton =
      document.getElementById('edit-profile-button');

    const editActions =
      document.getElementById('profile-edit-actions');

    const saveProfileButton =
      document.getElementById('save-profile-button');

    const cancelProfileButton =
      document.getElementById('cancel-profile-button');

    const profileMessage =
      document.getElementById('student-profile-message');

    function enableStudentProfileEditing() {

      const fields = [
        { id: 'detail-name', value: currentUser.fullName || '' },
        { id: 'detail-campus-id', value: currentUser.campusId || '' },
        { id: 'detail-email', value: currentUser.email || '' }
      ];

      fields.forEach(field => {

        const element = document.getElementById(field.id);

        element.innerHTML = '';

        const input = document.createElement('input');

        input.type = field.id === 'detail-email' ? 'email' : 'text';
        input.value = field.value;
        input.className = 'profile-card-input';
        input.dataset.field = field.id;

        element.appendChild(input);
      });

      editActions.hidden = false;
      editProfileButton.hidden = true;

      document.getElementById('personal-information')
        .scrollIntoView({ behavior: 'smooth', block: 'start' });
    }

    function cancelStudentProfileEditing() {

      displayProfileInformation();

      editActions.hidden = true;
      editProfileButton.hidden = false;

      profileMessage.textContent = '';
    }

    async function saveStudentProfile() {

      const fullName = document.querySelector(
        '[data-field="detail-name"]'
      ).value.trim();

      const campusId = document.querySelector(
        '[data-field="detail-campus-id"]'
      ).value.trim();

      const email = document.querySelector(
        '[data-field="detail-email"]'
      ).value.trim();

      if (!fullName || !campusId || !email) {
        profileMessage.textContent = 'Please complete all fields.';
        return;
      }

      saveProfileButton.disabled = true;
      saveProfileButton.textContent = 'Saving...';

      try {

        const response = await fetch(
          `${API_BASE_URL}/users/${encodeURIComponent(currentUser.userId)}`,
          {
            method: 'PUT',
            headers: {
              'Content-Type': 'application/json'
            },
            body: JSON.stringify({
              fullName,
              campusId,
              email
            })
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

        editActions.hidden = true;
        editProfileButton.hidden = false;

        profileMessage.textContent = 'Profile updated successfully!';

      } catch (error) {

        profileMessage.textContent = error.message;
        console.error('Student profile update failed:', error);

      } finally {
        studentEditButton.disabled = false;

        if (!studentProfileEditing) {
          studentEditButton.textContent = 'Edit Profile';
        }
      }
    }

    editProfileButton?.addEventListener(
      'click',
      enableStudentProfileEditing
    );

    cancelProfileButton?.addEventListener(
      'click',
      cancelStudentProfileEditing
    );

    saveProfileButton?.addEventListener(
      'click',
      saveStudentProfile
    );

    /* =========================
    Student Profile Editing
  ========================= */

  let studentProfileEditing = false;

  const studentEditButton =
    document.getElementById('edit-profile-button');

  const studentProfileMessage =
    document.getElementById('student-profile-message');

  function setStudentProfileEditMode(editing) {

    studentProfileEditing = editing;

    const fields = [
      {
        id: 'detail-name',
        value: currentUser.fullName || '',
        key: 'fullName',
        type: 'text'
      },
      {
        id: 'detail-campus-id',
        value: currentUser.campusId || '',
        key: 'campusId',
        type: 'text'
      },
      {
        id: 'detail-email',
        value: currentUser.email || '',
        key: 'email',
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

    studentEditButton.textContent =
      editing ? 'Save Changes' : 'Edit Profile';
  }

  
  async function saveStudentProfile() {
    const fullName = document.querySelector(
      '[data-field="detail-name"]'
    ).value.trim();

    const campusId = document.querySelector(
      '[data-field="detail-campus-id"]'
    ).value.trim();

    const email = document.querySelector(
      '[data-field="detail-email"]'
    ).value.trim();

    if (!fullName || !campusId || !email) {
      profileMessage.textContent = 'Please complete all fields.';
      return;
    }

    saveProfileButton.disabled = true;
    saveProfileButton.textContent = 'Saving...';

    try {
      const response = await fetch(
        `${API_BASE_URL}/users/${encodeURIComponent(currentUser.userId)}`,
        {
          method: 'PUT',
          headers: {
            'Content-Type': 'application/json'
          },
          body: JSON.stringify({
            fullName,
            campusId,
            email
          })
        }
      );

      const result = await response.json();

      if (!response.ok) {
        throw new Error(
          result.error || 'Unable to update profile.'
        );
      }

      // Update the current user using the server response.
      currentUser.fullName = result.fullName || fullName;
      currentUser.campusId = result.campusId || campusId;
      currentUser.email = result.email || email;

      // Save the updated information locally.
      localStorage.setItem(
        'smartbiteStudentUser',
        JSON.stringify(currentUser)
      );

      // Refresh the information cards.
      displayProfileInformation();

      // Close edit mode and show Edit Profile again.
      editActions.hidden = true;
      editProfileButton.hidden = false;

      profileMessage.textContent =
        'Profile updated successfully!';

    } catch (error) {
      profileMessage.textContent = error.message;
      console.error('Student profile update failed:', error);

    } finally {
      saveProfileButton.disabled = false;
      saveProfileButton.textContent = 'Save Changes';
    }
  }


  studentEditButton?.addEventListener('click', async () => {

    studentProfileMessage.textContent = '';

    if (!studentProfileEditing) {

      setStudentProfileEditMode(true);

    } else {

      await saveStudentProfileChanges();
    }
  });
}
