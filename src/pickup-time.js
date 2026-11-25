

/* =========================
   SmartBite Dynamic Pickup Time
========================= */

const CAPACITY_KEY = 'smartbitePickupCapacity';
const ORDER_KEY = 'smartbiteOrderDraft';

const isLoggedIn =
  localStorage.getItem('smartbiteStudentLoggedIn') === 'true';

function readJSON(key, fallback) {
  try {
    return JSON.parse(localStorage.getItem(key)) ?? fallback;
  } catch (error) {
    console.error(`Unable to read ${key}:`, error);
    return fallback;
  }
}

const orderDraft = readJSON(ORDER_KEY, null);

if (!isLoggedIn || !orderDraft?.items?.length) {
  alert('Please log in and complete checkout first.');

  window.location.replace(
    !isLoggedIn ? 'index.html' : 'cart.html'
  );
} else {
  initializePickupPage();
}

function initializePickupPage() {

  const OPEN_TIME = 9 * 60;
  const CLOSE_TIME = 17 * 60;
  const SLOT_DURATION = 15;
  const PREPARATION_MINUTES = 15;
  const MAX_VISIBLE_SLOTS = 6;
  let visibleSlotCount = MAX_VISIBLE_SLOTS;

const showMoreButton = document.getElementById('show-more-slots');
  const DEFAULT_CAPACITY = 10;

  const dateInput = document.getElementById('pickup-date');
  const slotsContainer = document.getElementById('pickup-slots');
  const selectedTime = document.getElementById('selected-pickup-time');
  const selectedDateText = document.getElementById('selected-pickup-date');
  const confirmButton = document.getElementById('confirm-pickup-button');
  const statusMessage = document.getElementById('pickup-status-message');

  let selectedWindow = null;
  let selectedDate = getTodayDate();

  const alreadyConfirmed = orderDraft.pickupConfirmed === true;

  if (alreadyConfirmed && orderDraft.pickup) {
    selectedDate = orderDraft.pickup.date;
    selectedWindow = orderDraft.pickup.window;
  }

  // Local date
  function getTodayDate() {
    const now = new Date();

    const year = now.getFullYear();
    const month = String(now.getMonth() + 1).padStart(2, '0');
    const day = String(now.getDate()).padStart(2, '0');

    return `${year}-${month}-${day}`;
  }

  function formatDate(dateString) {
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

  function formatTime(minutes) {
    const hour = Math.floor(minutes / 60);
    const minute = minutes % 60;
    const suffix = hour >= 12 ? 'PM' : 'AM';
    const displayHour = hour % 12 || 12;

    return `${displayHour}:${String(minute).padStart(2, '0')} ${suffix}`;
  }

  function getWindowLabel(start) {
    return `${formatTime(start)} – ${formatTime(start + SLOT_DURATION)}`;
  }

  function escapeHTML(value) {
    return String(value ?? '').replace(/[&<>"']/g, (character) => ({
      '&': '&amp;',
      '<': '&lt;',
      '>': '&gt;',
      '"': '&quot;',
      "'": '&#39;'
    })[character]);
  }

  // Load date-based capacity data
  function loadCapacityData() {
    let saved = null;

    try {
      saved = JSON.parse(
        localStorage.getItem(CAPACITY_KEY) || 'null'
      );
    } catch (error) {
      console.error('Unable to load pickup capacity:', error);
    }

    // Migrate previous array-based data
    if (Array.isArray(saved)) {
      const migrated = {
        [getTodayDate()]: {}
      };

      saved.forEach((slot) => {
        if (!slot || typeof slot.window !== 'string') return;

        migrated[getTodayDate()][slot.window] = {
          maxOrders: Number(slot.maxOrders) || DEFAULT_CAPACITY,
          bookedOrders: Math.max(0, Number(slot.bookedOrders) || 0)
        };
      });

      localStorage.setItem(
        CAPACITY_KEY,
        JSON.stringify(migrated)
      );

      return migrated;
    }

    return saved && typeof saved === 'object' ? saved : {};
  }

  function getSlotCapacity(date, windowLabel) {
    const data = loadCapacityData();
    const savedSlot = data[date]?.[windowLabel] || {};

    return {
      maxOrders:
        Number.isInteger(savedSlot.maxOrders) &&
        savedSlot.maxOrders > 0
          ? savedSlot.maxOrders
          : DEFAULT_CAPACITY,

      bookedOrders:
        Number.isInteger(savedSlot.bookedOrders) &&
        savedSlot.bookedOrders >= 0
          ? savedSlot.bookedOrders
          : 0
    };
  }

  function getStatus(maxOrders, bookedOrders) {
    const remaining = Math.max(0, maxOrders - bookedOrders);

    if (remaining === 0) {
      return { label: 'Full', className: 'full' };
    }

    if (remaining <= maxOrders * 0.3) {
      return { label: 'Almost Full', className: 'almost-full' };
    }

    return { label: 'Available', className: 'available' };
  }

  // Generate the upcoming pickup windows
  function generateUpcomingSlots() {
    const today = getTodayDate();
    let firstStart = OPEN_TIME;

    if (selectedDate === today) {
      const now = new Date();

      const currentMinutes =
        now.getHours() * 60 + now.getMinutes();

      const earliestPickup =
        currentMinutes + PREPARATION_MINUTES;

      firstStart = Math.max(
        OPEN_TIME,
        Math.ceil(earliestPickup / SLOT_DURATION) * SLOT_DURATION
      );
    }

    const result = [];

    for (
  let start = firstStart;
  start + SLOT_DURATION <= CLOSE_TIME;
  start += SLOT_DURATION
) {
      const label = getWindowLabel(start);
      const capacity = getSlotCapacity(selectedDate, label);

      result.push({
        window: label,
        maxOrders: capacity.maxOrders,
        bookedOrders: capacity.bookedOrders,
        remaining: Math.max(
          0,
          capacity.maxOrders - capacity.bookedOrders
        )
      });
    }

    return result;
  }

  function updateSelectionDisplay() {
    selectedTime.textContent =
      selectedWindow || 'No pickup time selected';

    selectedDateText.textContent = selectedWindow
      ? formatDate(selectedDate)
      : 'Please select an available pickup window.';

    confirmButton.disabled =
      !selectedWindow || alreadyConfirmed;
  }

  // Render the next six pickup windows
  function renderPickupSlots() {
    const slots = generateUpcomingSlots();

    if (slots.length === 0) {
      slotsContainer.innerHTML = `
        <p class="no-pickup-slots">
          No more pickup windows today.
          Please choose another date.
        </p>
      `;

      selectedWindow = null;
      updateSelectionDisplay();
      return;
    }

    const selectedSlot = slots.find(
      (slot) => slot.window === selectedWindow
    );

    if (
      selectedSlot &&
      selectedSlot.remaining === 0 &&
      !alreadyConfirmed
    ) {
      selectedWindow = null;
    }

    showMoreButton.hidden = slots.length <= visibleSlotCount;

    slotsContainer.innerHTML = slots.slice(0, visibleSlotCount).map((slot) => {

      const status = getStatus(
        slot.maxOrders,
        slot.bookedOrders
      );

      const isSelected = selectedWindow === slot.window;
      const isFull = slot.remaining === 0;

      return `
        <button
          type="button"
          class="pickup-slot-card
            ${isFull ? 'is-full' : ''}
            ${isSelected ? 'is-selected' : ''}"
          data-pickup-window="${escapeHTML(slot.window)}"
          aria-pressed="${isSelected}"
          ${isFull || alreadyConfirmed ? 'disabled' : ''}
        >
          <span class="pickup-slot-time">
            ${escapeHTML(slot.window)}
          </span>

          <div class="pickup-slot-footer">

            <span class="pickup-slot-remaining">
              ${slot.remaining} slots left
            </span>

            <span class="pickup-slot-status ${status.className}">
              ${status.label}
            </span>

          </div>
        </button>
      `;
    }).join('');

    updateSelectionDisplay();
  }
  showMoreButton.addEventListener('click', () => {
  visibleSlotCount += MAX_VISIBLE_SLOTS;
  renderPickupSlots();
});
  // Initialize date picker
  dateInput.min = getTodayDate();
  dateInput.value = selectedDate;
  dateInput.disabled = alreadyConfirmed;

  if (alreadyConfirmed) {
    statusMessage.textContent =
      'Your pickup time has already been reserved.';
  }

  // Select a pickup window
  slotsContainer.addEventListener('click', (event) => {
    const button = event.target.closest('[data-pickup-window]');

    if (!button || button.disabled || alreadyConfirmed) return;

    selectedWindow = button.dataset.pickupWindow;

    statusMessage.textContent = '';

    renderPickupSlots();
  });

  // Select another pickup date
  dateInput.addEventListener('change', () => {
    if (!dateInput.value) return;

    selectedDate = dateInput.value;
    selectedWindow = null;

    statusMessage.textContent = '';
    visibleSlotCount = MAX_VISIBLE_SLOTS;
    renderPickupSlots();
  });

  // Sync with Staff capacity changes in other tabs
  window.addEventListener('storage', (event) => {
    if (event.key !== CAPACITY_KEY) return;

    selectedWindow = null;
    statusMessage.textContent =
      'Pickup availability has been updated. Please select again.';

    renderPickupSlots();
  });

  // Confirm pickup time
  confirmButton.addEventListener('click', () => {

    if (!selectedWindow || alreadyConfirmed) return;

    // Always read the latest capacity before reserving
    const data = loadCapacityData();

    const currentSlot = data[selectedDate]?.[selectedWindow] || {
      maxOrders: DEFAULT_CAPACITY,
      bookedOrders: 0
    };

    if (currentSlot.bookedOrders >= currentSlot.maxOrders) {
      alert('Sorry! This pickup window is now full.');

      selectedWindow = null;
      renderPickupSlots();
      return;
    }

    // Reserve one demo slot
    if (!data[selectedDate]) {
      data[selectedDate] = {};
    }

    data[selectedDate][selectedWindow] = {
      maxOrders: currentSlot.maxOrders,
      bookedOrders: currentSlot.bookedOrders + 1
    };

    localStorage.setItem(
      CAPACITY_KEY,
      JSON.stringify(data)
    );

    // Save pickup selection
    orderDraft.pickup = {
      date: selectedDate,
      window: selectedWindow
    };

    orderDraft.pickupConfirmed = true;

    localStorage.setItem(
      ORDER_KEY,
      JSON.stringify(orderDraft)
    );

    // Go to Order Confirmation
    window.location.href = 'order-confirmation.html';
  });

  renderPickupSlots();
}
