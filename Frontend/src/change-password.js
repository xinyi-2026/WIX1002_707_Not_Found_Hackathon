
const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api';

const form = document.getElementById('change-password-form');
const emailInput = document.getElementById('change-email');
const roleInput = document.getElementById('change-role');
const currentPasswordInput = document.getElementById('current-password');
const newPasswordInput = document.getElementById('new-password');
const confirmPasswordInput = document.getElementById('confirm-new-password');
const status = document.getElementById('change-password-status');
const submitButton = document.getElementById('change-password-button');

// Select the account type when opened from a profile page.
const requestedRole = new URLSearchParams(window.location.search).get('role');

if (
  requestedRole === 'customer' ||
  requestedRole === 'student' ||
  requestedRole === 'owner'
) {
  roleInput.value =
    requestedRole === 'student' ? 'customer' : requestedRole;
}
// Pre-fill the registered email when opened from a logged-in profile.
const selectedRole = roleInput.value;

const savedUserKey = selectedRole === 'owner'
  ? 'smartbiteStaffUser'
  : 'smartbiteStudentUser';

try {
  const savedUser = JSON.parse(
    localStorage.getItem(savedUserKey) || 'null'
  );

  if (savedUser?.email) {
    emailInput.value = savedUser.email;
  }
} catch (error) {
  console.error('Unable to load saved account email:', error);
}

roleInput.addEventListener('change', () => {
  const key = roleInput.value === 'owner'
    ? 'smartbiteStaffUser'
    : 'smartbiteStudentUser';

  try {
    const user = JSON.parse(localStorage.getItem(key) || 'null');
    emailInput.value = user?.email || '';
  } catch (error) {
    emailInput.value = '';
  }
});

// Show or hide password when clicking the eye icon.
document.querySelectorAll('.password-toggle').forEach(toggle => {
  toggle.addEventListener('click', () => {
    const passwordInput = document.getElementById(toggle.dataset.target);

    if (!passwordInput) return;

    const showPassword = passwordInput.type === 'password';

    passwordInput.type = showPassword ? 'text' : 'password';

    toggle.innerHTML = showPassword
      ? `<svg viewBox="0 0 24 24" width="20" height="20"
           fill="none" stroke="currentColor" stroke-width="2">
           <path d="M3 3l18 18"/>
           <path d="M10.6 10.6a2 2 0 0 0 2.8 2.8"/>
           <path d="M9.9 5.2A11 11 0 0 1 12 5
             c6.5 0 10 7 10 7a15 15 0 0 1-3.1 3.8"/>
           <path d="M6.2 6.2C3.5 8 2 12 2 12s3.5 7 10 7
             c1.2 0 2.3-.2 3.3-.6"/>
         </svg>`
      : `<svg viewBox="0 0 24 24" width="20" height="20"
           fill="none" stroke="currentColor" stroke-width="2">
           <path d="M2 12s3.5-7 10-7 10 7 10 7-3.5 7-10 7S2 12 2 12Z"/>
           <circle cx="12" cy="12" r="3"/>
         </svg>`;

    toggle.setAttribute(
      'aria-label',
      showPassword ? 'Hide password' : 'Show password'
    );
  });
});

form.addEventListener('submit', async (event) => {
  event.preventDefault();

  status.textContent = '';
  status.className = '';

  const email = emailInput.value.trim().toLowerCase();
  const role = roleInput.value;
  const currentPassword = currentPasswordInput.value;
  const newPassword = newPasswordInput.value;
  const confirmPassword = confirmPasswordInput.value;

  if (newPassword !== confirmPassword) {
    status.textContent = 'The new passwords do not match.';
    status.className = 'error';
    return;
  }

  const hasLetter = /[A-Za-z]/.test(newPassword);
  const hasDigit = /\d/.test(newPassword);
  const hasSpecial = /[^A-Za-z0-9\s]/.test(newPassword);

  if (
    newPassword.length < 9 ||
    !hasLetter ||
    !hasDigit ||
    !hasSpecial
  ) {
    status.textContent =
      'Password needs at least 9 characters, an English letter, a number and a special character.';
    status.className = 'error';
    return;
  }

  submitButton.disabled = true;
  submitButton.textContent = 'Saving...';

  try {
    const response = await fetch(
      `${API_BASE_URL}/change-password`,
      {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json'
        },
        body: JSON.stringify({
          email,
          role,
          currentPassword,
          newPassword
        })
      }
    );

    const result = await response.json();

    if (!response.ok || !result.success) {
      throw new Error(
        result.error || 'Unable to change password.'
      );
    }

    status.textContent = 'Password changed successfully!';
    status.className = 'success';

    form.reset();

    // Return to the correct profile page.
    const profilePage = role === 'owner'
      ? 'staff-profile.html'
      : 'profile.html';

    window.location.href = `${profilePage}#personal-information`;

  } catch (error) {
    console.error('Password change failed:', error);
    status.textContent = error.message;
    status.className = 'error';

  } finally {
    submitButton.disabled = false;
    submitButton.textContent = 'Save Changes';
  }
});

document.getElementById('back-button').addEventListener('click', () => {
  if (window.history.length > 1) {
    window.history.back();
  } else {
    window.location.href = 'index.html';
  }
});
