import './index.css'

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api';

const icons = {
  arrow: `<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M5 12h14M13 6l6 6-6 6"/></svg>`,
  eye: `<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M2.5 12s3.5-6 9.5-6 9.5 6 9.5 6-3.5 6-9.5 6-9.5-6-9.5-6Z"/><circle cx="12" cy="12" r="2.7"/></svg>`,
  eyeOff: `<svg viewBox="0 0 24 24" aria-hidden="true"><path d="m3 3 18 18M10.6 6.2A9.2 9.2 0 0 1 12 6c6 0 9.5 6 9.5 6a15 15 0 0 1-2.1 2.7M6.2 6.2C3.8 8 2.5 12 2.5 12s3.5 6 9.5 6a9.6 9.6 0 0 0 3-.5M9.9 9.9a3 3 0 0 0 4.2 4.2"/></svg>`,
  user: `<svg viewBox="0 0 24 24" aria-hidden="true"><circle cx="12" cy="8" r="4"/><path d="M4.5 20c.8-4 3.3-6 7.5-6s6.7 2 7.5 6"/></svg>`,
  mail: `<svg viewBox="0 0 24 24" aria-hidden="true"><rect x="3" y="5" width="18" height="14" rx="3"/><path d="m4 7 8 6 8-6"/></svg>`,
  badge: `<svg viewBox="0 0 24 24" aria-hidden="true"><rect x="4" y="3" width="16" height="18" rx="3"/><circle cx="12" cy="9" r="2.5"/><path d="M8 16c.7-2 2-3 4-3s3.3 1 4 3"/></svg>`,
  lock: `<svg viewBox="0 0 24 24" aria-hidden="true"><rect x="4" y="10" width="16" height="11" rx="3"/><path d="M8 10V7a4 4 0 0 1 8 0v3M12 14v3"/></svg>`,
  student: `<svg viewBox="0 0 24 24" aria-hidden="true"><path d="m3 9 9-5 9 5-9 5-9-5Z"/><path d="M7 12v4.3c2.8 2.2 7.2 2.2 10 0V12M21 9v6"/></svg>`,
  store: `<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M4 10v10h16V10M3 4h18l-1 6a3 3 0 0 1-4 1.8A3 3 0 0 1 12 12a3 3 0 0 1-4-.2A3 3 0 0 1 4 10L3 4Z"/><path d="M9 20v-5h6v5"/></svg>`,
}

const logoIcon = `
  <svg viewBox="0 0 36 36" aria-hidden="true">
    <path d="M8 17.5h20c-.5 6.3-4.2 10-10 10s-9.5-3.7-10-10Z"/>
    <path d="M6.5 17.5h23"/>
    <path d="M13 13c-1.6-1.5-.3-2.7.6-3.8.9-1.1 1.1-2 .2-3.2M20 13c-1.6-1.5-.3-2.7.6-3.8.9-1.1 1.1-2 .2-3.2"/>
    <path d="M12.5 28.5h11"/>
  </svg>
`

document.querySelector('#app').innerHTML = `
  <main class="auth-shell">
    <section class="brand-panel" aria-label="SmartBite introduction">
      <img class="brand-photo" src="/smartbite-auth.png" alt="Fresh grain bowl beside study notebooks" />
      <div class="brand-shade"></div>
      <a class="brand-logo brand-logo--light" href="#" aria-label="SmartBite home">
        <span class="logo-mark">${logoIcon}</span>
        <span>Smart<span>Bite</span></span>
      </a>
      <div class="brand-copy">
        <span class="eyebrow">Your campus. Your cravings.</span>
        <h1>Good food,<br />right on time.</h1>
        <p>Skip the queues and discover your campus favourites, freshly prepared for you.</p>
        <div class="brand-proof">
          <div class="avatar-stack" aria-hidden="true">
            <span>A</span><span>J</span><span>M</span>
          </div>
          <p><strong>2,000+ campus users</strong><br />already ordering smarter</p>
        </div>
      </div>
      <p class="photo-note">Made for campus life</p>
    </section>

    <section class="form-panel">
      <div class="form-wrap">
        <a class="brand-logo brand-logo--dark" href="#" aria-label="SmartBite home">
          <span class="logo-mark">${logoIcon}</span>
          <span>Smart<span>Bite</span></span>
        </a>

        <div class="mode-tabs" role="tablist" aria-label="Account access">
          <button id="login-tab" class="mode-tab is-active" type="button" role="tab" aria-selected="true">Log in</button>
          <button id="register-tab" class="mode-tab" type="button" role="tab" aria-selected="false">Create account</button>
        </div>

        <div class="form-heading">
          <p class="kicker" id="form-kicker">Welcome back</p>
          <h2 id="form-title">Ready for your next bite?</h2>
          <p id="form-description">Enter your details to access your SmartBite account.</p>
        </div>

        <form id="auth-form" novalidate>
          <fieldset class="role-fieldset">
            <legend>I am a</legend>
            <div class="role-options">
  <label class="role-option is-selected">
    <input type="radio" name="role" value="customer" checked />
    <span class="role-icon">${icons.student}</span>
    <span><strong>Student</strong><small>Order campus food</small></span>
    <span class="role-check"></span>
  </label>

  <label class="role-option">
    <input type="radio" name="role" value="customer" />
    <span class="role-icon">${icons.student}</span>
    <span><strong>School Staff</strong><small>Order campus food</small></span>
    <span class="role-check"></span>
  </label>

  <label class="role-option">
    <input type="radio" name="role" value="owner" />
    <span class="role-icon">${icons.store}</span>
    <span><strong>Stall Owner</strong><small>Manage your food stall</small></span>
    <span class="role-check"></span>
  </label>
</div>
          </fieldset>

          <div id="name-field" class="field is-hidden">
            <label for="full-name">Full name</label>
            <div class="input-shell">
              <span class="input-icon">${icons.user}</span>
              <input id="full-name" name="fullName" type="text" autocomplete="name" placeholder="Enter your full name" />
            </div>
            <span class="field-error"></span>
          </div>

          <div class="field">
            <label id="email-label" for="email">University Email</label>
            <div class="input-shell">
              <span class="input-icon">${icons.mail}</span>
              <input id="email" name="email" type="email" autocomplete="email" placeholder="Enter your university email" required />
            </div>
            <span class="field-error"></span>
          </div>

          <div id="id-field" class="field is-hidden">
            <label id="id-label" for="campus-id">Campus ID</label>
            <div class="input-shell">
              <span class="input-icon">${icons.badge}</span>
              <input id="campus-id" name="campusId" type="text" autocomplete="off" placeholder="Enter your university ID" />
            </div>
            <span class="field-error"></span>
          </div>

          <div class="field">
            <div class="label-row">
              <label for="password">Password</label>
              <button id="forgot-password" class="text-link" type="button">Forgot password?</button>
            </div>
            <div class="password-wrap">
              <span class="input-icon">${icons.lock}</span>
              <input id="password" name="password" type="password" autocomplete="current-password" placeholder="Enter your password" required />
              <button class="password-toggle" type="button" data-password-target="password" aria-label="Show password">${icons.eye}</button>
            </div>
            <div id="password-requirements" class="password-requirements is-hidden" aria-live="polite">
              <p>Password Requirements</p>
              <ul>
                <li data-requirement="length"><span></span>At least 9 characters</li>
                <li data-requirement="letter"><span></span>One English letter</li>
                <li data-requirement="digit"><span></span>One digit</li>
                <li data-requirement="special"><span></span>One special character</li>
              </ul>
            </div>
            <span class="field-error"></span>
          </div>

          <div id="confirm-password-field" class="field is-hidden">
            <label for="confirm-password">Confirm password</label>
            <div class="password-wrap">
              <span class="input-icon">${icons.lock}</span>
              <input id="confirm-password" type="password" autocomplete="new-password" placeholder="Enter your password again" />
              <button class="password-toggle" type="button" data-password-target="confirm-password" aria-label="Show confirm password">${icons.eye}</button>
            </div>
            <span class="field-error"></span>
          </div>

          <label id="remember-row" class="check-row">
            <input type="checkbox" name="remember" />
            <span class="custom-check"></span>
            <span>Keep me logged in</span>
          </label>

          <label id="terms-row" class="check-row is-hidden">
  <input id="terms" type="checkbox" name="terms" />
  <span class="custom-check"></span>
  <span>
    I agree to the
    <a class="inline-link" href="terms.html" target="_blank">Terms of Service</a>
    and acknowledge the
    <a class="inline-link" href="privacy.html" target="_blank">Privacy Policy</a>.
  </span>
</label>

          <button id="submit-button" class="submit-button" type="submit">
            <span>Log in to SmartBite</span>${icons.arrow}
          </button>
          <p id="form-status" class="form-status" role="status"></p>
        </form>
    <div id="forgot-password-panel" class="forgot-password-panel is-hidden">
  <div class="recovery-icon">
  <span>${icons.mail}</span>
</div>
  <p class="kicker">Account Recovery</p>
  <h2>Forgot your password?</h2>
  <p class="recovery-description">
    Enter your registered email address and we'll help you recover your account.
  </p>

  
<form id="recovery-form" novalidate>
  <div class="field">
    <label for="recovery-email">Registered Email</label>
    <div class="input-shell">
      <input
        id="recovery-email"
        type="email"
        placeholder="Enter your registered email"
        required
      />
    </div>
  </div>

  <div class="field">
    <label for="recovery-campus-id">Campus ID</label>
    <div class="input-shell">
      <input
        id="recovery-campus-id"
        type="text"
        placeholder="Enter your Campus ID"
        required
      />
    </div>
  </div>

  
<div class="field">
  <label for="recovery-new-password">New Password</label>
  <div class="password-wrap">
    <span class="input-icon">${icons.lock}</span>
    <input
      id="recovery-new-password"
      type="password"
      placeholder="Enter your new password"
      required
    />
    <button
      class="password-toggle"
      type="button"
      data-password-target="recovery-new-password"
      aria-label="Show password"
    >${icons.eye}</button>
  </div>
</div>

<div class="field">
  <label for="recovery-confirm-password">Confirm New Password</label>
  <div class="password-wrap">
    <span class="input-icon">${icons.lock}</span>
    <input
      id="recovery-confirm-password"
      type="password"
      placeholder="Enter your new password again"
      required
    />
    <button
      class="password-toggle"
      type="button"
      data-password-target="recovery-confirm-password"
      aria-label="Show confirm password"
    >${icons.eye}</button>
  </div>
</div>


    <button class="submit-button" type="submit">
      <span>Reset Password</span>${icons.arrow}
    </button>

    <p id="recovery-status" class="form-status" role="status"></p>
  </form>

  <button id="back-to-login" class="text-link back-to-login" type="button">
    ← Back to Login
  </button>
</div>
        <p class="switch-prompt">
          <span id="switch-copy">New to SmartBite?</span>
          <button id="switch-mode" class="text-link" type="button">Create an account</button>
        </p>
      </div>
      <p class="legal-note">© 2025 SmartBite. Built for better campus days.</p>
    </section>
  </main>
`

const state = { mode: 'login' }
const loginTab = document.querySelector('#login-tab')
const registerTab = document.querySelector('#register-tab')
const authForm = document.querySelector('#auth-form')
const emailInput = document.querySelector('#email')
const emailLabel = document.querySelector('#email-label')
const passwordInput = document.querySelector('#password')
const confirmPasswordInput = document.querySelector('#confirm-password')
const status = document.querySelector('#form-status')
const recoveryPanel = document.querySelector('#forgot-password-panel')
const recoveryForm = document.querySelector('#recovery-form')
const recoveryEmail = document.querySelector('#recovery-email')
const recoveryStatus = document.querySelector('#recovery-status')
const backToLoginButton = document.querySelector('#back-to-login')

const modeTabs = document.querySelector('.mode-tabs')
const formHeading = document.querySelector('.form-heading')
const switchPrompt = document.querySelector('.switch-prompt')
const forgotPasswordButton = document.querySelector('#forgot-password')
const submitButton = document.querySelector('#submit-button')

const passwordChecks = {
  length: (password) => password.length >= 9,
  letter: (password) => /[A-Za-z]/.test(password),
  digit: (password) => /\d/.test(password),
  special: (password) => /[^A-Za-z0-9\s]/.test(password),
}

function isCustomerSelected() {
  return document.querySelector('input[name="role"]:checked').value === 'customer';
}
function getAccountStorageKeys(role) {
  return role === 'customer'
    ? {
        user: 'smartbiteStudentUser',
        login: 'smartbiteStudentLoggedIn'
      }
    : {
        user: 'smartbiteStaffUser',
        login: 'smartbiteStaffLoggedIn'
      }
}
console.log("MY CURRENT MAIN.JS");
function updateEmailField() {
  const isStudent = isCustomerSelected();

  emailLabel.textContent = isStudent ? 'University Email' : 'Email';
  emailInput.placeholder = isStudent
    ? 'Enter your university email'
    : 'Enter your email';

  const emailField = emailInput.closest('.field');
  emailField.classList.remove('has-error');
  emailField.querySelector('.field-error').textContent = '';

  const idLabel = document.querySelector('#id-label');
  const campusIdInput = document.querySelector('#campus-id');

  idLabel.textContent = isStudent ? 'Campus ID' : 'Staff ID';
  campusIdInput.placeholder = isStudent
    ? 'Enter your Campus ID'
    : 'Enter your Staff ID';
}

function showRecoveryPanel() {
  console.log('Forgot Password clicked')
  recoveryEmail.value = emailInput.value.trim()
  recoveryStatus.textContent = ''
  recoveryStatus.className = 'form-status'

  modeTabs.classList.add('is-hidden')
  formHeading.classList.add('is-hidden')
  authForm.classList.add('is-hidden')
  switchPrompt.classList.add('is-hidden')
  recoveryPanel.classList.remove('is-hidden')
}

function hideRecoveryPanel() {
  recoveryPanel.classList.add('is-hidden')
  modeTabs.classList.remove('is-hidden')
  formHeading.classList.remove('is-hidden')
  authForm.classList.remove('is-hidden')
  switchPrompt.classList.remove('is-hidden')
}
function setMode(mode) {
  hideRecoveryPanel()
  state.mode = mode
  const isRegister = mode === 'register'

  loginTab.classList.toggle('is-active', !isRegister)
  registerTab.classList.toggle('is-active', isRegister)
  loginTab.setAttribute('aria-selected', String(!isRegister))
  registerTab.setAttribute('aria-selected', String(isRegister))

  document.querySelector('#form-kicker').textContent = isRegister ? 'Join SmartBite' : 'Welcome back'
  document.querySelector('#form-title').textContent = isRegister
    ? 'Campus food starts here.'
    : 'Ready for your next bite?'
  document.querySelector('#form-description').textContent = isRegister
    ? 'Create your account and make every campus break count.'
    : 'Enter your details to access your SmartBite account.'
  document.querySelector('#name-field').classList.toggle('is-hidden', !isRegister)
  document.querySelector('#id-field').classList.toggle('is-hidden', !isRegister)
  document.querySelector('#confirm-password-field').classList.toggle('is-hidden', !isRegister)
  document.querySelector('#remember-row').classList.toggle('is-hidden', isRegister)
  document.querySelector('#terms-row').classList.toggle('is-hidden', !isRegister)
  document.querySelector('#password-requirements').classList.toggle('is-hidden', !isRegister)
  document.querySelector('#forgot-password').classList.toggle('is-hidden', isRegister)
  document.querySelector('#full-name').required = isRegister
  document.querySelector('#campus-id').required = isRegister
  confirmPasswordInput.required = isRegister
  document.querySelector('#terms').required = isRegister
  passwordInput.autocomplete = isRegister ? 'new-password' : 'current-password'
  document.querySelector('#submit-button span').textContent = isRegister
    ? 'Create my account'
    : 'Log in to SmartBite'
  document.querySelector('#switch-copy').textContent = isRegister
    ? 'Already have an account?'
    : 'New to SmartBite?'
  document.querySelector('#switch-mode').textContent = isRegister ? 'Log in' : 'Create an account'

  status.textContent = ''
  status.className = 'form-status'
  clearErrors()
  updateEmailField()
}

function clearErrors() {
  authForm.querySelectorAll('.field').forEach((field) => field.classList.remove('has-error'))
  authForm.querySelectorAll('.field-error').forEach((error) => (error.textContent = ''))
}

function showFieldError(input, message) {
  const field = input.closest('.field')
  field.classList.add('has-error')
  field.querySelector('.field-error').textContent = message
}

function validateForm() {
  clearErrors()
  let valid = true

  if (!emailInput.value.trim() || !emailInput.validity.valid) {
    showFieldError(
      emailInput,
      isCustomerSelected() ? 'Enter a valid university email address.' : 'Enter a valid email address.',
    )
    valid = false
  }

  if (state.mode === 'register') {
    const name = document.querySelector('#full-name')
    const campusId = document.querySelector('#campus-id')
    if (name.value.trim().length < 2) {
      showFieldError(name, 'Enter your full name.')
      valid = false
    }
    if (!campusId.value.trim()) {
      showFieldError(campusId, 'Enter your student or staff ID.')
      valid = false
    }
  }

  if (state.mode === 'register') {
    const missingRequirements = Object.entries(passwordChecks)
      .filter(([, check]) => !check(passwordInput.value))
      .map(([requirement]) => requirement)

    if (missingRequirements.length > 0) {
      const requirementLabels = {
        length: 'at least 9 characters',
        letter: 'one English letter',
        digit: 'one digit',
        special: 'one special character',
      }
      showFieldError(
        passwordInput,
        `Password needs ${missingRequirements.map((item) => requirementLabels[item]).join(', ')}.`,
      )
      valid = false
    }

    if (!confirmPasswordInput.value) {
      showFieldError(confirmPasswordInput, 'Enter your password again.')
      valid = false
    } else if (confirmPasswordInput.value !== passwordInput.value) {
      showFieldError(confirmPasswordInput, 'Passwords do not match.')
      valid = false
    }
  } else if (!passwordInput.value) {
    showFieldError(passwordInput, 'Enter your password.')
    valid = false
  }

  if (state.mode === 'register' && !document.querySelector('#terms').checked) {
    status.textContent = 'Please agree to the Terms of Service and Privacy Policy.'
    status.className = 'form-status is-error'
    valid = false
  }
  return valid
}

loginTab.addEventListener('click', () => setMode('login'))
registerTab.addEventListener('click', () => setMode('register'))
document.querySelector('#switch-mode').addEventListener('click', () =>
  setMode(state.mode === 'login' ? 'register' : 'login'),
)

document.querySelectorAll('input[name="role"]').forEach((radio) => {
  radio.addEventListener('change', () => {
    document.querySelectorAll('.role-option').forEach((option) => option.classList.remove('is-selected'))
    radio.closest('.role-option').classList.add('is-selected')
    updateEmailField()
  })
})

document.querySelectorAll('.password-toggle').forEach((toggle) => {
  toggle.addEventListener('click', () => {
    const input = document.querySelector(`#${toggle.dataset.passwordTarget}`)
    const showPassword = input.type === 'password'
    input.type = showPassword ? 'text' : 'password'
    toggle.innerHTML = showPassword ? icons.eyeOff : icons.eye
    toggle.setAttribute(
      'aria-label',
      `${showPassword ? 'Hide' : 'Show'}${input === confirmPasswordInput ? ' confirm' : ''} password`,
    )
  })
})

passwordInput.addEventListener('input', () => {
  Object.entries(passwordChecks).forEach(([requirement, check]) => {
    document
      .querySelector(`[data-requirement="${requirement}"]`)
      .classList.toggle('is-met', check(passwordInput.value))
  })
})

forgotPasswordButton.addEventListener('click', () => {
  showRecoveryPanel();
});

backToLoginButton.addEventListener('click', () => {
  hideRecoveryPanel()
  setMode('login')
})


recoveryForm.addEventListener('submit', async (event) => {
  event.preventDefault();

  const email = recoveryEmail.value.trim().toLowerCase();
  const campusId =
    document.querySelector('#recovery-campus-id').value.trim();

  const newPassword =
    document.querySelector('#recovery-new-password').value;

  const confirmPassword =
    document.querySelector('#recovery-confirm-password').value;

  const role = isCustomerSelected() ? 'customer' : 'owner';

  recoveryStatus.textContent = '';
  recoveryStatus.className = 'form-status';

  if (!email || !recoveryEmail.validity.valid || !campusId) {
    recoveryStatus.textContent =
      'Please enter a valid email and Campus ID.';
    recoveryStatus.className = 'form-status is-error';
    return;
  }

  if (newPassword !== confirmPassword) {
    recoveryStatus.textContent =
      'The new passwords do not match.';
    recoveryStatus.className = 'form-status is-error';
    return;
  }

  const validPassword =
    newPassword.length >= 9 &&
    /[A-Za-z]/.test(newPassword) &&
    /\d/.test(newPassword) &&
    /[^A-Za-z0-9\s]/.test(newPassword);

  if (!validPassword) {
    recoveryStatus.textContent =
      'Password needs at least 9 characters, a letter, a digit and a special character.';
    recoveryStatus.className = 'form-status is-error';
    return;
  }

  const resetButton = recoveryForm.querySelector('button[type="submit"]');
  resetButton.disabled = true;

  recoveryStatus.textContent = 'Verifying your account...';
  recoveryStatus.className = 'form-status is-info';

  try {
    const response = await fetch(
      `${API_BASE_URL}/reset-password`,
      {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json'
        },
        body: JSON.stringify({
          email,
          campusId,
          role,
          newPassword
        })
      }
    );

    const result = await response.json();

    if (!response.ok) {
      throw new Error(result.error || 'Unable to reset password.');
    }

    alert('Password reset successfully! Please log in with your new password.');

    recoveryForm.reset();

    hideRecoveryPanel();
    setMode('login');

  } catch (error) {
    recoveryStatus.textContent =
      error.message || 'Unable to connect to the Java server.';

    recoveryStatus.className = 'form-status is-error';

  } finally {
    resetButton.disabled = false;
  }
});


authForm.addEventListener('submit', async (event) => {
  
  event.preventDefault();
  status.textContent = '';

  if (!validateForm()) return;

  const email = emailInput.value.trim().toLowerCase();
  const role = isCustomerSelected() ? 'customer' : 'owner';

  const payload = {
    email,
    password: passwordInput.value,
    role
  };

  if (state.mode === 'register') {
    payload.fullName =
      document.querySelector('#full-name').value.trim();

    payload.campusId =
      document.querySelector('#campus-id').value.trim();
  }

  submitButton.disabled = true;
  status.textContent = 'Please wait...';
  status.className = 'form-status is-info';

  try {
    const endpoint = state.mode === 'register'
      ? '/register'
      : '/login';

    const response = await fetch(
      `${API_BASE_URL}${endpoint}`,
      {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json'
        },
        body: JSON.stringify(payload)
      }
    );

    const result = await response.json();

    if (!response.ok) {
      throw new Error(
        result.error || 'Unable to process your request.'
      );
    }

    
    let profile;

    if (state.mode === 'register') {
      profile = {
        userId: result.userId,
        fullName: payload.fullName,
        campusId: payload.campusId,
        email,
        role
      };
    } else {
      profile = {
        userId: result.userId,
        fullName: result.fullName,
        campusId: result.campusId,
        email: result.email,
        role: result.role
      };
    }

    const storageKeys = getAccountStorageKeys(role);

    localStorage.setItem(
      storageKeys.user,
      JSON.stringify(profile)
    );

    localStorage.setItem(
      storageKeys.login,
      'true'
    );

    status.textContent = state.mode === 'register'
      ? 'Account created successfully!'
      : 'Login successful!';

    status.className = 'form-status is-info';
    console.log('Login successful');

    window.location.href = role === 'owner'
  ? 'staff-dashboard.html'
  : 'home.html';

  } catch (error) {
    status.textContent =
      error.message || 'Unable to connect to the Java server.';
    status.className = 'form-status is-error';

  } finally {
    submitButton.disabled = false;
  }
});

const initialMode = new URLSearchParams(window.location.search).get('mode')

if (initialMode === 'register') {
  setMode('register')
}