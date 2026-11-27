
/* =========================
   SmartBite Staff Profile
========================= */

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
    'Staff';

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
});