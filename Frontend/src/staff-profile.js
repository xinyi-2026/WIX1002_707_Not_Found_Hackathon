
/* =========================
   SmartBite Staff Profile
========================= */

const API_BASE_URL = 'http://localhost:8080/api';

// Load current user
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

// Check staff login status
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

// Display Staff Information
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
    avatar.textContent =
      fullName.trim().charAt(0).toUpperCase() || 'S';
  }
}

// Initialize
if (hasValidSession) {
  displayStaffProfile();
}
// Staff Profile Sidebar Toggle
const sidebar = document.getElementById('staff-sidebar');
const sidebarToggle = document.getElementById('sidebar-toggle');

sidebarToggle?.addEventListener('click', () => {
  sidebar.classList.toggle('open');

  const isOpen = sidebar.classList.contains('open');

  sidebarToggle.setAttribute('aria-expanded', isOpen);
  sidebarToggle.textContent = isOpen ? '✕' : '☰';
});

// Close menu after selecting a link
sidebar?.querySelectorAll('.sidebar-content a').forEach(link => {
  link.addEventListener('click', () => {
    sidebar.classList.remove('open');
    sidebarToggle.textContent = '☰';
    sidebarToggle.setAttribute('aria-expanded', 'false');
  });

  /* =========================
    Update Staff Profile
  ========================= */

  document
    .getElementById('staff-profile-form')
    ?.addEventListener('submit', async event => {

      event.preventDefault();

      const button = document.getElementById(
        'staff-save-profile'
      );

      const message = document.getElementById(
        'staff-profile-message'
      );

      const updatedProfile = {
        fullName: document.getElementById('staff-edit-name').value.trim(),
        email: document.getElementById('staff-edit-email').value.trim(),
        campusId: document.getElementById('staff-edit-campus').value.trim()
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

        // Update the local staff session
        currentUser.fullName = result.fullName;
        currentUser.email = result.email;
        currentUser.campusId = result.campusId;

        localStorage.setItem(
          'smartbiteStaffUser',
          JSON.stringify(currentUser)
        );

        displayStaffProfile();

        message.textContent = 'Profile updated successfully!';

      } catch (error) {
        console.error('Staff profile update failed:', error);
        message.textContent = error.message;

      } finally {
        button.disabled = false;
        button.textContent = 'Save Changes';
      }
    });

    /* =========================
      Edit Staff Profile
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
      document.getElementById('staff-profile-message');

    let originalProfile = {};

    function enableStaffProfileEditing() {

      originalProfile = {
        fullName: currentUser.fullName || '',
        campusId: currentUser.campusId || '',
        email: currentUser.email || ''
      };

      const fields = [
        { id: 'detail-name', value: originalProfile.fullName },
        { id: 'detail-campus-id', value: originalProfile.campusId },
        { id: 'detail-email', value: originalProfile.email }
      ];

      fields.forEach(field => {

        const element = document.getElementById(field.id);

        element.innerHTML = '';

        const input = document.createElement('input');

        input.type = 'text';
        input.value = field.value;
        input.className = 'profile-card-input';
        input.dataset.field = field.id;

        if (field.id === 'detail-email') {
          input.type = 'email';
        }

        element.appendChild(input);
      });

      editActions.hidden = false;
      editProfileButton.hidden = true;

      document.getElementById('personal-information')
        .scrollIntoView({ behavior: 'smooth', block: 'start' });
    }

    function cancelStaffProfileEditing() {

      displayStaffProfile();

      editActions.hidden = true;
      editProfileButton.hidden = false;

      profileMessage.textContent = '';
    }

    async function saveStaffProfile() {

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
          'smartbiteStaffUser',
          JSON.stringify(currentUser)
        );

        displayStaffProfile();

        editActions.hidden = true;
        editProfileButton.hidden = false;

        profileMessage.textContent = 'Profile updated successfully!';

      } catch (error) {

        profileMessage.textContent = error.message;
        console.error('Staff profile update failed:', error);

      } finally {
        staffEditButton.disabled = false;

        if (!staffProfileEditing) {
          staffEditButton.textContent = 'Edit Profile';
        }
      }
    }

    editProfileButton?.addEventListener(
      'click',
      enableStaffProfileEditing
    );

    cancelProfileButton?.addEventListener(
      'click',
      cancelStaffProfileEditing
    );

    saveProfileButton?.addEventListener(
      'click',
      saveStaffProfile
    );

    /* =========================
      Staff Profile Editing
    ========================= */

    let staffProfileEditing = false;

    const staffEditButton =
      document.getElementById('edit-profile-button');

    const staffProfileMessage =
      document.getElementById('staff-profile-message');

    function setStaffProfileEditMode(editing) {

      staffProfileEditing = editing;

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

      staffEditButton.textContent =
        editing ? 'Save Changes' : 'Edit Profile';
    }

    async function saveStaffProfileChanges() {

      const fullName = document.querySelector(
        '[data-profile-field="fullName"]'
      ).value.trim();

      const campusId = document.querySelector(
        '[data-profile-field="campusId"]'
      ).value.trim();

      const email = document.querySelector(
        '[data-profile-field="email"]'
      ).value.trim();

      if (!fullName || !campusId || !email) {
        staffProfileMessage.textContent =
          'Please complete all fields.';
        return;
      }

      staffEditButton.disabled = true;
      staffEditButton.textContent = 'Saving...';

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
          throw new Error(
            result.error || 'Unable to update profile.'
          );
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

        staffProfileMessage.textContent =
          'Profile updated successfully!';

      } catch (error) {

        console.error('Staff profile update failed:', error);

        staffProfileMessage.textContent = error.message;

        staffEditButton.textContent = 'Save Changes';

      } finally {

        staffEditButton.disabled = false;
      }
    }

    staffEditButton?.addEventListener('click', async () => {

      staffProfileMessage.textContent = '';

      if (!staffProfileEditing) {

        setStaffProfileEditMode(true);

      } else {

        await saveStaffProfileChanges();
      }
    });
});