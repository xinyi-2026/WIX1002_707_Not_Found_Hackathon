
/* =========================
   SmartBite Staff Profile
========================= */

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api';

function loadCurrentUser() {
  try {
    return JSON.parse(
      localStorage.getItem('smartbiteStaffUser') || 'null'
    );
  } catch (error) {
    console.error('Unable to load staff profile:', error);
    return null;
  }
}

const currentUser = loadCurrentUser();

const isLoggedIn =
  localStorage.getItem('smartbiteStaffLoggedIn') === 'true';

const hasValidSession =
  isLoggedIn &&
  currentUser &&
  currentUser.role === 'owner';

if (!hasValidSession) {
  alert('Please log in with your staff account first.');
  window.location.replace('index.html');
}

function displayStaffProfile() {
  if (!currentUser) return;

  const fullName = currentUser.fullName || 'Staff';
  const campusId = currentUser.campusId || 'Not available';
  const email = currentUser.email || 'Not available';

  document.getElementById('profile-name').textContent = fullName;
  document.getElementById('profile-email').textContent = email;
  document.getElementById('detail-name').textContent = fullName;
  document.getElementById('detail-campus-id').textContent = campusId;
  document.getElementById('detail-email').textContent = email;
  document.getElementById('detail-role').textContent = 'Staff';

  const avatar = document.getElementById('profile-avatar');

  if (avatar) {
    avatar.textContent = fullName.trim().charAt(0).toUpperCase() || 'S';
  }
}

if (hasValidSession) {
  displayStaffProfile();
}

/* =========================
   Staff Sidebar
========================= */

const sidebar = document.getElementById('staff-sidebar');
const sidebarToggle = document.getElementById('sidebar-toggle');

sidebarToggle?.addEventListener('click', () => {
  sidebar?.classList.toggle('open');

  const isOpen = sidebar?.classList.contains('open') || false;

  sidebarToggle.setAttribute('aria-expanded', String(isOpen));
  sidebarToggle.textContent = isOpen ? '✕' : '☰';
});

sidebar?.querySelectorAll('.sidebar-content a').forEach(link => {
  link.addEventListener('click', () => {
    sidebar.classList.remove('open');

    if (sidebarToggle) {
      sidebarToggle.textContent = '☰';
      sidebarToggle.setAttribute('aria-expanded', 'false');
    }
  });
});

/* =========================
   Staff Profile Editing
========================= */

const editProfileButton = document.getElementById('edit-profile-button');
const profileMessage = document.getElementById('staff-profile-message');

let staffProfileEditing = false;

function setStaffProfileEditMode(editing) {
  staffProfileEditing = editing;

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

  editProfileButton.textContent = editing ? 'Save Changes' : 'Edit Profile';

  if (editing) {
    document.querySelector('.profile-section')
      ?.scrollIntoView({ behavior: 'smooth', block: 'center' });
  }
}

async function saveStaffProfileChanges() {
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
      'smartbiteStaffUser',
      JSON.stringify(currentUser)
    );

    displayStaffProfile();
    setStaffProfileEditMode(false);

    profileMessage.textContent = 'Profile updated successfully!';

  } catch (error) {
    console.error('Staff profile update failed:', error);
    profileMessage.textContent = error.message;
    editProfileButton.textContent = 'Save Changes';

  } finally {
    editProfileButton.disabled = false;
  }
}

editProfileButton?.addEventListener('click', async () => {
  profileMessage.textContent = '';

  if (!staffProfileEditing) {
    setStaffProfileEditMode(true);
    return;
  }

  await saveStaffProfileChanges();
});
